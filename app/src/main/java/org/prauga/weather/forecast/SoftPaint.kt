// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Paint without dithering. The noise that hides banding at full size becomes a mesh once the small
 * soft layer is stretched. Only the main thread draws the sky, one shape at a time.
 */
private val softPaint by lazy { Paint().apply { asFrameworkPaint().isDither = false } }

private fun DrawScope.softPaint(brush: Brush): Paint = softPaint.also {
    brush.applyTo(size, it, alpha = 1f)
}

internal fun DrawScope.softRect(brush: Brush) =
    drawContext.canvas.drawRect(Rect(Offset.Zero, size), softPaint(brush))

internal fun DrawScope.softCircle(brush: Brush, radius: Float, center: Offset) =
    drawContext.canvas.drawCircle(center, radius, softPaint(brush))

internal fun DrawScope.softPath(path: Path, brush: Brush) =
    drawContext.canvas.drawPath(path, softPaint(brush))
