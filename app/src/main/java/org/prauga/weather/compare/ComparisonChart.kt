// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.compare

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.theme.PvotSpacing

data class Series(val color: Color, val values: List<Double?>)

data class Band(val color: Color, val low: List<Double?>, val high: List<Double?>)

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
fun ComparisonChart(
    series: List<Series>,
    axisLabels: List<String>,
    format: (Double) -> String,
    modifier: Modifier = Modifier,
    bands: List<Band> = emptyList(),
) {
    val all =
        series.flatMap { it.values.filterNotNull() } +
            bands.flatMap { it.low.filterNotNull() + it.high.filterNotNull() }
    if (all.isEmpty()) return
    val min = all.min()
    val max = all.max().let { if (it - min < 1) min + 1 else it }
    val grid = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                format(max),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f),
            )
        }
        Canvas(Modifier.fillMaxWidth().height(120.dp).padding(vertical = PvotSpacing.XS)) {
            drawGrid(grid)
            bands.forEach { drawBand(it, min..max) }
            series.forEach { drawSeries(it, min..max) }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(
                format(min),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            axisLabels.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun DrawScope.drawGrid(color: Color) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH, DASH))
    listOf(0f, size.height / 2, size.height).forEach { y ->
        drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = dash)
    }
}

private fun DrawScope.x(index: Int, count: Int): Float = size.width * index / (count - 1)

private fun DrawScope.y(value: Double, range: ClosedFloatingPointRange<Double>): Float =
    size.height * (1 - ((value - range.start) / (range.endInclusive - range.start))).toFloat()

/** Fills between the band's low and high, leaving out the hours that miss either. */
private fun DrawScope.drawBand(band: Band, range: ClosedFloatingPointRange<Double>) {
    val edges =
        band.low.mapIndexed { i, low ->
            val high = band.high.getOrNull(i)
            if (low == null || high == null) null else y(low, range) to y(high, range)
        }
    edges.zipWithNext().forEachIndexed { i, (from, to) ->
        if (from != null && to != null) {
            val start = x(i, edges.size)
            val end = x(i + 1, edges.size)
            val quad =
                Path().apply {
                    moveTo(start, from.second)
                    lineTo(end, to.second)
                    lineTo(end, to.first)
                    lineTo(start, from.first)
                    close()
                }
            drawPath(quad, band.color)
        }
    }
}

/** Draws the values as a line that breaks where one is missing. */
private fun DrawScope.drawSeries(series: Series, range: ClosedFloatingPointRange<Double>) {
    val count = series.values.size
    if (count < 2) return
    val path = Path()
    var drawing = false
    series.values.forEachIndexed { i, value ->
        if (value != null) {
            val point = Offset(x(i, count), y(value, range))
            if (drawing) path.lineTo(point.x, point.y) else path.moveTo(point.x, point.y)
        }
        drawing = value != null
    }
    drawPath(path, series.color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
}

private const val DASH = 6f
