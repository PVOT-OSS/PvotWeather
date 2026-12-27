// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are where and how the sky is drawn.

package org.prauga.weather.forecast

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

internal fun DrawScope.rainLayers(
    t: Float,
    alpha: Float,
    light: Color,
    intensity: Float,
    lean: Float,
) {
    rain(
        t,
        alpha * 0.55f,
        light,
        count = (70 * intensity).toInt(),
        speed = 1.4f,
        length = 0.028f,
        lean = lean,
        width = 0.9f,
        salt = 0,
    )
    rain(
        t,
        alpha,
        light,
        count = (45 * intensity).toInt(),
        speed = 2.4f,
        length = 0.07f,
        lean = lean * 1.25f,
        width = 1.7f,
        salt = 500,
    )
}

internal fun DrawScope.rain(
    t: Float,
    alpha: Float,
    ink: Color,
    count: Int,
    speed: Float,
    length: Float,
    lean: Float,
    width: Float,
    salt: Int,
) {
    val w = size.width
    val h = size.height
    val angle = lean * TAU / 360f
    val tilt = tan(angle)
    val stroke = width * density
    for (k in 0 until count) {
        val i = k + salt
        val x0 = SkyMath.noise(i, 1) * w
        val y0 = SkyMath.noise(i, 2) * h
        val l = h * length * (0.7f + 0.6f * SkyMath.noise(i, 4))
        val y = ((y0 + t * h * speed * (0.85f + 0.4f * SkyMath.noise(i, 3))) % (h + l)) - l
        val x = ((x0 - (y - y0) * tilt) % w + w) % w
        val a = alpha * (0.3f + 0.35f * SkyMath.noise(i, 5))
        drawLine(
            ink.copy(alpha = a),
            Offset(x, y),
            Offset(x + sin(angle) * l, y - cos(angle) * l),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

internal fun DrawScope.lightning(t: Float, alpha: Float, light: Color, path: Path) {
    val flash = SkyMath.flash(t)
    if (flash <= 0f) return
    drawRect(light.copy(alpha = alpha * 0.45f * flash))
    if (flash < 0.5f) return
    val w = size.width
    val h = size.height
    val cycle = SkyMath.flashCycle(t)
    var x = w * (0.2f + 0.6f * SkyMath.noise(cycle, 11))
    var y = 0f
    path.reset()
    path.moveTo(x, y)
    val segments = 7
    for (s in 1..segments) {
        x += (SkyMath.noise(cycle * 31 + s, 12) - 0.5f) * w * 0.18f
        y += h * 0.55f / segments * (0.6f + 0.8f * SkyMath.noise(cycle * 31 + s, 13))
        path.lineTo(x, y)
    }
    val bolt = alpha * (flash - 0.5f) * 2f
    drawPath(
        path,
        light.copy(alpha = bolt * 0.35f),
        style = Stroke(width = 7f * density, cap = StrokeCap.Round),
    )
    drawPath(
        path,
        light.copy(alpha = bolt),
        style = Stroke(width = 2f * density, cap = StrokeCap.Round),
    )
}

internal fun DrawScope.snow(t: Float, alpha: Float, ink: Color) {
    val w = size.width
    val h = size.height
    for (i in 0 until 80) {
        val depth = SkyMath.noise(i, 4)
        val r = (1.2f + 2.4f * depth) * density
        val speed = (28f + 55f * depth) * density
        val y = ((SkyMath.noise(i, 2) * h + t * speed) % (h + 2 * r)) - r
        val sway = sin(t * (0.5f + 0.5f * SkyMath.noise(i, 6)) + SkyMath.noise(i, 7) * TAU)
        val x = ((SkyMath.noise(i, 1) * w + sway * 14f * density) % w + w) % w
        drawCircle(ink.copy(alpha = alpha * (0.45f + 0.5f * depth)), r, Offset(x, y))
    }
}
