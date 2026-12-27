// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.prauga.weather.forecast.MenuItem

@Suppress("UnusedParameter") // The debug build adds its own items here.
internal fun debugMenu(open: (NavKey) -> Unit): List<MenuItem> = emptyList()

@Suppress("UnusedParameter", "UnusedReceiverParameter") // The debug build adds its screens here.
internal fun EntryProviderScope<NavKey>.debugScreens(onBack: () -> Unit) = Unit
