// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

sealed interface ForecastEvent {
    /** The forecast came on screen, or another place's took its place. */
    data object Shown : ForecastEvent

    data object RefreshRequested : ForecastEvent
}
