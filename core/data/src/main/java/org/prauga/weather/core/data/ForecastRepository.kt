// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.Provider
import org.prauga.weather.core.model.ProviderForecast
import org.prauga.weather.core.network.Fetch
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.MetNorwayParser
import org.prauga.weather.core.network.OpenMeteoApi
import org.prauga.weather.core.network.OpenMeteoParser
import org.prauga.weather.core.network.ProviderHttpException

data class ForecastSnapshot(val forecast: Forecast?, val fetchedAt: Map<Provider, Instant>)

sealed interface RefreshResult {
    data object Updated : RefreshResult

    data object NotDue : RefreshResult

    data class Failed(val throttled: Boolean, val message: String) : RefreshResult
}

class ForecastRepository(
    private val cache: ForecastCacheDao,
    private val openMeteo: OpenMeteoApi,
    private val metNorway: MetNorwayApi,
    private val merger: ForecastMerger = ForecastMerger(),
    private val clock: Clock = Clock.systemUTC(),
    private val tick: Duration = TICK,
    private val independentSources: Flow<Boolean> = flowOf(false),
) {
    private val waits = ConcurrentHashMap<Pair<String, Provider>, Wait>()
    private val failures = ConcurrentHashMap<Pair<String, Provider>, Int>()

    fun observe(place: Place): Flow<ForecastSnapshot> =
        combine(cache.observe(place.key), ticker(), independentSources) { rows, _, independent ->
                val model = openMeteoModel(place, independent)
                val om = rows.firstOrNull { it.provider == openMeteoKey(model) }
                val met = rows.find(Provider.MET_NORWAY)
                ForecastSnapshot(
                    forecast =
                        merger.merge(
                            place,
                            om?.let { parseOrNull(Provider.OPEN_METEO, it.body, place) },
                            met?.let { parseOrNull(Provider.MET_NORWAY, it.body, place) },
                            clock.instant(),
                            model,
                        ),
                    fetchedAt =
                        listOfNotNull(
                                om?.let {
                                    Provider.OPEN_METEO to Instant.ofEpochMilli(it.fetchedAt)
                                },
                                met?.let {
                                    Provider.MET_NORWAY to Instant.ofEpochMilli(it.fetchedAt)
                                },
                            )
                            .toMap(),
                )
            }
            .flowOn(Dispatchers.Default)

    suspend fun refresh(
        place: Place,
        force: Boolean = false,
        providers: Set<Provider> = Provider.entries.toSet(),
    ): Map<Provider, RefreshResult> = coroutineScope {
        val om = async {
            if (Provider.OPEN_METEO !in providers) RefreshResult.NotDue
            else guarded(place.key to Provider.OPEN_METEO, force) { refreshOpenMeteo(place, force) }
        }
        val met = async {
            if (Provider.MET_NORWAY !in providers) RefreshResult.NotDue
            else guarded(place.key to Provider.MET_NORWAY, force) { refreshMetNorway(place) }
        }
        mapOf(Provider.OPEN_METEO to om.await(), Provider.MET_NORWAY to met.await())
    }

    private suspend fun refreshOpenMeteo(place: Place, force: Boolean): RefreshResult {
        val now = clock.instant()
        val model = openMeteoModel(place, independentSources.first())
        val row = cache.get(place.key, openMeteoKey(model))
        if (row != null) {
            val age = Duration.between(Instant.ofEpochMilli(row.fetchedAt), now)
            val interval = if (force) OPEN_METEO_FORCED_INTERVAL else OPEN_METEO_INTERVAL
            if (age < interval) return RefreshResult.NotDue
        }
        val body = openMeteo.forecast(place, model)
        // Never replace a good cache with a body we can't read.
        OpenMeteoParser.parse(body.text)
        cache.upsert(
            CachedForecast(
                place.key,
                openMeteoKey(model),
                body.text,
                now.toEpochMilli(),
                null,
                body.lastModified,
            )
        )
        return RefreshResult.Updated
    }

    private suspend fun refreshMetNorway(place: Place): RefreshResult {
        val now = clock.instant()
        val row = cache.get(place.key, Provider.MET_NORWAY.name)
        val expiresAt = row?.expiresAt?.let(Instant::ofEpochMilli)
        // MET's terms: never before Expires, even when forced.
        if (expiresAt != null && now.isBefore(expiresAt)) return RefreshResult.NotDue
        val fetchedAt = now.toEpochMilli()
        when (val fetch = metNorway.locationforecast(place, row?.lastModified)) {
            is Fetch.NotModified ->
                cache.touch(place.key, Provider.MET_NORWAY.name, fetchedAt, fetch.expiresOr(now))
            is Fetch.Body -> {
                MetNorwayParser.parse(fetch.text, place.zone)
                cache.upsert(
                    CachedForecast(
                        place.key,
                        Provider.MET_NORWAY.name,
                        fetch.text,
                        fetchedAt,
                        fetch.expires.or(now),
                        fetch.lastModified,
                    )
                )
            }
        }
        return RefreshResult.Updated
    }

    // Whatever goes wrong with one provider, the other one still counts.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun guarded(
        key: Pair<String, Provider>,
        force: Boolean,
        block: suspend () -> RefreshResult,
    ): RefreshResult {
        val now = clock.instant()
        if (waits[key]?.holds(now, force) == true) return RefreshResult.NotDue
        return try {
            block().also {
                failures.remove(key)
                waits.remove(key)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val n = failures.merge(key, 1, Int::plus) ?: 1
            val minutes = minOf(1L shl (n - 1).coerceAtMost(MAX_DOUBLINGS), MAX_BACKOFF_MINUTES)
            val pause =
                Duration.ofMinutes(minutes) + Duration.ofSeconds(Random.nextLong(JITTER_SECONDS))
            waits[key] = Wait(until = now + pause, skippable = e is IOException)
            RefreshResult.Failed(
                throttled = (e as? ProviderHttpException)?.isThrottled == true,
                message = e.message ?: e::class.java.simpleName,
            )
        }
    }

    /** Only the user may skip a wait, and only when the provider was never reached. */
    private class Wait(private val until: Instant, private val skippable: Boolean) {
        fun holds(now: Instant, force: Boolean): Boolean =
            now.isBefore(until) && !(force && skippable)
    }

    private fun parseOrNull(provider: Provider, body: String, place: Place): ProviderForecast? =
        runCatching {
            when (provider) {
                Provider.OPEN_METEO -> OpenMeteoParser.parse(body)
                Provider.MET_NORWAY -> MetNorwayParser.parse(body, place.zone)
            }
        }
        .getOrNull()

    private fun ticker(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(tick.toMillis())
        }
    }

    private fun List<CachedForecast>.find(provider: Provider) = firstOrNull {
        it.provider == provider.name
    }

    private fun Fetch.NotModified.expiresOr(now: Instant) = expires.or(now)

    private fun Instant?.or(now: Instant): Long = (this ?: now + MET_DEFAULT_EXPIRY).toEpochMilli()

    companion object {
        const val INDEPENDENT_MODEL = "ecmwf_ifs025"

        fun openMeteoModel(place: Place, independent: Boolean): String? =
            if (independent && Coverage.hasNowcast(place)) INDEPENDENT_MODEL else null

        internal fun openMeteoKey(model: String?) =
            model?.let { "${Provider.OPEN_METEO.name}@$it" } ?: Provider.OPEN_METEO.name

        val OPEN_METEO_INTERVAL: Duration = Duration.ofMinutes(30)
        val OPEN_METEO_FORCED_INTERVAL: Duration = Duration.ofMinutes(1)

        private val TICK: Duration = Duration.ofMinutes(5)
        private const val MAX_DOUBLINGS = 5
        private const val MAX_BACKOFF_MINUTES = 30L
        private const val JITTER_SECONDS = 30L
        private val MET_DEFAULT_EXPIRY: Duration = Duration.ofMinutes(30)
    }
}
