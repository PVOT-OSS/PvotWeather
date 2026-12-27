// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.air

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.prauga.weather.core.data.Extras
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.SelectedPlace

private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class AirQualityViewModel @Inject constructor(extras: ExtrasRepository, selected: SelectedPlace) :
    ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<UiState<AirQualityReport>> =
        selected.place
            .flatMapLatest { place -> place?.let(extras::observe) ?: flowOf(Extras()) }
            .map { UiState.Success(AirQualityReport(it.airQuality, it.metAirQuality)) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                UiState.Loading,
            )
}
