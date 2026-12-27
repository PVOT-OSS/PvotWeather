// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

/** How one widget is set up: [placeId] is null when it follows the place picked in the app. */
data class WidgetSettings(val placeId: Long? = null, val opacity: Int = OPAQUE) {
    companion object {
        const val OPAQUE = 100
    }
}
