// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.first
import org.prauga.weather.core.model.Provider

/** Announces the day's forecast, then queues the next day's. */
class DailyForecastWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val dependencies = NotificationEntryPoint.of(applicationContext)
        val due = Instant.ofEpochMilli(inputData.getLong(DUE, 0))
        val place = dependencies.selectedPlace().place.first()
        // A phone that was off or offline gets the forecast late, but not once the day is over.
        if (place != null && Duration.between(due, Instant.now()) < LATEST) {
            val forecasts = dependencies.forecasts()
            // MET's terms: no forecasts while the app is not in use.
            forecasts.refresh(place, providers = setOf(Provider.OPEN_METEO))
            forecasts.observe(place).first().forecast?.let { dependencies.notifier().daily(it) }
        }
        dependencies.scheduler().queueNextDaily()
        return Result.success()
    }

    companion object {
        const val NAME = "daily-forecast"
        const val DUE = "due"
        private val LATEST: Duration = Duration.ofHours(6)
    }
}
