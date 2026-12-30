package com.glasssky.app

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.glasssky.app.data.Updates
import com.glasssky.app.ui.Entrance
import com.glasssky.app.ui.Screen
import com.glasssky.app.ui.SkyState
import com.glasssky.app.ui.lookOf
import com.glasssky.app.widget.Widgets
import kotlinx.coroutines.delay
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    internal var state: SkyState? = null
        private set

    /** How it opened, for a test that wants to see that again. */
    internal var entrance: Entrance? = null
        private set

    /** What a widget wanted, until there's something to show it with. */
    private var wanted: Intent? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        wanted = intent
        state?.let { follow(it) }
    }

    private fun follow(state: SkyState) {
        val i = wanted ?: return
        wanted = null
        // From a message: to the page that it's about.
        i.getStringExtra("page")?.let { n -> com.glasssky.app.ui.Page.entries.firstOrNull { it.name == n } }?.let { return state.open(it) }
        if (i.data?.scheme != "glasssky") return
        state.go(i.getStringExtra("place"), i.getIntExtra(Widgets.HOUR, 0), if (i.hasExtra(Widgets.DAY)) LocalDate.ofEpochDay(i.getLongExtra(Widgets.DAY, 0)) else null)
    }

    /**
     * As many pictures a second as the screen can do. Some phones give an app
     * fewer than that unless it asks, and each of them listens to another way
     * of asking. None of them has to listen.
     */
    private fun fastest() = runCatching {
        val screen = (if (Build.VERSION.SDK_INT >= 30) display else @Suppress("DEPRECATION") windowManager.defaultDisplay) ?: return@runCatching
        // Only among those with as many pixels as now: the fastest one can be a coarser one.
        val now = screen.mode
        val best = screen.supportedModes.filter { it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight }.maxByOrNull { it.refreshRate } ?: return@runCatching
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = best.modeId
            preferredRefreshRate = best.refreshRate
        }
        if (Build.VERSION.SDK_INT >= 35) window.decorView.requestedFrameRate = android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
    }

    override fun onResume() {
        super.onResume()
        fastest()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        fastest()
        val app = App.of(this)
        if (savedInstanceState == null) wanted = intent
        // Only the first time: whoever comes back to it finds it the way it was.
        val entrance = if (savedInstanceState == null && !app.tv && !app.opened) Entrance(this) else null
        this.entrance = entrance
        app.opened = true
        entrance?.wait { state?.let { s -> s.place == null || s.hours != null && s.pane.skies[s.sky] != null } ?: false }
        setContent {
            val scope = rememberCoroutineScope()
            val state = remember { SkyState(this, app.prefs, app.weather, scope, app.tv).also { this.state = it; it.opened = { entrance?.open ?: true } } }
            LaunchedEffect(state) { follow(state) }
            LaunchedEffect(state) { repeatOnLifecycle(Lifecycle.State.STARTED) { state.live() } }
            LaunchedEffect(state) {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    Updates.back(this@MainActivity)
                    // Nobody waits for this, so everything else goes first.
                    delay(4000)
                    Updates.due(this@MainActivity)
                }
            }
            // The phone's own signs have to be seen on whatever sky there is.
            val view = LocalView.current
            val light = state.greeting?.light ?: lookOf(state.sky).light
            SideEffect {
                WindowCompat.getInsetsController(window, view).let {
                    it.isAppearanceLightStatusBars = light
                    it.isAppearanceLightNavigationBars = light
                }
            }
            Box(entrance?.modifier ?: Modifier) { Screen(state, app.tv) }
        }
    }
}
