// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.Locale
import javax.inject.Singleton
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.data.cache.PlaceDao
import org.prauga.weather.core.data.cache.WeatherDatabase
import org.prauga.weather.core.network.AirQualityApi
import org.prauga.weather.core.network.ArchiveApi
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.OpenMeteoApi
import org.prauga.weather.core.network.OpenMeteoExtrasApi
import org.prauga.weather.core.network.WmoAlertsApi

@Module
@InstallIn(SingletonComponent::class)
internal object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): WeatherDatabase =
        WeatherDatabase.create(context)

    @Provides
    fun forecastCache(database: WeatherDatabase): ForecastCacheDao = database.forecastCache()

    @Provides fun places(database: WeatherDatabase): PlaceDao = database.places()

    @Provides
    @Singleton
    fun preferences(@ApplicationContext context: Context): WeatherPreferences =
        WeatherPreferences(context.getSharedPreferences("weather", Context.MODE_PRIVATE))

    @Provides
    @Singleton
    fun forecasts(
        cache: ForecastCacheDao,
        openMeteo: OpenMeteoApi,
        metNorway: MetNorwayApi,
        preferences: WeatherPreferences,
    ): ForecastRepository =
        ForecastRepository(
            cache,
            openMeteo,
            metNorway,
            independentSources = preferences.independentSources,
        )

    @Provides
    @Singleton
    fun extras(
        cache: ForecastCacheDao,
        metNorway: MetNorwayApi,
        archive: ArchiveApi,
        air: AirQualityApi,
        openMeteoExtras: OpenMeteoExtrasApi,
        nws: NwsAlertsApi,
        wmo: WmoAlertsApi,
    ): ExtrasRepository {
        val language = { Locale.getDefault().language }
        return ExtrasRepository(
            cache,
            metNorway,
            archive,
            air,
            openMeteoExtras,
            WorldAlerts(cache, nws, wmo, language),
            language,
        )
    }
}
