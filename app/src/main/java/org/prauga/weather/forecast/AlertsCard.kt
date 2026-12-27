// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.LocalDate
import java.time.ZoneId
import org.prauga.weather.R
import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.AlertLevel
import org.prauga.weather.theme.WeatherColorsDefaults

/** Some services list every county; a tap shows the rest when the warning has no page. */
private const val AREA_LINES = 2
private const val DESCRIPTION_LINES = 8

@Suppress("UnstableCollections") // Strong skipping compares these lists by instance.
@Composable
internal fun AlertsCard(alerts: List<Alert>, zone: ZoneId) {
    Column(verticalArrangement = Arrangement.spacedBy(PvotSpacing.S)) {
        alerts
            .sortedByDescending { it.level }
            .forEach { alert ->
                AlertCard(alert, zone)
            }
    }
}

@Composable
private fun AlertCard(alert: Alert, zone: ZoneId) {
    val uriHandler = LocalUriHandler.current
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    var whole by rememberSaveable(alert.id) { mutableStateOf(false) }
    PvotCard(
        Modifier.fillMaxWidth(),
        onClick = { alert.url?.let(uriHandler::openUri) ?: run { whole = !whole } },
        colors = skyCardColors(),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(alertColor(alert.level)))
            Column(
                Modifier.padding(PvotSpacing.L),
                verticalArrangement = Arrangement.spacedBy(PvotSpacing.XS),
            ) {
                Text(
                    stringResource(Levels.alert(alert.level)) + " · " + alert.event,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    listOfNotNull(
                            alert.ends?.let {
                                stringResource(
                                    R.string.alert_until,
                                    Formats.timeOrDay(it, zone, is24, LocalDate.now(zone)),
                                )
                            },
                            alert.area.ifEmpty { null },
                        )
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (whole) Int.MAX_VALUE else AREA_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    alert.description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (whole) Int.MAX_VALUE else DESCRIPTION_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.alert_source, alert.issuer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun alertColor(level: AlertLevel) =
    when (level) {
        AlertLevel.YELLOW -> WeatherColorsDefaults.Colors.alertYellow
        AlertLevel.ORANGE -> WeatherColorsDefaults.Colors.alertOrange
        AlertLevel.RED -> WeatherColorsDefaults.Colors.alertRed
    }
