// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.fakes

import org.prauga.weather.core.model.Place
import org.prauga.weather.location.LocateCurrentPlace

class FakeLocateCurrentPlace(
    override var hasPermission: Boolean = false,
    var place: Place? = null,
) : LocateCurrentPlace {
    override suspend fun invoke(): Place? = place
}
