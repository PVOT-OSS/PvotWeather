// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.AirQualityApi
import org.prauga.weather.core.network.Fetch
import org.prauga.weather.core.network.MetExtrasParser
import org.prauga.weather.core.network.MetMoreParser
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.OpenMeteoExtrasApi
import org.prauga.weather.core.network.ProviderHttpException

@Suppress("TooManyFunctions") // One way to refresh for each kind of product.
class ExtrasRepository(
    private val cache: ForecastCacheDao,
    private val metNorway: MetNorwayApi,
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
            .map { rows -> extras(rows, clock.instant()) }
            .flowOn(Dispatchers.Default)

    private fun extras(rows: List<CachedForecast>, now: Instant): Extras =
        Extras(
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
            airQuality =
                rows
                    .parsed(AIR) { AirQualityApi.parse(it) }
                    ?.takeIf { Duration.between(it.time, now) < AIR_MAX_AGE },
            metAirQuality = rows.parsed(MET_AIR) { MetMoreParser.airQuality(it, now) },
            ensemble =
                rows
                    .parsed(ENSEMBLE) { OpenMeteoExtrasApi.parseEnsemble(it) }
                    .orEmpty()
                    .filter { (it.time + HOURLY).isAfter(now) },
        )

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
    }

    private fun openMeteoProducts(place: Place): Map<String, suspend () -> Unit> = buildMap {
        put(AIR) { refreshAir(place) }
        put(ENSEMBLE) {
            openMeteo(place, ENSEMBLE, HOURLY) {
                openMeteoExtras.ensemble(place).also { OpenMeteoExtrasApi.parseEnsemble(it) }
            }
        }
    }

    private suspend fun met(
        place: Place,
        product: String,
        validate: (String) -> Unit = {},
        fetch: suspend (String?) -> Fetch,
    ) {
        val now = clock.instant()
        val row = cache.get(place.key, product)
        // MET's terms: never before Expires.
        if (row?.expiresAt != null && now.toEpochMilli() < row.expiresAt) return
        val result =
            try {
                fetch(row?.lastModified.takeUnless { row?.body.isNullOrEmpty() })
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
        const val AIR = "OPEN_METEO_AIR"
        const val MET_AIR = "MET_AIR"
        const val ENSEMBLE = "OPEN_METEO_ENSEMBLE"
        private val HOURLY: Duration = Duration.ofHours(1)
        private val NOT_COVERED = setOf(400, 404, 422)
        private val NOT_COVERED_FOR: Duration = Duration.ofDays(1)
        private val AIR_INTERVAL: Duration = Duration.ofMinutes(60)
        private val AIR_MAX_AGE: Duration = Duration.ofHours(3)
        private val RETRY: Duration = Duration.ofMinutes(10)
    }
}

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
