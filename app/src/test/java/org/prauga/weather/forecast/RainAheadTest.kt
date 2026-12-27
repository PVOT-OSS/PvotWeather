// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.prauga.weather.core.data.ForecastMerger
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.Provider
import org.prauga.weather.core.model.ProviderForecast
import org.prauga.weather.core.model.ProviderHour

class RainAheadTest {
    private val now = Instant.parse("2026-12-27T17:00:00Z")

    @Test
    fun aDryDayHasNoChart() {
        assertNull(rainAhead(forecast(List(30) { 0.05 })))
    }

    @Test
    fun rainAfterTheNextDayDoesNotCount() {
        assertNull(rainAhead(forecast(List(30) { if (it >= 24) 2.0 else 0.0 })))
    }

    @Test
    fun everyHourOfAWetDayIsThere() {
        val amounts = rainAhead(forecast(List(30) { if (it == 3) 1.5 else null }))
        assertEquals(List(24) { if (it == 3) 1.5 else 0.0 }, amounts)
    }

    private fun forecast(amounts: List<Double?>): Forecast {
        val hours = amounts.mapIndexed { i, amount ->
            ProviderHour(time = now.plusSeconds(3600L * i), precipitation = amount)
        }
        val openMeteo = ProviderForecast(Provider.OPEN_METEO, hours.first(), hours, emptyList())
        val place = Place.of("Oslo", null, 59.91, 10.74, null, ZoneId.of("Europe/Oslo"))
        return requireNotNull(ForecastMerger().merge(place, openMeteo, null, now))
    }
}
