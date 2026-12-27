// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.fakes

import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Place
import org.prauga.weather.notifications.WeatherNotifier

class FakeWeatherNotifier(override var allowed: Boolean = true) : WeatherNotifier {
    val alerts = mutableListOf<Alert>()
    val rain = mutableListOf<Int>()

    override fun alert(place: Place, alert: Alert) {
        alerts += alert
    }

    override fun rain(place: Place, minutes: Int) {
        rain += minutes
    }

    override suspend fun daily(forecast: Forecast) = Unit
}
