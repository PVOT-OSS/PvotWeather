// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.prauga.weather.core.data.cache.CachedForecast
import org.prauga.weather.core.data.cache.ForecastCacheDao

class FakeForecastCacheDao : ForecastCacheDao {
    private val rows = MutableStateFlow(listOf<CachedForecast>())

    override fun observe(placeKey: String) = rows.map { all ->
        all.filter { it.placeKey == placeKey }
    }

    override suspend fun get(placeKey: String, provider: String) =
        rows.value.find { it.placeKey == placeKey && it.provider == provider }

    override suspend fun upsert(row: CachedForecast) = rows.update { all ->
        all.filterNot { it.placeKey == row.placeKey && it.provider == row.provider } + row
    }

    override suspend fun touch(
        placeKey: String,
        provider: String,
        fetchedAt: Long,
        expiresAt: Long?,
    ) = rows.update { all ->
        all.map {
            if (it.placeKey == placeKey && it.provider == provider) {
                it.copy(fetchedAt = fetchedAt, expiresAt = expiresAt)
            } else {
                it
            }
        }
    }

    override suspend fun delete(placeKey: String) = rows.update { all ->
        all.filterNot { it.placeKey == placeKey }
    }
}
