// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import java.time.Instant
import java.time.OffsetDateTime
import kotlinx.serialization.Serializable
import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.Place

/** Warnings of the United States' National Weather Service. */
class NwsAlertsApi(private val client: HttpClient, private val baseUrl: String = BASE_URL) {
    /** Fails with a status of 400 or 404 for places outside the United States. */
    suspend fun alerts(place: Place): String {
        val response =
            client.get("$baseUrl/alerts/active") {
                parameter(
                    "point",
                    "${Place.format(place.latitude)},${Place.format(place.longitude)}",
                )
            }
        if (!response.status.isSuccess()) {
            throw ProviderHttpException(response.status.value, "NWS: ${response.status}")
        }
        return response.bodyAsText()
    }

    companion object {
        const val BASE_URL = "https://api.weather.gov"

        fun parse(body: String): List<Alert> =
            WeatherJson.decodeFromString(NwsResponse.serializer(), body).features.mapNotNull {
                alert(it.properties)
            }

        private fun alert(p: NwsAlert): Alert? {
            val level = alertLevel(awareness = null, p.severity)
            if (level == null || p.status != "Actual" || p.messageType == "Cancel") return null
            return Alert(
                id = p.id,
                event = p.event,
                level = level,
                area = p.areaDesc.orEmpty(),
                description = unwrap(p.description ?: p.headline.orEmpty()),
                instruction = p.instruction?.let(::unwrap),
                ends = (p.ends ?: p.expires)?.let(::instant),
                url = null,
                issuer = p.senderName ?: "National Weather Service",
            )
        }

        private fun instant(value: String): Instant? = runCatching {
            OffsetDateTime.parse(value).toInstant()
        }
            .getOrNull()
    }
}

@Serializable internal data class NwsResponse(val features: List<NwsFeature> = emptyList())

@Serializable internal data class NwsFeature(val properties: NwsAlert)

@Serializable
internal data class NwsAlert(
    val id: String,
    val event: String,
    val areaDesc: String? = null,
    val severity: String? = null,
    val status: String? = null,
    val messageType: String? = null,
    val expires: String? = null,
    val ends: String? = null,
    val senderName: String? = null,
    val headline: String? = null,
    val description: String? = null,
    val instruction: String? = null,
)
