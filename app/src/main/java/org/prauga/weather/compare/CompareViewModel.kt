// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prauga.pvot.coreui.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace

private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class CompareViewModel
@Inject
constructor(forecasts: ForecastRepository, extras: ExtrasRepository, selected: SelectedPlace) :
    ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<UiState<Comparison>> =
        selected.place
            .flatMapLatest { place ->
                if (place == null) {
                    flowOf(Comparison(forecast = null, ensemble = emptyList()))
                } else {
                    combine(forecasts.observe(place), extras.observe(place)) { snapshot, more ->
                        Comparison(snapshot.forecast, more.ensemble)
                    }
                }
            }
            .map { UiState.Success(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                UiState.Loading,
            )
}
