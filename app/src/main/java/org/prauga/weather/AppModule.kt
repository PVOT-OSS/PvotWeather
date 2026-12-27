// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import javax.inject.Singleton
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.location.DeviceLocateCurrentPlace
import org.prauga.weather.location.LocateCurrentPlace
import org.prauga.weather.notifications.NotificationLog
import org.prauga.weather.notifications.NotificationScheduler
import org.prauga.weather.notifications.SystemWeatherNotifier
import org.prauga.weather.notifications.WeatherCheck
import org.prauga.weather.notifications.WeatherNotifier
import org.prauga.weather.notifications.WorkNotificationScheduler
import org.prauga.weather.widget.WeatherGlanceWidget
import org.prauga.weather.widget.WidgetSettingsStore
import org.prauga.weather.widget.WidgetUpdater

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AppModule {
    @Binds abstract fun locateCurrentPlace(locate: DeviceLocateCurrentPlace): LocateCurrentPlace

    @Binds abstract fun notifier(notifier: SystemWeatherNotifier): WeatherNotifier

    @Binds abstract fun scheduler(scheduler: WorkNotificationScheduler): NotificationScheduler

    companion object {
        @Provides
        fun weatherCheck(
            @ApplicationContext context: Context,
            selected: SelectedPlace,
            forecasts: ForecastRepository,
            extras: ExtrasRepository,
            preferences: WeatherPreferences,
            notifier: WeatherNotifier,
        ): WeatherCheck {
            val prefs = context.getSharedPreferences("notifications", Context.MODE_PRIVATE)
            val log = NotificationLog(prefs)
            return WeatherCheck(selected, forecasts, extras, preferences, log, notifier)
        }

        @Provides
        @Singleton
        fun httpClient(): HttpClient =
            WeatherHttp.client(WeatherHttp.userAgent(BuildConfig.VERSION_NAME))

        @Provides
        @Singleton
        fun widgetSettings(@ApplicationContext context: Context): WidgetSettingsStore =
            WidgetSettingsStore(context.getSharedPreferences("widgets", Context.MODE_PRIVATE))

        @Provides
        fun widgetUpdater(@ApplicationContext context: Context): WidgetUpdater = WidgetUpdater {
            WeatherGlanceWidget.updateAll(context)
        }
    }
}
