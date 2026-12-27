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

    /**
     * Whether [place] is in a box around a part of the United States; so is much of Canada's edge.
     */
    fun maybeUnitedStates(place: Place) = STATES.any { (latitudes, longitudes) ->
        place.latitude in latitudes && place.longitude in longitudes
    }

    /** The mainland, Alaska, Hawaii, Puerto Rico and the Virgin Islands, Guam and the Marianas. */
    private val STATES =
        listOf(
            24.4..49.4 to -125.0..-66.9,
            51.0..71.5 to -180.0..-129.9,
            18.8..22.3 to -160.3..-154.7,
            17.6..18.6 to -67.3..-64.5,
            13.2..20.6 to 144.6..146.1,
        )
}
