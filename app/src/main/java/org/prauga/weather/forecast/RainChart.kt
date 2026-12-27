// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.R
import org.prauga.weather.core.model.Forecast

private const val HOURS_PER_LABEL = 6

/** A bar for each hour's rain, scaled to the wettest hour but never to less than this, in mm. */
private const val LEAST_FULL_SCALE = 1.0

/** The share of an hour's width its bar takes. */
private const val BAR_WIDTH = 0.6f

/** The widest a bar gets, so little rain stays a low bar in a wide window. */
private val WIDEST_BAR = 10.dp

/** Rain hour by hour over the next day; [amounts] in millimetres, one for each hour from now. */
@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
internal fun RainChart(forecast: Forecast, amounts: List<Double>) {
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val wettest = amounts.indices.maxBy { amounts[it] }
    fun hour(index: Int) = Formats.hour(forecast.hours[index].time, forecast.place.zone, is24)
    val total = rainText(amounts.sum())
    val most = rainText(amounts[wettest])
    val description = stringResource(R.string.rain_chart_description, total, most, hour(wettest))
    PvotCard(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        colors = skyCardColors(),
    ) {
        Column(
            Modifier.padding(CardInset),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.rain_chart_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(total, style = MaterialTheme.typography.titleSmall)
            }
            RainBars(amounts, Modifier.fillMaxWidth().height(72.dp))
            Row(Modifier.fillMaxWidth()) {
                amounts.indices.step(HOURS_PER_LABEL).forEach { index ->
                    Text(
                        if (index == 0) stringResource(R.string.now) else hour(index),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                stringResource(R.string.rain_chart_most, most, hour(wettest)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
private fun RainBars(amounts: List<Double>, modifier: Modifier = Modifier) {
    val ink = LocalContentColor.current
    val rain = rainOn(ink)
    val baseline = ink.copy(alpha = HAIRLINE_ALPHA)
    Canvas(modifier) {
        val slot = size.width / amounts.size
        val width = minOf(slot * BAR_WIDTH, WIDEST_BAR.toPx())
        val full = maxOf(amounts.max(), LEAST_FULL_SCALE)
        amounts.forEachIndexed { index, amount ->
            if (amount >= AMOUNT_SHOWN) {
                val height = (size.height * (amount / full)).toFloat().coerceAtLeast(width / 2)
                drawRoundRect(
                    rain,
                    topLeft = Offset(index * slot, size.height - height),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(width / 2),
                )
            }
        }
        drawLine(
            baseline,
            Offset(0f, size.height),
            Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

/** The next day's rain hour by hour, or null when none of it is worth a chart. */
internal fun rainAhead(forecast: Forecast): List<Double>? =
    forecast.hours
        .take(HOURS_AHEAD)
        .map { it.precipitation?.value ?: 0.0 }
        .takeIf { hours -> hours.any { it >= AMOUNT_SHOWN } }
