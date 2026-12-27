// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.theme.PvotSpacing

/** A tile of the grid, laid out with the modifier it is given. */
internal typealias TileContent = @Composable (Modifier) -> Unit

/**
 * A tile in the grid under the day list: [icon] and [title] on top, the [value] large, [extra]
 * under it, and a one-line [caption], if any, at the foot of the tile.
 */
@Composable
internal fun Tile(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String = "",
    @DrawableRes icon: Int? = null,
    onClick: (() -> Unit)? = null,
    extra: @Composable () -> Unit = {},
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    PvotCard(modifier, onClick = onClick, colors = skyCardColors()) {
        Column(
            Modifier.padding(CardInset).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                icon?.let {
                    Icon(
                        painterResource(it),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = muted,
                    )
                }
                Text(title, style = MaterialTheme.typography.labelLarge, color = muted)
            }
            Text(value, style = MaterialTheme.typography.headlineMedium)
            extra()
            Spacer(Modifier.weight(1f))
            if (caption.isNotBlank()) Text(caption, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** A gradient bar with a dot at [position], from 0 at its start to 1 at its end. */
@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
internal fun ScaleBar(position: Float, colors: List<Color>, modifier: Modifier = Modifier) {
    val marker = LocalContentColor.current
    Canvas(modifier.fillMaxWidth().height(6.dp)) {
        val h = size.height
        drawLine(
            Brush.horizontalGradient(colors),
            Offset(h / 2, h / 2),
            Offset(size.width - h / 2, h / 2),
            strokeWidth = h,
            cap = StrokeCap.Round,
        )
        val x = h / 2 + (size.width - h) * position.coerceIn(0f, 1f)
        drawCircle(marker, h * MARKER_SCALE, Offset(x, h / 2))
    }
}

private const val MARKER_SCALE = 0.9f
