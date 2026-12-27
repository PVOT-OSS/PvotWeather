// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import org.prauga.weather.core.model.Place

/** Warnings of most national weather services, gathered by the WMO. */
class WmoAlertsApi(private val client: HttpClient, private val baseUrl: String = BASE_URL) {
    /**
     * The files of the warnings in force at [place], in [language] where there is a choice. Only
     * the files are used: the lookup's own times are hours off.
     */
    suspend fun files(place: Place, language: String): List<String> {
        val point = "${Place.format(place.latitude)} ${Place.format(place.longitude)}"
        val response =
            client.get("$baseUrl/f/wfs") {
                parameter("request", "GetFeature")
                parameter("version", "1.1.0")
                parameter("typeName", "local_postgis:postgis_geojsons")
                parameter(
                    "cql_filter",
                    "INTERSECTS(wkb_geometry, POINT ($point)) AND row_type NEQ 'BOUNDARY'",
                )
                parameter("outputFormat", "json")
            }
        return files(response.body(), language)
    }

    /** One warning, as its service wrote it. A file never changes once it is out. */
    suspend fun file(name: String): String = client.get("$baseUrl/v2/cap-alerts/$name").body()

    private suspend fun HttpResponse.body(): String {
        if (!status.isSuccess()) throw ProviderHttpException(status.value, "WMO: $status")
        return bodyAsText()
    }

    companion object {
        const val BASE_URL = "https://severeweather.wmo.int"
        private val FILE = Regex("[A-Za-z0-9_-]+(/[A-Za-z0-9_.-]+)+\\.xml")

        internal fun files(body: String, language: String): List<String> =
            WeatherJson.decodeFromString(WmoResponse.serializer(), body)
                .features
                .mapNotNull { (alert) ->
                    val names = listOfNotNull(alert.capurl, alert.rlink).filter(FILE::matches)
                    names.find { it.substringBefore('/').endsWith("-$language") }
                        ?: names.firstOrNull()
                }
                .distinct()
    }
}

@Serializable internal data class WmoResponse(val features: List<WmoFeature> = emptyList())

@Serializable internal data class WmoFeature(val properties: WmoAlert)

@Serializable internal data class WmoAlert(val capurl: String? = null, val rlink: String? = null)
