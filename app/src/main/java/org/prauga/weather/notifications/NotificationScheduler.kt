// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

/** Keeps the background checks running for as long as a notification is switched on. */
interface NotificationScheduler {
    /** Starts or stops the checks to match the settings. */
    suspend fun sync()

    /** Moves the daily forecast to the time that is set now. */
    suspend fun moveDaily()
}
