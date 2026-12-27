// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.prauga.weather.forecast.BackdropPreviewScreen
import org.prauga.weather.forecast.MenuItem

@Serializable internal data object BackdropPreviewKey : NavKey

internal fun debugMenu(open: (NavKey) -> Unit): List<MenuItem> =
    listOf(MenuItem(R.string.backdrops) { open(BackdropPreviewKey) })

internal fun EntryProviderScope<NavKey>.debugScreens(onBack: () -> Unit) {
    entry<BackdropPreviewKey> { BackdropPreviewScreen(onBack) }
}
