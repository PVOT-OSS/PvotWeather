// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.R
import org.prauga.weather.core.model.DayPoint
import org.prauga.weather.core.model.Forecast

/** Days in the day list. */
private const val DAYS_SHOWN = 10

/** Chance of rain, in percent, from which a day shows it. */
private const val CHANCE_SHOWN = 10
private const val PAST_ALPHA = 0.6f
private const val DARK_RING_ALPHA = 0.4f
private const val MIDDLE = 0.5f

/** The font scale past which a day drops its temperature bar and its columns stop growing. */
private const val BAR_FONT_SCALE = 1.3f

@Composable
internal fun DaysCard(forecast: Forecast) {
    val days = forecast.days.take(DAYS_SHOWN)
    val rows = listOfNotNull(forecast.yesterday) + days
    val temperatures = rows.flatMap {
        listOfNotNull(it.temperatureMin?.value, it.temperatureMax?.value)
    }
    if (days.isEmpty() || temperatures.isEmpty()) return
    val coolest = temperatures.min()
    val warmest = temperatures.max()
    val divider = LocalContentColor.current.copy(alpha = HAIRLINE_ALPHA)
    PvotCard(Modifier.fillMaxWidth(), colors = skyCardColors()) {
        Column(Modifier.padding(horizontal = CardInset, vertical = PvotSpacing.XS)) {
            forecast.yesterday?.let {
                Box(Modifier.alpha(PAST_ALPHA)) { DayRow(-1, it, forecast, coolest, warmest) }
                HorizontalDivider(thickness = 0.5.dp, color = divider)
            }
            days.forEachIndexed { index, day ->
                if (index > 0) HorizontalDivider(thickness = 0.5.dp, color = divider)
                DayRow(index, day, forecast, coolest, warmest)
            }
        }
    }
}

/**
 * One day: its name, its condition with the chance of rain under it, and its low and high either
 * side of a bar placed on the [coolest]-to-[warmest] scale of every day shown. Today's bar marks
 * the temperature now.
 */
@Composable
private fun DayRow(
    index: Int,
    day: DayPoint,
    forecast: Forecast,
    coolest: Double,
    warmest: Double,
) {
    val label =
        when (index) {
            -1 -> stringResource(R.string.yesterday)
            0 -> stringResource(R.string.today)
            1 -> stringResource(R.string.tomorrow)
            else -> Formats.weekday(day.date)
        }
    val probability = day.precipitationProbability?.value?.toInt() ?: 0
    val low = day.temperatureMin?.value
    val high = day.temperatureMax?.value
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val showBar = fontScale <= BAR_FONT_SCALE
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = if (showBar) Modifier.width(96.dp) else Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Column(
            Modifier.width(44.dp * fontScale),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ConditionIcon(day.condition?.value, true, Modifier.size(24.dp))
            if (probability >= CHANCE_SHOWN) {
                Text(
                    stringResource(R.string.percent, probability),
                    style = MaterialTheme.typography.labelSmall,
                    color = rainOn(LocalContentColor.current),
                )
            }
        }
        DayTemperature(low, R.string.low, MaterialTheme.colorScheme.onSurfaceVariant)
        if (showBar) {
            TemperatureBar(
                low,
                high,
                now = if (index == 0) forecast.current?.temperature?.value else null,
                coolest = coolest,
                warmest = warmest,
                modifier = Modifier.weight(1f).padding(horizontal = PvotSpacing.M).height(6.dp),
            )
        }
        DayTemperature(high, R.string.high, LocalContentColor.current)
    }
}

@Composable
private fun DayTemperature(celsius: Double?, @StringRes description: Int, color: Color) {
    val text = celsius?.let { stringResource(R.string.degrees, degrees(it)) } ?: ""
    val width = 40.dp * LocalDensity.current.fontScale.coerceIn(1f, BAR_FONT_SCALE)
    val spoken = if (celsius != null) stringResource(description, text) else ""
    Text(
        text,
        modifier = Modifier.width(width).semantics { contentDescription = spoken },
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        textAlign = TextAlign.End,
    )
}

/**
 * A day's [low] to [high] as a rounded bar on a track spanning [coolest] to [warmest], coloured
 * from cool to warm, with a dot at [now] when given.
 */
@Composable
private fun TemperatureBar(
    low: Double?,
    high: Double?,
    now: Double?,
    coolest: Double,
    warmest: Double,
    modifier: Modifier = Modifier,
) {
    val ink = LocalContentColor.current
    val track = ink.copy(alpha = HAIRLINE_ALPHA)
    val ring = if (ink == Color.White) Color.Black.copy(alpha = DARK_RING_ALPHA) else Color.White
    Canvas(modifier) {
        val radius = size.height / 2
        drawRoundRect(track, cornerRadius = CornerRadius(radius))
        if (low == null || high == null) return@Canvas
        val span = (warmest - coolest).coerceAtLeast(1.0)
        fun x(celsius: Double) = (size.width * ((celsius - coolest) / span)).toFloat()
        val start = x(low)
        val end = maxOf(x(high), start + size.height)
        drawRoundRect(
            Brush.horizontalGradient(
                0f to temperatureColor(low),
                MIDDLE to temperatureColor((low + high) / 2),
                1f to temperatureColor(high),
                startX = start,
                endX = end,
            ),
            topLeft = Offset(start, 0f),
            size = Size(end - start, size.height),
            cornerRadius = CornerRadius(radius),
        )
        if (now != null) {
            val centre = Offset(x(now.coerceIn(low, high)), radius)
            drawCircle(ring, radius = radius + 1.5.dp.toPx(), center = centre)
            drawCircle(ink, radius = radius, center = centre)
        }
    }
}
