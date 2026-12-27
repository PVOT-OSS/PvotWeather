// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToInt
import org.prauga.weather.R
import org.prauga.weather.core.data.Extras
import org.prauga.weather.core.model.HourPoint

private const val THUNDER_HOURS = 12

/** Thunder chance, in percent, from which the thunder tile shows. */
private const val THUNDER_LIKELY = 10.0

/** Fog cover, in percent, from which the fog tile shows. */
private const val FOG_PRESENT = 20.0

/** Fresh snow, in centimetres, that doesn't round to nothing. */
private const val SNOW_WORTH_SAYING = 0.05

internal fun precipitationTile(hours: List<HourPoint>): TileContent? {
    val amounts = hours.mapNotNull { it.precipitation?.value }
    if (amounts.isEmpty()) return null
    val total = amounts.sum()
    return { modifier ->
        Tile(
            stringResource(R.string.precipitation),
            rainText(total),
            modifier,
            caption = stringResource(R.string.precipitation_next_24),
            icon = R.drawable.ic_w_umbrella,
        )
    }
}

internal fun thunderTile(hours: List<HourPoint>): TileContent? =
    hours
        .take(THUNDER_HOURS)
        .mapNotNull { it.thunderProbability?.value }
        .maxOrNull()
        ?.takeIf { it >= THUNDER_LIKELY }
        ?.let { thunder ->
            { modifier ->
                Tile(
                    stringResource(R.string.thunder),
                    stringResource(R.string.percent, thunder.roundToInt()),
                    modifier,
                    caption = stringResource(R.string.thunder_possible),
                    icon = R.drawable.ic_w_storm,
                )
            }
        }

internal fun fogTile(current: HourPoint): TileContent? =
    current.fog
        ?.value
        ?.takeIf { it >= FOG_PRESENT }
        ?.let { fog ->
            { modifier ->
                Tile(
                    stringResource(R.string.fog),
                    stringResource(R.string.percent, fog.roundToInt()),
                    modifier,
                    caption = stringResource(R.string.fog_present),
                    icon = R.drawable.ic_w_fog,
                )
            }
        }

internal fun snowTile(current: HourPoint, hours: List<HourPoint>): TileContent? {
    val depth = current.snowDepth?.value ?: 0.0
    val falling = hours.sumOf { it.snowfall?.value ?: 0.0 }
    if (depth <= 0 && falling < SNOW_WORTH_SAYING) return null
    return { modifier ->
        Tile(
            stringResource(R.string.snow),
            snowDepthText(depth),
            modifier,
            caption =
                if (falling >= SNOW_WORTH_SAYING) {
                    stringResource(R.string.snow_falling, snowfall(falling), snowUnit())
                } else {
                    ""
                },
            icon = R.drawable.ic_w_snow,
        )
    }
}

internal fun pollenTile(extras: Extras): TileContent? =
    extras.airQuality
        ?.pollen
        ?.maxByOrNull { it.value }
        ?.takeIf { it.value >= 1 }
        ?.let { (worst, level) ->
            { modifier ->
                val grains = level.roundToInt()
                Tile(
                    stringResource(R.string.pollen),
                    stringResource(Levels.pollenName(worst)),
                    modifier,
                    caption = pluralStringResource(R.plurals.pollen_grains, grains, grains),
                    icon = R.drawable.ic_w_leaf,
                )
            }
        }
