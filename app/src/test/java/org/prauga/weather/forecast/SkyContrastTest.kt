// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Everything written on a sky, or on a card over it, stays readable by WCAG 2's measure. */
class SkyContrastTest {
    @Test
    fun textInCardsReadsOnEverySky() = everySky { sky, ink ->
        val card = skyCard(ink).compositeOver(sky)
        listOf(
                "text" to ink,
                "secondary text" to ink.copy(alpha = ON_SKY_MUTED).compositeOver(card),
                "rain" to rainOn(ink),
            )
            .map { (name, color) -> name to contrast(color, card) }
    }

    @Test
    fun textStraightOnTheSkyReads() = everySky { sky, ink ->
        // The place, the temperature and the summary, all large.
        listOf("large text" to contrast(ink, sky) * NORMAL_TEXT / LARGE_TEXT)
    }

    private fun everySky(measure: (sky: Color, ink: Color) -> List<Pair<String, Float>>) {
        for (backdrop in Backdrop.entries) for (dark in listOf(false, true)) {
            val theme = if (dark) Color.Black else Color.White
            val alpha = if (dark) DARK_SKY_ALPHA else 1f
            val middle = lerp(backdrop.colors[0], backdrop.colors[1], 0.5f)
            val sky = middle.copy(alpha = alpha).compositeOver(theme)
            measure(sky, backdrop.onSky(theme, dark)).forEach { (name, contrast) ->
                assertTrue("$name on $backdrop, dark=$dark: $contrast", contrast >= NORMAL_TEXT)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        const val NORMAL_TEXT = 4.5f
        const val LARGE_TEXT = 3f
    }
}
