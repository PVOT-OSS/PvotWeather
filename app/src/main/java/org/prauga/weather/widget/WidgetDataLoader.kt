// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import android.text.format.DateFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import org.prauga.weather.R
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.forecast.Formats
import org.prauga.weather.settings.symbol

/** Reads what the widgets show from the cached forecast of the selected place. */
class WidgetDataLoader
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val selected: SelectedPlace,
    private val preferences: WeatherPreferences,
    private val forecasts: ForecastRepository,
) {
    suspend fun load(): WidgetData {
        val place =
            selected.place.first() ?: return WidgetData(context.getString(R.string.no_places))
        val unit = preferences.temperatureUnit.first()
        val windUnit = preferences.windUnit.first()
        val imperial = unit == TemperatureUnit.FAHRENHEIT
        val forecast = forecasts.observe(place).first().forecast
        val zone = place.zone
        val is24 = DateFormat.is24HourFormat(context)
        fun degrees(celsius: Double?) = celsius?.let { "${Formats.degrees(it, unit)}°" }
        fun percent(value: Double?) = value?.let {
            context.getString(R.string.percent, it.toInt())
        }

        val current = forecast?.current
        val today = forecast?.days?.firstOrNull()
        val details = buildList {
            percent(today?.precipitationProbability?.value)?.let {
                add(
                    WidgetDetail(
                        R.drawable.ic_w_umbrella,
                        context.getString(R.string.widget_rain_chance),
                        it,
                    )
                )
            }
            current?.uvIndex?.value?.let {
                add(
                    WidgetDetail(
                        R.drawable.ic_w_uv,
                        context.getString(R.string.uv_index),
                        "${it.toInt()} " + context.getString(Formats.uvLevel(it)),
                    )
                )
            }
            current?.windSpeed?.value?.let {
                add(
                    WidgetDetail(
                        R.drawable.ic_w_wind,
                        context.getString(R.string.wind),
                        context.getString(
                            R.string.wind_speed,
                            Formats.wind(it, windUnit),
                            context.getString(windUnit.symbol),
                        ),
                    )
                )
            }
            percent(current?.humidity?.value)?.let {
                add(
                    WidgetDetail(
                        R.drawable.ic_w_droplet,
                        context.getString(R.string.humidity),
                        it,
                    )
                )
            }
            degrees(current?.apparentTemperature?.value)?.let {
                add(
                    WidgetDetail(
                        R.drawable.ic_w_temperature,
                        context.getString(R.string.feels_like),
                        it,
                    )
                )
            }
            current?.visibility?.value?.let {
                add(
                    WidgetDetail(
                        R.drawable.ic_w_eye,
                        context.getString(R.string.visibility),
                        context.getString(
                            R.string.value_unit,
                            Formats.visibility(it, imperial),
                            context.getString(if (imperial) R.string.unit_mi else R.string.unit_km),
                        ),
                    )
                )
            }
        }
        return WidgetData(
            place = place.name.ifBlank { context.getString(R.string.current_location) },
            temperature = degrees(current?.temperature?.value),
            condition =
                current?.condition?.value?.let {
                    context.getString(Formats.condition(it, current.isDay))
                },
            icon = current?.condition?.value?.let { WidgetIcons.of(it, current.isDay) },
            highLow =
                today?.let { d ->
                    val high = degrees(d.temperatureMax?.value)
                    val low = degrees(d.temperatureMin?.value)
                    if (high != null && low != null)
                        context.getString(R.string.widget_high_low, high, low)
                    else null
                },
            hours =
                forecast?.hours.orEmpty().take(6).mapIndexed { i, h ->
                    val shown = if (i == 0) current ?: h else h
                    WidgetHour(
                        if (i == 0) context.getString(R.string.now)
                        else Formats.hour(h.time, zone, is24),
                        WidgetIcons.of(shown.condition?.value, shown.isDay),
                        degrees(shown.temperature?.value) ?: "–",
                    )
                },
            days =
                forecast?.days.orEmpty().take(6).mapIndexed { i, d ->
                    WidgetDay(
                        when (i) {
                            0 -> context.getString(R.string.today)
                            else -> Formats.weekday(d.date)
                        },
                        WidgetIcons.of(d.condition?.value, true),
                        degrees(d.temperatureMax?.value) ?: "–",
                        degrees(d.temperatureMin?.value) ?: "–",
                        d.precipitationProbability?.value?.takeIf { it >= 10 }?.let { percent(it) },
                    )
                },
            details = details,
            sunrise = today?.sunrise,
            sunset = today?.sunset,
            sunriseText = today?.sunrise?.let { Formats.time(it, zone, is24) },
            sunsetText = today?.sunset?.let { Formats.time(it, zone, is24) },
            zone = zone,
        )
    }
}
