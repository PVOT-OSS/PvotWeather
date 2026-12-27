// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.weather.core.model.DistanceUnit
import org.prauga.weather.core.model.PrecipitationUnit
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit

class FormatsTest {
    @Test
    fun temperatures() {
        assertEquals(28, Formats.degrees(27.6))
        assertEquals(82, Formats.degrees(27.6, TemperatureUnit.FAHRENHEIT))
        assertEquals(-40, Formats.degrees(-40.0, TemperatureUnit.FAHRENHEIT))
    }

    @Test
    fun windSpeeds() {
        assertEquals(36, Formats.wind(10.0))
        assertEquals(10, Formats.wind(10.0, WindUnit.METRES_PER_SECOND))
        assertEquals(22, Formats.wind(10.0, WindUnit.MILES_PER_HOUR))
        assertEquals(19, Formats.wind(10.0, WindUnit.KNOTS))
        assertEquals(0, Formats.wind(0.2, WindUnit.BEAUFORT))
        assertEquals(5, Formats.wind(10.0, WindUnit.BEAUFORT))
        assertEquals(12, Formats.wind(33.0, WindUnit.BEAUFORT))
    }

    @Test
    fun precipitationSnowAndVisibility() {
        assertEquals("0.50", Formats.precipitation(12.7, PrecipitationUnit.INCHES))
        assertEquals("13", Formats.precipitation(12.7, PrecipitationUnit.MILLIMETRES))
        assertEquals("12", Formats.snowDepth(0.30, PrecipitationUnit.INCHES))
        assertEquals("30", Formats.snowDepth(0.30, PrecipitationUnit.MILLIMETRES))
        assertEquals("2.0", Formats.snowfall(5.08, PrecipitationUnit.INCHES))
        assertEquals("6.2", Formats.visibility(10_000.0, DistanceUnit.MILES))
        assertEquals("10", Formats.visibility(10_000.0, DistanceUnit.KILOMETRES))
    }

    @Test
    fun aTimeOnAnotherDayNamesTheDay() {
        val zone = ZoneId.of("UTC")
        val time = Instant.parse("2026-12-29T07:00:00Z")
        assertEquals("07:00", Formats.timeOrDay(time, zone, true, LocalDate.of(2026, 12, 29)))
        assertEquals(
            Formats.weekday(LocalDate.of(2026, 12, 29)) + " 07:00",
            Formats.timeOrDay(time, zone, true, LocalDate.of(2026, 12, 27)),
        )
    }
}
