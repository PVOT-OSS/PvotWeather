// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.data

import org.prauga.weather.core.model.Place

// The areas the providers publish these products for, in degrees.
@Suppress("MagicNumber")
object Coverage {
    fun hasOcean(place: Place) = place.latitude in 54.0..82.0 && place.longitude in -10.0..40.0

    fun hasNowcast(place: Place) = place.latitude in 54.5..71.5 && place.longitude in 4.0..31.6

    fun hasAlerts(place: Place) = place.latitude in 57.5..81.0 && place.longitude in 4.0..31.6
}
