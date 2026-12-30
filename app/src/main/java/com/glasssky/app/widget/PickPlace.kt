package com.glasssky.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.core.view.WindowCompat
import com.glasssky.app.App
import com.glasssky.app.data.Clock
import com.glasssky.app.data.Place
import com.glasssky.app.data.Words
import com.glasssky.app.sky.Sky
import com.glasssky.app.ui.Glyphs
import com.glasssky.app.ui.Say
import com.glasssky.app.ui.Sign
import com.glasssky.app.ui.fill
import com.glasssky.app.ui.lookOf
import com.glasssky.app.ui.press
import com.glasssky.app.ui.round
import com.glasssky.app.ui.stacked
import com.glasssky.app.ui.words
import kotlinx.coroutines.launch

/** Which place a widget is for. Unless somebody says so, it's whatever is up in the app. */
class PickPlace : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(Activity.RESULT_CANCELED)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()
        val app = App.of(this)
        fun choose(p: Place?) {
            Widgets.setPlace(this, id, p)
            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            Widgets.scope.launch {
                Widgets.update(applicationContext, intArrayOf(id), true)
                if (p != null) {
                    app.weather.refresh(p, 3600)
                    Widgets.update(applicationContext, intArrayOf(id), true)
                }
            }
            finish()
        }
        setContent {
            val now = remember { Clock.now() }
            val sky = remember { app.prefs.place()?.let { app.weather.state(it).value.report }?.let { Words(it, app.prefs.units.value, now).moment(now - now % 3600, true).scene.sky } ?: Sky.CLEAR }
            val look = lookOf(sky)
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).let {
                    it.isAppearanceLightStatusBars = look.light
                    it.isAppearanceLightNavigationBars = look.light
                }
            }
            val pad = WindowInsets.safeDrawing.asPaddingValues()
            Column(Modifier.fillMaxSize().background(look.page).verticalScroll(rememberScrollState()).padding(pad).padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 30.dp)) {
                Say("Which place?", round(36f, 42f, (-0.014f).em), look.ink, Modifier.padding(start = 8.dp, bottom = 18.dp))
                val places = app.prefs.places.value
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (i in 0..places.size) {
                        val p = places.getOrNull(i - 1)
                        Row(Modifier.fillMaxWidth().press(p?.full ?: "The one in the app") { choose(p) }.fill({ look.card }, stacked(i, places.size + 1)).heightIn(min = 66.dp).padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Say(p?.full ?: "The one in the app", words(18, 24, FontWeight.SemiBold), look.ink, lines = 1)
                                val sub = if (p == null) "It changes when you do" else p.region
                                if (sub.isNotEmpty()) Say(sub, words(14, 18), look.ink, lines = 1)
                            }
                            if (p?.here == true) Sign(Glyphs.here, look.ink, 18.dp)
                        }
                    }
                }
            }
        }
    }
}
