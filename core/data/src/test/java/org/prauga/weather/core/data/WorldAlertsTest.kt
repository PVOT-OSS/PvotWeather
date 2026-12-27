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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.core.network.WmoAlertsApi

class WorldAlertsTest {
    private var now = Instant.parse("2026-12-28T08:00:00Z")
    private val clock =
        object : Clock() {
            override fun instant() = now

            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: ZoneId?) = this
        }
    private val requests = mutableListOf<String>()
    private var files = listOf("sk-shmu-sk/1.xml")
    private val client =
        WeatherHttp.client(
            "PvotWeather/test (+test)",
            MockEngine { request ->
                val path = request.url.encodedPath
                requests += path
                val latitude = request.url.parameters["point"]?.substringBefore(',')?.toDouble()
                when {
                    latitude != null && latitude < 43 -> respond("""{"features":[]}""")
                    latitude != null -> respond("", HttpStatusCode.BadRequest)
                    path == "/f/wfs" -> respond(index())
                    else -> respond(CAP)
                }
            },
        )
    private val dao = MemoryDao()
    private val testSubject =
        WorldAlerts(dao, NwsAlertsApi(client), WmoAlertsApi(client), { "en" }, clock)

    @Test
    fun theUnitedStatesAskOnlyTheirOwnService() = runTest {
        testSubject.refresh(place(40.71, -74.01))
        assertEquals(listOf("/alerts/active"), requests)
    }

    @Test
    fun aPlaceJustOutsideTheUnitedStatesIsRememberedAsSuch() = runTest {
        val toronto = place(43.65, -79.38)
        testSubject.refresh(toronto)
        now = now.plusSeconds(20 * 60)
        testSubject.refresh(toronto)
        assertEquals(1, requests.count { it == "/alerts/active" })
        assertEquals(2, requests.count { it == "/f/wfs" })
    }

    @Test
    fun aWarningsFileIsFetchedOnce() = runTest {
        val bratislava = place(48.15, 17.11)
        testSubject.refresh(bratislava)
        files = listOf("sk-shmu-sk/1.xml", "sk-shmu-sk/2.xml")
        now = now.plusSeconds(20 * 60)
        testSubject.refresh(bratislava)
        assertEquals(1, requests.count { it.endsWith("/1.xml") })
        assertEquals(1, requests.count { it.endsWith("/2.xml") })
        val row = requireNotNull(dao.get(bratislava.key, WorldAlerts.WMO))
        assertEquals("Fog", WorldAlerts.parseWmo(row.body).single().event)
    }

    @Test
    fun nothingIsAskedAgainWithinTenMinutes() = runTest {
        val bratislava = place(48.15, 17.11)
        testSubject.refresh(bratislava)
        requests.clear()
        now = now.plusSeconds(9 * 60)
        testSubject.refresh(bratislava)
        assertEquals(emptyList<String>(), requests)
    }

    @Test
    fun norwegianWarningsAreLeftToMetNorway() = runTest {
        files = listOf("no-met-en/1.xml", "se-smhi-en/2.xml")
        testSubject.refresh(place(59.91, 10.74))
        assertEquals(listOf("/f/wfs", "/v2/cap-alerts/se-smhi-en/2.xml"), requests)
    }

    private fun index() =
        files.joinToString(",", """{"features":[""", "]}") { """{"properties":{"capurl":"$it"}}""" }

    private fun place(latitude: Double, longitude: Double) =
        Place.of("Place", null, latitude, longitude, null, ZoneId.of("UTC"))

    private class MemoryDao : ForecastCacheDao {
        private val rows = mutableMapOf<Pair<String, String>, CachedForecast>()

        override fun observe(placeKey: String): Flow<List<CachedForecast>> =
            flowOf(rows.values.filter { it.placeKey == placeKey })

        override suspend fun get(placeKey: String, provider: String) = rows[placeKey to provider]

        override suspend fun upsert(row: CachedForecast) {
            rows[row.placeKey to row.provider] = row
        }

        override suspend fun touch(
            placeKey: String,
            provider: String,
            fetchedAt: Long,
            expiresAt: Long?,
        ) = Unit

        override suspend fun delete(placeKey: String) = Unit
    }

    private companion object {
        const val CAP =
            """<alert xmlns="urn:oasis:names:tc:emergency:cap:1.2"><status>Actual</status>
            <msgType>Alert</msgType><info><language>en</language><event>Fog</event>
            <severity>Moderate</severity><area><areaDesc>Bratislava</areaDesc></area></info></alert>"""
    }
}
