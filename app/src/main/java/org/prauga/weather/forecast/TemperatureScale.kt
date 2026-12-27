// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// The scale itself: each colour and the temperature it stands for.
@Suppress("MagicNumber")
private val TemperatureScale =
    listOf(
        -10.0 to Color(0xFF7AA7FF),
        5.0 to Color(0xFF6EC6E8),
        15.0 to Color(0xFFA8D98F),
        22.0 to Color(0xFFF5CD4B),
        30.0 to Color(0xFFF39A3B),
        38.0 to Color(0xFFE8533B),
    )

/** The colour of [celsius] on a cool-to-warm scale, held at its ends. */
internal fun temperatureColor(celsius: Double): Color {
    val held = celsius.coerceIn(TemperatureScale.first().first, TemperatureScale.last().first)
    val upper = TemperatureScale.indexOfFirst { it.first >= held }.coerceAtLeast(1)
    val (cooler, coolColor) = TemperatureScale[upper - 1]
    val (warmer, warmColor) = TemperatureScale[upper]
    return lerp(coolColor, warmColor, ((held - cooler) / (warmer - cooler)).toFloat())
}
