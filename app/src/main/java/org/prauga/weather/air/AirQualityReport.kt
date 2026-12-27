// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.air

import org.prauga.weather.core.model.AirQuality
import org.prauga.weather.core.model.MetAirQuality

/** The air at the selected place, as each source has it; both null when neither covers it. */
data class AirQualityReport(val openMeteo: AirQuality?, val metNorway: MetAirQuality?)
