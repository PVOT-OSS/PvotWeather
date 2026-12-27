// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import org.prauga.weather.core.model.DistanceUnit
import org.prauga.weather.core.model.PrecipitationUnit
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit

sealed interface SettingsEvent {
    data class TemperatureUnitPicked(val unit: TemperatureUnit) : SettingsEvent

    data class WindUnitPicked(val unit: WindUnit) : SettingsEvent

    data class PrecipitationUnitPicked(val unit: PrecipitationUnit) : SettingsEvent

    data class DistanceUnitPicked(val unit: DistanceUnit) : SettingsEvent

    data class IndependentSourcesChanged(val enabled: Boolean) : SettingsEvent
}
