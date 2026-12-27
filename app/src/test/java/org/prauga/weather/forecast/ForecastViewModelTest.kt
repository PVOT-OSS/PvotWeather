// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.forecast

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.prauga.weather.core.data.ExtrasRepository
import org.prauga.weather.core.data.ForecastRepository
import org.prauga.weather.core.data.PlaceRepository
import org.prauga.weather.core.data.SelectedPlace
import org.prauga.weather.core.data.WeatherPreferences
import org.prauga.weather.core.data.WorldAlerts
import org.prauga.weather.core.model.Place
import org.prauga.weather.core.model.Provider
import org.prauga.weather.core.network.AirQualityApi
import org.prauga.weather.core.network.ArchiveApi
import org.prauga.weather.core.network.MetNorwayApi
import org.prauga.weather.core.network.NwsAlertsApi
import org.prauga.weather.core.network.OpenMeteoApi
import org.prauga.weather.core.network.OpenMeteoExtrasApi
import org.prauga.weather.core.network.WeatherHttp
import org.prauga.weather.core.network.WmoAlertsApi
import org.prauga.weather.fakes.FakeForecastCacheDao
import org.prauga.weather.fakes.FakeLocateCurrentPlace
import org.prauga.weather.fakes.FakePlaceDao
import org.prauga.weather.fakes.FakeSharedPreferences
import org.prauga.weather.fakes.MainDispatcherRule
import org.prauga.weather.widget.WidgetUpdater

class ForecastViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val cache = FakeForecastCacheDao()
    private val places = PlaceRepository(FakePlaceDao(), cache)
    private val preferences = WeatherPreferences(FakeSharedPreferences())
    private val forecastRequests = CopyOnWriteArrayList<String?>()
    private var status = HttpStatusCode.OK
    private var hangsAt: String? = null

    private val client =
        WeatherHttp.client(
            "PvotWeather/test (+test)",
            MockEngine { request ->
                val latitude = request.url.parameters["latitude"]
                if (request.url.host == "api.open-meteo.com") forecastRequests += latitude
                if (latitude != null && latitude == hangsAt) awaitCancellation()
                val body = if (request.url.host == "api.open-meteo.com") OPEN_METEO else MET_NORWAY
                respond(body, status)
            },
        )

    private fun viewModel(widgets: WidgetUpdater = WidgetUpdater {}): ForecastViewModel {
        val metNorway = MetNorwayApi(client)
        val viewModel =
            ForecastViewModel(
                ForecastRepository(cache, OpenMeteoApi(client), metNorway),
                ExtrasRepository(
                    cache,
                    metNorway,
                    ArchiveApi(client),
                    AirQualityApi(client),
                    OpenMeteoExtrasApi(client),
                    WorldAlerts(cache, NwsAlertsApi(client), WmoAlertsApi(client), { "en" }),
                    { "en" },
                ),
                SelectedPlace(places, preferences),
                preferences,
                FakeLocateCurrentPlace(),
                widgets,
            )
        return mainDispatcher.track(viewModel)
    }

    @Test
    fun withoutPlacesItSaysSo() = runTest {
        val state = viewModel().state.first { !it.loading }
        assertTrue(state.noPlaces)
    }

    @Test
    fun showingItFetchesTheForecast() = runTest {
        places.add(place("Bengaluru", BENGALURU))
        val testSubject = viewModel()
        testSubject.onEvent(ForecastEvent.Shown)
        val state = testSubject.state.first { it.fetchedAt.size == 2 && !it.refreshing }
        assertEquals("Bengaluru", state.place?.name)
        assertEquals(emptySet<Provider>(), state.failed)
    }

    @Test
    fun bothSourcesFailingIsReported() = runTest {
        status = HttpStatusCode.InternalServerError
        places.add(place("Bengaluru", BENGALURU))
        val testSubject = viewModel()
        testSubject.onEvent(ForecastEvent.Shown)
        val state = testSubject.state.first { it.failed.isNotEmpty() }
        assertEquals(Provider.entries.toSet(), state.failed)
    }

    @Test
    fun anotherPlaceIsFetchedWhileTheFirstIsStillLoading() = runTest {
        hangsAt = Place.format(BENGALURU)
        places.add(place("Bengaluru", BENGALURU))
        val testSubject = viewModel()
        testSubject.onEvent(ForecastEvent.Shown)
        testSubject.state.first { it.refreshing }
        preferences.selectPlace(places.add(place("Cairo", CAIRO)))
        testSubject.onEvent(ForecastEvent.Shown)
        val state = testSubject.state.first { it.place?.name == "Cairo" && it.fetchedAt.size == 2 }
        assertEquals(emptySet<Provider>(), state.failed)
        assertTrue(Place.format(CAIRO) in forecastRequests)
    }

    @Test
    fun aWidgetThatCannotBeDrawnDoesNotStopTheRefresh() = runTest {
        places.add(place("Bengaluru", BENGALURU))
        val testSubject = viewModel(widgets = { error("No widget host") })
        testSubject.onEvent(ForecastEvent.Shown)
        testSubject.state.first { it.fetchedAt.size == 2 && !it.refreshing }
    }

    private fun place(name: String, latitude: Double) =
        Place.of(name, null, latitude, 31.2, null, ZoneId.of("UTC"))

    private companion object {
        const val BENGALURU = 12.97
        const val CAIRO = 30.04
        const val OPEN_METEO =
            """{"timezone":"UTC","hourly":{"time":[1793779200],"temperature_2m":[28.0]}}"""
        const val MET_NORWAY = """{"properties":{"timeseries":[]}}"""
    }
}
