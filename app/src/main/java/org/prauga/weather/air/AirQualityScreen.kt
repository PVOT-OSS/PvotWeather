// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.air

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListGroupScope
import com.prauga.pvot.designsystem.components.list.PvotListRow
import java.util.Locale
import kotlin.math.roundToInt
import org.prauga.weather.CentredContent
import org.prauga.weather.R
import org.prauga.weather.core.model.AirQuality
import org.prauga.weather.core.model.MetAirQuality
import org.prauga.weather.core.model.Pollen
import org.prauga.weather.forecast.Levels

@Composable
fun AirQualityScreen(onBack: () -> Unit, viewModel: AirQualityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AirQualityContent(state, onBack)
}

@Composable
private fun AirQualityContent(state: UiState<AirQualityReport>, onBack: () -> Unit) {
    PvotSubScreen(stringResource(R.string.air_quality_title), onBack) {
        when (state) {
            UiState.Loading -> item { CentredContent { PvotLoadingContent() } }
            is UiState.Error -> item { CentredContent { PvotEmptyContent(state.message) } }
            is UiState.Success -> report(state.data)
        }
    }
}

private fun LazyListScope.report(report: AirQualityReport) {
    if (report.openMeteo == null && report.metNorway == null) {
        item { CentredContent { PvotEmptyContent(stringResource(R.string.air_none)) } }
    }
    report.openMeteo?.let { air ->
        item { OpenMeteoAir(air) }
        item { PollenLevels(air.pollen) }
    }
    report.metNorway?.let { air ->
        item { MetNorwayAir(air) }
        air.area?.let { item { Note(stringResource(R.string.air_met_area, it)) } }
    }
}

@Composable
private fun OpenMeteoAir(air: AirQuality) {
    PvotListGroup(title = stringResource(R.string.air_quality_open_meteo)) {
        row(R.string.air_us_aqi, "${air.usAqi}", Levels.usAqi(air.usAqi))
        air.europeanAqi?.let { row(R.string.air_european_aqi, "$it", Levels.europeanAqi(it)) }
        concentration(R.string.air_pm25_name, air.pm25)
        concentration(R.string.air_pm10_name, air.pm10)
        concentration(R.string.air_ozone, air.ozone)
        concentration(R.string.air_no2, air.nitrogenDioxide)
        concentration(R.string.air_so2, air.sulphurDioxide)
        concentration(R.string.air_co, air.carbonMonoxide)
    }
}

@Suppress("UnstableCollections") // Strong skipping compares this map by instance.
@Composable
private fun PollenLevels(pollen: Map<Pollen, Double>) {
    if (pollen.isEmpty()) {
        Note(stringResource(R.string.pollen_europe_only))
        return
    }
    PvotListGroup(title = stringResource(R.string.pollen_title)) {
        Pollen.entries.forEach { kind ->
            pollen[kind]?.roundToInt()?.let { grains ->
                item {
                    PvotListRow(
                        title = stringResource(Levels.pollenName(kind)),
                        trailing = {
                            Text(pluralStringResource(R.plurals.pollen_grains, grains, grains))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MetNorwayAir(air: MetAirQuality) {
    PvotListGroup(title = stringResource(R.string.air_quality_met)) {
        row(
            R.string.air_met_index,
            String.format(Locale.getDefault(), "%.1f", air.index),
            Levels.metAqi(air.index),
        )
        concentration(R.string.air_pm25_name, air.pm25)
        concentration(R.string.air_pm10_name, air.pm10)
        concentration(R.string.air_no2, air.nitrogenDioxide)
        concentration(R.string.air_ozone, air.ozone)
    }
}

private fun PvotListGroupScope.row(title: Int, value: String, supporting: Int) = item {
    PvotListRow(
        title = stringResource(title),
        supportingText = stringResource(supporting),
        trailing = { Text(value, style = MaterialTheme.typography.titleMedium) },
    )
}

private fun PvotListGroupScope.concentration(name: Int, value: Double?) {
    value ?: return
    item {
        PvotListRow(
            title = stringResource(name),
            trailing = { Text(stringResource(R.string.air_ugm3, value.roundToInt().toString())) },
        )
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        modifier = Modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
