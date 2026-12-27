// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import android.content.SharedPreferences
import androidx.core.content.edit
import java.time.Instant

/** What was already announced, so that nothing is announced twice. */
class NotificationLog(private val prefs: SharedPreferences) {
    var alerts: Set<String>
        get() = prefs.getStringSet(ALERTS, null).orEmpty().toSet()
        set(value) = prefs.edit { putStringSet(ALERTS, value) }

    var rainAt: Instant
        get() = Instant.ofEpochMilli(prefs.getLong(RAIN, 0))
        set(value) = prefs.edit { putLong(RAIN, value.toEpochMilli()) }

    private companion object {
        const val ALERTS = "alerts"
        const val RAIN = "rain_at"
    }
}
