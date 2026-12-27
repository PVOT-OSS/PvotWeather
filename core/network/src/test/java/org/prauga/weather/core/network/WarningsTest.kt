// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.core.network

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.prauga.weather.core.model.AlertLevel

class WarningsTest {
    @Test
    fun aCapWarningIsReadInTheAskedLanguage() {
        val alert = requireNotNull(CapParser.parse(cap(), "sk"))
        assertEquals("Hmla", alert.event)
        assertEquals("Ústav", alert.issuer)
        assertEquals(AlertLevel.ORANGE, alert.level)
        assertEquals(Instant.parse("2026-12-28T08:00:00Z"), alert.ends)
        assertEquals("One, Two", alert.area)
    }

    @Test
    fun aLanguageItLacksFallsBackToEnglish() {
        assertEquals("Fog", CapParser.parse(cap(), "hi")?.event)
    }

    @Test
    fun aMinorCancelledOrTestWarningIsNotOne() {
        val minor = cap().replace("2; yellow; Moderate", "1; green; Minor")
        assertNull(CapParser.parse(minor, "en"))
        assertNull(CapParser.parse(cap().replace("<msgType>Alert", "<msgType>Cancel"), "en"))
        assertNull(CapParser.parse(cap().replace("<status>Actual", "<status>Test"), "en"))
    }

    @Test
    fun onlyWebPagesAreLinked() {
        val alert = CapParser.parse(cap().replace("https://example.org", "intent://x"), "en")
        assertNull(alert?.url)
    }

    @Test
    fun aNationalWeatherServiceWarningKeepsItsParagraphs() {
        val alert = NwsAlertsApi.parse(NWS).single()
        assertEquals("Heavy rain is expected.\nStay away.", alert.description)
        assertEquals(AlertLevel.RED, alert.level)
        assertEquals("NWS Seattle WA", alert.issuer)
        assertEquals(Instant.parse("2026-12-28T00:00:00Z"), alert.ends)
    }

    @Test
    fun theFileInTheUsersLanguageIsPreferred() {
        val body =
            """{"features":[{"properties":{"capurl":"de-dwd-en/1.xml","rlink":"de-dwd-de/1.xml"}},
            {"properties":{"capurl":"sk-shmu-sk/2.xml"}},{"properties":{"capurl":"../../x.xml"}}]}"""
        assertEquals(listOf("de-dwd-de/1.xml", "sk-shmu-sk/2.xml"), WmoAlertsApi.files(body, "de"))
        assertEquals(listOf("de-dwd-en/1.xml", "sk-shmu-sk/2.xml"), WmoAlertsApi.files(body, "fr"))
    }

    private fun cap(): String {
        fun info(language: String, event: String, issuer: String, awareness: String) =
            """<info><language>$language</language><event>$event</event><severity>Severe</severity>
            <expires>2026-12-28T09:00:00+01:00</expires><senderName>$issuer</senderName>
            <description>Text</description><web>https://example.org</web>
            <parameter><valueName>awareness_level</valueName><value>$awareness</value></parameter>
            <area><areaDesc>One</areaDesc></area><area><areaDesc>Two</areaDesc></area></info>"""
        return """<?xml version="1.0" encoding="utf-8"?>
            <alert xmlns="urn:oasis:names:tc:emergency:cap:1.2"><identifier>1</identifier>
            <status>Actual</status><msgType>Alert</msgType>
            ${info("sk", "Hmla", "Ústav", "3; orange; Severe")}
            ${info("en-GB", "Fog", "Institute", "2; yellow; Moderate")}</alert>"""
    }

    private companion object {
        const val NWS =
            """{"features":[{"properties":{"id":"1","event":"Flood Warning","areaDesc":"King County",
            "severity":"Extreme","status":"Actual","messageType":"Alert","ends":null,
            "expires":"2026-12-27T16:00:00-08:00","senderName":"NWS Seattle WA",
            "description":"Heavy rain\nis expected.\n\nStay away."}},
            {"properties":{"id":"2","event":"Test","severity":"Severe","status":"Test"}}]}"""
    }
}
