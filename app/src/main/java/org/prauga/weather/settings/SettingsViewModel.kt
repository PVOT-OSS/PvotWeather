// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.notifications.NotificationScheduler
import org.prauga.weather.notifications.WeatherNotifier

private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    private val preferences: WeatherPreferences,
    units: UnitsSource,
    private val notifier: WeatherNotifier,
    private val scheduler: NotificationScheduler,
) : ViewModel() {
    private val channel = Channel<SettingsEffect>(Channel.BUFFERED)
    private val allowed = MutableStateFlow(notifier.allowed)

    private val refused = MutableStateFlow(false)

    /** The notification to turn on once the permission is given. */
    private var asked: NotificationKind? = null

    val effects: Flow<SettingsEffect> = channel.receiveAsFlow()

    private val enabled: Flow<Set<NotificationKind>> =
        combine(
            preferences.alertNotifications,
            preferences.rainNotifications,
            preferences.dailyNotification,
        ) { alerts, rain, daily ->
            buildSet {
                if (alerts) add(NotificationKind.ALERTS)
                if (rain) add(NotificationKind.RAIN)
                if (daily) add(NotificationKind.DAILY)
            }
        }

    private val notifications: Flow<NotificationSettings> =
        combine(enabled, preferences.dailyNotificationTime, allowed, refused) {
            enabled,
            time,
            allowed,
            refused ->
            NotificationSettings(
                enabled,
                time,
                blocked = !allowed && (enabled.isNotEmpty() || refused),
            )
        }

    val state: StateFlow<SettingsUiState> =
        combine(units.units, preferences.independentSources, notifications, ::SettingsUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                SettingsUiState(),
            )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.TemperatureUnitPicked -> preferences.setTemperatureUnit(event.unit)
            is SettingsEvent.WindUnitPicked -> preferences.setWindUnit(event.unit)
            is SettingsEvent.PrecipitationUnitPicked -> preferences.setPrecipitationUnit(event.unit)
            is SettingsEvent.DistanceUnitPicked -> preferences.setDistanceUnit(event.unit)
            is SettingsEvent.IndependentSourcesChanged ->
                preferences.setIndependentSources(event.enabled)
            is SettingsEvent.NotificationToggled -> toggle(event.kind, event.enabled)
            is SettingsEvent.NotificationPermissionAnswered -> answered(event.granted)
            is SettingsEvent.DailyTimePicked -> {
                preferences.setDailyNotificationTime(event.time)
                viewModelScope.launch { scheduler.moveDaily() }
            }
            SettingsEvent.Resumed -> allowed.value = notifier.allowed
        }
    }

    private fun toggle(kind: NotificationKind, enabled: Boolean) {
        if (enabled && !notifier.allowed) {
            asked = kind
            channel.trySend(SettingsEffect.AskForNotificationPermission)
        } else {
            set(kind, enabled)
        }
    }

    private fun answered(granted: Boolean) {
        allowed.value = notifier.allowed
        refused.value = !granted
        if (granted) asked?.let { set(it, true) }
        asked = null
    }

    private fun set(kind: NotificationKind, enabled: Boolean) {
        when (kind) {
            NotificationKind.ALERTS -> preferences.setAlertNotifications(enabled)
            NotificationKind.RAIN -> preferences.setRainNotifications(enabled)
            NotificationKind.DAILY -> preferences.setDailyNotification(enabled)
        }
        viewModelScope.launch { scheduler.sync() }
    }
}
