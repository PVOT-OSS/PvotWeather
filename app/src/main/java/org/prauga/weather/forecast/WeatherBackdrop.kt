// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are the colours and drift of the painting.

package org.prauga.weather.forecast

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlin.math.cos
import kotlin.math.sin

private val SkyLight = Color.White
private val SkySun = Color(0xFFFFE9A8)
private val SkyShade = Color(0xFF1C2129)
private val SkyInkLight = Color(0xFF6F93B5)
private const val BLEND_MILLIS = 800

/** A calm sky's frame interval: 30 frames a second. */
private const val CALM_FRAME_NANOS = 33_000_000L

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
    val seconds = rememberSkyClock(running, backdrop.sky.calm)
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
    Canvas(modifier) {
        val t = seconds.floatValue
        val w = size.width
        val h = size.height
        fun blob(color: Color, x: Float, y: Float, radius: Float, strength: Float, phase: Float) {
            val dx = sin(t * 0.09f + phase) * 0.035f
            val dy = cos(t * 0.07f + phase * 1.3f) * 0.03f
            val r = radius * (1f + 0.04f * sin(t * 0.11f + phase))
            drawRect(
                Brush.radialGradient(
                    listOf(color.copy(alpha = alpha * strength), color.copy(alpha = 0f)),
                    center = Offset(w * (x + dx), h * (y + dy)),
                    radius = w * r,
                )
            )
        }
        // The palette painted over the whole canvas first, so the theme background never shows
        // through between the blobs as they drift.
        drawRect(
            Brush.verticalGradient(
                0f to first.copy(alpha = alpha),
                0.5f to second.copy(alpha = alpha),
                1f to third.copy(alpha = alpha),
            )
        )
        blob(third, 0.15f, 0.55f, 0.8f, 0.7f, 0f)
        blob(second, 0.85f, 0.2f, 0.85f, 0.85f, 2.1f)
        blob(first, 0.35f, 0.25f, 0.9f, 1f, 4.2f)
        fading?.let { drawSky(it, t, alpha * (1f - blend.value), colors, path) }
        drawSky(shown, t, alpha * blend.value, colors, path)
    }
}

/**
 * Elapsed seconds while [running], ticking every frame, or at [CALM_FRAME_NANOS] for a [calm] sky
 * whose slow drift needs no more, which spares the GPU most of its frames.
 */
@Composable
private fun rememberSkyClock(running: Boolean, calm: Boolean): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animatorsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animate = running && animatorsEnabled && lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        val base = seconds.floatValue
        val start = withFrameNanos { it }
        var shown = start
        while (true) {
            withFrameNanos {
                if (!calm || it - shown >= CALM_FRAME_NANOS) {
                    shown = it
                    seconds.floatValue = base + (it - start) / 1_000_000_000f
                }
            }
        }
    }
    return seconds
}
