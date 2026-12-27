// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import androidx.annotation.DrawableRes
import java.time.Instant
import java.time.ZoneId

data class WidgetHour(val label: String, @DrawableRes val icon: Int, val temperature: String)

data class WidgetDay(
    val label: String,
    @DrawableRes val icon: Int,
    val high: String,
    val low: String,
    val rain: String?,
)

data class WidgetDetail(@DrawableRes val icon: Int, val label: String, val value: String)

data class WidgetData(
    val place: String,
    val temperature: String? = null,
    val condition: String? = null,
    @DrawableRes val icon: Int? = null,
    val highLow: String? = null,
    val hours: List<WidgetHour> = emptyList(),
    val days: List<WidgetDay> = emptyList(),
    val details: List<WidgetDetail> = emptyList(),
    val sunrise: Instant? = null,
    val sunset: Instant? = null,
    val sunriseText: String? = null,
    val sunsetText: String? = null,
    val zone: ZoneId = ZoneId.systemDefault(),
    val now: Instant = Instant.now(),
)
