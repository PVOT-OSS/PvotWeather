// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.prauga.weather.core.model.PrecipitationStep
import org.prauga.weather.core.model.Provider
import org.prauga.weather.core.model.ProviderDay
import org.prauga.weather.core.model.ProviderForecast
import org.prauga.weather.core.model.ProviderHour

/** Turns a 15-minute amount into an hourly rate. */
private const val QUARTERS_PER_HOUR = 4

object OpenMeteoParser {

    fun parse(body: String): ProviderForecast {
        val response = WeatherJson.decodeFromString(OmResponse.serializer(), body)
        val zone = ZoneId.of(response.timezone)
        val hours = response.hourly?.let(::hours).orEmpty()
        val days = response.daily?.let { days(it, zone) }.orEmpty()
        val current = response.current?.let { current(it, hours) }
        val minutely = response.minutely?.let(::minutely).orEmpty()
        return ProviderForecast(Provider.OPEN_METEO, current, hours, days, minutely)
    }

    private fun hours(hourly: OmHourly): List<ProviderHour> =
        hourly.time.indices.map { i ->
            ProviderHour(
                time = Instant.ofEpochSecond(hourly.time[i]),
                temperature = hourly.temperature.at(i),
                apparentTemperature = hourly.apparentTemperature.at(i),
                humidity = hourly.humidity.at(i),
                dewPoint = hourly.dewPoint.at(i),
                pressure = hourly.pressure.at(i),
                cloudCover = hourly.cloudCover.at(i),
                windSpeed = hourly.windSpeed.at(i),
                windDirection = hourly.windDirection.at(i),
                windGust = hourly.windGust.at(i),
                uvIndex = hourly.uvIndex.at(i),
                visibility = hourly.visibility.at(i),
                precipitation = hourly.precipitation.at(i),
                precipitationProbability = hourly.precipitationProbability.at(i),
                condition = Conditions.fromWmo(hourly.weatherCode.at(i)?.toInt()),
                isDay = hourly.isDay.at(i)?.let { it > 0 },
                cloudLow = hourly.cloudLow.at(i),
                cloudMid = hourly.cloudMid.at(i),
                cloudHigh = hourly.cloudHigh.at(i),
                snowfall = hourly.snowfall.at(i),
                snowDepth = hourly.snowDepth.at(i),
            )
        }

    private fun days(daily: OmDaily, zone: ZoneId): List<ProviderDay> =
        daily.time.indices.map { i ->
            val sun = sunTimes(daily.sunrise.at(i), daily.sunset.at(i))
            ProviderDay(
                date = Instant.ofEpochSecond(daily.time[i]).atZone(zone).toLocalDate(),
                temperatureMax = daily.temperatureMax.at(i),
                temperatureMin = daily.temperatureMin.at(i),
                precipitationSum = daily.precipitationSum.at(i),
                precipitationProbability = daily.precipitationProbabilityMax.at(i),
                condition = Conditions.fromWmo(daily.weatherCode.at(i)?.toInt()),
                uvIndexMax = daily.uvIndexMax.at(i),
                snowfallSum = daily.snowfallSum.at(i),
                sunshineSeconds = daily.sunshine.at(i),
                daylightSeconds = daily.daylight.at(i),
                sunrise = sun?.start,
                sunset = sun?.endInclusive,
            )
        }

    /**
     * When the sun is up, or null on days it never rises or never sets: Open-Meteo gives those the
     * same time twice, or two times a whole day apart.
     */
    private fun sunTimes(sunrise: Double?, sunset: Double?): ClosedRange<Instant>? {
        if (sunrise == null || sunset == null) return null
        val rise = Instant.ofEpochSecond(sunrise.toLong())
        val set = Instant.ofEpochSecond(sunset.toLong())
        return (rise..set).takeIf { set > rise && Duration.between(rise, set) < Duration.ofDays(1) }
    }

    private fun current(c: OmCurrent, hours: List<ProviderHour>): ProviderHour {
        val hour = hours.lastOrNull { !it.time.isAfter(Instant.ofEpochSecond(c.time)) }
        return ProviderHour(
            time = Instant.ofEpochSecond(c.time),
            temperature = c.temperature,
            apparentTemperature = c.apparentTemperature,
            humidity = c.humidity,
            dewPoint = hour?.dewPoint,
            pressure = c.pressure,
            cloudCover = c.cloudCover,
            windSpeed = c.windSpeed,
            windDirection = c.windDirection,
            windGust = c.windGust,
            uvIndex = hour?.uvIndex,
            visibility = hour?.visibility,
            cloudLow = hour?.cloudLow,
            cloudMid = hour?.cloudMid,
            cloudHigh = hour?.cloudHigh,
            snowfall = hour?.snowfall,
            snowDepth = hour?.snowDepth,
            precipitation = c.precipitation,
            precipitationProbability = hour?.precipitationProbability,
            condition = Conditions.fromWmo(c.weatherCode),
            isDay = c.isDay?.let { it > 0 },
        )
    }

    private fun minutely(m: OmMinutely): List<PrecipitationStep> =
        m.time.indices.mapNotNull { i ->
            m.precipitation.getOrNull(i)?.let {
                PrecipitationStep(Instant.ofEpochSecond(m.time[i]), it * QUARTERS_PER_HOUR)
            }
        }

    private fun List<Double?>.at(i: Int): Double? = getOrNull(i)
}

@Serializable
internal data class OmResponse(
    val timezone: String,
    val current: OmCurrent? = null,
    val hourly: OmHourly? = null,
    val daily: OmDaily? = null,
    @SerialName("minutely_15") val minutely: OmMinutely? = null,
)

@Serializable
internal data class OmMinutely(
    val time: List<Long> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
)

@Serializable
internal data class OmCurrent(
    val time: Long,
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("relative_humidity_2m") val humidity: Double? = null,
    @SerialName("apparent_temperature") val apparentTemperature: Double? = null,
    @SerialName("is_day") val isDay: Int? = null,
    val precipitation: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
    @SerialName("cloud_cover") val cloudCover: Double? = null,
    @SerialName("pressure_msl") val pressure: Double? = null,
    @SerialName("wind_speed_10m") val windSpeed: Double? = null,
    @SerialName("wind_direction_10m") val windDirection: Double? = null,
    @SerialName("wind_gusts_10m") val windGust: Double? = null,
)

@Serializable
internal data class OmHourly(
    val time: List<Long> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("relative_humidity_2m") val humidity: List<Double?> = emptyList(),
    @SerialName("dew_point_2m") val dewPoint: List<Double?> = emptyList(),
    @SerialName("apparent_temperature") val apparentTemperature: List<Double?> = emptyList(),
    @SerialName("precipitation_probability")
    val precipitationProbability: List<Double?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Double?> = emptyList(),
    @SerialName("pressure_msl") val pressure: List<Double?> = emptyList(),
    @SerialName("cloud_cover") val cloudCover: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m") val windSpeed: List<Double?> = emptyList(),
    @SerialName("wind_direction_10m") val windDirection: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m") val windGust: List<Double?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
    @SerialName("is_day") val isDay: List<Double?> = emptyList(),
    @SerialName("cloud_cover_low") val cloudLow: List<Double?> = emptyList(),
    @SerialName("cloud_cover_mid") val cloudMid: List<Double?> = emptyList(),
    @SerialName("cloud_cover_high") val cloudHigh: List<Double?> = emptyList(),
    val snowfall: List<Double?> = emptyList(),
    @SerialName("snow_depth") val snowDepth: List<Double?> = emptyList(),
)

@Serializable
internal data class OmDaily(
    val time: List<Long> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Double?> = emptyList(),
    @SerialName("temperature_2m_max") val temperatureMax: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val temperatureMin: List<Double?> = emptyList(),
    val sunrise: List<Double?> = emptyList(),
    val sunset: List<Double?> = emptyList(),
    @SerialName("uv_index_max") val uvIndexMax: List<Double?> = emptyList(),
    @SerialName("snowfall_sum") val snowfallSum: List<Double?> = emptyList(),
    @SerialName("sunshine_duration") val sunshine: List<Double?> = emptyList(),
    @SerialName("daylight_duration") val daylight: List<Double?> = emptyList(),
    @SerialName("precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max")
    val precipitationProbabilityMax: List<Double?> = emptyList(),
)
