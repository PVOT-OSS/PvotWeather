// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.appwidget.AppWidgetManager
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.PlaceRepository

private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class WidgetSettingsViewModel
@Inject
constructor(
    savedState: SavedStateHandle,
    places: PlaceRepository,
    private val store: WidgetSettingsStore,
    private val widgetPlaces: WidgetPlaces,
    private val forecasts: ForecastRepository,
    private val widgets: WidgetUpdater,
) : ViewModel() {
    private val widgetId: Int =
        savedState[AppWidgetManager.EXTRA_APPWIDGET_ID] ?: AppWidgetManager.INVALID_APPWIDGET_ID

    val state: StateFlow<WidgetSettingsUiState> =
        combine(places.observeAll(), store.observe(widgetId), ::WidgetSettingsUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                WidgetSettingsUiState(settings = store.get(widgetId)),
            )

    fun onEvent(event: WidgetSettingsEvent) {
        val settings = store.get(widgetId)
        when (event) {
            is WidgetSettingsEvent.PlacePicked -> {
                store.set(widgetId, settings.copy(placeId = event.placeId))
                viewModelScope.launch {
                    widgets.update()
                    widgetPlaces.observe(widgetId).first()?.let { forecasts.refresh(it) }
                    widgets.update()
                }
            }
            is WidgetSettingsEvent.OpacityPicked -> {
                store.set(widgetId, settings.copy(opacity = event.opacity))
                viewModelScope.launch { widgets.update() }
            }
        }
    }
}
