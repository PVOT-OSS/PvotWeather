// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import org.prauga.weather.core.model.AirQuality
import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.EnsembleHour
import org.prauga.weather.core.model.MetAirQuality
import org.prauga.weather.core.model.Nowcast

data class Extras(
    val nowcast: Nowcast? = null,
    val alerts: List<Alert> = emptyList(),
    val airQuality: AirQuality? = null,
    val metAirQuality: MetAirQuality? = null,
    val ensemble: List<EnsembleHour> = emptyList(),
)
