// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.places

import org.prauga.weather.core.model.Place

data class PlacesUiState(
    val query: String = "",
    val search: SearchState = SearchState.Idle,
    val saved: List<Place> = emptyList(),
    val selectedId: Long? = null,
    val location: LocationState = LocationState.IDLE,
)

sealed interface SearchState {
    data object Idle : SearchState

    data object Searching : SearchState

    data class Results(val places: List<Place>) : SearchState

    data object Failed : SearchState
}

enum class LocationState {
    IDLE,
    LOCATING,
    NOT_FOUND,
    DENIED,

    /** Denied for good: the system no longer asks, so only its settings can allow it. */
    BLOCKED,
}
