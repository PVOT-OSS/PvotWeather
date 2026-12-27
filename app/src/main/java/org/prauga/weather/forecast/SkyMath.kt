// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("MagicNumber") // The numbers are where and how the sky is drawn.

package org.prauga.weather.forecast

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Every sky is a pure function of elapsed seconds, so frames read no state and allocate nothing.
 */
object SkyMath {
    const val FLASH_PERIOD = 4.2f
    const val METEOR_PERIOD = 9f
    private const val FLASH_SPAN = 0.18f
    private const val ECHO_DELAY = 0.22f
    private const val ECHO_SPAN = 0.3f
    private const val METEOR_SPAN = 0.9f

    fun noise(i: Int, salt: Int = 0): Float {
        val x = sin(i * 12.9898f + salt * 78.233f) * 43758.5453f
        return x - floor(x)
    }

    fun flashCycle(t: Float): Int = floor(t / FLASH_PERIOD).toInt()

    fun flash(t: Float): Float {
        val cycle = flashCycle(t)
        if (noise(cycle, 7) > 0.65f) return 0f
        val local = t - cycle * FLASH_PERIOD - noise(cycle, 8) * (FLASH_PERIOD - 0.8f)
        val strike = decay(local, FLASH_SPAN)
        val echo = decay(local - ECHO_DELAY, ECHO_SPAN) * 0.6f
        return maxOf(strike, echo)
    }

    fun meteorCycle(t: Float): Int = floor(t / METEOR_PERIOD).toInt()

    fun meteor(t: Float): Float {
        val cycle = meteorCycle(t)
        val local = t - cycle * METEOR_PERIOD - noise(cycle, 21) * (METEOR_PERIOD - 1.5f)
        return if (local in 0f..METEOR_SPAN) local / METEOR_SPAN else -1f
    }

    private fun decay(dt: Float, span: Float) = if (dt < 0f || dt > span) 0f else 1f - dt / span
}

internal const val TAU = (2 * PI).toFloat()
