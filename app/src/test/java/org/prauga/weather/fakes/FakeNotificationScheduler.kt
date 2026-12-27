// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.fakes

import org.prauga.weather.notifications.NotificationScheduler

class FakeNotificationScheduler : NotificationScheduler {
    var syncs = 0
    var moves = 0

    override suspend fun sync() {
        syncs++
    }

    override suspend fun moveDaily() {
        moves++
    }
}
