// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.components.PvotPullToRefreshBox
import com.prauga.pvot.designsystem.components.PvotScreen
import com.prauga.pvot.designsystem.components.button.PvotButton
import com.prauga.pvot.designsystem.components.button.PvotButtonStyle
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.Instant
import org.prauga.weather.R
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Provider

private val SKY_GAP = 150.dp
private val SHORT_SKY_GAP = 16.dp

/** The height under which a window has no room to spare for open sky. */
private val SHORT_WINDOW = 480.dp

/** Open sky above the temperature. */
@Composable
internal fun skyGap(): Dp {
    val height = LocalWindowInfo.current.containerDpSize.height
    return if (height < SHORT_WINDOW) SHORT_SKY_GAP else SKY_GAP
}

/** The selected place's forecast; [onOpenPlaces] is null when Places is already beside it. */
@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
fun ForecastScreen(
    menu: List<MenuItem>,
    onOpenPlaces: (() -> Unit)?,
    onOpenAirQuality: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForecastViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // MET's terms: fetch only while the app is in use.
    LifecycleStartEffect(state.place?.id) {
        viewModel.onEvent(ForecastEvent.Shown)
        onStopOrDispose {}
    }
    ForecastScaffold(
        state,
        menu,
        onRefresh = { viewModel.onEvent(ForecastEvent.RefreshRequested) },
        onOpenPlaces = onOpenPlaces,
        onOpenAirQuality = onOpenAirQuality,
        modifier = modifier,
    )
}

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
private fun ForecastScaffold(
    state: ForecastUiState,
    menu: List<MenuItem>,
    onRefresh: () -> Unit,
    onOpenPlaces: (() -> Unit)?,
    onOpenAirQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    val dark = isSystemInDarkTheme()
    val forecast = state.forecast
    val backdrop = remember(forecast) { forecast?.let(::backdropOf) }
    Surface(
        modifier.fillMaxSize(),
        color = background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(Modifier.fillMaxSize()) {
            // The sky fills the screen and stays put while the forecast scrolls over it.
            if (backdrop != null) WeatherBackdrop(backdrop, dark, Modifier.fillMaxSize())
            PvotPullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                val header: @Composable () -> Unit = {
                    PlaceHeader(state.place, onOpenPlaces, menu)
                }
                if (forecast != null) {
                    OnSky(backdrop?.onSky(background, dark)) {
                        ForecastContent(state, forecast, header, onRefresh, onOpenAirQuality)
                    }
                } else {
                    NoForecast(state, header, onRefresh, onOpenPlaces)
                }
            }
            StatusBarScrim(backdrop?.top(background, dark) ?: background)
            StatusBarIcons(lightBackground = backdrop?.isLight(background, dark))
        }
    }
}

private fun backdropOf(forecast: Forecast): Backdrop {
    val current = forecast.current
    val today = forecast.days.firstOrNull()
    return Backdrop.of(
        current?.condition?.value,
        current?.isDay,
        current?.time ?: Instant.now(),
        today?.sunrise,
        today?.sunset,
    )
}

@Composable
private fun NoForecast(
    state: ForecastUiState,
    header: @Composable () -> Unit,
    onRefresh: () -> Unit,
    onOpenPlaces: (() -> Unit)?,
) {
    if (!state.noPlaces && (state.loading || state.refreshing)) {
        ForecastSkeleton(header)
        return
    }
    Status(header) {
        when {
            state.noPlaces ->
                PvotEmptyContent(
                    message = stringResource(R.string.no_places),
                    actionLabel = onOpenPlaces?.let { stringResource(R.string.add_place) },
                    onAction = onOpenPlaces,
                )
            else ->
                PvotErrorContent(
                    title = stringResource(R.string.no_forecast_title),
                    message = stringResource(R.string.no_forecast_message),
                    onRetry = onRefresh,
                )
        }
    }
}

@Composable
private fun Status(header: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = PvotSpacing.L)
    ) {
        Box(Modifier.padding(top = PvotSpacing.S)) { header() }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun ForecastContent(
    state: ForecastUiState,
    forecast: Forecast,
    header: @Composable () -> Unit,
    onRefresh: () -> Unit,
    onOpenAirQuality: () -> Unit,
) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val rain = remember(forecast) { rainAhead(forecast) }
    val tiles =
        remember(forecast, state.extras, onOpenAirQuality) {
            tilesOf(forecast, state.extras, onOpenAirQuality)
        }
    PvotScreen(
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = PvotSpacing.L,
                end = PvotSpacing.L,
                top = insets.calculateTopPadding() + PvotSpacing.S,
                bottom = insets.calculateBottomPadding() + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(PvotSpacing.M),
    ) {
        item(key = "now") {
            Column(verticalArrangement = Arrangement.spacedBy(PvotSpacing.M)) {
                header()
                // Text straight on the sky starts on the line the text inside the cards does.
                Column(
                    Modifier.padding(horizontal = CardInset),
                    verticalArrangement = Arrangement.spacedBy(PvotSpacing.M),
                ) {
                    Spacer(Modifier.height(skyGap()))
                    NowBlock(forecast, state.extras)
                }
                PvotCard(Modifier.fillMaxWidth(), colors = skyCardColors()) {
                    HourlyStrip(forecast)
                }
            }
        }
        if (state.failed.containsAll(Provider.entries))
            item(key = "failed") { RefreshFailed(onRefresh) }
        if (state.extras.alerts.isNotEmpty())
            item(key = "alerts") { AlertsCard(state.extras.alerts, forecast.place.zone) }
        rain?.let { item(key = "rain") { RainChart(forecast, it) } }
        item(key = "days") { DaysCard(forecast) }
        tileRows(tiles)
        item(key = "footer") { Footer(state) }
    }
}

@Composable
private fun RefreshFailed(onRetry: () -> Unit) {
    PvotCard(Modifier.fillMaxWidth(), colors = skyCardColors()) {
        Row(
            Modifier.padding(horizontal = CardInset, vertical = PvotSpacing.M),
            horizontalArrangement = Arrangement.spacedBy(PvotSpacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.refresh_failed),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            PvotButton(
                stringResource(R.string.try_again),
                onRetry,
                style = PvotButtonStyle.Tonal,
            )
        }
    }
}
