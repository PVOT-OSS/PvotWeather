// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.prauga.weather.R
import org.prauga.weather.core.model.AirQuality
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.HourPoint
import org.prauga.weather.settings.LocalUnits
import org.prauga.weather.settings.symbol
import org.prauga.weather.theme.WeatherColorsDefaults

private const val UV_SCALE_END = 11.0
private const val AQI_SCALE_END = 300f

internal fun feelsLikeTile(current: HourPoint): TileContent? {
    val apparent = current.apparentTemperature?.value
    val actual = current.temperature?.value
    if (apparent == null || actual == null) return null
    return { modifier ->
        val feels = Levels.feelsLike(actual, apparent)
        Tile(
            stringResource(R.string.feels_like),
            stringResource(R.string.degrees, degrees(apparent)),
            modifier,
            caption = if (feels == R.string.feels_same) "" else stringResource(feels),
            icon = R.drawable.ic_w_temperature,
        )
    }
}

internal fun uvTile(current: HourPoint): TileContent? =
    current.uvIndex?.value?.let { uv ->
        { modifier ->
            Tile(
                stringResource(R.string.uv_index),
                uv.toInt().toString(),
                modifier,
                icon = R.drawable.ic_w_uv,
            ) {
                Text(
                    stringResource(Levels.uv(uv)),
                    style = MaterialTheme.typography.titleMedium,
                )
                ScaleBar((uv / UV_SCALE_END).toFloat(), WeatherColorsDefaults.Colors.uvScale)
            }
        }
    }

internal fun airQualityTile(air: AirQuality, onOpen: () -> Unit): TileContent = { modifier ->
    Tile(
        stringResource(R.string.air_quality),
        air.usAqi.toString(),
        modifier,
        icon = R.drawable.ic_w_leaf,
        onClick = onOpen,
    ) {
        Text(
            stringResource(Levels.usAqi(air.usAqi)),
            style = MaterialTheme.typography.titleMedium,
        )
        ScaleBar(air.usAqi / AQI_SCALE_END, WeatherColorsDefaults.Colors.aqiScale)
    }
}

internal fun windTile(current: HourPoint): TileContent? =
    current.windSpeed?.value?.let { speed ->
        { modifier ->
            val unit = stringResource(LocalUnits.current.wind.symbol)
            val gust = current.windGust?.value
            val direction = current.windDirection?.value
            Tile(
                stringResource(R.string.wind),
                stringResource(R.string.wind_speed, wind(speed), unit),
                modifier,
                caption =
                    when {
                        gust != null -> stringResource(R.string.wind_gusts, wind(gust), unit)
                        direction != null ->
                            stringResource(
                                R.string.wind_from,
                                stringResource(Levels.compass(direction)),
                            )
                        else -> ""
                    },
                icon = R.drawable.ic_w_wind,
            )
        }
    }

internal fun humidityTile(current: HourPoint): TileContent? =
    current.humidity?.value?.let { humidity ->
        { modifier ->
            Tile(
                stringResource(R.string.humidity),
                stringResource(R.string.percent, humidity.toInt()),
                modifier,
                caption =
                    current.dewPoint?.let {
                        stringResource(
                            R.string.dew_point,
                            stringResource(R.string.degrees, degrees(it.value)),
                        )
                    } ?: "",
                icon = R.drawable.ic_w_droplet,
            )
        }
    }

internal fun visibilityTile(current: HourPoint): TileContent? =
    current.visibility?.value?.let { metres ->
        { modifier ->
            Tile(
                stringResource(R.string.visibility),
                visibilityText(metres),
                modifier,
                icon = R.drawable.ic_w_eye,
            )
        }
    }

internal fun sunTile(forecast: Forecast): TileContent? {
    val today = forecast.days.firstOrNull()
    val sunrise = today?.sunrise
    val sunset = today?.sunset
    if (sunrise == null || sunset == null) return null
    return { modifier ->
        val is24 = DateFormat.is24HourFormat(LocalContext.current)
        val zone = forecast.place.zone
        Tile(
            stringResource(R.string.sunrise),
            Formats.time(sunrise, zone, is24),
            modifier,
            caption = stringResource(R.string.sunset, Formats.time(sunset, zone, is24)),
            icon = R.drawable.ic_w_sunrise,
        )
    }
}
