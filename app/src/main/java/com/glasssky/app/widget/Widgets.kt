package com.glasssky.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.glasssky.app.App
import com.glasssky.app.MainActivity
import com.glasssky.app.R
import com.glasssky.app.data.Clock
import com.glasssky.app.data.Place
import com.glasssky.app.data.Sun
import com.glasssky.app.ui.Hours
import com.glasssky.app.ui.SPAN
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Goes on after the call that started it is over. Android wants to hear within
 * ten seconds that it's done, so it hears that after eight, even if there's
 * something left to paint by then.
 */
internal fun BroadcastReceiver.later(what: suspend () -> Unit) {
    val hold = goAsync()
    val told = AtomicBoolean()
    fun done() { if (!told.getAndSet(true)) runCatching { hold.finish() } }
    Widgets.scope.launch(Dispatchers.IO) { delay(8000); done() }
    Widgets.scope.launch { try { runCatching { what() } } finally { done() } }
}

/** A widget on the home screen. What it looks like is the [Painter]'s business. */
abstract class SkyWidget(internal val kind: Kind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, m: AppWidgetManager, ids: IntArray) = later {
        Widgets.update(context, ids, true)
        // It's Android's own clock that asks once an hour, and that runs even where apps are kept from doing things on their own.
        App.of(context).watch()
        com.glasssky.app.alerts.Watch.now(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, m: AppWidgetManager, id: Int, o: Bundle) = later { Widgets.update(context, intArrayOf(id), true) }

    override fun onDeleted(context: Context, ids: IntArray) = ids.forEach { Widgets.forget(context, it) }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Widgets.PICK -> later { Widgets.pick(context, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0), intent.getIntExtra(Widgets.HOUR, 0)) }
            Widgets.TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> later { Widgets.update(context); com.glasssky.app.alerts.Quiet.update(App.of(context)); Widgets.arm(context) }
            else -> super.onReceive(context, intent)
        }
    }
}

class WindowWidget : SkyWidget(Kind.WINDOW)
class SmallWidget : SkyWidget(Kind.WINDOW)
class StripWidget : SkyWidget(Kind.STRIP)
class CookieWidget : SkyWidget(Kind.COOKIE)
class DaysWidget : SkyWidget(Kind.DAYS)
class TinyWidget : SkyWidget(Kind.COOKIE)
class PillWidget : SkyWidget(Kind.STRIP)

object Widgets {
    const val PICK = "com.glasssky.app.PICK"
    const val TICK = "com.glasssky.app.TICK"
    const val HOUR = "hour"
    const val DAY = "day"

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val all = listOf(WindowWidget::class.java to Kind.WINDOW, SmallWidget::class.java to Kind.WINDOW, StripWidget::class.java to Kind.STRIP, CookieWidget::class.java to Kind.COOKIE, DaysWidget::class.java to Kind.DAYS, TinyWidget::class.java to Kind.COOKIE, PillWidget::class.java to Kind.STRIP)

    /** What each one shows, so that nothing is painted twice. */
    private val shown = ConcurrentHashMap<Int, String>()
    private val one = Mutex()

    private fun ids(context: Context): Map<Int, Pair<Class<out SkyWidget>, Kind>> = AppWidgetManager.getInstance(context)?.let { m ->
        all.flatMap { (c, k) -> m.getAppWidgetIds(ComponentName(context, c)).map { it to (c to k) } }.toMap()
    }.orEmpty()

    fun any(context: Context): Boolean = runCatching { ids(context).isNotEmpty() }.getOrDefault(false)

    /** Paints the ones that have something new to show, or all of [only] if they're [fresh] on the screen. */
    suspend fun update(context: Context, only: IntArray? = null, fresh: Boolean = false) = one.withLock {
        val mine = ids(context).filterKeys { only == null || it in only }
        if (mine.isEmpty()) return@withLock
        val painter = Painter(context.applicationContext)
        for ((id, what) in mine) runCatching { paint(context, painter, id, what.first, what.second, fresh) }
        arm(context)
    }

    /** An hour on the glass was touched: the widget goes there, and comes back by itself after a minute. */
    suspend fun pick(context: Context, id: Int, hour: Int) = one.withLock {
        val (c, k) = ids(context)[id] ?: return@withLock
        val prefs = App.of(context).prefs
        val now = Clock.now()
        prefs.note("w-$id-pick", if (hour == 0) null else "${now - now % 3600 + hour * 3600L} $now")
        runCatching { paint(context, Painter(context.applicationContext), id, c, k, true) }
        if (hour != 0) runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork("back", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<Back>().setInitialDelay(62, TimeUnit.SECONDS).build())
        }
    }

    fun place(context: Context, id: Int): Place? = App.of(context).prefs.let { p -> p.note("w-$id-place")?.let { n -> p.places.value.firstOrNull { it.id == n } } ?: p.place() }

    /** All places that are on the home screen. */
    fun places(context: Context): List<Place> = runCatching { ids(context).keys.mapNotNull { place(context, it) }.distinctBy { it.id } }.getOrDefault(emptyList())

    fun setPlace(context: Context, id: Int, place: Place?) = App.of(context).prefs.note("w-$id-place", place?.id)

    fun forget(context: Context, id: Int) {
        shown.remove(id)
        App.of(context).prefs.let { p -> for (n in listOf("pick", "side", "place")) p.note("w-$id-$n", null) }
    }

    /** Every picture goes on the side of it that isn't up, so that it fades over from the last one. */
    private suspend fun paint(context: Context, painter: Painter, id: Int, c: Class<out SkyWidget>, kind: Kind, fresh: Boolean) {
        val app = App.of(context)
        val m = AppWidgetManager.getInstance(context)
        val o = m.getAppWidgetOptions(id)
        // Lying down, a widget is as wide as it gets and as low; standing up it's the other way round.
        val lying = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var w = o.getInt(if (lying) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
        var h = o.getInt(if (lying) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
        if (w < 30f || h < 30f) {
            w = if (c == TinyWidget::class.java) 76f else if (c == SmallWidget::class.java || c == PillWidget::class.java || kind == Kind.COOKIE) 160f else 340f
            h = if (c == TinyWidget::class.java || kind == Kind.STRIP) 78f else 160f
        }
        w = w.coerceAtMost(900f)
        h = h.coerceAtMost(900f)
        val density = context.resources.displayMetrics.density.coerceAtMost(3.5f)
        val corner = if (Build.VERSION.SDK_INT >= 31) (context.resources.getDimension(android.R.dimen.system_app_widget_background_radius) / context.resources.displayMetrics.density).coerceIn(12f, 32f) else 26f
        val now = Clock.now()
        val place = place(context, id)
        val report = place?.let { app.weather.load(it) }
        if (report == null) {
            val v = RemoteViews(context.packageName, R.layout.widget_plain)
            v.setImageViewBitmap(R.id.one, painter.empty(w, h, density, corner, if (place == null) "Open GlassSky and pick a place" else "The weather for ${place.name} is on its way"))
            v.setDisplayedChild(R.id.flip, 0)
            v.setOnClickPendingIntent(R.id.main, open(context, id, null, null))
            m.updateAppWidget(id, v)
            shown.remove(id)
            return
        }
        val hours = Hours.of(report, app.prefs.units.value, now)
        val pick = app.prefs.note("w-$id-pick")?.split(' ')?.let { p ->
            val at = p[0].toLongOrNull() ?: return@let null
            val since = p.getOrNull(1)?.toLongOrNull() ?: return@let null
            if (now - since in 0..60) ((at - hours.from) / 3600).toInt().takeIf { it in 0 until hours.moments.size } else null
        } ?: 0
        val moment = hours.moments[pick]
        val key = "${report.place.full} $w $h $density $pick ${app.prefs.theme.value} ${app.prefs.colors.value} ${app.prefs.drawn.value} ${app.prefs.sights.value} ${moment.scene.lamp?.color} ${report.made} ${moment.scene.sky} ${moment.label} ${moment.temp} ${moment.line} ${moment.sub} ${hours.units}"
        if (!fresh && shown[id] == key) return
        val picture = painter.paint(kind, w, h, density, corner, hours, pick)
        shown[id] = key

        val v = RemoteViews(context.packageName, layout(kind, w, h))
        val side = 1 - (app.prefs.note("w-$id-side")?.toIntOrNull() ?: 1)
        v.setImageViewBitmap(if (side == 0) R.id.one else R.id.two, picture)
        v.setDisplayedChild(R.id.flip, side)
        v.setContentDescription(R.id.flip, "${report.place.name}, ${moment.label}: ${moment.temp}. ${moment.line}. ${moment.sub}")
        when (kind) {
            Kind.WINDOW, Kind.STRIP -> {
                if (kind == Kind.WINDOW) v.setOnClickPendingIntent(R.id.main, open(context, id, pick, null))
                if (kind == Kind.STRIP && w < 220f) for ((i, z) in zones.withIndex()) {
                    v.setViewVisibility(z, if (i == 0) View.VISIBLE else View.GONE)
                    if (i == 0) v.setOnClickPendingIntent(z, open(context, id, pick, null))
                } else if (kind == Kind.STRIP || w >= 240f && h >= 128f) {
                    val step = Painter.stops(if (kind == Kind.STRIP) w else w - 2 * EDGE)
                    for ((i, z) in zones.withIndex()) {
                        val at = i * step
                        v.setViewVisibility(z, if (at <= SPAN) View.VISIBLE else View.GONE)
                        // The one that's up opens the app, at that hour. The others come up.
                        if (at <= SPAN) v.setOnClickPendingIntent(z, if (at == pick) open(context, id, pick, null) else touch(context, c, id, at))
                    }
                }
            }
            Kind.COOKIE -> v.setOnClickPendingIntent(R.id.main, open(context, id, 0, null))
            Kind.DAYS -> {
                val n = if (h >= 250f) ((h - 48f) / 42f).toInt().coerceIn(3, report.days.size) else ((w - 16f) / 58f).toInt().coerceIn(2, minOf(8, report.days.size))
                for ((i, z) in zones.withIndex()) {
                    v.setViewVisibility(z, if (i < n) View.VISIBLE else View.GONE)
                    if (i < n) v.setOnClickPendingIntent(z, open(context, id, null, report.days[i].date.toEpochDay()))
                }
            }
        }
        m.updateAppWidget(id, v)
        app.prefs.note("w-$id-side", "$side")
    }

    private val zones = intArrayOf(R.id.z0, R.id.z1, R.id.z2, R.id.z3, R.id.z4, R.id.z5, R.id.z6, R.id.z7, R.id.z8, R.id.z9)

    private fun layout(kind: Kind, w: Float, h: Float): Int = when (kind) {
        Kind.WINDOW -> if (w < 240f || h < 128f) R.layout.widget_plain else if (h >= 236f) R.layout.widget_tall else R.layout.widget_low
        Kind.STRIP -> R.layout.widget_strip
        Kind.COOKIE -> R.layout.widget_plain
        Kind.DAYS -> if (h >= 250f) R.layout.widget_rows else R.layout.widget_columns
    }

    /** Opens the app where the widget is: at its place, and at its hour or its day. */
    private fun open(context: Context, id: Int, hour: Int?, day: Long?): PendingIntent {
        val i = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData(Uri.parse("glasssky://open/$id/${hour ?: ""}/${day ?: ""}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        place(context, id)?.let { i.putExtra("place", it.id) }
        hour?.let { i.putExtra(HOUR, it) }
        day?.let { i.putExtra(DAY, it) }
        return PendingIntent.getActivity(context, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun touch(context: Context, c: Class<out SkyWidget>, id: Int, hour: Int): PendingIntent =
        PendingIntent.getBroadcast(context, 0, Intent(context, c).setAction(PICK).setData(Uri.parse("glasssky://pick/$id/$hour")).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra(HOUR, hour), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** When the sun next makes another sky of it somewhere, if that's before [until]: the sunset doesn't wait for a full hour. */
    private fun turns(context: Context, now: Long, until: Long): Long? = places(context).mapNotNull { p ->
        val was = Skies.of(now, p)
        (now + 60 until until step 60).firstOrNull { Skies.of(it, p) != was }
    }.minOrNull()

    /** Which of its skies the sun makes: night, morning, day, evening, or the time right after it. */
    private object Skies { fun of(at: Long, p: Place): Int = Sun.height(at, p.lat, p.lon).let { h -> if (h >= 7) 2 else if (Sun.rising(at, p.lat, p.lon)) (if (h < -6) 0 else 1) else if (h > -0.8) 3 else if (h > -8) 4 else 0 } }

    /** Wakes up just after the next full hour or when the sky changes, but only if the phone is awake anyway: a widget nobody looks at can wait. */
    fun arm(context: Context) {
        val m = context.getSystemService(AlarmManager::class.java) ?: return
        val i = PendingIntent.getBroadcast(context, 1, Intent(context, WindowWidget::class.java).setAction(TICK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val now = System.currentTimeMillis() / 1000
        val full = (now / 3600 + 1) * 3600
        val next = ((runCatching { turns(context, now, full) }.getOrNull() ?: full) + 15) * 1000
        runCatching { m.setWindow(AlarmManager.RTC, next, 600_000, i) }
    }

    /** Back to now. */
    class Back(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            one.withLock {
                val painter = Painter(applicationContext)
                val prefs = App.of(applicationContext).prefs
                for ((id, what) in ids(applicationContext)) if (prefs.note("w-$id-pick") != null) {
                    prefs.note("w-$id-pick", null)
                    runCatching { paint(applicationContext, painter, id, what.first, what.second, true) }
                }
            }
            return Result.success()
        }
    }
}
