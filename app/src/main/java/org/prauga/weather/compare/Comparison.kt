// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.compare

import org.prauga.weather.core.model.EnsembleHour
import org.prauga.weather.core.model.Forecast

/** The selected place's forecast, null when there is none, and the spread of its ensemble. */
data class Comparison(val forecast: Forecast?, val ensemble: List<EnsembleHour>)
