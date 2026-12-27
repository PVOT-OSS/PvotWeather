// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import java.io.StringReader
import java.time.Instant
import java.time.OffsetDateTime
import javax.xml.parsers.DocumentBuilderFactory
import org.prauga.weather.core.model.Alert
import org.w3c.dom.Element
import org.xml.sax.InputSource

/** Reads warnings in the Common Alerting Protocol, version 1.2. */
object CapParser {
    /** The warning in [language] if it has it, else in English, else in its first one. */
    fun parse(xml: String, language: String): Alert? {
        val alert = document(xml)
        val infos = alert.children("info")
        val info =
            infos.find { it.speaks(language) }
                ?: infos.find { it.speaks("en") }
                ?: infos.firstOrNull()
        val actual = alert.text("status") == "Actual" && alert.text("msgType") != "Cancel"
        return if (info != null && actual) alert(alert.text("identifier").orEmpty(), info) else null
    }

    private fun alert(id: String, info: Element): Alert? {
        val awareness =
            info.children("parameter").find { it.text("valueName") == "awareness_level" }
        return alertLevel(awareness?.text("value"), info.text("severity"))?.let { level ->
            Alert(
                id = id,
                event = info.text("event").orEmpty(),
                level = level,
                area = info.children("area").mapNotNull { it.text("areaDesc") }.joinToString(),
                description = unwrap(info.text("description") ?: info.text("headline").orEmpty()),
                instruction = info.text("instruction")?.let(::unwrap),
                ends = info.text("expires")?.let(::instant),
                url = info.text("web")?.takeIf(::isWebPage),
                issuer = info.text("senderName") ?: "",
            )
        }
    }

    private fun document(xml: String): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val builder = factory.newDocumentBuilder()
        // A warning has no business loading anything from elsewhere.
        builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        return builder.parse(InputSource(StringReader(xml))).documentElement
    }

    private fun Element.speaks(language: String) =
        text("language")?.substringBefore('-').equals(language, ignoreCase = true)

    private fun Element.children(name: String): List<Element> =
        (0 until childNodes.length).mapNotNull { index ->
            (childNodes.item(index) as? Element)?.takeIf { it.localName == name }
        }

    private fun Element.text(name: String): String? =
        children(name).firstOrNull()?.textContent?.trim()?.ifEmpty { null }

    private fun instant(value: String): Instant? = runCatching {
        OffsetDateTime.parse(value).toInstant()
    }
        .getOrNull()
}
