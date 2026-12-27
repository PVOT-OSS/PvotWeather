// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.prauga.weather.R
import org.prauga.weather.settings.Units

/** Made-up weather for the previews in the widget picker. */
@Suppress("MagicNumber") // The numbers are the made-up weather.
internal object WidgetSample {
    private val zone = ZoneId.of("Asia/Kolkata")

    fun data(context: Context): WidgetData {
        val text = WidgetText(context, Units())
        val today = LocalDate.now(zone)
        val now = today.at(LocalTime.of(14, 0))
        val sunrise = today.at(LocalTime.of(6, 13))
        val sunset = today.at(LocalTime.of(17, 51))
        return WidgetData(
            place = "Bengaluru",
            temperature = text.degrees(26.0),
            condition = context.getString(R.string.condition_partly_cloudy),
            icon = R.drawable.ic_w_partly,
            highLow = text.highLow(29.0, 20.0),
            hours = hours(text, now),
            days = days(text, today),
            details =
                listOf(
                    text.rainChance(20.0),
                    text.uv(6.0),
                    text.wind(3.4),
                    text.humidity(58.0),
                    text.feelsLike(27.0),
                    text.visibility(10_000.0),
                ),
            sunrise = sunrise,
            sunset = sunset,
            sunriseText = text.time(sunrise, zone),
            sunsetText = text.time(sunset, zone),
            zone = zone,
            now = now,
        )
    }

    private fun hours(text: WidgetText, now: Instant): List<WidgetHour> =
        listOf(
                R.drawable.ic_w_partly to 26.0,
                R.drawable.ic_w_partly to 27.0,
                R.drawable.ic_w_cloud to 27.0,
                R.drawable.ic_w_rain to 26.0,
                R.drawable.ic_w_rain to 25.0,
                R.drawable.ic_w_cloud to 24.0,
            )
            .mapIndexed { i, (icon, celsius) ->
                WidgetHour(
                    text.hour(i, now.plusSeconds(3600L * i), zone),
                    icon,
                    text.degrees(celsius),
                )
            }

    private fun days(text: WidgetText, today: LocalDate): List<WidgetDay> {
        fun day(index: Int, icon: Int, high: Double, low: Double, rain: Double? = null) =
            WidgetDay(
                text.day(index, today.plusDays(index.toLong())),
                icon,
                text.degrees(high),
                text.degrees(low),
                rain?.let(text::percent),
            )
        return listOf(
            day(0, R.drawable.ic_w_partly, 29.0, 20.0),
            day(1, R.drawable.ic_w_rain, 28.0, 20.0, rain = 60.0),
            day(2, R.drawable.ic_w_rain, 27.0, 19.0, rain = 80.0),
            day(3, R.drawable.ic_w_cloud, 28.0, 19.0, rain = 30.0),
            day(4, R.drawable.ic_w_partly, 29.0, 20.0),
            day(5, R.drawable.ic_w_sun, 30.0, 20.0),
        )
    }

    private fun LocalDate.at(time: LocalTime): Instant = atTime(time).atZone(zone).toInstant()
}
