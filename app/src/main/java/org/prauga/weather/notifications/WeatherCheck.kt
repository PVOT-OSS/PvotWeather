// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import java.time.Clock
import java.time.Duration
import kotlinx.coroutines.flow.first
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.Provider
import org.prauga.weather.forecast.RainOutlook

/** A warning reissued with new times or wording keeps its key, so it is announced once. */
internal val Alert.key: String
    get() = "$event|$level|$area"

/** Looks for new warnings and rain about to start at the selected place, and announces them. */
class WeatherCheck(
    private val selected: SelectedPlace,
    private val forecasts: ForecastRepository,
    private val extras: ExtrasRepository,
    private val preferences: WeatherPreferences,
    private val log: NotificationLog,
    private val notifier: WeatherNotifier,
    private val clock: Clock = Clock.systemUTC(),
) {
    suspend fun run() {
        val place = selected.place.first()
        if (place == null || !notifier.allowed) return
        if (preferences.alertNotifications.first()) checkAlerts(place)
        if (preferences.rainNotifications.first()) checkRain(place)
    }

    private suspend fun checkAlerts(place: Place) {
        extras.refreshAlerts(place)
        val alerts = extras.observe(place).first().alerts
        val announced = log.alerts
        alerts.filter { it.key !in announced }.forEach { notifier.alert(place, it) }
        log.alerts = alerts.map { it.key }.toSet()
    }

    private suspend fun checkRain(place: Place) {
        // MET's terms: no forecasts while the app is not in use, so the rain is Open-Meteo's.
        forecasts.refresh(place, providers = setOf(Provider.OPEN_METEO))
        val steps = forecasts.observe(place).first().forecast?.minutely.orEmpty()
        val now = clock.instant()
        val outlook = RainOutlook.of(steps, now)
        val quiet = Duration.between(log.rainAt, now) < RAIN_QUIET
        if (outlook is RainOutlook.Starting && outlook.minutes <= RAIN_SOON_MINUTES && !quiet) {
            notifier.rain(place, outlook.minutes)
            log.rainAt = now
        }
    }

    private companion object {
        const val RAIN_SOON_MINUTES = 60

        /** Showers that come and go are one announcement. */
        val RAIN_QUIET: Duration = Duration.ofHours(3)
    }
}
