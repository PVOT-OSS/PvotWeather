// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable
import org.prauga.weather.core.model.MetAirQuality

object MetMoreParser {

    fun airQuality(body: String, now: Instant): MetAirQuality? {
        val response = WeatherJson.decodeFromString(MetAqResponse.serializer(), body)
        val step =
            response.data.time
                .mapNotNull { t ->
                    runCatching { Instant.parse(t.from) }.getOrNull()?.let { it to t }
                }
                .filter { (time, _) -> Duration.between(time, now).abs() <= Duration.ofMinutes(90) }
                .minByOrNull { (time, _) -> Duration.between(time, now).abs() }
                ?.second
        val v = step?.variables
        val index = v?.get("AQI")?.value ?: return null
        return MetAirQuality(
            Instant.parse(step.from),
            index,
            v["pm25_concentration"]?.value,
            v["pm10_concentration"]?.value,
            v["no2_concentration"]?.value,
            v["o3_concentration"]?.value,
            response.meta?.superlocation?.name ?: response.meta?.location?.name,
        )
    }
}

@Serializable internal data class MetAqResponse(val meta: MetAqMeta? = null, val data: MetAqData)

@Serializable
internal data class MetAqMeta(
    val location: MetAqLocation? = null,
    val superlocation: MetAqLocation? = null,
)

@Serializable internal data class MetAqLocation(val name: String? = null)

@Serializable internal data class MetAqData(val time: List<MetAqStep> = emptyList())

@Serializable
internal data class MetAqStep(
    val from: String,
    val variables: Map<String, MetAqValue> = emptyMap(),
)

@Serializable internal data class MetAqValue(val value: Double? = null)
