// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.settings

data class SettingsUiState(
    val units: Units = Units(),
    val independentSources: Boolean = false,
    val notifications: NotificationSettings = NotificationSettings(),
)
