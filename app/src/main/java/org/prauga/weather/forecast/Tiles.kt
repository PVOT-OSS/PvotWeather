// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.prauga.weather.core.data.Extras
import org.prauga.weather.core.model.Forecast

internal const val HOURS_AHEAD = 24

@Composable
internal fun Tiles(forecast: Forecast, extras: Extras, onOpenAirQuality: () -> Unit) {
    val current = forecast.current ?: return
    val next24 = forecast.hours.take(HOURS_AHEAD)
    val tiles =
        listOfNotNull(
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(
                Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
