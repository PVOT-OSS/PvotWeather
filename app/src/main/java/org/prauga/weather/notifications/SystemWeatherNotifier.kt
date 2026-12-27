// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import org.prauga.weather.MainActivity
import org.prauga.weather.R
import org.prauga.weather.core.model.Alert
import org.prauga.weather.core.model.Forecast
import org.prauga.weather.core.model.Place
import org.prauga.weather.forecast.Formats
import org.prauga.weather.forecast.Levels
import org.prauga.weather.settings.UnitsSource
import org.prauga.weather.widget.WidgetIcons
import org.prauga.weather.widget.WidgetText

private const val RAIN_ID = 1
private const val DAILY_ID = 2
private const val ALERT_ID = 3

/** How long a note about rain stays once the rain should have begun. */
private const val RAIN_LINGERS_MINUTES = 30

class SystemWeatherNotifier
@Inject
constructor(@ApplicationContext private val context: Context, private val units: UnitsSource) :
    WeatherNotifier {
    private val manager = NotificationManagerCompat.from(context)

    override val allowed: Boolean
        get() =
            manager.areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PermissionChecker.PERMISSION_GRANTED)

    override fun alert(place: Place, alert: Alert) {
        val until =
            alert.ends?.let {
                val is24 = DateFormat.is24HourFormat(context)
                val today = LocalDate.now(place.zone)
                val time = Formats.timeOrDay(it, place.zone, is24, today)
                context.getString(R.string.alert_until, time)
            }
        val summary =
            listOfNotNull(name(place), until, alert.issuer.ifEmpty { null }).joinToString(" · ")
        val title = context.getString(Levels.alert(alert.level)) + " · " + alert.event
        val text =
            listOf(summary, alert.area, alert.description)
                .filter { it.isNotEmpty() }
                .joinToString("\n")
        post(alert.key, ALERT_ID, Channel.ALERTS, R.drawable.ic_w_storm, alert.ends) {
            setContentTitle(title)
            setContentText(summary)
            setStyle(NotificationCompat.BigTextStyle().bigText(text))
        }
    }

    override fun rain(place: Place, minutes: Int) {
        val gone = Instant.now() + Duration.ofMinutes(minutes + RAIN_LINGERS_MINUTES.toLong())
        post(null, RAIN_ID, Channel.RAIN, R.drawable.ic_w_umbrella, gone) {
            setContentTitle(context.getString(R.string.rain_starting, minutes))
            setContentText(name(place))
        }
    }

    override suspend fun daily(forecast: Forecast) {
        val today = forecast.days.firstOrNull() ?: return
        val text = WidgetText(context, units.units.first())
        val condition = today.condition?.value
        val high = today.temperatureMax?.value
        val low = today.temperatureMin?.value
        val parts =
            listOfNotNull(
                if (high != null && low != null) text.highLow(high, low) else null,
                today.precipitationProbability?.let {
                    context.getString(R.string.daily_rain_chance, text.percent(it.value))
                },
            )
        val icon = WidgetIcons.of(condition, isDay = true)
        post(null, DAILY_ID, Channel.DAILY, icon, gone = null) {
            setContentTitle(
                condition?.let {
                    val words = context.getString(Formats.condition(it, isDay = true))
                    context.getString(R.string.daily_title, name(forecast.place), words)
                } ?: name(forecast.place)
            )
            setContentText(parts.joinToString(" · "))
        }
    }

    private fun name(place: Place) =
        place.name.ifBlank { context.getString(R.string.current_location) }

    @SuppressLint("MissingPermission") // allowed checks it.
    private fun post(
        tag: String?,
        id: Int,
        channel: Channel,
        @DrawableRes icon: Int,
        gone: Instant?,
        content: NotificationCompat.Builder.() -> Unit,
    ) {
        if (!allowed) return
        manager.createNotificationChannel(
            NotificationChannel(channel.id, context.getString(channel.title), channel.importance)
        )
        val open =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val builder =
            NotificationCompat.Builder(context, channel.id)
                .setSmallIcon(icon)
                .setContentIntent(open)
                .setAutoCancel(true)
                .apply(content)
        gone?.let {
            builder.setTimeoutAfter(Duration.between(Instant.now(), it).toMillis().coerceAtLeast(1))
        }
        manager.notify(tag, id, builder.build())
    }

    private enum class Channel(val id: String, @StringRes val title: Int, val importance: Int) {
        ALERTS("alerts", R.string.notify_alerts, NotificationManager.IMPORTANCE_HIGH),
        RAIN("rain", R.string.notify_rain, NotificationManager.IMPORTANCE_DEFAULT),
        DAILY("daily", R.string.notify_daily, NotificationManager.IMPORTANCE_LOW),
    }
}
