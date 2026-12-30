package com.glasssky.app.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.glasssky.app.App
import com.glasssky.app.MainActivity
import com.glasssky.app.data.Alert
import com.glasssky.app.data.Report
import com.glasssky.app.data.Spell
import com.glasssky.app.data.Units
import com.glasssky.app.data.Words
import com.glasssky.app.data.Mix
import com.glasssky.app.data.glyph
import kotlin.math.abs
import kotlin.math.min

/** Something worth a message. [key] keeps it from being said twice. */
class Notice(val alert: Alert, val key: String, val title: String, val text: String, val rain: Boolean = false)

/**
 * Says so before it happens. All of it is worked out on the phone from the
 * same forecast the window shows, and written by the app itself: Gemini may
 * only write while the app is open.
 */
object Alerts {
    fun channels(context: Context) {
        val m = context.getSystemService(NotificationManager::class.java) ?: return
        for (a in Alert.entries) m.createNotificationChannel(NotificationChannel(a.name, a.title, if (a == Alert.MORNING) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT).apply { description = a.about })
    }

    suspend fun check(app: App, report: Report, words: Words, now: Long) {
        for (n in due(report, words, app.prefs.units.value, now, app.prefs.alerts.value) { app.prefs.note("alert-$it") }) {
            // Rain that's nearly here goes on, if this phone can show something that does. Otherwise it's a message.
            if (!(n.rain && Live.about(report, now)?.let { "${it.from}" == n.key } == true && Live.update(app, report, now, true))) post(app, n, report, words, now)
            app.prefs.note("alert-${n.alert.name}", n.key)
        }
    }

    /** What there is to say right now, that hasn't been said. [last] is the key of what was last said about something. */
    fun due(r: Report, words: Words, u: Units, now: Long, on: Set<Alert>, last: (String) -> String?): List<Notice> {
        val t = r.local(now)
        val today = t.toLocalDate()
        val hour = t.hour + t.minute / 60f
        val out = ArrayList<Notice>()
        val i = r.index(now)
        fun new(a: Alert, key: String) = a in on && last(a.name) != key
        fun votes(s: Spell): String = r.said.index(s.from).let { x -> Mix.votes(r.said, x, x + s.hours.coerceIn(2, 6), 0.1f) }.let { (yes, of) -> if (yes == of) "All $of forecasts say so." else "$yes of $of forecasts say so." }

        // Rain or snow, up to two hours ahead, for people who are awake.
        val s = r.next(now, 3)?.takeIf { it.from - now <= 7800 && it.much >= 0.3f }
        if (s != null && r.spell(now) == null && hour in 6.4f..23f) {
            // The start of it moves around a little from one forecast to the next. It's still the same rain.
            val before = last(Alert.RAIN.name)?.toLongOrNull()
            if (Alert.RAIN in on && (before == null || abs(before - s.from) > 4 * 3600)) {
                val what = if (s.storm) "Thunderstorm" else if (s.snow) "Snow" else "Rain"
                val stop = if (s.until - s.from > 12 * 3600) "It goes on for the rest of the day." else "It stops around ${words.clock(s.until, now)}."
                out += Notice(Alert.RAIN, "${s.from}", if (s.from - now < 2400) "$what any minute" else "$what around ${words.clock(s.from, now)}", "$stop ${votes(s)}", true)
            }
        }
        // Snow the evening before.
        if (hour in 18f..22f) {
            val snow = r.spells.firstOrNull { it.snow && it.much >= 1f && it.from - now in 7800..30 * 3600 }
            val before = last(Alert.RAIN.name)?.toLongOrNull()
            if (snow != null && Alert.RAIN in on && (before == null || abs(before - snow.from) > 4 * 3600)) out += Notice(Alert.RAIN, "${snow.from}", "Snow ${words.sometime(snow.from)}", "About ${u.lying(snow.much)}. ${votes(snow)}", true)
        }

        // Wet streets and a night below zero.
        if (hour in 17f..22.5f && new(Alert.ICE, "$today")) {
            val night = r.hours.subList(i, min(r.hours.size, i + 15))
            val low = night.minBy { it.temp }
            val wet = r.spells.any { !it.snow && it.until > now - 9 * 3600 && it.from < low.at && it.much >= 0.3f }
            if (low.temp < -0.5f && wet) out += Notice(Alert.ICE, "$today", "Ice in the morning", "${u.degrees(low.temp)} ${words.at(low.at, now)}, and the streets are still wet. Take it slow.")
        }

        // The air.
        if (hour in 6.9f..21f && new(Alert.AIR, "$today")) {
            // Not for something that's gone again in an hour.
            val next = (0..5).mapNotNull { k -> words.dust(now + k * 3600L)?.let { k to it } }
            val (whenBad, bad) = next.maxByOrNull { it.second.ug } ?: (0 to null)
            val here = next.firstOrNull()?.second
            if (bad != null && here != null && next.count { it.second.level >= 2 } >= 4) {
                val clear = (1..18).firstOrNull { k -> (0..2).all { (words.dust(now + (k + it) * 3600L)?.level ?: 9) < 2 } }
                out += Notice(Alert.AIR, "$today", "The air’s ${if (here.level < 2) "getting " else ""}${if ((if (here.level < 2) bad else here).level == 3) "very " else ""}bad", (if (here.level < 2) "Fine dust goes up to ${bad.ug.toInt()} around ${words.clock(now + whenBad * 3600L, now)}." else if (bad.ug > here.ug * 1.3f) "Fine dust is at ${here.ug.toInt()}, and goes up to ${bad.ug.toInt()}." else "Fine dust is at ${here.ug.toInt()}.") + (clear?.let { " It gets better ${words.clock(now + it * 3600L, now).let { c -> if (it > 12) c else "around $c" }}." } ?: " It stays like that all ${if (hour >= 15f) "night" else "day"}."))
            }
        }

        // Tomorrow's a different season.
        if (hour in 17.5f..21.5f && new(Alert.COLD, "$today") && r.days.size > 1) {
            val a = r.days[0]
            val b = r.days[1]
            val high = b.high - a.high
            val low = b.low - a.low
            val d = if (abs(high) > abs(low)) high else low
            if (abs(d) >= 7f) out += Notice(Alert.COLD, "$today", if (d < 0) "A lot colder tomorrow" else "A lot warmer tomorrow", "${u.degrees(b.low)} to ${u.degrees(b.high)}. That’s ${if (d == high) u.apart(b.high, a.high) else u.apart(b.low, a.low)}° ${if (d < 0) "less" else "more"} than today.")
        }

        // Wind.
        if (hour in 6.4f..22f && new(Alert.WIND, "$today")) {
            val h = r.hours.subList(i, min(r.hours.size, i + 7)).firstOrNull { it.gust >= 17f }
            if (h != null) out += Notice(Alert.WIND, "$today", if (h.at - now < 3600) "Strong wind right now" else "Strong wind from ${words.clock(h.at, now)}", "Gusts of ${u.speed(r.hours.subList(i, min(r.hours.size, i + 9)).maxOf { it.gust })} ${u.speed.sign}. Take in what could fly away.")
        }

        // The day in a sentence or two.
        if (hour in 6.7f..9.5f && new(Alert.MORNING, "$today")) {
            val (title, text) = words.morning()
            out += Notice(Alert.MORNING, "$today", title, text)
        }
        return out
    }

    @SuppressLint("MissingPermission")
    suspend fun post(context: Context, n: Notice, r: Report, words: Words, now: Long) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        NotificationManagerCompat.from(context).notify(n.alert.ordinal + 1, build(context, n, r, words, now))
    }

    suspend fun build(context: Context, n: Notice, r: Report, words: Words, now: Long): Notification {
        // It leads to the page that it's about.
        val page = when (n.alert) { Alert.RAIN -> "RAIN"; Alert.AIR -> "DUST"; Alert.WIND -> "WIND"; Alert.COLD, Alert.ICE -> "WARMTH"; else -> "DAY" }
        val open = PendingIntent.getActivity(context, 10 + n.alert.ordinal, Intent(context, MainActivity::class.java).putExtra("page", page), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val about = r.next(now, 24)?.let { r.hour(it.from) }?.takeIf { n.rain } ?: r.right(now)
        val b = NotificationCompat.Builder(context, n.alert.name).setSmallIcon(Plain.icon(context, Plain.of(n.alert, glyph(about)))).addExtras(Plain.own).setColor(0xFF3D86F5.toInt())
            .setContentTitle(n.title).setContentText(n.text).setContentIntent(open).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_REMINDER)
        // Only where the hours say more than the words do.
        return if (n.alert == Alert.RAIN || n.alert == Alert.MORNING) with(Plain) { b.opens(Plain.open(context, n.title, n.text, r, words, App.of(context).prefs.units.value, now, n.rain)) }.build()
        else b.setStyle(NotificationCompat.BigTextStyle().bigText(n.text)).build()
    }
}
