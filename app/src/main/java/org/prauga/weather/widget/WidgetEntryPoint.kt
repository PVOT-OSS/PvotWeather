// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace

/** Glance and WorkManager create widgets and workers themselves, so they look up what they need. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun widgetDataLoader(): WidgetDataLoader

    fun forecasts(): ForecastRepository

    fun selectedPlace(): SelectedPlace

    companion object {
        fun of(context: Context): WidgetEntryPoint =
            EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
    }
}
