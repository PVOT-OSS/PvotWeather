// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** Each widget's settings, by its app widget id. */
class WidgetSettingsStore(private val prefs: SharedPreferences) {
    fun get(widgetId: Int): WidgetSettings =
        WidgetSettings(
            placeId = prefs.getLong(place(widgetId), 0).takeIf { it != 0L },
            opacity = prefs.getInt(opacity(widgetId), WidgetSettings.OPAQUE),
        )

    fun observe(widgetId: Int): Flow<WidgetSettings> = callbackFlow {
        trySend(get(widgetId))
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(get(widgetId))
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
        .conflate()
        .distinctUntilChanged()

    fun set(widgetId: Int, settings: WidgetSettings) = prefs.edit { put(widgetId, settings) }

    fun remove(widgetIds: IntArray) = prefs.edit { widgetIds.forEach { drop(it) } }

    /**
     * After a restore the system gives the widgets new ids: [from] each old one [to] its new one.
     */
    fun move(from: IntArray, to: IntArray) {
        val settings = from.map(::get)
        prefs.edit {
            from.forEach { drop(it) }
            to.zip(settings).forEach { (widgetId, moved) -> put(widgetId, moved) }
        }
    }

    private fun SharedPreferences.Editor.put(widgetId: Int, settings: WidgetSettings) {
        putLong(place(widgetId), settings.placeId ?: 0)
        putInt(opacity(widgetId), settings.opacity)
    }

    private fun SharedPreferences.Editor.drop(widgetId: Int) {
        remove(place(widgetId))
        remove(opacity(widgetId))
    }

    private fun place(widgetId: Int) = "place_$widgetId"

    private fun opacity(widgetId: Int) = "opacity_$widgetId"
}
