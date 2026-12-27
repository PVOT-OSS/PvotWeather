// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.prauga.weather.core.model.Place

/** The place the app shows: the one the user picked, else the first saved one. */
class SelectedPlace @Inject constructor(places: PlaceRepository, preferences: WeatherPreferences) {
    val place: Flow<Place?> =
        combine(places.observeAll(), preferences.selectedPlaceId) { all, id ->
                all.find { it.id == id } ?: all.firstOrNull()
            }
            .distinctUntilChanged()
}
