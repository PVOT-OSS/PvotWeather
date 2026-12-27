// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import org.prauga.weather.core.model.DistanceUnit
import org.prauga.weather.core.model.PrecipitationUnit
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit

@Suppress("TooManyFunctions") // One setter per preference key.
class WeatherPreferences(private val prefs: SharedPreferences) {

    val selectedPlaceId: Flow<Long?> = observe { getLong(SELECTED_PLACE, 0).takeIf { it != 0L } }

    val temperatureUnit: Flow<TemperatureUnit> = observe {
        enumOr(TEMPERATURE_UNIT, TemperatureUnit.CELSIUS)
    }

    val windUnit: Flow<WindUnit> = observe { enumOr(WIND_UNIT, WindUnit.KILOMETRES_PER_HOUR) }

    /** Follows the temperature unit until the user picks one. */
    val precipitationUnit: Flow<PrecipitationUnit> = observe {
        enumOr(
            PRECIPITATION_UNIT,
            if (usesFahrenheit()) PrecipitationUnit.INCHES else PrecipitationUnit.MILLIMETRES,
        )
    }

    /** Follows the temperature unit until the user picks one. */
    val distanceUnit: Flow<DistanceUnit> = observe {
        enumOr(DISTANCE_UNIT, if (usesFahrenheit()) DistanceUnit.MILES else DistanceUnit.KILOMETRES)
    }

    val independentSources: Flow<Boolean> = observe { getBoolean(INDEPENDENT_SOURCES, false) }

    fun setIndependentSources(value: Boolean) =
        prefs.edit().putBoolean(INDEPENDENT_SOURCES, value).apply()

    fun selectPlace(id: Long) = prefs.edit().putLong(SELECTED_PLACE, id).apply()

    fun setTemperatureUnit(unit: TemperatureUnit) =
        prefs.edit().putString(TEMPERATURE_UNIT, unit.name).apply()

    fun setWindUnit(unit: WindUnit) = prefs.edit().putString(WIND_UNIT, unit.name).apply()

    fun setPrecipitationUnit(unit: PrecipitationUnit) =
        prefs.edit().putString(PRECIPITATION_UNIT, unit.name).apply()

    fun setDistanceUnit(unit: DistanceUnit) =
        prefs.edit().putString(DISTANCE_UNIT, unit.name).apply()

    private fun SharedPreferences.usesFahrenheit() =
        enumOr(TEMPERATURE_UNIT, TemperatureUnit.CELSIUS) == TemperatureUnit.FAHRENHEIT

    private inline fun <reified E : Enum<E>> SharedPreferences.enumOr(key: String, default: E): E =
        getString(key, null)?.let { name -> enumValues<E>().find { it.name == name } } ?: default

    private fun <T> observe(read: SharedPreferences.() -> T): Flow<T> = callbackFlow {
        trySend(prefs.read())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, _ ->
            trySend(p.read())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
        .conflate()

    private companion object {
        const val SELECTED_PLACE = "selected_place"
        const val TEMPERATURE_UNIT = "temperature_unit"
        const val WIND_UNIT = "wind_unit"
        const val PRECIPITATION_UNIT = "precipitation_unit"
        const val DISTANCE_UNIT = "distance_unit"
        const val INDEPENDENT_SOURCES = "independent_sources"
    }
}
