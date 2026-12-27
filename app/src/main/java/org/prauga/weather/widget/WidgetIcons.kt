// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import androidx.annotation.DrawableRes
import org.prauga.weather.R
import org.prauga.weather.core.model.Condition

internal object WidgetIcons {
    @DrawableRes
    fun of(condition: Condition?, isDay: Boolean?): Int =
        when (condition) {
            null,
            Condition.CLEAR -> if (isDay == false) R.drawable.ic_w_moon else R.drawable.ic_w_sun
            Condition.PARTLY_CLOUDY ->
                if (isDay == false) R.drawable.ic_w_cloud else R.drawable.ic_w_partly
            Condition.CLOUDY -> R.drawable.ic_w_cloud
            Condition.FOG -> R.drawable.ic_w_fog
            Condition.DRIZZLE,
            Condition.RAIN_SHOWERS,
            Condition.RAIN,
            Condition.HEAVY_RAIN -> R.drawable.ic_w_rain
            Condition.SLEET,
            Condition.SNOW_SHOWERS,
            Condition.SNOW,
            Condition.HEAVY_SNOW -> R.drawable.ic_w_snow
            Condition.THUNDERSTORM -> R.drawable.ic_w_storm
        }
}
