// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.location

import org.prauga.weather.core.model.Place

/** Finds where the device is and saves it as the current-location place. */
interface LocateCurrentPlace {
    val hasPermission: Boolean

    /** The saved place, or null when the location can't be found. */
    suspend operator fun invoke(): Place?
}
