// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import org.prauga.weather.core.model.AlertLevel

/**
 * The level of a warning from Europe's "2; yellow; Moderate" [awareness], else from its CAP
 * [severity]; null for minor and unknown ones, which are not worth a warning.
 */
internal fun alertLevel(awareness: String?, severity: String?): AlertLevel? =
    when (awareness?.split(";")?.getOrNull(1)?.trim() ?: severity) {
        "yellow",
        "Moderate" -> AlertLevel.YELLOW
        "orange",
        "Severe" -> AlertLevel.ORANGE
        "red",
        "Extreme" -> AlertLevel.RED
        else -> null
    }

internal fun isWebPage(url: String): Boolean =
    url.startsWith("https://") || url.startsWith("http://")

/** Joins lines that were only broken to fit a width, and keeps the paragraphs. */
internal fun unwrap(text: String): String =
    text.trim().split(Regex("\\n\\s*\\n")).joinToString("\n") { paragraph ->
        paragraph.replace(Regex("\\s+"), " ").trim()
    }
