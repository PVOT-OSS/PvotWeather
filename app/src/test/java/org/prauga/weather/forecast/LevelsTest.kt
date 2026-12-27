// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.weather.R

class LevelsTest {
    @Test
    fun compassPoints() {
        assertEquals(R.string.compass_n, Levels.compass(350.0))
        assertEquals(R.string.compass_ne, Levels.compass(45.0))
        assertEquals(R.string.compass_w, Levels.compass(-90.0))
    }

    @Test
    fun uvLevels() {
        assertEquals(R.string.uv_low, Levels.uv(2.9))
        assertEquals(R.string.uv_high, Levels.uv(7.0))
        assertEquals(R.string.uv_extreme, Levels.uv(11.0))
    }

    @Test
    fun airQualityLevels() {
        assertEquals(R.string.aqi_good, Levels.usAqi(50))
        assertEquals(R.string.aqi_moderate, Levels.usAqi(84))
        assertEquals(R.string.aqi_hazardous, Levels.usAqi(301))
    }
}
