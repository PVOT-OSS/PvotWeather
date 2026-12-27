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
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.location.DeviceLocateCurrentPlace
import org.prauga.weather.location.LocateCurrentPlace
import org.prauga.weather.widget.WeatherGlanceWidget
import org.prauga.weather.widget.WidgetUpdater

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AppModule {
    @Binds abstract fun locateCurrentPlace(locate: DeviceLocateCurrentPlace): LocateCurrentPlace

    companion object {
        @Provides
        @Singleton
        fun httpClient(): HttpClient =
            WeatherHttp.client(WeatherHttp.userAgent(BuildConfig.VERSION_NAME))

        @Provides
        fun widgetUpdater(@ApplicationContext context: Context): WidgetUpdater = WidgetUpdater {
            WeatherGlanceWidget.updateAll(context)
        }
    }
}
