// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.material3.CardColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotCardDefaults
import org.prauga.weather.theme.WeatherColorsDefaults

/** How far text inside a card sits from its edge; text straight on the sky starts there too. */
internal val CardInset = 16.dp

/** Opacity of hairlines and tracks drawn in the sky's ink. */
internal const val HAIRLINE_ALPHA = 0.15f

/** Opacity of secondary text drawn straight on the sky, against the sky's own text colour. */
internal const val ON_SKY_MUTED = 0.85f

/** The colour of rain on a sky whose text is in [ink]. */
internal fun rainOn(ink: Color): Color =
    if (ink == Color.White) WeatherColorsDefaults.Colors.rainOnDark
    else WeatherColorsDefaults.Colors.rainOnLight

/** The fill of cards on a sky whose text is in [ink]. */
internal fun skyCard(ink: Color): Color =
    if (ink == Color.White) SkyCardUnderLightInk else SkyCardUnderDarkInk

/** Card fill over a sky drawn in white ink: the sky, a shade darker. */
private val SkyCardUnderLightInk = Color.Black.copy(alpha = 0.2f)

/** Card fill over a sky drawn in dark ink: the sky, a shade lighter. */
private val SkyCardUnderDarkInk = Color.White.copy(alpha = 0.3f)

/** The fill [skyCardColors] gives cards, or null off the sky. */
@Suppress("CompositionLocalAllowlist") // Every card on the sky needs it, however deep.
private val LocalSkyCard = staticCompositionLocalOf<Color?> { null }

/**
 * Draws [content] straight on the sky in [ink]: text in [ink], secondary text in a muted [ink], and
 * cards as a translucent shade of the sky rather than the theme's surface. Null [ink] leaves the
 * theme as it is.
 */
@Composable
internal fun OnSky(ink: Color?, content: @Composable () -> Unit) {
    if (ink == null) {
        content()
        return
    }
    MaterialTheme(
        colorScheme =
            MaterialTheme.colorScheme.copy(onSurfaceVariant = ink.copy(alpha = ON_SKY_MUTED)),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalSkyCard provides skyCard(ink),
            content = content,
        )
    }
}

@Composable
internal fun skyCardColors(): CardColors =
    LocalSkyCard.current?.let { PvotCardDefaults.colors(containerColor = it) }
        ?: PvotCardDefaults.colors()
