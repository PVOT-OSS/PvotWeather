// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.prauga.weather.core.data.PlaceRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.Place
import org.prauga.weather.fakes.FakeForecastCacheDao
import org.prauga.weather.fakes.FakePlaceDao
import org.prauga.weather.fakes.FakeSharedPreferences

class WidgetPlacesTest {
    private val places = PlaceRepository(FakePlaceDao(), FakeForecastCacheDao())
    private val preferences = WeatherPreferences(FakeSharedPreferences())
    private val store = WidgetSettingsStore(FakeSharedPreferences())
    private val testSubject = WidgetPlaces(places, SelectedPlace(places, preferences), store)

    @Test
    fun itFollowsTheAppUntilItHasItsOwnPlace() = runTest {
        val oslo = places.add(place("Oslo", 59.91))
        preferences.selectPlace(places.add(place("Cairo", 30.04)))
        assertEquals("Cairo", testSubject.observe(WIDGET).first()?.name)
        store.set(WIDGET, WidgetSettings(placeId = oslo))
        assertEquals("Oslo", testSubject.observe(WIDGET).first()?.name)
    }

    @Test
    fun itFollowsTheAppAgainOnceItsPlaceIsRemoved() = runTest {
        val oslo = places.add(place("Oslo", 59.91))
        places.add(place("Cairo", 30.04))
        store.set(WIDGET, WidgetSettings(placeId = oslo))
        places.remove(oslo)
        assertEquals("Cairo", testSubject.observe(WIDGET).first()?.name)
    }

    private fun place(name: String, latitude: Double) =
        Place.of(name, null, latitude, 10.0, null, ZoneId.of("UTC"))

    private companion object {
        const val WIDGET = 5
    }
}
