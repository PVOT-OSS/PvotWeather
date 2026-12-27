// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.places

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.prauga.weather.core.data.PlaceRepository
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.network.GeocodingApi
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.fakes.FakeForecastCacheDao
import org.prauga.weather.fakes.FakeLocateCurrentPlace
import org.prauga.weather.fakes.FakePlaceDao
import org.prauga.weather.fakes.FakeSharedPreferences
import org.prauga.weather.fakes.MainDispatcherRule

class PlacesViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private var status = HttpStatusCode.OK
    private val client =
        WeatherHttp.client("PvotWeather/test (+test)", MockEngine { respond(RESULTS, status) })
    private val places = PlaceRepository(FakePlaceDao(), FakeForecastCacheDao())
    private val preferences = WeatherPreferences(FakeSharedPreferences())
    private val locate = FakeLocateCurrentPlace()
    private val testSubject by lazy {
        mainDispatcher.track(PlacesViewModel(places, GeocodingApi(client), preferences, locate))
    }

    @Test
    fun searchingFindsPlaces() = runTest {
        testSubject.onEvent(PlacesEvent.QueryChanged("Oslo"))
        val found = testSubject.state.first { it.search is SearchState.Results }.search
        assertEquals("Oslo", (found as SearchState.Results).places.single().name)
    }

    @Test
    fun aFailedSearchCanBeRetried() = runTest {
        status = HttpStatusCode.ServiceUnavailable
        testSubject.onEvent(PlacesEvent.QueryChanged("Oslo"))
        testSubject.state.first { it.search == SearchState.Failed }
        status = HttpStatusCode.OK
        testSubject.onEvent(PlacesEvent.SearchRetried)
        testSubject.state.first { it.search is SearchState.Results }
    }

    @Test
    fun addingAPlaceSelectsItAndCloses() = runTest {
        testSubject.onEvent(PlacesEvent.Added(oslo))
        assertEquals(PlacesEffect.Close, testSubject.effects.first())
        val saved = places.observeAll().first().single()
        assertEquals(saved.id, preferences.selectedPlaceId.first())
    }

    @Test
    fun myLocationAsksForPermissionFirst() = runTest {
        testSubject.onEvent(PlacesEvent.MyLocationRequested)
        assertEquals(PlacesEffect.AskForLocationPermission, testSubject.effects.first())
    }

    @Test
    fun aDenialSaysWhetherTheSystemWillAskAgain() = runTest {
        testSubject.onEvent(answer(granted = false, canAskAgain = true))
        testSubject.state.first { it.location == LocationState.DENIED }
        testSubject.onEvent(answer(granted = false, canAskAgain = false))
        testSubject.state.first { it.location == LocationState.BLOCKED }
    }

    @Test
    fun aLocationThatCannotBeFoundIsReported() = runTest {
        testSubject.onEvent(answer(granted = true, canAskAgain = true))
        testSubject.state.first { it.location == LocationState.NOT_FOUND }
    }

    @Test
    fun theLocatedPlaceIsSelected() = runTest {
        locate.hasPermission = true
        locate.place = oslo.copy(id = 7, isCurrentLocation = true)
        testSubject.onEvent(PlacesEvent.MyLocationRequested)
        assertEquals(PlacesEffect.Close, testSubject.effects.first())
        assertEquals(7L, preferences.selectedPlaceId.first())
    }

    private fun answer(granted: Boolean, canAskAgain: Boolean) =
        PlacesEvent.LocationPermissionAnswered(granted, canAskAgain)

    private companion object {
        val oslo = Place.of("Oslo", null, 59.91, 10.74, null, ZoneId.of("Europe/Oslo"))
        const val RESULTS =
            """{"results":[{"name":"Oslo","latitude":59.91,"longitude":10.74,"timezone":"Europe/Oslo"}]}"""
    }
}
