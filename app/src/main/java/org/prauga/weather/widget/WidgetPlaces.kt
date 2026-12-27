// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.prauga.weather.core.data.PlaceRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.model.Place

/** The place each widget shows. */
class WidgetPlaces
@Inject
constructor(
    private val places: PlaceRepository,
    private val selected: SelectedPlace,
    private val settings: WidgetSettingsStore,
) {
    /** The widget's own place, or the app's when it has none or its place was removed. */
    fun observe(widgetId: Int): Flow<Place?> =
        combine(places.observeAll(), selected.place, settings.observe(widgetId)) {
                all,
                selected,
                settings ->
                all.find { it.id == settings.placeId } ?: selected
            }
            .distinctUntilChanged()
}
