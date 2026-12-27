// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

import java.time.LocalTime

enum class NotificationKind {
    ALERTS,
    RAIN,
    DAILY,
}

data class NotificationSettings(
    val enabled: Set<NotificationKind> = emptySet(),
    val dailyTime: LocalTime = LocalTime.MIDNIGHT,
    /** The system keeps the notifications that are on, or were just asked for, from showing. */
    val blocked: Boolean = false,
)
