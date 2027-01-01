// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.AirQualityApi
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.OpenMeteoExtrasApi
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.core.network.WmoAlertsApi

class ExtrasRepositoryTest {
    @Test
    fun coverage() {
        val oslo = Place.of("Oslo", null, 59.91, 10.75, null, ZoneId.of("Europe/Oslo"))
        val stockholm =
            Place.of("Stockholm", null, 59.33, 18.07, null, ZoneId.of("Europe/Stockholm"))
        val bengaluru = Place.of("Bengaluru", null, 12.97, 77.59, null, ZoneId.of("Asia/Kolkata"))
        assertTrue(Coverage.hasNowcast(oslo) && Coverage.hasAlerts(oslo))
        assertTrue(Coverage.hasNowcast(stockholm))
        assertFalse(Coverage.hasNowcast(bengaluru) || Coverage.hasAlerts(bengaluru))
    }

    @Test
    fun notCoveredIsRememberedAndTruncatedBodiesAreNotCached() = runTest {
        val dao = MemoryDao()
        var nowcastCalls = 0
        val engine = MockEngine { request ->
            when {
                "nowcast" in request.url.encodedPath -> {
                    nowcastCalls++
                    respond("", HttpStatusCode.UnprocessableEntity)
                }
                "airqualityforecast" in request.url.encodedPath ->
                    respond("{\"data\":{\"time\":[{\"fr", HttpStatusCode.OK)
                else -> respond("{}", HttpStatusCode.OK)
            }
        }
        val client = WeatherHttp.client("PvotWeather/test (+test)", engine)
        val clock = Clock.fixed(Instant.parse("2026-11-04T12:00:00Z"), ZoneOffset.UTC)
        val repo =
            ExtrasRepository(
                dao,
                MetNorwayApi(client),
                AirQualityApi(client),
                OpenMeteoExtrasApi(client),
                WorldAlerts(dao, NwsAlertsApi(client), WmoAlertsApi(client), { "en" }, clock),
                { "en" },
                clock,
            )
        val oslo = Place.of("Oslo", null, 59.91, 10.75, null, ZoneId.of("Europe/Oslo"))
        repo.refresh(oslo)
        assertEquals("", dao.rows[oslo.key to ExtrasRepository.NOWCAST]!!.body)
        assertNull(dao.rows[oslo.key to ExtrasRepository.MET_AIR])
        repo.refresh(oslo)
        assertEquals(1, nowcastCalls)
    }

    private class MemoryDao : ForecastCacheDao {
        val rows = linkedMapOf<Pair<String, String>, CachedForecast>()
        private val flow = MutableStateFlow(0)

        override fun observe(placeKey: String): Flow<List<CachedForecast>> = flow.map {
            rows.values.filter { it.placeKey == placeKey }
        }

        override suspend fun get(placeKey: String, provider: String) = rows[placeKey to provider]

        override suspend fun upsert(row: CachedForecast) {
            rows[row.placeKey to row.provider] = row
            flow.value++
        }

        override suspend fun touch(
            placeKey: String,
            provider: String,
            fetchedAt: Long,
            expiresAt: Long?,
        ) {
            rows[placeKey to provider]?.let {
                rows[placeKey to provider] = it.copy(fetchedAt = fetchedAt, expiresAt = expiresAt)
            }
        }

        override suspend fun delete(placeKey: String) {
            rows.keys.removeAll { it.first == placeKey }
        }
    }
}
