// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import org.prauga.weather.core.data.WeatherPreferences

private const val CHECK_MINUTES = 30L

class WorkNotificationScheduler
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val preferences: WeatherPreferences,
) : NotificationScheduler {
    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    override suspend fun sync() {
        val work = WorkManager.getInstance(context)
        if (preferences.alertNotifications.first() || preferences.rainNotifications.first()) {
            work.enqueueUniquePeriodicWork(
                WeatherCheckWorker.NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WeatherCheckWorker>(CHECK_MINUTES, TimeUnit.MINUTES)
                    .setConstraints(online)
                    .build(),
            )
        } else {
            work.cancelUniqueWork(WeatherCheckWorker.NAME)
        }
        if (preferences.dailyNotification.first()) enqueueDaily(ExistingWorkPolicy.KEEP)
        else work.cancelUniqueWork(DailyForecastWorker.NAME)
    }

    override suspend fun moveDaily() {
        if (preferences.dailyNotification.first()) enqueueDaily(ExistingWorkPolicy.REPLACE)
    }

    /** The next day's, queued behind the one that is running now. */
    suspend fun queueNextDaily() {
        if (preferences.dailyNotification.first()) {
            enqueueDaily(ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
    }

    private suspend fun enqueueDaily(policy: ExistingWorkPolicy) {
        val now = ZonedDateTime.now()
        val at = nextTime(now, preferences.dailyNotificationTime.first())
        val request =
            OneTimeWorkRequestBuilder<DailyForecastWorker>()
                .setInitialDelay(Duration.between(now, at))
                .setInputData(workDataOf(DailyForecastWorker.DUE to at.toInstant().toEpochMilli()))
                .setConstraints(online)
                .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(DailyForecastWorker.NAME, policy, request)
    }
}

/** The next moment after [now] at which clocks show [time]. */
internal fun nextTime(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
    val today = now.with(time)
    return if (today.isAfter(now)) today
    else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
}
