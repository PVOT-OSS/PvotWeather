// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.annotation.StringRes
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt
import org.prauga.weather.R
import org.prauga.weather.core.model.Condition
import org.prauga.weather.core.model.DistanceUnit
import org.prauga.weather.core.model.PrecipitationUnit
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit

@Suppress("TooManyFunctions") // One per measured quantity.
object Formats {
    fun degrees(celsius: Double, unit: TemperatureUnit = TemperatureUnit.CELSIUS): Int =
        unit.fromCelsius(celsius).roundToInt()

    fun wind(metresPerSecond: Double, unit: WindUnit = WindUnit.KILOMETRES_PER_HOUR): Int =
        unit.fromMetresPerSecond(metresPerSecond).roundToInt()

    fun hour(time: Instant, zone: ZoneId, is24Hour: Boolean): String =
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h a", Locale.getDefault())
            .format(time.atZone(zone))

    fun time(time: Instant, zone: ZoneId, is24Hour: Boolean): String =
        clock(time.atZone(zone).toLocalTime(), is24Hour)

    fun clock(time: LocalTime, is24Hour: Boolean): String =
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
            .format(time)

    /** The time, with its weekday unless it is on [today]. */
    fun timeOrDay(time: Instant, zone: ZoneId, is24Hour: Boolean, today: LocalDate): String {
        val date = time.atZone(zone).toLocalDate()
        val clock = time(time, zone, is24Hour)
        return if (date == today) clock else "${weekday(date)} $clock"
    }

    fun weekday(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

    @StringRes
    fun condition(condition: Condition, isDay: Boolean?): Int =
        when (condition) {
            Condition.CLEAR ->
                if (isDay == true) R.string.condition_clear_day else R.string.condition_clear
            Condition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
            Condition.CLOUDY -> R.string.condition_cloudy
            Condition.FOG -> R.string.condition_fog
            Condition.DRIZZLE -> R.string.condition_drizzle
            Condition.RAIN_SHOWERS -> R.string.condition_rain_showers
            Condition.RAIN -> R.string.condition_rain
            Condition.SLEET -> R.string.condition_sleet
            Condition.SNOW_SHOWERS -> R.string.condition_snow_showers
            Condition.SNOW -> R.string.condition_snow
            Condition.HEAVY_RAIN -> R.string.condition_heavy_rain
            Condition.HEAVY_SNOW -> R.string.condition_heavy_snow
            Condition.THUNDERSTORM -> R.string.condition_thunderstorm
        }

    private fun millimetres(value: Double): String =
        if (value >= WHOLE_FROM) value.roundToInt().toString()
        else String.format(Locale.getDefault(), "%.1f", value)

    fun precipitation(mm: Double, unit: PrecipitationUnit): String =
        when (unit) {
            PrecipitationUnit.MILLIMETRES -> millimetres(mm)
            PrecipitationUnit.INCHES -> decimals(mm / MM_PER_INCH, 2)
        }

    fun snowDepth(metres: Double, unit: PrecipitationUnit): String =
        when (unit) {
                PrecipitationUnit.MILLIMETRES -> metres * CM_PER_METRE
                PrecipitationUnit.INCHES -> metres * INCHES_PER_METRE
            }
            .roundToInt()
            .toString()

    fun snowfall(cm: Double, unit: PrecipitationUnit): String =
        decimals(if (unit == PrecipitationUnit.INCHES) cm / CM_PER_INCH else cm, 1)

    fun visibility(metres: Double, unit: DistanceUnit): String {
        val value =
            when (unit) {
                DistanceUnit.KILOMETRES -> metres / METRES_PER_KM
                DistanceUnit.MILES -> metres / METRES_PER_MILE
            }
        return if (value >= WHOLE_FROM) value.roundToInt().toString() else decimals(value, 1)
    }

    private fun decimals(value: Double, places: Int): String =
        String.format(Locale.getDefault(), "%.${places}f", value)

    /** Amounts from here up are shown without decimals. */
    private const val WHOLE_FROM = 10
    private const val METRES_PER_KM = 1000.0
    private const val CM_PER_METRE = 100
    private const val MM_PER_INCH = 25.4
    private const val CM_PER_INCH = 2.54
    private const val INCHES_PER_METRE = 39.3701
    private const val METRES_PER_MILE = 1609.344
}
