// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val NANOS_PER_MILLI = 1_000_000L

/** Clouds move a pixel or two in this time, so nobody sees the steps. */
private const val SOFT_FRAME_MILLIS = 66L

/** Seconds since the sky first showed, for its [soft] and its [sharp] layer. */
internal class SkyClock {
    val soft: MutableFloatState = mutableFloatStateOf(0f)
    val sharp: MutableFloatState = mutableFloatStateOf(0f)
}

/** How often a sky's sharp layer is drawn again, in milliseconds; null when it has none. */
@Suppress("MagicNumber") // The numbers are the paces.
enum class Pace(val frameMillis: Long?) {
    /** Only the soft layer moves. */
    DRIFTING(null),
    TWINKLING(33),

    /** 60 frames a second at 60 or 120 Hz and 45 at 90 Hz, so each frame shows for equally long. */
    FALLING(15),
}

/**
 * A clock that runs while [running], the screen is in front and animations are on. It sleeps
 * between frames, so a drifting sky doesn't keep the display and the main thread busy.
 */
@Composable
internal fun rememberSkyClock(running: Boolean, pace: Pace): SkyClock {
    val clock = remember { SkyClock() }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animatorsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val animate = running && animatorsEnabled && lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(animate, pace) {
        if (animate) clock.run(pace)
    }
    return clock
}

private suspend fun SkyClock.run(pace: Pace) {
    val base = maxOf(soft.floatValue, sharp.floatValue)
    val start = withFrameNanos { it }
    val sharpNanos = pace.frameMillis?.times(NANOS_PER_MILLI)
    var softAt = start
    var sharpAt = start
    while (true) {
        if (pace != Pace.FALLING) delay(pace.frameMillis ?: SOFT_FRAME_MILLIS)
        withFrameNanos { now ->
            val seconds = base + (now - start) / NANOS_PER_SECOND
            if (sharpNanos != null && now - sharpAt >= sharpNanos) {
                sharpAt = now
                sharp.floatValue = seconds
            }
            if (now - softAt >= SOFT_FRAME_MILLIS * NANOS_PER_MILLI) {
                softAt = now
                soft.floatValue = seconds
            }
        }
    }
}
