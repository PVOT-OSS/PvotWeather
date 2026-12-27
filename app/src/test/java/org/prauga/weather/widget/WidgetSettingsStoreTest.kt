// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.weather.fakes.FakeSharedPreferences

class WidgetSettingsStoreTest {
    private val testSubject = WidgetSettingsStore(FakeSharedPreferences())

    @Test
    fun aNewWidgetFollowsTheAppAndIsOpaque() {
        assertEquals(WidgetSettings(placeId = null, opacity = 100), testSubject.get(5))
    }

    @Test
    fun widgetsKeepTheirOwnSettings() {
        testSubject.set(5, WidgetSettings(placeId = 2, opacity = 40))
        assertEquals(WidgetSettings(placeId = 2, opacity = 40), testSubject.get(5))
        assertEquals(WidgetSettings(), testSubject.get(6))
    }

    @Test
    fun aRemovedWidgetLeavesNothingBehind() {
        testSubject.set(5, WidgetSettings(placeId = 2, opacity = 40))
        testSubject.remove(intArrayOf(5))
        assertEquals(WidgetSettings(), testSubject.get(5))
    }

    @Test
    fun settingsFollowRestoredWidgetsEvenWhenTheIdsOverlap() {
        testSubject.set(5, WidgetSettings(placeId = 1))
        testSubject.set(6, WidgetSettings(placeId = 2))
        testSubject.move(from = intArrayOf(5, 6), to = intArrayOf(6, 7))
        assertEquals(WidgetSettings(), testSubject.get(5))
        assertEquals(WidgetSettings(placeId = 1), testSubject.get(6))
        assertEquals(WidgetSettings(placeId = 2), testSubject.get(7))
    }
}
