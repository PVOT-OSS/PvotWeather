// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotChoiceSheet
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import org.prauga.weather.R
import org.prauga.weather.core.model.DistanceUnit
import org.prauga.weather.core.model.PrecipitationUnit
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.core.model.WindUnit

@Composable
internal fun UnitSettings(units: Units, onEvent: (SettingsEvent) -> Unit) {
    PvotListGroup(title = stringResource(R.string.units)) {
        item {
            UnitRow(
                stringResource(R.string.temperature),
                TemperatureUnit.entries,
                units.temperature,
                { it.label },
            ) {
                onEvent(SettingsEvent.TemperatureUnitPicked(it))
            }
        }
        item {
            UnitRow(
                stringResource(R.string.wind_speed_unit),
                WindUnit.entries,
                units.wind,
                { it.label },
            ) {
                onEvent(SettingsEvent.WindUnitPicked(it))
            }
        }
        item {
            UnitRow(
                stringResource(R.string.rain_and_snow),
                PrecipitationUnit.entries,
                units.precipitation,
                { it.label },
            ) {
                onEvent(SettingsEvent.PrecipitationUnitPicked(it))
            }
        }
        item {
            UnitRow(
                stringResource(R.string.visibility),
                DistanceUnit.entries,
                units.distance,
                { it.label },
            ) {
                onEvent(SettingsEvent.DistanceUnitPicked(it))
            }
        }
    }
}

@Suppress("UnstableCollections") // The entries of an enum never change.
@Composable
private fun <T> UnitRow(
    title: String,
    entries: List<T>,
    selected: T,
    label: (T) -> Int,
    onPick: (T) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    PvotPreferenceRow(title, { choosing = true }, value = stringResource(label(selected)))
    PvotChoiceSheet(
        visible = choosing,
        title = title,
        entries = entries.map { stringResource(label(it)) },
        selected = entries.indexOf(selected),
        onDismiss = { choosing = false },
        onSelect = {
            choosing = false
            onPick(entries[it])
        },
    )
}
