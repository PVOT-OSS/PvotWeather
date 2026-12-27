// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are the icons' geometry, as fractions of their size.

package org.prauga.weather.forecast

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.cos
import kotlin.math.sin
import org.prauga.weather.core.model.Condition

@Composable
fun ConditionIcon(
    condition: Condition?,
    isDay: Boolean?,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    val night = isDay == false
    Spacer(
        modifier.drawWithCache {
            val s = size.minDimension
            val stroke = Stroke(width = s * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val cloud = cloudOf(condition, s)
            val moon = if (night) moonOf(condition, s) else null
            onDrawBehind {
                when (condition) {
                    null,
                    Condition.CLEAR -> light(moon, Offset(s / 2, s / 2), s * 0.18f, color, stroke)
                    Condition.PARTLY_CLOUDY ->
                        cloud?.let {
                            clipPath(it, ClipOp.Difference) {
                                light(moon, Offset(s, s) * 0.36f, s * 0.13f, color, stroke)
                            }
                        }
                    Condition.FOG -> fogLines(s, color, stroke)
                    else -> precipitation(condition, s, color, stroke)
                }
                cloud?.let { drawPath(it, color, style = stroke) }
            }
        }
    )
}

private fun cloudOf(condition: Condition?, s: Float): Path? =
    when (condition) {
        null,
        Condition.CLEAR,
        Condition.FOG -> null
        Condition.PARTLY_CLOUDY -> cloud(s * 0.24f, s * 0.42f, s * 0.68f)
        Condition.CLOUDY -> cloud(s * 0.1f, s * 0.24f, s * 0.8f)
        else -> cloud(s * 0.12f, s * 0.08f, s * 0.76f)
    }

private fun moonOf(condition: Condition?, s: Float): Path? =
    when (condition) {
        null,
        Condition.CLEAR -> moon(Offset(s / 2, s / 2), s * 0.26f)
        Condition.PARTLY_CLOUDY -> moon(Offset(s * 0.36f, s * 0.36f), s * 0.2f)
        else -> null
    }

/** The [moon], or the sun when there is none. */
private fun DrawScope.light(moon: Path?, sun: Offset, r: Float, color: Color, stroke: Stroke) {
    if (moon != null) drawPath(moon, color, style = stroke) else sun(sun, r, color, stroke)
}

private fun DrawScope.fogLines(s: Float, color: Color, stroke: Stroke) {
    listOf(0.3f to 0.75f, 0.45f to 0.6f, 0.6f to 0.8f, 0.75f to 0.5f).forEachIndexed { i, (y, len)
        ->
        val x0 = s * (if (i % 2 == 0) 0.12f else 0.22f)
        drawLine(
            color,
            Offset(x0, s * y),
            Offset(x0 + s * len * 0.85f, s * y),
            stroke.width,
            StrokeCap.Round,
        )
    }
}

private class Drops(val xs: List<Float>, val y: Float, val length: Float)

private fun dropsOf(condition: Condition): Drops? =
    when (condition) {
        Condition.DRIZZLE -> Drops(listOf(0.34f, 0.52f, 0.7f), 0.66f, 0.08f)
        Condition.RAIN_SHOWERS,
        Condition.RAIN -> Drops(listOf(0.38f, 0.56f, 0.74f), 0.64f, 0.16f)
        Condition.HEAVY_RAIN -> Drops(listOf(0.32f, 0.5f, 0.68f, 0.86f), 0.62f, 0.24f)
        Condition.SLEET -> Drops(listOf(0.4f), 0.64f, 0.16f)
        else -> null
    }

private fun flakesOf(condition: Condition): List<Offset> =
    when (condition) {
        Condition.SLEET -> listOf(Offset(0.62f, 0.72f))
        Condition.SNOW_SHOWERS,
        Condition.SNOW -> listOf(Offset(0.36f, 0.7f), Offset(0.56f, 0.82f), Offset(0.72f, 0.68f))
        Condition.HEAVY_SNOW ->
            listOf(
                Offset(0.3f, 0.68f),
                Offset(0.48f, 0.8f),
                Offset(0.64f, 0.68f),
                Offset(0.8f, 0.8f),
                Offset(0.4f, 0.92f),
            )
        else -> emptyList()
    }

private fun DrawScope.precipitation(condition: Condition, s: Float, color: Color, stroke: Stroke) {
    dropsOf(condition)?.let { drops ->
        drops.xs.forEach { x ->
            drawLine(
                color,
                Offset(s * x, s * drops.y),
                Offset(s * (x - 0.05f), s * (drops.y + drops.length)),
                stroke.width,
                StrokeCap.Round,
            )
        }
    }
    flakesOf(condition).forEach { drawCircle(color, s * 0.045f, it * s) }
    if (condition == Condition.THUNDERSTORM) {
        val bolt =
            Path().apply {
                moveTo(s * 0.56f, s * 0.6f)
                lineTo(s * 0.44f, s * 0.78f)
                lineTo(s * 0.58f, s * 0.78f)
                lineTo(s * 0.46f, s * 0.96f)
            }
        drawPath(bolt, color, style = stroke)
    }
}

private fun cloud(left: Float, top: Float, width: Float): Path {
    fun circle(cx: Float, cy: Float, r: Float) =
        Path().apply { addOval(Rect(Offset(left + cx * width, top + cy * width), r * width)) }
    val base =
        Path().apply {
            addRect(
                Rect(
                    left + 0.25f * width,
                    top + 0.3f * width,
                    left + 0.75f * width,
                    top + 0.59f * width,
                )
            )
        }
    return listOf(
            circle(0.25f, 0.37f, 0.22f),
            circle(0.5f, 0.25f, 0.25f),
            circle(0.75f, 0.37f, 0.22f),
        )
        .fold(base) { acc, p -> Path.combine(PathOperation.Union, acc, p) }
}

private fun DrawScope.sun(center: Offset, r: Float, color: Color, stroke: Stroke) {
    drawCircle(color, r, center, style = stroke)
    repeat(8) { i ->
        val a = Math.toRadians(i * 45.0)
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        drawLine(
            color,
            Offset(center.x + dx * r * 1.5f, center.y + dy * r * 1.5f),
            Offset(center.x + dx * r * 2.0f, center.y + dy * r * 2.0f),
            stroke.width,
            StrokeCap.Round,
        )
    }
}

private fun moon(center: Offset, r: Float): Path {
    val disc = Path().apply { addOval(Rect(center, r)) }
    val bite =
        Path().apply { addOval(Rect(Offset(center.x + r * 0.55f, center.y - r * 0.4f), r * 0.85f)) }
    return Path.combine(PathOperation.Difference, disc, bite)
}
