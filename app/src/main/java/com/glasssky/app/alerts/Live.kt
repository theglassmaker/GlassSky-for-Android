package com.glasssky.app.alerts

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidPath
import com.glasssky.app.App
import com.glasssky.app.MainActivity
import com.glasssky.app.R
import com.glasssky.app.data.Alert
import com.glasssky.app.data.Glyph
import com.glasssky.app.data.Report
import com.glasssky.app.data.Spell
import com.glasssky.app.data.Words
import com.glasssky.app.ui.Glyphs
import com.glasssky.app.ui.cookie
import kotlin.math.abs

/**
 * Rain on its way, or coming down right now, as something that goes on. Since
 * Android 16 a phone keeps such a thing in sight by itself: up at the camera,
 * at the top of the notifications and on the lock screen. ColorOS shows it in
 * its capsule and in Live Space, without wanting anything of its own for that.
 *
 * It's only for what has a beginning and an end, so there's none on a day that
 * it rains all day. Older phones get the usual message with the picture.
 */
object Live {
    private const val ID = Int.MAX_VALUE - 7

    /** Apps that don't come from a store may have to be allowed this first, on a page of its own. */
    fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT >= 36 && context.getSystemService(NotificationManager::class.java)?.canPostPromotedNotifications() == true
    fun can(app: App): Boolean = app.prefs.live.value && allowed(app)

    /** Where that's allowed. */
    fun settings(context: Context) {
        if (Build.VERSION.SDK_INT < 36) return
        for (i in listOf(Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS), Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)))
            if (runCatching { context.startActivity(i.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }

    /** What's worth it: something that starts within an hour and a half, or that's over within three. */
    fun about(r: Report, now: Long): Spell? {
        r.spell(now)?.let { s -> return s.takeIf { it.until - now <= 3 * 3600 && it.much >= 0.3f } }
        return r.next(now, 2)?.takeIf { it.from - now <= 5400 && it.much >= 0.3f }
    }

    /** Puts it up, brings it up to date, or takes it away. It only makes a sound if it's [loud]. Whether it's there. */
    suspend fun update(app: App, r: Report, now: Long, loud: Boolean = false): Boolean {
        val m = app.getSystemService(NotificationManager::class.java) ?: return false
        val s = if (can(app) && app.prefs.told.value && Alert.RAIN in app.prefs.alerts.value) about(r, now) else null
        val was = app.prefs.note("live")?.toLongOrNull()
        // Swiped away it stays away, for as long as it's about the same rain.
        val gone = s != null && app.prefs.note("live-gone")?.toLongOrNull()?.let { abs(it - s.from) < 4 * 3600 } == true
        if (s == null || gone || Build.VERSION.SDK_INT < 36) {
            if (was != null) {
                m.cancel(ID)
                app.prefs.note("live", null)
                app.prefs.note("live-since", null)
            }
            return false
        }
        if (app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        // Nobody's woken up for it, and what's up already goes on quietly.
        val hour = r.local(now).hour
        if (was == null && !loud && hour !in 7..22) return false
        val since = app.prefs.note("live-since")?.toLongOrNull()?.takeIf { was != null && abs(was - s.from) < 4 * 3600 } ?: now
        app.prefs.note("live", "${s.from}")
        app.prefs.note("live-since", "$since")
        m.notify(ID, build(app, r, s, now, since, loud))
        // It moves on in small steps, whenever the phone's awake anyway.
        Watch.again(app, 8)
        return true
    }

    private fun kind(s: Spell) = if (s.storm) "Thunderstorm" else if (s.snow) "Snow" else "Rain"

    @RequiresApi(36)
    fun build(app: App, r: Report, s: Spell, now: Long, since: Long, loud: Boolean): Notification {
        val u = app.prefs.units.value
        val w = Words(r, u, now)
        val on = now >= s.from
        val what = kind(s)
        val end = s.until
        // On the lock screen nobody knows which ten that is, so it always says.
        val far = r.local(end).toLocalDate() != r.local(now).toLocalDate() && end - now > 12 * 3600
        val stops = if (far) w.clock(end, now) else w.label(end)
        val title = if (!on) (if (s.from - now < 900) "$what any minute" else "$what around ${w.label(s.from)}") else if (end - now < 900) "It’s about to stop" else "$what until about $stops"
        val then = r.next(end + 60, 72)
        val much = if (s.snow) u.lying(s.much) else u.depth(s.much)
        val text = if (!on) "Until ${if (far) "" else "about "}$stops, $much in all." else if (then == null) "After that it stays dry for days." else "After that it’s dry until ${w.clock(then.from, now)}."
        val open = PendingIntent.getActivity(app, 3, Intent(app, MainActivity::class.java).putExtra("page", "RAIN"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val gone = PendingIntent.getBroadcast(app, 3, Intent(app, Gone::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val glyph = if (s.storm) Glyph.STORM else if (s.snow) Glyph.SNOW else Glyph.RAIN
        // From when this came up until it's over: dry in a light color, and wet in a strong one.
        val until = end
        val from = maxOf(minOf(since, s.from), until - 14 * 3600)
        val dry = ((s.from - from) / 60).toInt().coerceAtLeast(0)
        val wet = ((until - maxOf(s.from, from)) / 60).toInt().coerceAtLeast(1)
        val style = Notification.ProgressStyle().setStyledByProgress(false)
            .setProgressSegments(listOfNotNull(
                if (dry > 0) Notification.ProgressStyle.Segment(dry).setColor(0xFFB4D2F5.toInt()) else null,
                Notification.ProgressStyle.Segment(wet).setColor(0xFF2F7DE1.toInt())
            )).setProgress(((now - from) / 60).toInt().coerceIn(0, dry + wet)).setProgressTrackerIcon(Icon.createWithBitmap(tracker(app, glyph)))
        // What's in the capsule next to the sign: when it starts, or until when it goes on. There's room for seven letters.
        val label = w.label(if (on) end else s.from)
        val short = if (!on) label else listOf("to $label", "to ${label.replace(" ", "")}", "–$label").first { it.length <= 7 }
        return Notification.Builder(app, Alert.RAIN.name).setSmallIcon(Icon.createWithBitmap(Plain.bitmap(app, Plain.of(glyph)))).setColor(0xFF3D86F5.toInt())
            .setContentTitle(title).setContentText(text).setSubText(r.place.name)
            .setStyle(style).setContentIntent(open).setDeleteIntent(gone).setOngoing(true).setOnlyAlertOnce(!loud).setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setCategory(Notification.CATEGORY_PROGRESS)
            .setShortCriticalText(short)
            // It's gone by itself if nobody comes back to it.
            .setTimeoutAfter((end - now + 900) * 1000)
            .addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true); putAll(Plain.own) })
            .build()
    }

    /** The cookie that goes along the bar. */
    private fun tracker(context: Context, g: Glyph): Bitmap {
        val px = (28 * context.resources.displayMetrics.density).toInt().coerceAtLeast(56)
        return Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { b ->
            val c = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F5FB4.toInt() }
            c.drawPath(cookie(Size(px.toFloat(), px.toFloat()), -90f).asAndroidPath(), p)
            p.color = -1
            val s = px * 0.60f
            c.drawPath(android.graphics.Path(Glyphs.of(g).asAndroidPath()).apply { transform(Matrix().apply { setScale(s / 24f, s / 24f); postTranslate((px - s) / 2, (px - s) / 2) }) }, p)
        }
    }

    /** Swiped away. Not again for this rain. */
    class Gone : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = App.of(context)
            app.prefs.note("live")?.let { app.prefs.note("live-gone", it) }
            app.prefs.note("live", null)
        }
    }
}
