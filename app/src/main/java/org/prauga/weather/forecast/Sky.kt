// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are where and how the sky is drawn.

package org.prauga.weather.forecast

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.sin

/** What moves in a sky; a [calm] one only drifts, with nothing falling fast through it. */
enum class Sky(val calm: Boolean) {
    SUN(calm = true),
    GLOW(calm = true),
    CLOUDS(calm = true),
    OVERCAST(calm = true),
    RAIN(calm = false),
    DOWNPOUR(calm = false),
    STORM(calm = false),
    SNOW(calm = false),
    FOG(calm = true),
    STARS(calm = true),
}

internal fun DrawScope.drawSky(sky: Sky, t: Float, alpha: Float, colors: SkyColors, path: Path) {
    if (alpha <= 0.001f) return
    when (sky) {
        Sky.SUN -> sun(t, alpha, colors.sun, path)
        Sky.GLOW -> glow(t, alpha, colors.sun)
        Sky.CLOUDS -> cloudDeck(t, alpha, colors, perLayer = 3, strength = 0.5f, cover = 0.5f)
        Sky.OVERCAST -> cloudDeck(t, alpha, colors, perLayer = 7, strength = 0.42f, cover = 0.75f)
        Sky.RAIN -> {
            rainClouds(t, alpha, colors.shade, strength = 0.28f)
            rainLayers(t, alpha, colors.light, intensity = 1f, lean = 7f)
        }
        Sky.DOWNPOUR -> {
            drawRect(colors.shade.copy(alpha = alpha * 0.15f))
            rainClouds(t, alpha, colors.shade, strength = 0.4f)
            rainLayers(t, alpha, colors.light, intensity = 2.2f, lean = 12f + 4f * sin(t * 0.4f))
        }
        Sky.STORM -> {
            drawRect(colors.shade.copy(alpha = alpha * 0.4f))
            rainClouds(t, alpha, colors.shade, strength = 0.55f)
            rainLayers(t, alpha, colors.light, intensity = 2.4f, lean = 14f + 6f * sin(t * 0.5f))
            lightning(t, alpha, colors.light, path)
        }
        Sky.SNOW -> snow(t, alpha, colors.ink)
        Sky.FOG -> fog(t, alpha, colors.ink)
        Sky.STARS -> stars(t, alpha, colors.light)
    }
}
