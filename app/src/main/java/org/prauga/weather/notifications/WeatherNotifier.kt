// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Place

/** Shows what the background checks found. */
interface WeatherNotifier {
    /** Whether the system lets the app show notifications at all. */
    val allowed: Boolean

    fun alert(place: Place, alert: Alert)

    fun rain(place: Place, minutes: Int)

    suspend fun daily(forecast: Forecast)
}
