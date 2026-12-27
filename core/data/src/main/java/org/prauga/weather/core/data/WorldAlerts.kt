// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao
import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.AlertLevel
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.CapParser
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.ProviderHttpException
import org.prauga.weather.core.network.WmoAlertsApi

/** Warnings from outside Norway: the National Weather Service's, else those the WMO gathers. */
class WorldAlerts(
    private val cache: ForecastCacheDao,
    private val nws: NwsAlertsApi,
    private val wmo: WmoAlertsApi,
    private val language: () -> String,
    private val clock: Clock = Clock.systemUTC(),
) {
    suspend fun refresh(place: Place) {
        if (!Coverage.maybeUnitedStates(place) || !refreshNws(place)) refreshWmo(place)
    }

    /** Whether the National Weather Service answers for [place]. */
    private suspend fun refreshNws(place: Place): Boolean {
        val now = clock.instant()
        val row = cache.get(place.key, NWS)
        if (row != null && row.isFresh(now)) return row.body.isNotEmpty()
        return try {
            save(place, NWS, nws.alerts(place), now, INTERVAL)
            true
        } catch (e: ProviderHttpException) {
            if (e.status !in OUTSIDE) throw e
            save(place, NWS, "", now, OUTSIDE_FOR)
            false
        }
    }

    private suspend fun refreshWmo(place: Place) {
        val now = clock.instant()
        val row = cache.get(place.key, WMO)
        if (row != null && row.isFresh(now)) return
        val known = row?.body?.let(::decode).orEmpty().associateBy { it.file }
        val warnings =
            wmo.files(place, language())
                // MET Norway's own come from MET Norway.
                .filterNot { Coverage.hasAlerts(place) && it.startsWith(NORWAY) }
                .take(MAX_WARNINGS)
                .map { file ->
                    known[file] ?: Warning(file, CapParser.parse(wmo.file(file), language()))
                }
        save(place, WMO, Json.encodeToString(LIST, warnings), now, INTERVAL)
    }

    private suspend fun save(
        place: Place,
        product: String,
        body: String,
        now: Instant,
        validity: Duration,
    ) =
        cache.upsert(
            CachedForecast(
                place.key,
                product,
                body,
                now.toEpochMilli(),
                (now + validity).toEpochMilli(),
                null,
            )
        )

    private fun CachedForecast.isFresh(now: Instant): Boolean =
        expiresAt != null && now.toEpochMilli() < expiresAt

    companion object {
        const val NWS = "NWS_ALERTS"
        const val WMO = "WMO_ALERTS"
        private const val NORWAY = "no-"
        private const val MAX_WARNINGS = 10
        private val INTERVAL: Duration = Duration.ofMinutes(10)
        private val OUTSIDE = setOf(400, 404)
        private val OUTSIDE_FOR: Duration = Duration.ofDays(1)
        private val LIST = ListSerializer(Warning.serializer())

        /** The warnings in a [WMO] row; the same one can come in several files. */
        fun parseWmo(body: String): List<Alert> =
            decode(body)
                .mapNotNull { it.toAlert() }
                .distinctBy { listOf(it.event, it.area, it.ends) }

        private fun decode(body: String): List<Warning> = Json.decodeFromString(LIST, body)
    }
}

/** A warning [file] and what it said; [level] is null when it isn't one to show. */
@Serializable
private data class Warning(
    val file: String,
    val level: AlertLevel? = null,
    val event: String = "",
    val area: String = "",
    val description: String = "",
    val instruction: String? = null,
    val ends: Long? = null,
    val url: String? = null,
    val issuer: String = "",
) {
    constructor(
        file: String,
        alert: Alert?,
    ) : this(
        file,
        alert?.level,
        alert?.event.orEmpty(),
        alert?.area.orEmpty(),
        alert?.description.orEmpty(),
        alert?.instruction,
        alert?.ends?.toEpochMilli(),
        alert?.url,
        alert?.issuer.orEmpty(),
    )

    fun toAlert(): Alert? = level?.let {
        Alert(
            id = file,
            event = event,
            level = it,
            area = area,
            description = description,
            instruction = instruction,
            ends = ends?.let(Instant::ofEpochMilli),
            url = url,
            issuer = issuer,
        )
    }
}
