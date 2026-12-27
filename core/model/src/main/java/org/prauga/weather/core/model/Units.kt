// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.model

import kotlin.math.pow

private const val FAHRENHEIT_AT_FREEZING = 32
private const val FAHRENHEIT_PER_CELSIUS = 1.8
private const val KMH_PER_MS = 3.6
private const val MPH_PER_MS = 2.236936
private const val KNOTS_PER_MS = 1.943844

/** Wind speed is this times the Beaufort number to the power of 3/2. */
private const val BEAUFORT_SCALE = 0.836
private const val BEAUFORT_EXPONENT = 2.0 / 3

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT;

    fun fromCelsius(value: Double): Double =
        if (this == CELSIUS) value else value * FAHRENHEIT_PER_CELSIUS + FAHRENHEIT_AT_FREEZING
}

enum class WindUnit {
    KILOMETRES_PER_HOUR,
    METRES_PER_SECOND,
    MILES_PER_HOUR,
    KNOTS,
    BEAUFORT;

    fun fromMetresPerSecond(value: Double): Double =
        when (this) {
            KILOMETRES_PER_HOUR -> value * KMH_PER_MS
            METRES_PER_SECOND -> value
            MILES_PER_HOUR -> value * MPH_PER_MS
            KNOTS -> value * KNOTS_PER_MS
            BEAUFORT -> (value / BEAUFORT_SCALE).pow(BEAUFORT_EXPONENT)
        }
}

/** Rain in millimetres and snow in centimetres, or both in inches. */
enum class PrecipitationUnit {
    MILLIMETRES,
    INCHES,
}

enum class DistanceUnit {
    KILOMETRES,
    MILES,
}
