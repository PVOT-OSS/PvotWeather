// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.core.data.Extras
import org.prauga.weather.core.model.Forecast

internal const val HOURS_AHEAD = 24

private const val TILES_PER_ROW = 2

/** The tiles worth showing now, in order. */
internal fun tilesOf(
    forecast: Forecast,
    extras: Extras,
    onOpenAirQuality: () -> Unit,
): List<TileContent> {
    val current = forecast.current ?: return emptyList()
    val next24 = forecast.hours.take(HOURS_AHEAD)
    return listOfNotNull(
        feelsLikeTile(current),
        uvTile(current),
        extras.airQuality?.let { airQualityTile(it, onOpenAirQuality) },
        windTile(current),
        humidityTile(current),
        visibilityTile(current),
        sunTile(forecast),
        // With rain ahead the chart says it, and more.
        if (rainAhead(forecast) == null) precipitationTile(next24) else null,
        thunderTile(forecast.hours),
        fogTile(current),
        snowTile(current, next24),
        pollenTile(extras),
    )
}

/** The [tiles] in rows, each an item of its own so that only those on screen are composed. */
internal fun LazyListScope.tileRows(tiles: List<TileContent>) {
    items(tiles.chunked(TILES_PER_ROW), contentType = { "tiles" }) { row ->
        Row(
            Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.M),
        ) {
            row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
            if (row.size < TILES_PER_ROW) Spacer(Modifier.weight(1f))
        }
    }
}
