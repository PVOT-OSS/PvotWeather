// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Instant
import org.prauga.weather.R
import org.prauga.weather.core.data.Extras
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Sourced
import org.prauga.weather.settings.LocalUnits
import org.prauga.weather.settings.symbol

/** Degrees between the sources from which they count as disagreeing. */
internal const val TEMPERATURE_SPREAD = 3.0

private const val RAIN_SOON_MINUTES = 120
private const val WET_HOUR_MILLIMETRES = 0.2
private const val RAIN_LIKELY = 60
private const val RAIN_POSSIBLE = 30

@Composable
internal fun NowBlock(forecast: Forecast, extras: Extras) {
    val current = forecast.current ?: return
    val temperature = current.temperature ?: return
    val today = forecast.days.firstOrNull()
    var showSources by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            CurrentTemperature(
                temperature,
                Modifier.weight(1f).clickable(
                    onClickLabel = stringResource(R.string.sources_show)
                ) {
                    showSources = !showSources
                },
            )
            if (today != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(bottom = 18.dp),
                ) {
                    today.temperatureMax?.let { HighLow("↑", it, R.string.high) }
                    today.temperatureMin?.let { HighLow("↓", it, R.string.low) }
                }
            }
        }
        Text(summary(forecast, extras), style = MaterialTheme.typography.titleMedium)
        AnimatedVisibility(showSources) {
            Text(
                sourcesLine(temperature),
                modifier = Modifier.padding(top = PvotSpacing.XS),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalContentColor.current.copy(alpha = ON_SKY_MUTED),
            )
        }
    }
}

@Composable
private fun CurrentTemperature(temperature: Sourced, modifier: Modifier = Modifier) {
    val differs = (temperature.spread ?: 0.0) >= TEMPERATURE_SPREAD
    Row(modifier) {
        val digits = degrees(temperature.value).toString()
        val digitsStyle =
            MaterialTheme.typography.displayLarge.copy(
                fontSize = 104.sp,
                lineHeight = 104.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-4).sp,
            )
        Text(digits, modifier = Modifier.inkStart(digits, digitsStyle), style = digitsStyle)
        Text(
            stringResource(LocalUnits.current.temperature.symbol),
            modifier = Modifier.padding(top = PvotSpacing.L, start = PvotSpacing.XS),
            style =
                MaterialTheme.typography.displayLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = TextUnit.Unspecified,
                    fontWeight = FontWeight.Light,
                    letterSpacing = TextUnit.Unspecified,
                ),
        )
        if (differs) DisagreementDot(Modifier.padding(top = 22.dp, start = 6.dp))
    }
}

@Composable
private fun HighLow(arrow: String, value: Sourced, description: Int) {
    val text =
        stringResource(
            R.string.degrees_unit,
            degrees(value.value),
            stringResource(LocalUnits.current.temperature.symbol),
        )
    val spoken = stringResource(description, text)
    Text(
        "$arrow $text",
        modifier = Modifier.semantics { contentDescription = spoken },
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun sourcesLine(value: Sourced): String {
    val unit = LocalUnits.current.temperature
    fun Double?.text() = this?.let { "%.1f°".format(unit.fromCelsius(it)) } ?: "–"
    return stringResource(R.string.sources_values, value.openMeteo.text(), value.metNorway.text())
}

/** What is happening now, or the rain about to start or stop. */
@Composable
private fun summary(forecast: Forecast, extras: Extras): String {
    val steps = extras.nowcast?.steps ?: forecast.minutely
    return rainSummary(RainOutlook.of(steps, Instant.now())) ?: conditionSummary(forecast)
}

@Composable
private fun rainSummary(outlook: RainOutlook?): String? =
    when (outlook) {
        is RainOutlook.Starting ->
            outlook.minutes
                .takeIf { it <= RAIN_SOON_MINUTES }
                ?.let { stringResource(R.string.rain_starting, it) }
        is RainOutlook.Stopping -> stringResource(R.string.rain_stopping, outlook.minutes)
        RainOutlook.Continuing -> stringResource(R.string.rain_continuing)
        RainOutlook.Dry,
        null -> null
    }

@Composable
private fun conditionSummary(forecast: Forecast): String {
    val current = forecast.current
    val condition = current?.condition?.value ?: return ""
    val next = forecast.hours.getOrNull(1)
    val probability = next?.precipitationProbability?.value ?: 0.0
    val nextWet =
        next?.condition?.value?.isWet == true ||
            (next?.precipitation?.value ?: 0.0) >= WET_HOUR_MILLIMETRES
    val text =
        when {
            condition.isWet -> Formats.condition(condition, current.isDay)
            probability >= RAIN_LIKELY || (nextWet && probability >= RAIN_POSSIBLE) ->
                R.string.rain_likely_next_hour
            probability >= RAIN_POSSIBLE || nextWet -> R.string.rain_possible_next_hour
            else -> Formats.condition(condition, current.isDay)
        }
    return stringResource(text)
}

@Composable
internal fun DisagreementDot(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.sources_differ)
    Box(
        modifier.size(6.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape).semantics {
            contentDescription = description
        }
    )
}

/**
 * Moves [text] drawn in [style] left by its first glyph's side bearing, so the ink of large text
 * starts on the same line as the smaller text around it rather than a few dp in.
 */
@Composable
private fun Modifier.inkStart(text: String, style: TextStyle): Modifier {
    val resolver = LocalFontFamilyResolver.current
    val density = LocalDensity.current
    val typeface =
        remember(resolver, style) {
            resolver.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal).value
                as? Typeface
        } ?: return this
    val bearing =
        remember(text, typeface, style, density) {
            val paint =
                Paint().apply {
                    this.typeface = typeface
                    textSize = with(density) { style.fontSize.toPx() }
                    if (style.letterSpacing.isSp) {
                        letterSpacing = style.letterSpacing.value / style.fontSize.value
                    }
                }
            Rect().also { paint.getTextBounds(text, 0, text.length, it) }.left
        }
    return offset { IntOffset(-bearing, 0) }
}
