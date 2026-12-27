// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are where and how the sky is drawn.

package org.prauga.weather.forecast

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.pow
import kotlin.math.sin

internal fun DrawScope.puff(color: Color, x: Float, y: Float, radius: Float, alpha: Float) {
    if (alpha <= 0f) return
    drawCircle(
        Brush.radialGradient(
            listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            center = Offset(x, y),
            radius = radius,
        ),
        radius = radius,
        center = Offset(x, y),
    )
}

internal fun DrawScope.clouds(
    t: Float,
    alpha: Float,
    color: Color,
    count: Int,
    scale: Float,
    strength: Float,
    band: Float,
) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val r = w * scale * (0.8f + 0.5f * SkyMath.noise(i, 10))
        val speed = w * (0.012f + 0.014f * SkyMath.noise(i, 11))
        val x = ((SkyMath.noise(i, 12) * w + t * speed) % (w + 3 * r)) - 1.5f * r
        val y = h * (0.06f + band * SkyMath.noise(i, 13)) + sin(t * 0.3f + i * 2.1f) * r * 0.06f
        val a = alpha * strength * (0.7f + 0.3f * SkyMath.noise(i, 14))
        puff(color, x, y, r, a)
        puff(color, x + r * 0.75f, y - r * 0.25f, r * 0.8f, a)
        puff(color, x - r * 0.7f, y - r * 0.1f, r * 0.7f, a * 0.9f)
    }
}

internal fun DrawScope.rainClouds(t: Float, alpha: Float, shade: Color, strength: Float) {
    clouds(t, alpha, shade, count = 7, scale = 0.24f, strength = strength, band = 0.22f)
}

/** How much wider than tall a wisp is, by layer from far to near. */
private val DeckStretch = floatArrayOf(4.2f, 3.2f, 2.4f)

/** A wisp's height, as a fraction of the sky's, by layer from far to near. */
private val DeckSize = floatArrayOf(0.05f, 0.075f, 0.1f)

/** How fast a layer drifts, in sky widths a second, from far to near. */
private val DeckSpeed = floatArrayOf(0.006f, 0.012f, 0.022f)

/**
 * A deck of cloud in three layers, [perLayer] wisps each: far wisps long, thin, faint and slow,
 * near ones rounder, stronger and faster, so the sky drifts with some depth. Each wisp is a lit
 * body over a darker underside, thickest near the top of the sky and thinning out by [cover] of its
 * height.
 */
internal fun DrawScope.cloudDeck(
    t: Float,
    alpha: Float,
    colors: SkyColors,
    perLayer: Int,
    strength: Float,
    cover: Float,
) {
    val w = size.width
    val h = size.height
    for (layer in 0 until 3) {
        val depth = (layer + 1) / 3f
        for (i in 0 until perLayer) {
            val id = layer * 29 + i
            val r = h * DeckSize[layer] * (0.75f + 0.5f * SkyMath.noise(id, 40))
            val stretch = DeckStretch[layer] * (0.8f + 0.4f * SkyMath.noise(id, 41))
            val speed = w * DeckSpeed[layer] * (0.8f + 0.4f * SkyMath.noise(id, 42))
            val span = w + 2 * stretch * r
            val x = (SkyMath.noise(id, 43) * span + t * speed) % span - stretch * r
            val y =
                h * cover * SkyMath.noise(id, 44).pow(1.4f) + sin(t * 0.15f + id * 1.9f) * r * 0.08f
            val a =
                alpha * strength * (0.45f + 0.55f * depth) * (0.6f + 0.4f * SkyMath.noise(id, 45))
            val breathe = 1f + 0.07f * sin(t * 0.3f + id * 2.3f)
            wisp(colors.shade, x, y + r * 0.35f, r * breathe, stretch, a * 0.5f, core = 0.25f)
            wisp(colors.light, x, y, r * 0.85f * breathe, stretch, a * 0.72f, core = 0.3f)
        }
    }
}

/**
 * A soft puff [stretch] times wider than tall: solid out to [core] of its radius, then fading to
 * nothing at its edge.
 */
internal fun DrawScope.wisp(
    color: Color,
    x: Float,
    y: Float,
    radius: Float,
    stretch: Float,
    alpha: Float,
    core: Float,
) {
    if (alpha <= 0f) return
    val centre = Offset(x, y)
    withTransform({ scale(stretch, 1f, pivot = centre) }) {
        drawCircle(
            Brush.radialGradient(
                0f to color.copy(alpha = alpha),
                core to color.copy(alpha = alpha),
                1f to color.copy(alpha = 0f),
                center = centre,
                radius = radius,
            ),
            radius = radius,
            center = centre,
        )
    }
}

internal fun DrawScope.fog(t: Float, alpha: Float, ink: Color) {
    val w = size.width
    val h = size.height
    for (i in 0 until 5) {
        val r = h * 0.13f
        val direction = if (i % 2 == 0) 1f else -1f
        val speed = direction * (10f + 12f * SkyMath.noise(i, 8)) * density
        val span = w + 6 * r
        val x = (((SkyMath.noise(i, 9) * span + t * speed) % span) + span) % span - 3 * r
        val y = h * (0.1f + 0.15f * i)
        val a = alpha * (0.16f + 0.08f * sin(t * 0.25f + i * 1.3f))
        for (k in 0 until 4) puff(ink, x + k * r * 1.1f, y, r, a)
    }
}
