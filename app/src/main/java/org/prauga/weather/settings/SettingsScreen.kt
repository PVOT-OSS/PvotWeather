// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import org.prauga.weather.R
import org.prauga.weather.SubScreen
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit

@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsContent(state, viewModel::onEvent, onBack)
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
) {
    SubScreen(stringResource(R.string.settings), onBack, Arrangement.spacedBy(20.dp)) {
        item {
            PvotListGroup(title = stringResource(R.string.temperature)) {
                TemperatureUnit.entries.forEach { unit ->
                    item {
                        Choice(stringResource(unit.label), unit == state.units.temperature) {
                            onEvent(SettingsEvent.TemperatureUnitPicked(unit))
                        }
                    }
                }
            }
        }
        item {
            Text(
                stringResource(R.string.units_follow),
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            PvotListGroup(title = stringResource(R.string.wind_speed_unit)) {
                WindUnit.entries.forEach { unit ->
                    item {
                        Choice(stringResource(unit.symbol), unit == state.units.wind) {
                            onEvent(SettingsEvent.WindUnitPicked(unit))
                        }
                    }
                }
            }
        }
        item {
            PvotListGroup(title = stringResource(R.string.sources)) {
                item {
                    PvotSwitchRow(
                        title = stringResource(R.string.independent_sources),
                        summary = stringResource(R.string.independent_sources_summary),
                        checked = state.independentSources,
                        onCheckedChange = { onEvent(SettingsEvent.IndependentSourcesChanged(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Choice(title: String, selected: Boolean, onClick: () -> Unit) {
    PvotListRow(
        title = title,
        trailing =
            if (selected) {
                { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
            } else null,
        selected = selected,
        onClick = onClick,
    )
}
