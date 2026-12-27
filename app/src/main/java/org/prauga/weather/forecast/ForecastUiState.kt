// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import java.time.Instant
import org.prauga.weather.core.data.Extras
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.Provider

data class ForecastUiState(
    val place: Place? = null,
    val forecast: Forecast? = null,
    val fetchedAt: Map<Provider, Instant> = emptyMap(),
    val loading: Boolean = true,
    val noPlaces: Boolean = false,
    val refreshing: Boolean = false,
    val failed: Set<Provider> = emptySet(),
    val extras: Extras = Extras(),
)
