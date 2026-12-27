// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.prauga.weather.core.data.cache.PlaceDao
import org.prauga.weather.core.data.cache.PlaceEntity

class FakePlaceDao : PlaceDao {
    private val rows = MutableStateFlow(listOf<PlaceEntity>())

    override fun observeAll() = rows

    override suspend fun get(id: Long) = rows.value.find { it.id == id }

    override suspend fun currentLocation() = rows.value.find { it.currentLocation }

    override suspend fun find(latitude: Double, longitude: Double) =
        rows.value.find { it.latitude == latitude && it.longitude == longitude }

    override suspend fun lastPosition() = rows.value.maxOfOrNull { it.position } ?: -1

    override suspend fun countAt(latitude: Double, longitude: Double) =
        rows.value.count { it.latitude == latitude && it.longitude == longitude }

    override suspend fun insert(place: PlaceEntity): Long {
        val id = rows.value.size + 1L
        rows.update { it + place.copy(id = id) }
        return id
    }

    override suspend fun update(place: PlaceEntity) = rows.update { all ->
        all.map { if (it.id == place.id) place else it }
    }

    override suspend fun delete(id: Long) = rows.update { all -> all.filterNot { it.id == id } }
}
