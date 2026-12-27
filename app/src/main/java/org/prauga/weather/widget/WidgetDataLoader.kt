// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import org.prauga.weather.R
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.DayPoint
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.HourPoint
import org.prauga.weather.core.model.Place
import org.prauga.weather.forecast.Formats
import org.prauga.weather.settings.Units

private const val HOURS = 6
private const val DAYS = 6

/** Chance of rain, in percent, from which a day shows it. */
private const val CHANCE_SHOWN = 10
private const val MISSING = "–"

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
        val units = Units(preferences.temperatureUnit.first(), preferences.windUnit.first())
        val name = place.name.ifBlank { context.getString(R.string.current_location) }
        val forecast = forecasts.observe(place).first().forecast
        return if (forecast == null) WidgetData(name, zone = place.zone)
        else data(name, place, forecast, WidgetText(context, units))
    }

    private fun data(
        name: String,
        place: Place,
        forecast: Forecast,
        text: WidgetText,
    ): WidgetData {
        val current = forecast.current
        val condition = current?.condition?.value
        val today = forecast.days.firstOrNull()
        val high = today?.temperatureMax?.value
        val low = today?.temperatureMin?.value
        return WidgetData(
            place = name,
            temperature = current?.temperature?.let { text.degrees(it.value) },
            condition = condition?.let { context.getString(Formats.condition(it, current.isDay)) },
            icon = condition?.let { WidgetIcons.of(it, current.isDay) },
            highLow = if (high != null && low != null) text.highLow(high, low) else null,
            hours = hours(forecast, text),
            days = days(forecast, text),
            details = details(current, today, text),
            sunrise = today?.sunrise,
            sunset = today?.sunset,
            sunriseText = today?.sunrise?.let { text.time(it, place.zone) },
            sunsetText = today?.sunset?.let { text.time(it, place.zone) },
            zone = place.zone,
        )
    }

    private fun hours(forecast: Forecast, text: WidgetText): List<WidgetHour> =
        forecast.hours.take(HOURS).mapIndexed { i, hour ->
            val shown = if (i == 0) forecast.current ?: hour else hour
            WidgetHour(
                text.hour(i, hour.time, forecast.place.zone),
                WidgetIcons.of(shown.condition?.value, shown.isDay),
                shown.temperature?.let { text.degrees(it.value) } ?: MISSING,
            )
        }

    private fun days(forecast: Forecast, text: WidgetText): List<WidgetDay> =
        forecast.days.take(DAYS).mapIndexed { i, day ->
            WidgetDay(
                text.day(i, day.date),
                WidgetIcons.of(day.condition?.value, isDay = true),
                day.temperatureMax?.let { text.degrees(it.value) } ?: MISSING,
                day.temperatureMin?.let { text.degrees(it.value) } ?: MISSING,
                day.precipitationProbability
                    ?.value
                    ?.takeIf { it >= CHANCE_SHOWN }
                    ?.let(text::percent),
            )
        }

    private fun details(
        current: HourPoint?,
        today: DayPoint?,
        text: WidgetText,
    ): List<WidgetDetail> =
        listOfNotNull(
            today?.precipitationProbability?.let { text.rainChance(it.value) },
            current?.uvIndex?.let { text.uv(it.value) },
            current?.windSpeed?.let { text.wind(it.value) },
            current?.humidity?.let { text.humidity(it.value) },
            current?.apparentTemperature?.let { text.feelsLike(it.value) },
            current?.visibility?.let { text.visibility(it.value) },
        )
}
