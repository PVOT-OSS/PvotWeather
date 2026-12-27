// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.slider.PvotSlider
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlin.math.roundToInt
import org.prauga.weather.R
import org.prauga.weather.placeDetail
import org.prauga.weather.placeTitle

/** The slider stops at every ten percent. */
private const val STOPS = 9

@Composable
fun WidgetSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WidgetSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PvotSubScreen(stringResource(R.string.widget_settings), onBack, modifier) {
        item { PlaceChoice(state, viewModel::onEvent) }
        item {
            Opacity(state.settings.opacity) {
                viewModel.onEvent(WidgetSettingsEvent.OpacityPicked(it))
            }
        }
    }
}

@Composable
private fun PlaceChoice(state: WidgetSettingsUiState, onEvent: (WidgetSettingsEvent) -> Unit) {
    val picked = state.places.find { it.id == state.settings.placeId }?.id
    PvotListGroup(title = stringResource(R.string.widget_place)) {
        item {
            Choice(
                stringResource(R.string.widget_place_app),
                stringResource(R.string.widget_place_app_summary),
                selected = picked == null,
            ) {
                onEvent(WidgetSettingsEvent.PlacePicked(null))
            }
        }
        state.places.forEach { place ->
            item {
                Choice(
                    placeTitle(place),
                    placeDetail(place).ifEmpty { null },
                    selected = place.id == picked,
                ) {
                    onEvent(WidgetSettingsEvent.PlacePicked(place.id))
                }
            }
        }
    }
}

@Composable
private fun Choice(title: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    PvotListRow(
        title = title,
        supportingText = detail,
        trailing =
            if (selected) {
                { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
            } else null,
        selected = selected,
        onClick = onClick,
    )
}

@Composable
private fun Opacity(opacity: Int, onPick: (Int) -> Unit) {
    var shown by remember(opacity) { mutableFloatStateOf(opacity.toFloat()) }
    val title = stringResource(R.string.widget_opacity)
    Column(
        Modifier.padding(horizontal = PvotSpacing.XS),
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                stringResource(R.string.percent, shown.roundToInt()),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        PvotSlider(
            value = shown,
            onValueChange = { shown = it },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
            valueRange = 0f..WidgetSettings.OPAQUE.toFloat(),
            steps = STOPS,
            onValueChangeFinished = { onPick(shown.roundToInt()) },
        )
    }
}
