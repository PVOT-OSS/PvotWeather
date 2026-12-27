// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace

/** WorkManager creates the workers itself, so they look up what they need. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface NotificationEntryPoint {
    fun weatherCheck(): WeatherCheck

    fun notifier(): WeatherNotifier

    fun scheduler(): WorkNotificationScheduler

    fun selectedPlace(): SelectedPlace

    fun forecasts(): ForecastRepository

    companion object {
        fun of(context: Context): NotificationEntryPoint =
            EntryPointAccessors.fromApplication(context, NotificationEntryPoint::class.java)
    }
}
