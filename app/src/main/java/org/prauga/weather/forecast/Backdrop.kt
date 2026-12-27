// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import org.prauga.weather.core.model.Condition

/** The skies behind the forecast. The numbers are their colours. */
@Suppress("MagicNumber")
enum class Backdrop(val colors: List<Color>, val sky: Sky) {
    CLEAR(listOf(Color(0xFF3A8DDE), Color(0xFFC6E6FF)), Sky.SUN),
    PARTLY_CLOUDY(listOf(Color(0xFF7FB8EA), Color(0xFFC9CFD6)), Sky.CLOUDS),
    CLOUDY(listOf(Color(0xFFD7D7D7), Color(0xFF808080)), Sky.OVERCAST),
    LIGHT_RAIN(listOf(Color(0xFF8E9DAC), Color(0xFF5B6A7A)), Sky.RAIN),
    HEAVY_RAIN(listOf(Color(0xFF4A5868), Color(0xFF222B36)), Sky.DOWNPOUR),
    THUNDERSTORM(listOf(Color(0xFF2A3240), Color(0xFF07090E)), Sky.STORM),
    SNOW(listOf(Color(0xFFFFFFFF), Color(0xFFD8EFFF)), Sky.SNOW),
    FOG(listOf(Color(0xFFE0E0E0), Color(0xFFB0B0B0)), Sky.FOG),
    SUNRISE_SUNSET(listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88), Color(0xFFC64DFF)), Sky.GLOW),
    NIGHT_CLOUDY(listOf(Color(0xFF3B4352), Color(0xFF1C2028)), Sky.OVERCAST),
    NIGHT(listOf(Color(0xFF1B2735), Color(0xFF090A0F)), Sky.STARS);

    companion object {
        private val GOLDEN_HOUR: Duration = Duration.ofMinutes(45)

        fun of(
            condition: Condition?,
            isDay: Boolean?,
            now: Instant,
            sunrise: Instant?,
            sunset: Instant?,
        ): Backdrop {
            val dry =
                condition == null ||
                    condition == Condition.CLEAR ||
                    condition == Condition.PARTLY_CLOUDY
            val nearSunEvent =
                listOfNotNull(sunrise, sunset).any {
                    abs(Duration.between(it, now).toMinutes()) <= GOLDEN_HOUR.toMinutes()
                }
            return when {
                dry && nearSunEvent -> SUNRISE_SUNSET
                dry && isDay == false -> NIGHT
                else -> under(condition, night = isDay == false)
            }
        }

        private fun under(condition: Condition?, night: Boolean): Backdrop =
            when (condition) {
                null,
                Condition.CLEAR -> CLEAR
                Condition.PARTLY_CLOUDY -> PARTLY_CLOUDY
                Condition.CLOUDY -> if (night) NIGHT_CLOUDY else CLOUDY
                Condition.FOG -> FOG
                Condition.DRIZZLE,
                Condition.RAIN_SHOWERS,
                Condition.RAIN,
                Condition.SLEET -> LIGHT_RAIN
                Condition.HEAVY_RAIN -> HEAVY_RAIN
                Condition.SNOW_SHOWERS,
                Condition.SNOW,
                Condition.HEAVY_SNOW -> SNOW
                Condition.THUNDERSTORM -> THUNDERSTORM
            }
    }
}

/** How much of the sky the dark theme lets through; the rest is the theme background. */
internal const val DARK_SKY_ALPHA = 0.8f

/** Text and icons drawn straight on a light sky. */
@Suppress("MagicNumber") // A colour.
private val SkyInkDark = Color(0xFF1A1C1E)

/** The luminance that contrasts equally with black and with white (WCAG 2). */
private const val MID_LUMINANCE = 0.18f

/** The stray light WCAG 2 adds to both sides of a contrast ratio. */
private const val FLARE = 0.05f

/**
 * Whether the top of this sky, drawn by [WeatherBackdrop] over [background], is light enough that
 * dark status-bar icons read better on it than light ones.
 *
 * Approximates what the canvas paints under the status bar: the first colour, washed over the top
 * and lifted by the first blob, dimmed in the dark theme like the canvas dims it.
 */
fun Backdrop.isLight(background: Color, dark: Boolean): Boolean =
    top(background, dark).luminance() > MID_LUMINANCE

/** The colour the canvas paints at the top of this sky, under the status bar. */
fun Backdrop.top(background: Color, dark: Boolean): Color =
    colors[0].copy(alpha = if (dark) DARK_SKY_ALPHA else 1f).compositeOver(background)

/**
 * The colour for text and icons drawn straight on this sky: white or near-black, whichever
 * contrasts more with the sky's middle, where the place, temperature and hourly strip sit.
 */
fun Backdrop.onSky(background: Color, dark: Boolean): Color {
    val alpha = if (dark) DARK_SKY_ALPHA else 1f
    val middle = lerp(colors[0], colors[1], 0.5f).copy(alpha = alpha).compositeOver(background)
    val sky = middle.luminance()
    val onWhite = (1f + FLARE) / (sky + FLARE)
    val onInk = (sky + FLARE) / (SkyInkDark.luminance() + FLARE)
    return if (onWhite >= onInk) Color.White else SkyInkDark
}
