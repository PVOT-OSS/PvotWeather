// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.prauga.pvot.designsystem.components.PvotCard
import com.prauga.pvot.designsystem.theme.PvotSpacing
import java.time.ZoneId
import org.prauga.weather.R
import org.prauga.weather.core.model.Provider

@Composable
internal fun Footer(state: ForecastUiState) {
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val zone = ZoneId.systemDefault()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    PvotCard(Modifier.fillMaxWidth(), colors = skyCardColors()) {
        Column(
            Modifier.padding(CardInset),
            verticalArrangement = Arrangement.spacedBy(PvotSpacing.S),
        ) {
            when {
                Provider.MET_NORWAY in state.failed && Provider.OPEN_METEO !in state.failed ->
                    Text(
                        stringResource(R.string.met_failed),
                        style = MaterialTheme.typography.bodySmall,
                    )
                Provider.OPEN_METEO in state.failed && Provider.MET_NORWAY !in state.failed ->
                    Text(
                        stringResource(R.string.open_meteo_failed),
                        style = MaterialTheme.typography.bodySmall,
                    )
            }
            state.fetchedAt.values.maxOrNull()?.let {
                Text(
                    stringResource(R.string.updated_at, Formats.time(it, zone, is24)),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
            Attribution(muted)
        }
    }
}

@Composable
private fun Attribution(color: Color) {
    val template = stringResource(R.string.attribution)
    val links =
        listOf(
            stringResource(R.string.attribution_open_meteo) to "https://open-meteo.com/",
            stringResource(R.string.attribution_met) to "https://api.met.no/",
            stringResource(R.string.attribution_licence) to
                "https://creativecommons.org/licenses/by/4.0/",
        )
    val linkStyle = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        var last = 0
        Regex("%(\\d)\\\$s").findAll(template).forEach { match ->
            append(template.substring(last, match.range.first))
            val (label, url) = links[match.groupValues[1].toInt() - 1]
            withLink(LinkAnnotation.Url(url, linkStyle)) { append(label) }
            last = match.range.last + 1
        }
        append(template.substring(last))
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}
