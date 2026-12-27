// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.prauga.pvot.designsystem.theme.PvotSpacing

/** A loading, empty or error state in the middle of a list's width. */
@Composable
fun CentredContent(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().padding(vertical = PvotSpacing.L),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
