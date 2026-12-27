// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.prauga.weather.core.data.WeatherPreferences

private const val STOP_TIMEOUT_MILLIS = 5_000L

data class SettingsUiState(val units: Units = Units(), val independentSources: Boolean = false)

@HiltViewModel
class SettingsViewModel
@Inject
constructor(private val preferences: WeatherPreferences, units: UnitsSource) : ViewModel() {
    val state: StateFlow<SettingsUiState> =
        combine(units.units, preferences.independentSources, ::SettingsUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                SettingsUiState(),
            )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.TemperatureUnitPicked -> preferences.setTemperatureUnit(event.unit)
            is SettingsEvent.WindUnitPicked -> preferences.setWindUnit(event.unit)
            is SettingsEvent.PrecipitationUnitPicked -> preferences.setPrecipitationUnit(event.unit)
            is SettingsEvent.DistanceUnitPicked -> preferences.setDistanceUnit(event.unit)
            is SettingsEvent.IndependentSourcesChanged ->
                preferences.setIndependentSources(event.enabled)
        }
    }
}
