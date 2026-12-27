// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.prauga.weather.notifications.NotificationScheduler
import org.prauga.weather.widget.WidgetPreviews

@HiltAndroidApp
class WeatherApplication : Application() {
    @Inject lateinit var notifications: NotificationScheduler

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            notifications.sync()
            WidgetPreviews.publish(this@WeatherApplication)
        }
    }
}
