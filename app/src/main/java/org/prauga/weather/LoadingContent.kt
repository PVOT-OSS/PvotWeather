// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import com.prauga.pvot.coreui.PvotLoadingContent
import kotlinx.coroutines.delay

/** Data that is already on the phone arrives sooner than this. */
private const val PATIENCE_MILLIS = 300L

/** A spinner in the middle of a list, but only once waiting is worth mentioning. */
@Composable
fun LoadingContent(modifier: Modifier = Modifier) {
    val waiting by
        produceState(initialValue = false) {
            delay(PATIENCE_MILLIS)
            value = true
        }
    CentredContent(modifier) { if (waiting) PvotLoadingContent() }
}
