// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are where and how the sky is drawn.

package org.prauga.weather.forecast

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.sun(t: Float, alpha: Float, light: Color, path: Path) {
    val w = size.width
    val cx = w * 0.3f
    val cy = size.height * 0.2f
    val pulse = 0.5f + 0.5f * sin(t * 0.6f)
    puff(light, cx, cy, w * (0.26f + 0.03f * pulse), alpha * (0.5f + 0.15f * pulse))
    val rays = 7
    val length = w * 1.3f
    for (i in 0 until rays) {
        val angle = t * 0.06f + i * (TAU / rays) + SkyMath.noise(i, 3) * 0.6f
        val half = 0.05f + 0.05f * SkyMath.noise(i, 4)
        path.reset()
        path.moveTo(cx, cy)
        path.lineTo(cx + cos(angle - half) * length, cy + sin(angle - half) * length)
        path.lineTo(cx + cos(angle + half) * length, cy + sin(angle + half) * length)
        path.close()
        val shimmer = 0.6f + 0.4f * sin(t * 0.9f + i * 1.7f)
        softPath(
            path,
            Brush.radialGradient(
                listOf(light.copy(alpha = alpha * 0.16f * shimmer), light.copy(alpha = 0f)),
                center = Offset(cx, cy),
                radius = length * 0.75f,
            ),
        )
    }
}

internal fun DrawScope.glow(t: Float, alpha: Float, light: Color) {
    val w = size.width
    val h = size.height
    val pulse = 0.5f + 0.5f * sin(t * 0.5f)
    puff(light, w * 0.5f, h * 0.6f, w * (0.3f + 0.03f * pulse), alpha * (0.5f + 0.1f * pulse))
    for (i in 0 until 3) {
        val speed = h * (0.02f + 0.015f * SkyMath.noise(i, 5))
        val y = h - ((SkyMath.noise(i, 6) * h + t * speed) % h)
        val x = w * (0.2f + 0.6f * SkyMath.noise(i, 7)) + sin(t * 0.2f + i) * w * 0.08f
        puff(light, x, y, w * 0.35f, alpha * 0.16f)
    }
}

internal fun DrawScope.stars(t: Float, alpha: Float, light: Color) {
    val w = size.width
    val h = size.height
    for (i in 0 until 90) {
        val size = SkyMath.noise(i, 4)
        val r = (0.6f + 1.4f * size) * density
        val twinkle =
            0.35f +
                0.65f *
                    abs(sin(t * (0.6f + 1.4f * SkyMath.noise(i, 5)) + SkyMath.noise(i, 6) * TAU))
        val x = SkyMath.noise(i, 1) * w
        val y = SkyMath.noise(i, 2) * h * 0.7f
        drawCircle(light.copy(alpha = alpha * 0.9f * twinkle), r, Offset(x, y))
    }
    val progress = SkyMath.meteor(t)
    if (progress < 0f) return
    val cycle = SkyMath.meteorCycle(t)
    val start =
        Offset(w * (0.1f + 0.6f * SkyMath.noise(cycle, 22)), h * 0.1f * SkyMath.noise(cycle, 23))
    val travel = Offset(w * 0.45f, h * 0.3f)
    val head = start + travel * progress
    val tail = head - Offset(60f * density, 40f * density)
    drawLine(
        Brush.linearGradient(
            listOf(light.copy(alpha = 0f), light.copy(alpha = alpha * (1f - progress))),
            tail,
            head,
        ),
        tail,
        head,
        strokeWidth = 1.5f * density,
        cap = StrokeCap.Round,
    )
}
