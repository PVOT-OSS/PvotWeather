// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {
    @Provides fun openMeteo(client: HttpClient): OpenMeteoApi = OpenMeteoApi(client)

    @Provides fun metNorway(client: HttpClient): MetNorwayApi = MetNorwayApi(client)

    @Provides fun archive(client: HttpClient): ArchiveApi = ArchiveApi(client)

    @Provides fun airQuality(client: HttpClient): AirQualityApi = AirQualityApi(client)

    @Provides fun nwsAlerts(client: HttpClient): NwsAlertsApi = NwsAlertsApi(client)

    @Provides fun wmoAlerts(client: HttpClient): WmoAlertsApi = WmoAlertsApi(client)

    @Provides fun geocoding(client: HttpClient): GeocodingApi = GeocodingApi(client)
}
