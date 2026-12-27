// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.annotation.StringRes
import org.prauga.weather.R
import org.prauga.weather.core.model.AlertLevel
import org.prauga.weather.core.model.Pollen

/** Words for measured values. The numbers are the published limits of each scale. */
@Suppress("MagicNumber")
object Levels {
    @StringRes
    fun uv(index: Double): Int =
        when {
            index < 3 -> R.string.uv_low
            index < 6 -> R.string.uv_moderate
            index < 8 -> R.string.uv_high
            index < 11 -> R.string.uv_very_high
            else -> R.string.uv_extreme
        }

    @StringRes
    fun usAqi(aqi: Int): Int =
        when {
            aqi <= 50 -> R.string.aqi_good
            aqi <= 100 -> R.string.aqi_moderate
            aqi <= 150 -> R.string.aqi_sensitive
            aqi <= 200 -> R.string.aqi_unhealthy
            aqi <= 300 -> R.string.aqi_very_unhealthy
            else -> R.string.aqi_hazardous
        }

    @StringRes
    fun europeanAqi(aqi: Int): Int =
        when {
            aqi <= 20 -> R.string.eaqi_good
            aqi <= 40 -> R.string.eaqi_fair
            aqi <= 60 -> R.string.eaqi_moderate
            aqi <= 80 -> R.string.eaqi_poor
            aqi <= 100 -> R.string.eaqi_very_poor
            else -> R.string.eaqi_extremely_poor
        }

    @StringRes
    fun metAqi(index: Double): Int =
        when {
            index < 2 -> R.string.met_aqi_low
            index < 3 -> R.string.met_aqi_moderate
            index < 4 -> R.string.met_aqi_high
            else -> R.string.met_aqi_very_high
        }

    @StringRes
    fun pollenName(pollen: Pollen): Int =
        when (pollen) {
            Pollen.ALDER -> R.string.pollen_alder
            Pollen.BIRCH -> R.string.pollen_birch
            Pollen.GRASS -> R.string.pollen_grass
            Pollen.MUGWORT -> R.string.pollen_mugwort
            Pollen.OLIVE -> R.string.pollen_olive
            Pollen.RAGWEED -> R.string.pollen_ragweed
        }

    @StringRes
    fun feelsLike(actual: Double, apparent: Double): Int =
        when {
            apparent - actual >= 2 -> R.string.feels_warmer
            actual - apparent >= 2 -> R.string.feels_colder
            else -> R.string.feels_same
        }

    @StringRes
    fun alert(level: AlertLevel): Int =
        when (level) {
            AlertLevel.YELLOW -> R.string.alert_level_yellow
            AlertLevel.ORANGE -> R.string.alert_level_orange
            AlertLevel.RED -> R.string.alert_level_red
        }

    @StringRes
    fun compass(degrees: Double): Int =
        listOf(
            R.string.compass_n,
            R.string.compass_ne,
            R.string.compass_e,
            R.string.compass_se,
            R.string.compass_s,
            R.string.compass_sw,
            R.string.compass_w,
            R.string.compass_nw,
        )[((degrees % 360 + 360 + 22.5) / 45).toInt() % 8]
}
