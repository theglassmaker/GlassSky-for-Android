package com.glasssky.app.alerts

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.glasssky.app.App
import com.glasssky.app.data.AppIcons
import com.glasssky.app.data.Clock
import com.glasssky.app.data.Words
import com.glasssky.app.widget.Widgets
import java.util.concurrent.TimeUnit

/** Looks at the weather every hour, says something if there's something to say, and puts the right icon up. */
class Watch(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = App.of(applicationContext)
        val place = app.prefs.place() ?: return Result.success()
        app.weather.load(place)
        val now = Clock.now()
        if (tags.contains(LIVE)) {
            // Only what's up already, moved on a little. New weather now and then, too, because the end of the rain isn't settled yet.
            val r = app.weather.refresh(place, 1500) ?: app.weather.state(place).value.report ?: return Result.success()
            Live.update(app, r, now)
            return Result.success()
        }
        val report = if (tags.contains(ICON)) app.weather.state(place).value.report else app.weather.refresh(place, 1800)
        if (report == null) return Result.retry()
        // An old one is no reason to wake anybody up.
        if (app.prefs.told.value && now - report.made < 3 * 3600) Alerts.check(app, report, Words(report, app.prefs.units.value, now), now)
        if (now - report.made < 3 * 3600) Live.update(app, report, now)
        if (!app.seen) AppIcons.wanted(app.prefs, report, now)?.let { AppIcons.set(app, it, app.prefs.flat.value) }
        if (!tags.contains(ICON)) {
            // The other places that are on the home screen want new weather too.
            for (p in Widgets.places(app)) if (p.id != place.id) {
                app.weather.load(p)
                app.weather.refresh(p, 3000)
            }
            app.weather.check(place)
        }
        Widgets.update(app)
        Quiet.update(app)
        return Result.success()
    }

    companion object {
        private const val ICON = "icon"
        private const val LIVE = "live"

        /** Once more in so many minutes, for the rain that's up. */
        fun again(context: Context, minutes: Long) {
            runCatching { WorkManager.getInstance(context).enqueueUniqueWork(LIVE, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<Watch>().setInitialDelay(minutes, TimeUnit.MINUTES).addTag(LIVE).build()) }
        }

        fun set(context: Context, on: Boolean) {
            val work = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
            if (on) work.enqueueUniquePeriodicWork(
                "watch", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<Watch>(1, TimeUnit.HOURS, 20, TimeUnit.MINUTES).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            ) else work.cancelUniqueWork("watch")
        }

        /** Once, right now: a widget is due. */
        fun now(context: Context) {
            runCatching { WorkManager.getInstance(context).enqueueUniqueWork("now", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<Watch>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()) }
        }

        /** Once, a few minutes after the app was left, or right away if another one was picked. */
        fun icon(context: Context, soon: Boolean) {
            runCatching { WorkManager.getInstance(context).enqueueUniqueWork(ICON, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<Watch>().setInitialDelay(if (soon) 2 else 300, TimeUnit.SECONDS).addTag(ICON).build()) }
        }
    }
}
