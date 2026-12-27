// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** How far down the scrim stays solid before it fades out. */
private const val SCRIM_SOLID_TO = 0.6f

/** Fades content scrolling under the status bar into [color], the colour behind it. */
@Composable
internal fun StatusBarScrim(color: Color) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier.fillMaxWidth()
            .height(top + 12.dp)
            .background(
                Brush.verticalGradient(SCRIM_SOLID_TO to color, 1f to color.copy(alpha = 0f))
            )
    )
}

/**
 * Colours the status-bar icons for [lightBackground]: dark icons over a light one, light icons over
 * a dark one, or the theme's own choice when null. Puts the theme's choice back on leaving.
 */
@Composable
internal fun StatusBarIcons(lightBackground: Boolean?) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    val themeDefault = remember(controller) { controller.isAppearanceLightStatusBars }
    DisposableEffect(controller, lightBackground) {
        controller.isAppearanceLightStatusBars = lightBackground ?: themeDefault
        onDispose { controller.isAppearanceLightStatusBars = themeDefault }
    }
}
