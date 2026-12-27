// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.components.list.PvotPreferenceRow
import com.prauga.pvot.designsystem.components.list.PvotSwitchRow
import com.prauga.pvot.designsystem.components.picker.PvotTimePickerDialog
import java.time.LocalTime
import org.prauga.weather.R
import org.prauga.weather.forecast.Formats

@Composable
internal fun NotificationSettingsGroup(
    settings: NotificationSettings,
    onEvent: (SettingsEvent) -> Unit,
) {
    PvotListGroup(title = stringResource(R.string.notifications)) {
        if (settings.blocked) item { Blocked() }
        NotificationKind.entries.forEach { kind ->
            item {
                PvotSwitchRow(
                    title = stringResource(kind.title),
                    summary = stringResource(kind.summary),
                    checked = kind in settings.enabled,
                    onCheckedChange = { onEvent(SettingsEvent.NotificationToggled(kind, it)) },
                )
            }
        }
        if (NotificationKind.DAILY in settings.enabled) {
            item { DailyTime(settings.dailyTime) { onEvent(SettingsEvent.DailyTimePicked(it)) } }
        }
    }
}

private val NotificationKind.title: Int
    get() =
        when (this) {
            NotificationKind.ALERTS -> R.string.notify_alerts
            NotificationKind.RAIN -> R.string.notify_rain
            NotificationKind.DAILY -> R.string.notify_daily
        }

private val NotificationKind.summary: Int
    get() =
        when (this) {
            NotificationKind.ALERTS -> R.string.notify_alerts_summary
            NotificationKind.RAIN -> R.string.notify_rain_summary
            NotificationKind.DAILY -> R.string.notify_daily_summary
        }

@Composable
private fun Blocked() {
    val context = LocalContext.current
    PvotListRow(
        title = stringResource(R.string.notifications_blocked),
        supportingText = stringResource(R.string.notifications_blocked_summary),
        onClick = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        },
    )
}

@Composable
private fun DailyTime(time: LocalTime, onPick: (LocalTime) -> Unit) {
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    var picking by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.notify_daily_time)
    PvotPreferenceRow(title, { picking = true }, value = Formats.clock(time, is24))
    PvotTimePickerDialog(
        visible = picking,
        initial = time,
        onDismiss = { picking = false },
        onConfirm = {
            picking = false
            onPick(it)
        },
        title = title,
    )
}
