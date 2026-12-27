// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

/** Redraws the home screen widgets from the cached forecast. */
fun interface WidgetUpdater {
    suspend fun update()
}
