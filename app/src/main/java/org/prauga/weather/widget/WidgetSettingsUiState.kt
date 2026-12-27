// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import org.prauga.weather.core.model.Place

data class WidgetSettingsUiState(
    val places: List<Place> = emptyList(),
    val settings: WidgetSettings = WidgetSettings(),
)
