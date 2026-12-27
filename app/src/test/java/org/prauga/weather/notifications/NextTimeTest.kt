// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class NextTimeTest {
    private val seven = LocalTime.of(7, 0)

    @Test
    fun laterTodayWhenTheTimeIsStillAhead() {
        assertEquals(at("2026-12-28T07:00"), nextTime(at("2026-12-28T06:59"), seven))
    }

    @Test
    fun tomorrowOnceTheTimeHasCome() {
        assertEquals(at("2026-12-29T07:00"), nextTime(at("2026-12-28T07:00"), seven))
    }

    @Test
    fun theClockTimeHoldsAcrossTheChangeToSummerTime() {
        assertEquals(at("2027-03-28T07:00"), nextTime(at("2027-03-27T08:00"), seven))
    }

    private fun at(local: String) = LocalDateTime.parse(local).atZone(ZoneId.of("Europe/Oslo"))
}
