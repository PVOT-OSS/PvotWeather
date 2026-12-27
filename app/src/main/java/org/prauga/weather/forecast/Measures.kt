// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.prauga.weather.R
import org.prauga.weather.settings.LocalUnits
import org.prauga.weather.settings.rainSymbol
import org.prauga.weather.settings.snowSymbol
import org.prauga.weather.settings.symbol

@Composable
internal fun rainText(mm: Double): String {
    val unit = LocalUnits.current.precipitation
    return stringResource(
        R.string.value_unit,
        Formats.precipitation(mm, unit),
        stringResource(unit.rainSymbol),
    )
}

@Composable
internal fun snowDepthText(metres: Double): String {
    val unit = LocalUnits.current.precipitation
    return stringResource(
        R.string.value_unit,
        Formats.snowDepth(metres, unit),
        stringResource(unit.snowSymbol),
    )
}

@Composable internal fun snowUnit() = stringResource(LocalUnits.current.precipitation.snowSymbol)

@Composable
internal fun snowfall(cm: Double) = Formats.snowfall(cm, LocalUnits.current.precipitation)

@Composable
internal fun visibilityText(metres: Double): String {
    val unit = LocalUnits.current.distance
    return stringResource(
        R.string.value_unit,
        Formats.visibility(metres, unit),
        stringResource(unit.symbol),
    )
}

@Composable
internal fun degrees(celsius: Double): Int =
    Formats.degrees(celsius, LocalUnits.current.temperature)

@Composable
internal fun wind(metresPerSecond: Double): Int =
    Formats.wind(metresPerSecond, LocalUnits.current.wind)
