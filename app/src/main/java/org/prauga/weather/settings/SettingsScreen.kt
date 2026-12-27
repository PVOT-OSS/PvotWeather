// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import org.prauga.weather.R

@SuppressLint("InlinedApi") // Before Android 13 it reads as refused, and the settings are offered.
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.onEvent(SettingsEvent.NotificationPermissionAnswered(it))
        }
    LaunchedEffect(viewModel, permission) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SettingsEffect.AskForNotificationPermission ->
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(SettingsEvent.Resumed)
        onPauseOrDispose {}
    }
    SettingsContent(state, viewModel::onEvent, onBack)
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
) {
    PvotSubScreen(stringResource(R.string.settings), onBack) {
        item { NotificationSettingsGroup(state.notifications, onEvent) }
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
