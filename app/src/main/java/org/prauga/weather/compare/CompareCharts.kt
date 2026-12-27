// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.compare

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlin.math.roundToInt
import org.prauga.weather.R
import org.prauga.weather.core.model.EnsembleHour
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.HourPoint
import org.prauga.weather.core.model.Sourced
import org.prauga.weather.forecast.Formats
import org.prauga.weather.settings.LocalUnits
import org.prauga.weather.settings.symbol

private const val HOURS = 48
private const val HOURS_PER_LABEL = 12
private const val NEAREST_MINUTES = 31
private const val MET_BAND_ALPHA = 0.18f
private const val ENSEMBLE_BAND_ALPHA = 0.16f

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
internal fun CompareCharts(forecast: Forecast, ensemble: List<EnsembleHour>) {
    val units = LocalUnits.current
    val hours = forecast.hours.take(HOURS)
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val labels =
        hours.indices
            .filter { it % HOURS_PER_LABEL == 0 }
            .map { Formats.hour(hours[it].time, forecast.place.zone, is24) }
    val windUnit = stringResource(units.wind.symbol)
    val windBand =
        Band(
            MetColor.copy(alpha = MET_BAND_ALPHA),
            hours.map { it.windLow?.let(units.wind::fromMetresPerSecond) },
            hours.map { it.windHigh?.let(units.wind::fromMetresPerSecond) },
        )
    Column {
        TemperatureChart(hours, ensemble, labels)
        ChartCard(
            stringResource(R.string.compare_rain),
            hours,
            { it.precipitationProbability },
            { it },
            labels,
        ) {
            "${it.roundToInt()}%"
        }
        ChartCard(
            stringResource(R.string.compare_wind),
            hours,
            { it.windSpeed },
            { units.wind.fromMetresPerSecond(it) },
            labels,
            bands = listOf(windBand),
            notes = listOfNotNull(metBandNote(windBand)),
        ) {
            "${it.roundToInt()} $windUnit"
        }
    }
}

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
private fun TemperatureChart(
    hours: List<HourPoint>,
    ensemble: List<EnsembleHour>,
    labels: List<String>,
) {
    val unit = LocalUnits.current.temperature
    val symbol = stringResource(unit.symbol)
    val metBand =
        Band(
            MetColor.copy(alpha = MET_BAND_ALPHA),
            hours.map { it.temperatureLow?.let(unit::fromCelsius) },
            hours.map { it.temperatureHigh?.let(unit::fromCelsius) },
        )
    val matched = hours.map { hour -> ensemble.nearest(hour.time) }
    val ensembleBand =
        Band(
            OpenMeteoColor.copy(alpha = ENSEMBLE_BAND_ALPHA),
            matched.map { it?.low?.let(unit::fromCelsius) },
            matched.map { it?.high?.let(unit::fromCelsius) },
        )
    val members = matched.firstNotNullOfOrNull { it?.members }
    ChartCard(
        stringResource(R.string.compare_temperature),
        hours,
        { it.temperature },
        unit::fromCelsius,
        labels,
        bands = listOf(ensembleBand, metBand),
        notes =
            listOfNotNull(
                metBandNote(metBand),
                members?.let { pluralStringResource(R.plurals.compare_band_ensemble, it, it) },
            ),
    ) {
        "${it.roundToInt()}$symbol"
    }
}

@Composable
private fun metBandNote(band: Band): String? =
    if (band.low.any { it != null }) stringResource(R.string.compare_band_met) else null

/** The ensemble's hour at [time], allowing for half-hour time zones. */
private fun List<EnsembleHour>.nearest(time: Instant): EnsembleHour? {
    fun minutesFrom(hour: EnsembleHour) = abs(Duration.between(hour.time, time).toMinutes())
    return minByOrNull(::minutesFrom)?.takeIf { minutesFrom(it) <= NEAREST_MINUTES }
}

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
private fun ChartCard(
    title: String,
    hours: List<HourPoint>,
    value: (HourPoint) -> Sourced?,
    convert: (Double) -> Double,
    labels: List<String>,
    bands: List<Band> = emptyList(),
    notes: List<String> = emptyList(),
    format: (Double) -> String,
) {
    val om = hours.map { h -> value(h)?.openMeteo?.let(convert) }
    val met = hours.map { h -> value(h)?.metNorway?.let(convert) }
    if (om.all { it == null } && met.all { it == null }) return
    PvotCard(Modifier.fillMaxWidth().padding(bottom = PvotSpacing.L)) {
        Column(
            Modifier.padding(PvotSpacing.L),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            ComparisonChart(
                listOf(Series(OpenMeteoColor, om), Series(MetColor, met)),
                labels,
                format,
                bands = bands,
            )
            notes.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (met.all { it == null }) {
                Text(
                    stringResource(R.string.compare_met_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
