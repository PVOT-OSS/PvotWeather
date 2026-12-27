// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

sealed interface WidgetSettingsEvent {
    /** [placeId] is null to follow the app. */
    data class PlacePicked(val placeId: Long?) : WidgetSettingsEvent

    data class OpacityPicked(val opacity: Int) : WidgetSettingsEvent
}
