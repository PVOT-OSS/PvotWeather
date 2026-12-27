// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.places

import org.prauga.weather.core.model.Place

sealed interface PlacesEvent {
    data class QueryChanged(val query: String) : PlacesEvent

    data object SearchRetried : PlacesEvent

    data class Added(val place: Place) : PlacesEvent

    data class Selected(val place: Place) : PlacesEvent

    data class Removed(val place: Place) : PlacesEvent

    data object MyLocationRequested : PlacesEvent

    data class LocationPermissionAnswered(val granted: Boolean, val canAskAgain: Boolean) :
        PlacesEvent
}
