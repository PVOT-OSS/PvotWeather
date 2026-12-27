// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.prauga.weather.core.data.WeatherPreferences

/** The units the user picked, together. */
class UnitsSource @Inject constructor(preferences: WeatherPreferences) {
    val units: Flow<Units> =
        combine(
            preferences.temperatureUnit,
            preferences.windUnit,
            preferences.precipitationUnit,
            preferences.distanceUnit,
            ::Units,
        )
}
