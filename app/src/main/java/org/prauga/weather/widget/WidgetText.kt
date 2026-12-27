// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import android.text.format.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.prauga.weather.R
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.forecast.Formats
import org.prauga.weather.forecast.Levels
import org.prauga.weather.settings.Units
import org.prauga.weather.settings.symbol

/** Words and numbers as the widgets show them, in the user's [units]. */
@Suppress("TooManyFunctions") // One per kind of value.
internal class WidgetText(private val context: Context, private val units: Units) {
    private val is24 = DateFormat.is24HourFormat(context)
    private val imperial = units.temperature == TemperatureUnit.FAHRENHEIT

    fun degrees(celsius: Double): String = "${Formats.degrees(celsius, units.temperature)}°"

    fun percent(value: Double): String = context.getString(R.string.percent, value.toInt())

    fun highLow(high: Double, low: Double): String =
        context.getString(R.string.widget_high_low, degrees(high), degrees(low))

    fun hour(index: Int, time: Instant, zone: ZoneId): String =
        if (index == 0) context.getString(R.string.now) else Formats.hour(time, zone, is24)

    fun day(index: Int, date: LocalDate): String =
        if (index == 0) context.getString(R.string.today) else Formats.weekday(date)

    fun time(time: Instant, zone: ZoneId): String = Formats.time(time, zone, is24)

    fun rainChance(percent: Double) =
        detail(R.drawable.ic_w_umbrella, R.string.widget_rain_chance, percent(percent))

    fun uv(index: Double) =
        detail(
            R.drawable.ic_w_uv,
            R.string.uv_index,
            "${index.toInt()} " + context.getString(Levels.uv(index)),
        )

    fun wind(metresPerSecond: Double) =
        detail(
            R.drawable.ic_w_wind,
            R.string.wind,
            context.getString(
                R.string.wind_speed,
                Formats.wind(metresPerSecond, units.wind),
                context.getString(units.wind.symbol),
            ),
        )

    fun humidity(percent: Double) =
        detail(R.drawable.ic_w_droplet, R.string.humidity, percent(percent))

    fun feelsLike(celsius: Double) =
        detail(R.drawable.ic_w_temperature, R.string.feels_like, degrees(celsius))

    fun visibility(metres: Double) =
        detail(
            R.drawable.ic_w_eye,
            R.string.visibility,
            context.getString(
                R.string.value_unit,
                Formats.visibility(metres, imperial),
                context.getString(if (imperial) R.string.unit_mi else R.string.unit_km),
            ),
        )

    private fun detail(icon: Int, label: Int, value: String) =
        WidgetDetail(icon, context.getString(label), value)
}
