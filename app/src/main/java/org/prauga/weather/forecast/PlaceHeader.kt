// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotMenu
import com.prauga.pvot.designsystem.components.PvotMenuDefaults
import com.prauga.pvot.designsystem.components.PvotMenuItem
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.R
import org.prauga.weather.core.model.Place
import org.prauga.weather.placeTitle

/** The place, which opens Places when [onOpenPlaces] is given, and the app's menu. */
@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
internal fun PlaceHeader(place: Place?, onOpenPlaces: (() -> Unit)?, menu: List<MenuItem>) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PlaceName(place, onOpenPlaces, Modifier.weight(1f))
        PvotMenu(
            entries = menu.map { PvotMenuItem(stringResource(it.label), it.onClick) },
            contentDescription = stringResource(R.string.menu),
            icon = R.drawable.ic_menu,
            colors =
                PvotMenuDefaults.colors(
                    MaterialTheme.colorScheme,
                    triggerColor = Color.Transparent,
                    triggerContentColor = LocalContentColor.current,
                ),
        )
    }
}

@Composable
private fun PlaceName(place: Place?, onOpenPlaces: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(MaterialTheme.shapes.small)
            .then(
                if (onOpenPlaces != null) {
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.places),
                        onClick = onOpenPlaces,
                    )
                } else {
                    Modifier
                }
            )
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(
                if (place?.isCurrentLocation == true) R.drawable.ic_my_location
                else R.drawable.ic_place
            ),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Text(
            place?.let { placeTitle(it) } ?: stringResource(R.string.app_name),
            modifier = Modifier.padding(start = PvotSpacing.S).weight(1f, fill = false),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // The place name opens Places, where the other places are; the chevron says so.
        if (onOpenPlaces != null) {
            Icon(
                painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                modifier = Modifier.padding(start = PvotSpacing.XS).size(18.dp),
            )
        }
    }
}
