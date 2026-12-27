// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.model.DailyHigh
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.SeaState
import org.prauga.weather.core.network.AirQualityApi
import org.prauga.weather.core.network.ArchiveApi
import org.prauga.weather.core.network.Fetch
import org.prauga.weather.core.network.Marine
import org.prauga.weather.core.network.MetExtrasParser
import org.prauga.weather.core.network.MetMoreParser
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.Ocean
import org.prauga.weather.core.network.OpenMeteoExtrasApi
import org.prauga.weather.core.network.ProviderHttpException

@Suppress("TooManyFunctions") // One way to refresh for each kind of product.
class ExtrasRepository(
    private val cache: ForecastCacheDao,
    private val metNorway: MetNorwayApi,
    private val archive: ArchiveApi,
    private val air: AirQualityApi,
    private val openMeteoExtras: OpenMeteoExtrasApi,
    private val worldAlerts: WorldAlerts,
    private val language: () -> String,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val retryAt = ConcurrentHashMap<Pair<String, String>, Instant>()

    fun observe(place: Place): Flow<Extras> =
        cache
            .observe(place.key)
            .map { rows -> extras(rows, place, clock.instant()) }
            .flowOn(Dispatchers.Default)

    private fun extras(rows: List<CachedForecast>, place: Place, now: Instant): Extras {
        val today = now.atZone(place.zone).toLocalDate()
        return Extras(
            nowcast =
                rows
                    .parsed(NOWCAST) { MetExtrasParser.nowcast(it) }
                    ?.takeIf { n -> n.steps.any { it.time.isAfter(now) } },
            alerts =
                listOfNotNull(
                        rows.parsed(ALERTS) { MetExtrasParser.alerts(it) },
                        rows.parsed(WorldAlerts.NWS) { NwsAlertsApi.parse(it) },
                        rows.parsed(WorldAlerts.WMO) { WorldAlerts.parseWmo(it) },
                    )
                    .flatten()
                    .filter { it.ends?.isAfter(now) != false },
            usualHigh = rows.parsed(ARCHIVE) { usualHigh(decodeHighs(it), today) },
            airQuality =
                rows
                    .parsed(AIR) { AirQualityApi.parse(it) }
                    ?.takeIf { Duration.between(it.time, now) < AIR_MAX_AGE },
            metAirQuality = rows.parsed(MET_AIR) { MetMoreParser.airQuality(it, now) },
            moon =
                rows
                    .filter { it.provider == MOON && fetchedOn(it, place) == today }
                    .parsed(MOON) { MetMoreParser.moon(it) },
            sea =
                sea(
                    rows.parsed(MARINE) { OpenMeteoExtrasApi.parseMarine(it) },
                    rows.parsed(OCEAN) { MetMoreParser.ocean(it, now) },
                ),
            river = rows.parsed(FLOOD) { OpenMeteoExtrasApi.parseFlood(it, today) },
            ensemble =
                rows
                    .parsed(ENSEMBLE) { OpenMeteoExtrasApi.parseEnsemble(it) }
                    .orEmpty()
                    .filter { (it.time + HOURLY).isAfter(now) },
        )
    }

    suspend fun refresh(place: Place) =
        refresh(place, metProducts(place) + openMeteoProducts(place) + worldAlerts(place))

    /** Only the warnings: MET's terms let an app poll for nothing else while it isn't in use. */
    suspend fun refreshAlerts(place: Place) =
        refresh(place, metProducts(place).filterKeys { it == ALERTS } + worldAlerts(place))

    private fun worldAlerts(place: Place): Map<String, suspend () -> Unit> =
        mapOf(WORLD_ALERTS to { worldAlerts.refresh(place) })

    private suspend fun refresh(place: Place, products: Map<String, suspend () -> Unit>) =
        coroutineScope {
            products.forEach { (product, load) -> launch { guarded(place, product, load) } }
        }

    private fun metProducts(place: Place): Map<String, suspend () -> Unit> = buildMap {
        if (Coverage.hasNowcast(place)) {
            put(NOWCAST) { met(place, NOWCAST) { metNorway.nowcast(place, it) } }
        }
        if (Coverage.hasAlerts(place)) {
            put(ALERTS) { met(place, ALERTS) { metNorway.alerts(place, language(), it) } }
            put(MET_AIR) {
                met(place, MET_AIR, { MetMoreParser.airQuality(it, clock.instant()) }) {
                    metNorway.airQuality(place, it)
                }
            }
        }
        if (Coverage.hasOcean(place)) {
            put(OCEAN) {
                met(place, OCEAN, { MetMoreParser.ocean(it, clock.instant()) }) {
                    metNorway.ocean(place, it)
                }
            }
        }
        put(MOON) { refreshMoon(place) }
    }

    private fun openMeteoProducts(place: Place): Map<String, suspend () -> Unit> = buildMap {
        put(ARCHIVE) { refreshArchive(place) }
        put(AIR) { refreshAir(place) }
        put(MARINE) { openMeteo(place, MARINE, HOURLY) { openMeteoExtras.marine(place) } }
        put(FLOOD) { openMeteo(place, FLOOD, FLOOD_INTERVAL) { openMeteoExtras.flood(place) } }
        put(ENSEMBLE) {
            openMeteo(place, ENSEMBLE, HOURLY) {
                openMeteoExtras.ensemble(place).also { OpenMeteoExtrasApi.parseEnsemble(it) }
            }
        }
    }

    private suspend fun refreshMoon(place: Place) {
        val now = clock.instant()
        val date = now.atZone(place.zone).toLocalDate()
        val offset = place.zone.rules.getOffset(now).id.let { if (it == "Z") "+00:00" else it }
        val stale = cache.get(place.key, MOON)?.let { fetchedOn(it, place) != date } ?: false
        met(place, MOON, { MetMoreParser.moon(it) }, refetch = stale) {
            metNorway.moon(place, date, offset, it)
        }
    }

    private suspend fun met(
        place: Place,
        product: String,
        validate: (String) -> Unit = {},
        refetch: Boolean = false,
        fetch: suspend (String?) -> Fetch,
    ) {
        val now = clock.instant()
        val row = cache.get(place.key, product)
        // MET's terms: never before Expires.
        if (!refetch && row?.expiresAt != null && now.toEpochMilli() < row.expiresAt) return
        val result =
            try {
                fetch(row?.lastModified.takeUnless { refetch || row?.body.isNullOrEmpty() })
            } catch (e: ProviderHttpException) {
                if (e.status !in NOT_COVERED) throw e
                cache.upsert(
                    CachedForecast(
                        place.key,
                        product,
                        "",
                        now.toEpochMilli(),
                        (now + NOT_COVERED_FOR).toEpochMilli(),
                        null,
                    )
                )
                return
            }
        if (result is Fetch.Body) validate(result.text)
        when (result) {
            is Fetch.NotModified ->
                cache.touch(place.key, product, now.toEpochMilli(), result.expires.orDefault(now))
            is Fetch.Body ->
                cache.upsert(
                    CachedForecast(
                        place.key,
                        product,
                        result.text,
                        now.toEpochMilli(),
                        result.expires.orDefault(now),
                        result.lastModified,
                    )
                )
        }
    }

    private suspend fun refreshArchive(place: Place) {
        val now = clock.instant()
        val row = cache.get(place.key, ARCHIVE)
        if (row?.expiresAt != null && now.toEpochMilli() < row.expiresAt) return
        val today = now.atZone(place.zone).toLocalDate()
        val highs =
            (1..YEARS).flatMap { years ->
                val day = today.minusYears(years.toLong())
                ArchiveApi.parse(archive.dailyHighs(place, day.minusDays(7), day.plusDays(6)))
            }
        if (highs.isEmpty()) return
        cache.upsert(
            CachedForecast(
                place.key,
                ARCHIVE,
                encodeHighs(highs),
                now.toEpochMilli(),
                (now + ARCHIVE_VALIDITY).toEpochMilli(),
                null,
            )
        )
    }

    private suspend fun refreshAir(place: Place) {
        val now = clock.instant()
        val row = cache.get(place.key, AIR)
        if (
            row != null && Duration.between(Instant.ofEpochMilli(row.fetchedAt), now) < AIR_INTERVAL
        )
            return
        val body = air.current(place)
        AirQualityApi.parse(body) ?: return
        cache.upsert(CachedForecast(place.key, AIR, body, now.toEpochMilli(), null, null))
    }

    // Whatever goes wrong with one product, the others still count.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun guarded(place: Place, product: String, block: suspend () -> Unit) {
        val key = place.key to product
        retryAt[key]?.let { if (clock.instant().isBefore(it)) return }
        try {
            block()
            retryAt.remove(key)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            retryAt[key] = clock.instant() + RETRY
        }
    }

    private suspend fun openMeteo(
        place: Place,
        product: String,
        interval: Duration,
        fetch: suspend () -> String,
    ) {
        val now = clock.instant()
        val row = cache.get(place.key, product)
        if (row != null && Duration.between(Instant.ofEpochMilli(row.fetchedAt), now) < interval)
            return
        cache.upsert(CachedForecast(place.key, product, fetch(), now.toEpochMilli(), null, null))
    }

    companion object {
        const val NOWCAST = "MET_NOWCAST"
        const val ALERTS = "MET_ALERTS"
        const val WORLD_ALERTS = "WORLD_ALERTS"
        const val ARCHIVE = "OPEN_METEO_ARCHIVE"
        const val AIR = "OPEN_METEO_AIR"
        const val MET_AIR = "MET_AIR"
        const val MOON = "MET_MOON"
        const val OCEAN = "MET_OCEAN"
        const val MARINE = "OPEN_METEO_MARINE"
        const val FLOOD = "OPEN_METEO_FLOOD"
        const val ENSEMBLE = "OPEN_METEO_ENSEMBLE"
        private val HOURLY: Duration = Duration.ofHours(1)
        private val FLOOD_INTERVAL: Duration = Duration.ofHours(6)
        private const val USUAL_WINDOW_DAYS = 3
        private const val USUAL_MIN_HIGHS = 5
        private val NOT_COVERED = setOf(400, 404, 422)
        private val NOT_COVERED_FOR: Duration = Duration.ofDays(1)

        internal fun sea(marine: Marine?, ocean: Ocean?): SeaState? {
            if (marine == null && ocean == null) return null
            return SeaState(
                waveHeight = ForecastMerger.mean(marine?.waveHeight, ocean?.waveHeight),
                waveDirection = marine?.waveDirection ?: ocean?.waveDirection,
                wavePeriod = marine?.wavePeriod,
                seaTemperature = ForecastMerger.mean(marine?.seaTemperature, ocean?.seaTemperature),
                currentSpeed = ocean?.currentSpeed,
                currentDirection = ocean?.currentDirection,
            )
        }

        private val AIR_INTERVAL: Duration = Duration.ofMinutes(60)
        private val AIR_MAX_AGE: Duration = Duration.ofHours(3)
        private const val YEARS = 10
        private val ARCHIVE_VALIDITY: Duration = Duration.ofDays(3)
        private val RETRY: Duration = Duration.ofMinutes(10)

        internal fun usualHigh(highs: List<DailyHigh>, today: LocalDate): Double? =
            highs
                .filter { high ->
                    (-1..1).any { shift ->
                        val sameYear = high.date.withYear(today.year + shift)
                        abs(ChronoUnit.DAYS.between(today, sameYear)) <= USUAL_WINDOW_DAYS
                    }
                }
                .map { it.temperatureMax }
                .takeIf { it.size >= USUAL_MIN_HIGHS }
                ?.average()

        internal fun encodeHighs(highs: List<DailyHigh>) =
            highs.joinToString("\n") { "${it.date},${it.temperatureMax}" }

        internal fun decodeHighs(body: String) =
            body.lines().mapNotNull { line ->
                val (date, value) =
                    line.split(",").takeIf { it.size == 2 } ?: return@mapNotNull null
                runCatching { DailyHigh(LocalDate.parse(date), value.toDouble()) }.getOrNull()
            }
    }
}

private fun fetchedOn(row: CachedForecast, place: Place): LocalDate =
    Instant.ofEpochMilli(row.fetchedAt).atZone(place.zone).toLocalDate()

/** The cached body of [product] read by [parse], or null when there is none or it can't be read. */
private fun <T> List<CachedForecast>.parsed(product: String, parse: (String) -> T?): T? =
    firstOrNull {
        it.provider == product
    }
    ?.body
    ?.takeIf { it.isNotEmpty() }
    ?.let { body -> runCatching { parse(body) }.getOrNull() }

private const val MET_DEFAULT_EXPIRY_MINUTES = 5L

private fun Instant?.orDefault(now: Instant): Long =
    (this ?: (now + Duration.ofMinutes(MET_DEFAULT_EXPIRY_MINUTES))).toEpochMilli()
