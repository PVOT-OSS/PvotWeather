// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are the colours and drift of the painting.

package org.prauga.weather.forecast

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private val SkyLight = Color.White
private val SkySun = Color(0xFFFFE9A8)
private val SkyShade = Color(0xFF1C2129)
private val SkyInkLight = Color(0xFF6F93B5)
private const val BLEND_MILLIS = 800

/** How many times smaller than the screen the washes and clouds are painted. */
private const val SOFT_SCALE = 6f

/**
 * The sky behind the forecast, in two layers. The soft one, washes of colour and cloud, has no
 * detail to lose: it is painted small, a few times a second, and stretched, which costs the GPU a
 * fraction of painting it at full size. What falls or twinkles is drawn sharp over it.
 */
@Composable
fun WeatherBackdrop(
    backdrop: Backdrop,
    dark: Boolean,
    modifier: Modifier = Modifier,
    running: Boolean = true,
) {
    val first by animateColorAsState(backdrop.colors[0], tween(BLEND_MILLIS), label = "first")
    val second by animateColorAsState(backdrop.colors[1], tween(BLEND_MILLIS), label = "second")
    val third by
        animateColorAsState(
            backdrop.colors.getOrElse(2) { backdrop.colors[1] },
            tween(BLEND_MILLIS),
            label = "third",
        )
    val clock = rememberSkyClock(running, backdrop.sky.pace)
    var shown by remember { mutableStateOf(backdrop.sky) }
    var fading by remember { mutableStateOf<Sky?>(null) }
    val blend = remember { Animatable(1f) }
    LaunchedEffect(backdrop.sky) {
        if (backdrop.sky == shown) return@LaunchedEffect
        fading = shown
        shown = backdrop.sky
        blend.snapTo(0f)
        blend.animateTo(1f, tween(BLEND_MILLIS))
        fading = null
    }
    val path = remember { Path() }
    val alpha = if (dark) DARK_SKY_ALPHA else 1f
    val colors =
        remember(dark) {
            SkyColors(
                light = SkyLight,
                sun = SkySun,
                shade = SkyShade,
                ink = if (dark) SkyLight else SkyInkLight,
            )
        }
    Box(modifier) {
        Spacer(
            Modifier.paintedSmall {
                val t = clock.soft.floatValue
                palette(t, alpha, first, second, third)
                fading?.let { drawSoftSky(it, t, alpha * (1f - blend.value), colors, path) }
                drawSoftSky(shown, t, alpha * blend.value, colors, path)
            }
        )
        Spacer(
            Modifier.fillMaxSize().graphicsLayer().drawBehind {
                val t = clock.sharp.floatValue
                fading?.let { drawSharpSky(it, t, alpha * (1f - blend.value), colors, path) }
                drawSharpSky(shown, t, alpha * blend.value, colors, path)
            }
        )
    }
}

/** Fills the space with what [paint] draws, kept as a picture [SOFT_SCALE] times smaller. */
private fun Modifier.paintedSmall(paint: DrawScope.() -> Unit): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val small =
            measurable.measure(
                Constraints.fixed(
                    ceil(width / SOFT_SCALE).toInt(),
                    ceil(height / SOFT_SCALE).toInt(),
                )
            )
        layout(width, height) {
            small.placeWithLayer(0, 0) {
                scaleX = SOFT_SCALE
                scaleY = SOFT_SCALE
                transformOrigin = TransformOrigin(0f, 0f)
                compositingStrategy = CompositingStrategy.Offscreen
            }
        }
    }
    .drawBehind {
        // Painted in full-size coordinates, so nothing in the painting knows it is small.
        scale(1f / SOFT_SCALE, pivot = Offset.Zero) {
            val right = size.width - size.width * SOFT_SCALE
            val bottom = size.height - size.height * SOFT_SCALE
            inset(0f, 0f, right, bottom) { paint() }
        }
    }

private fun DrawScope.palette(t: Float, alpha: Float, first: Color, second: Color, third: Color) {
    // The palette painted over the whole canvas first, so the theme background never shows
    // through between the blobs as they drift.
    softRect(
        Brush.verticalGradient(
            0f to first.copy(alpha = alpha),
            0.5f to second.copy(alpha = alpha),
            1f to third.copy(alpha = alpha),
        )
    )
    blob(t, third, alpha * 0.7f, Offset(0.15f, 0.55f), 0.8f, 0f)
    blob(t, second, alpha * 0.85f, Offset(0.85f, 0.2f), 0.85f, 2.1f)
    blob(t, first, alpha, Offset(0.35f, 0.25f), 0.9f, 4.2f)
}

/** A wash of [color] drifting around [at]; place and [radius] are fractions of the sky. */
private fun DrawScope.blob(
    t: Float,
    color: Color,
    alpha: Float,
    at: Offset,
    radius: Float,
    phase: Float,
) {
    val dx = sin(t * 0.09f + phase) * 0.035f
    val dy = cos(t * 0.07f + phase * 1.3f) * 0.03f
    val r = radius * (1f + 0.04f * sin(t * 0.11f + phase))
    softRect(
        Brush.radialGradient(
            listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            center = Offset(size.width * (at.x + dx), size.height * (at.y + dy)),
            radius = size.width * r,
        )
    )
}
