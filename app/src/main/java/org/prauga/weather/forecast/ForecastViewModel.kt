// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.RefreshResult
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.Provider
import org.prauga.weather.location.LocateCurrentPlace
import org.prauga.weather.widget.WidgetUpdater

private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class ForecastViewModel
@Inject
constructor(
    private val forecasts: ForecastRepository,
    private val extras: ExtrasRepository,
    private val selected: SelectedPlace,
    preferences: WeatherPreferences,
    private val locateCurrentPlace: LocateCurrentPlace,
    private val widgets: WidgetUpdater,
) : ViewModel() {

    private data class Refresh(
        val placeId: Long? = null,
        val running: Boolean = false,
        val failed: Set<Provider> = emptySet(),
    )

    private val refresh = MutableStateFlow(Refresh())
    private var refreshJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ForecastUiState> =
        selected.place
            .flatMapLatest { place ->
                if (place == null) flowOf(ForecastUiState(loading = false, noPlaces = true))
                else observe(place)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                ForecastUiState(),
            )

    init {
        viewModelScope.launch { preferences.independentSources.drop(1).collect { refresh() } }
    }

    fun onEvent(event: ForecastEvent) {
        when (event) {
            ForecastEvent.Shown -> refresh()
            ForecastEvent.RefreshRequested -> refresh(force = true)
        }
    }

    private fun observe(place: Place): Flow<ForecastUiState> =
        combine(forecasts.observe(place), extras.observe(place), refresh) { snapshot, more, refresh
            ->
            val current = refresh.takeIf { it.placeId == place.id } ?: Refresh()
            ForecastUiState(
                place = place,
                forecast = snapshot.forecast,
                fetchedAt = snapshot.fetchedAt,
                loading = false,
                refreshing = current.running,
                failed = current.failed,
                extras = more,
            )
        }

    private fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            val place = selected.place.first() ?: return@launch
            val running = refresh.value
            if (running.running && running.placeId == place.id) return@launch
            refreshJob?.cancel()
            refreshJob = viewModelScope.launch { refresh(place, force) }
        }
    }

    private suspend fun refresh(selected: Place, force: Boolean) = coroutineScope {
        refresh.update {
            Refresh(
                selected.id,
                running = true,
                failed = if (it.placeId == selected.id) it.failed else emptySet(),
            )
        }
        val located =
            if (selected.isCurrentLocation && locateCurrentPlace.hasPermission) locateCurrentPlace()
            else null
        val place = located ?: selected
        val extrasJob = launch { extras.refresh(place) }
        val results = forecasts.refresh(place, force)
        extrasJob.join()
        updateWidgets()
        refresh.update { it.copy(running = false, failed = failed(results, it.failed)) }
    }

    /** A source that wasn't due keeps the outcome of its last attempt. */
    private fun failed(
        results: Map<Provider, RefreshResult>,
        before: Set<Provider>,
    ): Set<Provider> =
        Provider.entries
            .filter { provider ->
                when (results[provider]) {
                    is RefreshResult.Failed -> true
                    RefreshResult.Updated -> false
                    RefreshResult.NotDue,
                    null -> provider in before
                }
            }
            .toSet()

    // A widget that can't be drawn must not take the fresh forecast down with it.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun updateWidgets() {
        try {
            widgets.update()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
    }
}
