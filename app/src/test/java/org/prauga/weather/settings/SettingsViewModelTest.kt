// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit
import org.prauga.weather.fakes.FakeSharedPreferences
import org.prauga.weather.fakes.MainDispatcherRule

class SettingsViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val testSubject by lazy {
        mainDispatcher.track(SettingsViewModel(WeatherPreferences(FakeSharedPreferences())))
    }

    @Test
    fun pickedSettingsShow() = runTest {
        testSubject.onEvent(SettingsEvent.TemperatureUnitPicked(TemperatureUnit.FAHRENHEIT))
        testSubject.onEvent(SettingsEvent.WindUnitPicked(WindUnit.KNOTS))
        testSubject.onEvent(SettingsEvent.IndependentSourcesChanged(true))
        val expected =
            SettingsUiState(
                Units(TemperatureUnit.FAHRENHEIT, WindUnit.KNOTS),
                independentSources = true,
            )
        testSubject.state.first { it == expected }
    }
}
