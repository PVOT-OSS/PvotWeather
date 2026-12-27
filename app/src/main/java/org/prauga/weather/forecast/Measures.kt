// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.prauga.weather.R
import org.prauga.weather.core.model.TemperatureUnit
import org.prauga.weather.settings.LocalUnits

@Composable
internal fun imperial(): Boolean = LocalUnits.current.temperature == TemperatureUnit.FAHRENHEIT

@Composable
private fun unit(@StringRes metric: Int, @StringRes us: Int): String =
    stringResource(if (imperial()) us else metric)

@Composable internal fun rainUnit() = unit(R.string.unit_mm, R.string.unit_in)

@Composable
internal fun rainText(mm: Double) =
    stringResource(R.string.value_unit, Formats.precipitation(mm, imperial()), rainUnit())

@Composable internal fun snowUnit() = unit(R.string.unit_cm, R.string.unit_in)

@Composable
internal fun snowDepthText(metres: Double) =
    stringResource(R.string.value_unit, Formats.snowDepth(metres, imperial()), snowUnit())

@Composable internal fun snowfall(cm: Double) = Formats.snowfall(cm, imperial())

@Composable
internal fun visibilityText(metres: Double) =
    stringResource(
        R.string.value_unit,
        Formats.visibility(metres, imperial()),
        unit(R.string.unit_km, R.string.unit_mi),
    )

@Composable
internal fun degrees(celsius: Double): Int =
    Formats.degrees(celsius, LocalUnits.current.temperature)

@Composable
internal fun wind(metresPerSecond: Double): Int =
    Formats.wind(metresPerSecond, LocalUnits.current.wind)
