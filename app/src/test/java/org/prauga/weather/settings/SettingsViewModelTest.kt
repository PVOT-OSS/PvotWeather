// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.DistanceUnit
import org.prauga.weather.core.model.PrecipitationUnit
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit
import org.prauga.weather.fakes.FakeNotificationScheduler
import org.prauga.weather.fakes.FakeSharedPreferences
import org.prauga.weather.fakes.FakeWeatherNotifier
import org.prauga.weather.fakes.MainDispatcherRule

class SettingsViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val preferences = WeatherPreferences(FakeSharedPreferences())
    private val notifier = FakeWeatherNotifier()
    private val scheduler = FakeNotificationScheduler()
    private val testSubject by lazy {
        mainDispatcher.track(
            SettingsViewModel(preferences, UnitsSource(preferences), notifier, scheduler)
        )
    }

    @Test
    fun pickedSettingsShow() = runTest {
        testSubject.onEvent(SettingsEvent.TemperatureUnitPicked(TemperatureUnit.FAHRENHEIT))
        testSubject.onEvent(SettingsEvent.WindUnitPicked(WindUnit.KNOTS))
        testSubject.onEvent(SettingsEvent.PrecipitationUnitPicked(PrecipitationUnit.MILLIMETRES))
        testSubject.onEvent(SettingsEvent.DistanceUnitPicked(DistanceUnit.KILOMETRES))
        testSubject.onEvent(SettingsEvent.IndependentSourcesChanged(true))
        val units =
            Units(
                TemperatureUnit.FAHRENHEIT,
                WindUnit.KNOTS,
                PrecipitationUnit.MILLIMETRES,
                DistanceUnit.KILOMETRES,
            )
        testSubject.state.first { it.units == units && it.independentSources }
    }

    @Test
    fun unpickedUnitsFollowTheTemperature() = runTest {
        testSubject.onEvent(SettingsEvent.TemperatureUnitPicked(TemperatureUnit.FAHRENHEIT))
        testSubject.state.first {
            it.units.precipitation == PrecipitationUnit.INCHES &&
                it.units.distance == DistanceUnit.MILES
        }
    }

    @Test
    fun anAllowedNotificationTurnsOnAndStartsTheChecks() = runTest {
        testSubject.onEvent(SettingsEvent.NotificationToggled(NotificationKind.RAIN, true))
        testSubject.state.first { it.notifications.enabled == setOf(NotificationKind.RAIN) }
        assertEquals(1, scheduler.syncs)
    }

    @Test
    fun aNotificationWaitsForThePermission() = runTest {
        notifier.allowed = false
        testSubject.onEvent(SettingsEvent.NotificationToggled(NotificationKind.ALERTS, true))
        assertEquals(SettingsEffect.AskForNotificationPermission, testSubject.effects.first())
        assertEquals(false, preferences.alertNotifications.first())
        assertEquals(false, testSubject.state.first().notifications.blocked)
        notifier.allowed = true
        testSubject.onEvent(SettingsEvent.NotificationPermissionAnswered(granted = true))
        testSubject.state.first { it.notifications.enabled == setOf(NotificationKind.ALERTS) }
    }

    @Test
    fun aRefusedPermissionLeavesItOffAndSaysSo() = runTest {
        notifier.allowed = false
        testSubject.onEvent(SettingsEvent.NotificationToggled(NotificationKind.DAILY, true))
        testSubject.onEvent(SettingsEvent.NotificationPermissionAnswered(granted = false))
        val notifications = testSubject.state.first { it.notifications.blocked }.notifications
        assertEquals(emptySet<NotificationKind>(), notifications.enabled)
    }

    @Test
    fun aNewDailyTimeMovesTheForecast() = runTest {
        testSubject.onEvent(SettingsEvent.DailyTimePicked(LocalTime.of(6, 30)))
        testSubject.state.first { it.notifications.dailyTime == LocalTime.of(6, 30) }
        assertEquals(1, scheduler.moves)
    }
}
