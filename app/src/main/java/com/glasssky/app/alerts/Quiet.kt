package com.glasssky.app.alerts

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.glasssky.app.App
import com.glasssky.app.MainActivity
import com.glasssky.app.data.Clock
import com.glasssky.app.data.Report
import com.glasssky.app.ui.Hours
import com.glasssky.app.widget.later

/**
 * A card with the weather that's always there, on the lock screen and among
 * the notifications. It makes no sound, and only ever changes what it says.
 */
object Quiet {
    private const val ID = 90
    private const val CHANNEL = "CARD"

    fun channel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(NotificationChannel(CHANNEL, "Card on the lock screen", NotificationManager.IMPORTANCE_LOW).apply {
            description = "The weather, always there, without a sound"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
    }

    /** Brings it up to date, or takes it away. */
    suspend fun update(app: App) {
        val m = NotificationManagerCompat.from(app)
        val place = app.prefs.place()
        if (!app.prefs.card.value || place == null) return m.cancel(ID)
        if (Build.VERSION.SDK_INT >= 33 && app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val now = Clock.now()
        // Somebody swiped it away. That's for today.
        if (app.prefs.note("card-gone")?.toLongOrNull()?.let { now < it } == true) return
        val report = app.weather.load(place) ?: return
        m.notify(ID, build(app, report, now))
    }

    suspend fun build(app: App, r: Report, now: Long): Notification {
        val h = Hours.of(r, app.prefs.units.value, now)
        val m = h.moments.first()
        val tap = PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val gone = PendingIntent.getBroadcast(app, 0, Intent(app, Gone::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val title = "${m.temp}, ${m.line.replaceFirstChar { it.lowercase() }}"
        val b = NotificationCompat.Builder(app, CHANNEL).setSmallIcon(Plain.icon(app, Plain.of(m.glyph))).addExtras(Plain.own).setColor(0xFF3D86F5.toInt())
            .setContentTitle(title).setContentText(m.sub).setSubText(r.place.name)
            .setContentIntent(tap).setDeleteIntent(gone).setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setShowWhen(false).setLocalOnly(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setCategory(NotificationCompat.CATEGORY_STATUS).setPriority(NotificationCompat.PRIORITY_LOW)
        return with(Plain) { b.opens(open(app, title, m.sub, r, h.words, h.units, now, false)) }.build()
    }

    /** The phone has started again, or there's a new version: the card's gone then, and comes back. */
    class Boot : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = App.of(context)
            if (!app.prefs.card.value) return
            later { update(app) }
        }
    }

    /** Not again before the next morning. */
    class Gone : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val t = java.time.ZonedDateTime.now().plusDays(1).withHour(5).withMinute(0)
            App.of(context).prefs.note("card-gone", "${t.toEpochSecond()}")
        }
    }
}
