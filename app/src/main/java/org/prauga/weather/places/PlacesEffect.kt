// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.places

sealed interface PlacesEffect {
    data object Close : PlacesEffect

    data object AskForLocationPermission : PlacesEffect
}
