// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.prauga.pvot.designsystem.motion.PvotPageTransitions
import kotlinx.serialization.Serializable
import org.prauga.weather.about.AboutScreen
import org.prauga.weather.air.AirQualityScreen
import org.prauga.weather.compare.CompareScreen
import org.prauga.weather.forecast.ForecastScreen
import org.prauga.weather.forecast.MenuItem
import org.prauga.weather.places.PlacesScreen
import org.prauga.weather.settings.LocalUnits
import org.prauga.weather.settings.SettingsScreen
import org.prauga.weather.settings.SettingsViewModel

@Serializable data object ForecastKey : NavKey

@Serializable data object PlacesKey : NavKey

@Serializable data object SettingsKey : NavKey

@Serializable data object AboutKey : NavKey

@Serializable data object CompareKey : NavKey

@Serializable data object AirQualityKey : NavKey

private val TWO_PANE_WIDTH = 840.dp
private val PLACES_PANE_WIDTH = 360.dp

@Composable
fun WeatherNavigation(settings: SettingsViewModel = hiltViewModel()) {
    val backStack = rememberNavBackStack(ForecastKey)
    val state by settings.state.collectAsStateWithLifecycle()
    // A second tap while the page slides in would open it twice.
    val open: (NavKey) -> Unit = { if (backStack.last() != it) backStack.add(it) }
    // The forecast stays: an empty back stack has nothing to show.
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    CompositionLocalProvider(LocalUnits provides state.units) {
        NavDisplay(
            backStack = backStack,
            onBack = back,
            transitionSpec = { PvotPageTransitions.push() },
            popTransitionSpec = { PvotPageTransitions.pop() },
            predictivePopTransitionSpec = { PvotPageTransitions.pop() },
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
            entryProvider =
                entryProvider {
                    entry<ForecastKey> { ForecastEntry(open) }
                    entry<PlacesKey> { PlacesScreen(back) }
                    entry<AirQualityKey> { AirQualityScreen(back) }
                    entry<CompareKey> { CompareScreen(back) }
                    entry<SettingsKey> { SettingsScreen(back) }
                    entry<AboutKey> { AboutScreen(back) }
                    debugScreens(back)
                },
        )
    }
}

/** The forecast, with Places beside it when the window has the room. */
@Composable
private fun ForecastEntry(open: (NavKey) -> Unit) {
    val menu =
        listOf(
            MenuItem(R.string.compare) { open(CompareKey) },
            MenuItem(R.string.settings) { open(SettingsKey) },
            MenuItem(R.string.about) { open(AboutKey) },
        ) + debugMenu(open)
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    if (width >= TWO_PANE_WIDTH) {
        Row(Modifier.fillMaxSize()) {
            PlacesScreen(onBack = null, Modifier.width(PLACES_PANE_WIDTH))
            ForecastScreen(menu, null, { open(AirQualityKey) }, Modifier.weight(1f))
        }
    } else {
        ForecastScreen(menu, { open(PlacesKey) }, { open(AirQualityKey) })
    }
}
