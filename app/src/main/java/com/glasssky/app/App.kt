package com.glasssky.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import com.glasssky.app.alerts.Alerts
import com.glasssky.app.alerts.Quiet
import com.glasssky.app.alerts.Watch
import com.glasssky.app.data.Prefs
import com.glasssky.app.data.Weather
import com.glasssky.app.wall.Wall
import com.glasssky.app.widget.Widgets
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class App : Application() {
    val prefs by lazy { Prefs(this) }
    val weather by lazy { Weather(this) }

    /** On a TV there are no alerts, no widgets, and no icon to change. */
    val tv: Boolean get() = packageManager.hasSystemFeature("android.software.leanback") || packageManager.hasSystemFeature("android.hardware.type.television")

    /** Whether somebody's looking at it right now. */
    @Volatile
    var seen = false
        private set

    /** It has been opened since the phone started this process. */
    var opened = false

    /** Another icon was picked, and they'll want to see it. */
    @Volatile
    var picked = false

    override fun onCreate() {
        super.onCreate()
        Alerts.channels(this)
        Quiet.channel(this)
        // Another look, or other units: what's outside the app goes with it.
        if (!tv) Widgets.scope.launch {
            combine(prefs.theme, prefs.colors, prefs.drawn, prefs.units, prefs.flat, prefs.card, prefs.sights) { all -> all.toList() }.drop(1).collectLatest {
                delay(500)
                Widgets.update(this@App, null, true)
                Quiet.update(this@App)
            }
        }
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity) { seen = true }
            override fun onActivityStopped(a: Activity) {
                seen = false
                // The icon catches up a little later, unless they've just picked one.
                if (!tv && (prefs.icon.value || picked)) Watch.icon(a.applicationContext, picked)
                picked = false
            }
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityResumed(a: Activity) = Unit
            override fun onActivityPaused(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) = Unit
        })
        watch()
    }

    /** Looks at the weather every hour while there's something to do with it. */
    fun watch() = Watch.set(this, !tv && (prefs.told.value || prefs.icon.value || prefs.card.value || Widgets.any(this) || Wall.on(this)))

    companion object {
        fun of(context: Context): App = context.applicationContext as App
    }
}
