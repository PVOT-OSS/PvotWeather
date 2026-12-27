// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlin.coroutines.cancellation.CancellationException
import kotlin.reflect.KClass

object WidgetPreviews {
    private val receivers =
        listOf(
            ForecastWidgetReceiver::class,
            HourlyWidgetReceiver::class,
            DailyWidgetReceiver::class,
            DetailsWidgetReceiver::class,
            SunWidgetReceiver::class,
        )

    suspend fun publish(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        if (prefs.getLong(KEY_INSTALLED, 0) == installed) return
        val manager = GlanceAppWidgetManager(context)
        val published = receivers.map { manager.publish(it) }.all { it }
        if (published) prefs.edit { putLong(KEY_INSTALLED, installed) }
    }

    // A preview the system won't take is tried again on the next start.
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    @Suppress("TooGenericExceptionCaught")
    private suspend fun GlanceAppWidgetManager.publish(
        receiver: KClass<out WeatherWidgetReceiver>
    ): Boolean =
        try {
            setWidgetPreviews(receiver) == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

    private const val PREFS = "widget_previews"
    private const val KEY_INSTALLED = "published_for_install"
}
