// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.R
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.HourPoint

private const val HOURS_SHOWN = 25

/** Chance of rain, in percent, from which an hour shows it. */
private const val CHANCE_SHOWN = 20

/** Width of an hour at the default font size. */
private val HOUR_WIDTH = 56.dp

/** Rain, in millimetres, from which an hour shows it. */
internal const val AMOUNT_SHOWN = 0.1

@Composable
internal fun HourlyStrip(forecast: Forecast) {
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val zone = forecast.place.zone
    val hours = forecast.hours.take(HOURS_SHOWN)
    val showChance = hours.any { (it.precipitationProbability?.value ?: 0.0) >= CHANCE_SHOWN }
    val showAmount = hours.any { (it.precipitation?.value ?: 0.0) >= AMOUNT_SHOWN }
    LazyRow(
        contentPadding = PaddingValues(horizontal = PvotSpacing.XS, vertical = PvotSpacing.S),
        horizontalArrangement = Arrangement.spacedBy(PvotSpacing.XS),
    ) {
        itemsIndexed(hours, key = { _, hour -> hour.time.epochSecond }) { index, hour ->
            val shown = if (index == 0) forecast.current ?: hour else hour
            HourColumn(
                label =
                    if (index == 0) stringResource(R.string.now)
                    else Formats.hour(hour.time, zone, is24),
                hour = shown,
                highlighted = index == 0,
                showChance = showChance,
                showAmount = showAmount,
            )
        }
    }
}

@Composable
private fun HourColumn(
    label: String,
    hour: HourPoint,
    highlighted: Boolean,
    showChance: Boolean,
    showAmount: Boolean,
) {
    val probability = hour.precipitationProbability?.value?.toInt() ?: 0
    val differs =
        hour.condition?.conflicts == true || (hour.temperature?.spread ?: 0.0) >= TEMPERATURE_SPREAD
    val width = HOUR_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(
        Modifier.width(width).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.XS),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
        )
        ConditionIcon(hour.condition?.value, hour.isDay, Modifier.size(30.dp))
        if (showChance) {
            Text(
                if (probability >= CHANCE_SHOWN) stringResource(R.string.percent, probability)
                else "",
                style = MaterialTheme.typography.labelSmall,
                color = rainOn(LocalContentColor.current),
            )
        }
        if (showAmount) {
            Text(
                hour.precipitation?.value?.takeIf { it >= AMOUNT_SHOWN }?.let { rainText(it) }
                    ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = rainOn(LocalContentColor.current),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                hour.temperature?.let { stringResource(R.string.degrees, degrees(it.value)) }
                    ?: "–",
                style = MaterialTheme.typography.titleSmall,
            )
            if (differs) DisagreementDot(Modifier.padding(start = 2.dp))
        }
    }
}
