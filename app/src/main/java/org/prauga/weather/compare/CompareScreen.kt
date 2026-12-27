// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.compare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.UiState
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.CentredContent
import org.prauga.weather.LoadingContent
import org.prauga.weather.R
import org.prauga.weather.core.data.Coverage
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.forecast.Formats
import org.prauga.weather.placeTitle
import org.prauga.weather.settings.LocalUnits
import org.prauga.weather.theme.WeatherColorsDefaults

internal val OpenMeteoColor = WeatherColorsDefaults.Colors.openMeteo
internal val MetColor = WeatherColorsDefaults.Colors.metNorway

@Composable
fun CompareScreen(onBack: () -> Unit, viewModel: CompareViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompareContent(state, onBack)
}

@Composable
private fun CompareContent(state: UiState<Comparison>, onBack: () -> Unit) {
    PvotSubScreen(stringResource(R.string.compare), onBack) {
        when (state) {
            UiState.Loading -> item { LoadingContent() }
            is UiState.Error -> item { CentredContent { PvotEmptyContent(state.message) } }
            is UiState.Success -> comparison(state.data)
        }
    }
}

private fun LazyListScope.comparison(comparison: Comparison) {
    val forecast = comparison.forecast
    if (forecast == null) {
        item { CentredContent { PvotEmptyContent(stringResource(R.string.compare_empty)) } }
        return
    }
    item { Intro(forecast) }
    item { CompareCharts(forecast, comparison.ensemble) }
    item { Days(forecast) }
    item { Notes(forecast) }
}

@Composable
private fun Intro(forecast: Forecast) {
    Column(
        Modifier.padding(horizontal = PvotSpacing.XS),
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
    ) {
        Text(
            stringResource(R.string.compare_intro, placeTitle(forecast.place)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PvotSpacing.L)) {
            Legend(OpenMeteoColor, stringResource(R.string.about_open_meteo))
            Legend(MetColor, stringResource(R.string.about_met))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(
            label,
            modifier = Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun Days(forecast: Forecast) {
    val unit = LocalUnits.current.temperature
    fun Double?.text() = this?.let { "${Formats.degrees(it, unit)}°" } ?: "–"
    PvotCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(PvotSpacing.L),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            Text(stringResource(R.string.compare_days), style = MaterialTheme.typography.titleSmall)
            Row {
                Text("", Modifier.weight(1f))
                Header(stringResource(R.string.about_open_meteo), OpenMeteoColor)
                Header(stringResource(R.string.about_met), MetColor)
            }
            forecast.days
                .filter { it.temperatureMax != null || it.temperatureMin != null }
                .forEach { day ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Formats.weekday(day.date) + " " + day.date.dayOfMonth,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Cell(
                            "${day.temperatureMax?.openMeteo.text()} / ${day.temperatureMin?.openMeteo.text()}"
                        )
                        Cell(
                            "${day.temperatureMax?.metNorway.text()} / ${day.temperatureMin?.metNorway.text()}"
                        )
                    }
                }
        }
    }
}

@Composable
private fun Header(text: String, color: Color) {
    Text(
        text,
        modifier = Modifier.width(96.dp),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun Cell(text: String) {
    Text(
        text,
        modifier = Modifier.width(96.dp),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun Notes(forecast: Forecast) {
    Column(
        Modifier.padding(horizontal = PvotSpacing.XS),
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
    ) {
        listOfNotNull(
                stringResource(R.string.compare_horizon),
                forecast.openMeteoModel?.let { stringResource(R.string.compare_model, "ECMWF IFS") }
                    ?: stringResource(R.string.compare_model_default),
                if (Coverage.hasNowcast(forecast.place) && forecast.openMeteoModel == null) {
                    stringResource(R.string.compare_nordic)
                } else {
                    null
                },
            )
            .forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
    }
}
