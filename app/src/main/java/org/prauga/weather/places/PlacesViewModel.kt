// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.prauga.weather.core.data.PlaceRepository
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.GeocodingApi
import org.prauga.weather.location.LocateCurrentPlace

private const val STOP_TIMEOUT_MILLIS = 5_000L
private const val TYPING_PAUSE_MILLIS = 300L
private const val MIN_QUERY_LENGTH = 2

@HiltViewModel
class PlacesViewModel
@Inject
constructor(
    private val places: PlaceRepository,
    private val geocoding: GeocodingApi,
    private val preferences: WeatherPreferences,
    private val locateCurrentPlace: LocateCurrentPlace,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val searches = MutableStateFlow(0)
    private val location = MutableStateFlow(LocationState.IDLE)
    private val channel = Channel<PlacesEffect>(Channel.BUFFERED)

    val effects: Flow<PlacesEffect> = channel.receiveAsFlow()

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val search: Flow<SearchState> =
        combine(
                query.map { it.trim() }.distinctUntilChanged().debounce(TYPING_PAUSE_MILLIS),
                searches,
            ) { name, _ ->
                name
            }
            .flatMapLatest(::search)

    val state: StateFlow<PlacesUiState> =
        combine(query, search, places.observeAll(), preferences.selectedPlaceId, location) {
                query,
                search,
                saved,
                selected,
                location ->
                PlacesUiState(
                    query = query,
                    search = if (query.isBlank()) SearchState.Idle else search,
                    saved = saved,
                    selectedId = selected ?: saved.firstOrNull()?.id,
                    location = location,
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                PlacesUiState(),
            )

    fun onEvent(event: PlacesEvent) {
        when (event) {
            is PlacesEvent.QueryChanged -> query.value = event.query
            PlacesEvent.SearchRetried -> searches.update { it + 1 }
            is PlacesEvent.Added -> viewModelScope.launch { select(places.add(event.place)) }
            is PlacesEvent.Selected -> select(event.place.id)
            is PlacesEvent.Removed -> viewModelScope.launch { places.remove(event.place.id) }
            PlacesEvent.MyLocationRequested ->
                if (locateCurrentPlace.hasPermission) locate()
                else channel.trySend(PlacesEffect.AskForLocationPermission)
            is PlacesEvent.LocationPermissionAnswered ->
                when {
                    event.granted -> locate()
                    event.canAskAgain -> location.value = LocationState.DENIED
                    else -> location.value = LocationState.BLOCKED
                }
        }
    }

    private fun select(id: Long) {
        preferences.selectPlace(id)
        channel.trySend(PlacesEffect.Close)
    }

    private fun locate() {
        if (location.value == LocationState.LOCATING) return
        location.value = LocationState.LOCATING
        viewModelScope.launch {
            val place = locateCurrentPlace()
            location.value = if (place == null) LocationState.NOT_FOUND else LocationState.IDLE
            if (place != null) select(place.id)
        }
    }

    private fun search(name: String): Flow<SearchState> = flow {
        if (name.length < MIN_QUERY_LENGTH) {
            emit(SearchState.Idle)
        } else {
            emit(SearchState.Searching)
            emit(find(name)?.let(SearchState::Results) ?: SearchState.Failed)
        }
    }

    // The provider can fail in any way; each of them reads as "the search failed".
    @Suppress("TooGenericExceptionCaught")
    private suspend fun find(name: String): List<Place>? =
        try {
            geocoding.search(name, Locale.getDefault().language)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
}
