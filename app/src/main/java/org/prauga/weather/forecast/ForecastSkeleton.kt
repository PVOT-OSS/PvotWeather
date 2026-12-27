// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.prauga.pvot.designsystem.components.PvotSkeleton
import com.prauga.pvot.designsystem.theme.PvotShapes
import com.prauga.pvot.designsystem.theme.PvotSpacing
import org.prauga.weather.R

/** Where the forecast will be, while a place's first one loads. */
@Composable
internal fun ForecastSkeleton(header: @Composable () -> Unit) {
    val loading = stringResource(R.string.loading_forecast)
    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = PvotSpacing.L, end = PvotSpacing.L, top = PvotSpacing.S)
    ) {
        header()
        Column(
            Modifier.clearAndSetSemantics { contentDescription = loading },
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.M),
        ) {
            Spacer(Modifier.height(skyGap()))
            PvotSkeleton(Modifier.padding(start = CardInset).size(width = 132.dp, height = 96.dp))
            PvotSkeleton(Modifier.padding(start = CardInset).size(width = 180.dp, height = 20.dp))
            PvotSkeleton(Modifier.fillMaxWidth().height(144.dp), PvotShapes.Card)
            PvotSkeleton(Modifier.fillMaxWidth().weight(1f), PvotShapes.Card)
        }
    }
}
