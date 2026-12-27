// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import org.prauga.weather.R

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
    PvotSubScreen(stringResource(R.string.settings), onBack) {
        item { UnitSettings(state.units, onEvent) }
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
