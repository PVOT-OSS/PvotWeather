// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.prauga.weather.core.model.Provider

class WidgetRefreshWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dependencies = WidgetEntryPoint.of(applicationContext)
        val places =
            WidgetScheduler.widgetIds(applicationContext)
                .mapNotNull { dependencies.widgetPlaces().observe(it).first() }
                .distinct()
        // MET's terms: no fetching while the app is not in use, so widgets refresh Open-Meteo only.
        places.forEach {
            dependencies.forecasts().refresh(it, providers = setOf(Provider.OPEN_METEO))
        }
        WeatherGlanceWidget.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        const val NAME = "widget-refresh"
        private const val FIRST_RUN_MINUTES = 15L

        fun request() =
            // A new widget renders itself; an immediate run would race with that first update.
            PeriodicWorkRequestBuilder<WidgetRefreshWorker>(1, TimeUnit.HOURS)
                .setInitialDelay(FIRST_RUN_MINUTES, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
    }
}
