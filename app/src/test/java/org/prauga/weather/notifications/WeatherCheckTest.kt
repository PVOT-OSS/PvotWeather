// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.PlaceRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.data.WorldAlerts
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.AirQualityApi
import org.prauga.weather.core.network.ArchiveApi
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.OpenMeteoApi
import org.prauga.weather.core.network.OpenMeteoExtrasApi
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.core.network.WmoAlertsApi
import org.prauga.weather.fakes.FakeForecastCacheDao
import org.prauga.weather.fakes.FakePlaceDao
import org.prauga.weather.fakes.FakeSharedPreferences
import org.prauga.weather.fakes.FakeWeatherNotifier

class WeatherCheckTest {
    private var now = Instant.parse("2026-12-28T08:00:00Z")
    private val clock =
        object : Clock() {
            override fun instant() = now

            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: ZoneId?) = this
        }
    private val requests = CopyOnWriteArrayList<String>()
    private var alerts = listOf("rain")
    private var rainInMinutes = 45L

    private val client =
        WeatherHttp.client(
            "PvotWeather/test (+test)",
            MockEngine { request ->
                requests += request.url.host + request.url.encodedPath
                respond(
                    when (request.url.host) {
                        "api.met.no" -> alertsBody()
                        "severeweather.wmo.int" -> """{"features":[]}"""
                        else -> forecastBody()
                    }
                )
            },
        )
    private val cache = FakeForecastCacheDao()
    private val places = PlaceRepository(FakePlaceDao(), cache)
    private val preferences = WeatherPreferences(FakeSharedPreferences())
    private val notifier = FakeWeatherNotifier()
    private val testSubject = run {
        val metNorway = MetNorwayApi(client)
        WeatherCheck(
            SelectedPlace(places, preferences),
            ForecastRepository(cache, OpenMeteoApi(client), metNorway, clock = clock),
            ExtrasRepository(
                cache,
                metNorway,
                ArchiveApi(client),
                AirQualityApi(client),
                OpenMeteoExtrasApi(client),
                WorldAlerts(cache, NwsAlertsApi(client), WmoAlertsApi(client), { "en" }, clock),
                { "en" },
                clock,
            ),
            preferences,
            NotificationLog(FakeSharedPreferences()),
            notifier,
            clock,
        )
    }

    @Test
    fun nothingIsFetchedWhileEverythingIsOff() = runTest {
        places.add(tromso)
        testSubject.run()
        assertTrue(requests.isEmpty())
    }

    @Test
    fun nothingIsFetchedWhenNotificationsCannotShow() = runTest {
        places.add(tromso)
        preferences.setAlertNotifications(true)
        notifier.allowed = false
        testSubject.run()
        assertTrue(requests.isEmpty())
    }

    @Test
    fun aWarningIsAnnouncedOnceAndANewOneToo() = runTest {
        places.add(tromso)
        preferences.setAlertNotifications(true)
        testSubject.run()
        later()
        testSubject.run()
        assertEquals(listOf("rain"), notifier.alerts.map { it.event })
        alerts = listOf("rain", "snow")
        later()
        testSubject.run()
        assertEquals(listOf("rain", "snow"), notifier.alerts.map { it.event })
    }

    @Test
    fun warningsAreAllThatMetNorwayIsAskedFor() = runTest {
        places.add(tromso)
        preferences.setAlertNotifications(true)
        preferences.setRainNotifications(true)
        testSubject.run()
        val asked = requests.filter { it.startsWith("api.met.no") }
        assertEquals(listOf("api.met.no/weatherapi/metalerts/2.0/current.json"), asked)
    }

    @Test
    fun rainWithinTheHourIsAnnouncedOnce() = runTest {
        places.add(tromso)
        preferences.setRainNotifications(true)
        testSubject.run()
        later()
        testSubject.run()
        assertEquals(listOf(45), notifier.rain)
    }

    @Test
    fun rainFurtherAwayIsNotAnnounced() = runTest {
        rainInMinutes = 90
        places.add(tromso)
        preferences.setRainNotifications(true)
        testSubject.run()
        assertTrue(notifier.rain.isEmpty())
    }

    private fun later() {
        now = now.plusSeconds(31 * 60)
    }

    private fun alertsBody(): String {
        val features =
            alerts.joinToString(",") {
                """{"properties":{"id":"$it-$now","event":"$it","awareness_level":"2; yellow; Moderate","area":"Troms"}}"""
            }
        return """{"features":[$features]}"""
    }

    private fun forecastBody(): String {
        val start = Instant.parse("2026-12-28T08:00:00Z").epochSecond
        val steps = (0L until 12L).map { it * 15 }
        val times = steps.joinToString(",") { "${start + it * 60}" }
        val rain = steps.joinToString(",") { if (it >= rainInMinutes) "1.0" else "0.0" }
        return """{"timezone":"UTC","minutely_15":{"time":[$times],"precipitation":[$rain]}}"""
    }

    private companion object {
        val tromso = Place.of("Tromsø", null, 69.65, 18.96, null, ZoneId.of("Europe/Oslo"))
    }
}
