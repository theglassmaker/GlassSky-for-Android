package com.glasssky.app.wall

import android.app.KeyguardManager
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.glasssky.app.App
import com.glasssky.app.R
import com.glasssky.app.data.Clock
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Report
import com.glasssky.app.data.Theme
import com.glasssky.app.data.Weather
import com.glasssky.app.data.Words
import com.glasssky.app.data.far
import com.glasssky.app.sky.Ground
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Skies
import com.glasssky.app.sky.Sky
import com.glasssky.app.sky.Way
import com.glasssky.app.sky.WindowEngine
import com.glasssky.app.ui.glassOf
import com.glasssky.app.ui.knit
import com.glasssky.app.ui.lookOf
import com.glasssky.app.ui.mix
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * The window itself, behind the phone's clock and its icons, with the weather
 * that there is. While the phone is locked it also says how warm it is.
 *
 * It only moves while somebody can see it, and only for half a minute: after
 * that everything on it comes to rest until the screen is touched or comes on
 * again. A window nobody's looking at doesn't cost anything.
 */
class Wall : WallpaperService() {
    override fun onCreateEngine(): Engine = Behind()

    private inner class Behind : Engine() {
        private val app = App.of(this@Wall)
        private val density = resources.displayMetrics.density
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val skies = Skies(this@Wall, flat = app.prefs.drawn.value).apply { glass = glassOf(app.prefs.theme.value); landmarks = app.prefs.sights.value }
        private var engine = WindowEngine(skies)
        private val guard = getSystemService(KeyguardManager::class.java)
        private val beat = Choreographer.getInstance()

        private var wide = 0f
        private var tall = 0f
        private var report: Report? = null

        // This hour and the next one, so that the light moves on between them.
        private var hour = 0L
        private var here: Moment? = null
        private var way: Way? = null

        private var seen = false
        private var going = false
        private var last = 0L
        private var due = 0f

        /** How long it has been moving since somebody was last there, in seconds. */
        private var since = 0f

        /** How much of what's written can be seen. */
        private var said = 0f
        private var saying = false
        private var asked = 0f

        private val lock = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                asked = 0f
                look()
                if (seen) wake()
            }
        }

        override fun onCreate(holder: SurfaceHolder) {
            super.onCreate(holder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(false)
            ContextCompat.registerReceiver(this@Wall, lock, IntentFilter().apply { addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF) }, ContextCompat.RECEIVER_NOT_EXPORTED)
            scope.launch {
                combine(app.prefs.theme, app.prefs.drawn, app.prefs.units, app.prefs.places, combine(app.prefs.current, app.prefs.sights) { a, b -> a to b }) { t, d, _, _, _ -> t to d }.drop(1).collect { (t, d) ->
                    skies.glass = glassOf(t)
                    skies.landmarks = app.prefs.sights.value
                    skies.kind(d)
                    hour = 0L
                    fresh(true)
                }
            }
            scope.launch { fresh(true) }
        }

        override fun onDestroy() {
            stop()
            runCatching { unregisterReceiver(lock) }
            scope.cancel()
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            wide = width / density
            tall = height / density
            stands(wide, tall).let { engine.ground = it; skies.room(it, wide, density) }
            scope.launch {
                skies.turn(width > height * 1.15f)
                settle()
                paint(0f)
                if (seen) wake()
            }
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            paint(0f)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            seen = visible
            if (!visible) return stop()
            look()
            // It's there at once when the screen comes on: nobody wants to see it fade in every time.
            said = if (saying) 1f else 0f
            scope.launch { fresh(false) }
            wake()
        }

        // The weather.

        private var getting: Job? = null

        /** Whatever is known, and then something newer if that's more than half an hour old. */
        private suspend fun fresh(anew: Boolean) {
            val place = app.prefs.place()
            if (place != null) {
                val known = app.weather.load(place)
                // Nothing at all is better than what it's like somewhere else.
                if (known != null || report?.place?.let { it.id != place.id || far(it.lat, it.lon, place.lat, place.lon) > Weather.ELSEWHERE } == true) report = known
                if (Clock.now() - (report?.made ?: 0) > 1800 && getting?.isActive != true) getting = scope.launch {
                    app.weather.refresh(place, 1800)?.let { report = it; hour = 0L; sky(); wake() }
                }
            }
            sky()
            if (anew) { settle(); wake(); paint(0f) }
        }

        private suspend fun sky() {
            val was = here?.scene?.sky
            moments()
            val w = way ?: nice().let { Way(it, it) }
            if (w.from.moon.height > -3f || w.to.moon.height > -3f) skies.light(w.from.moon)
            skies.want(w.skies.distinct(), report?.sight)
            if (was != w.from.sky) runCatching { notifyColorsChanged() }
        }

        private fun moments() {
            val now = Clock.now()
            val from = now - now % 3600
            if (from == hour) return
            val r = report ?: return run { here = null; way = null }
            val w = Words(r, app.prefs.units.value, now)
            val a = w.moment(from, true)
            val b = w.moment(from + 3600, false)
            here = a
            way = Way(a.scene, b.scene, a.hour.sun.toFloat(), b.hour.sun.toFloat())
            hour = from
        }

        /** Before there's any weather it's just nice out. */
        private fun nice(): Scene = java.time.LocalTime.now().hour.let { h -> Scene(if (h in 5..7) Sky.DAWN else if (h in 8..16) Sky.CLEAR else if (h in 17..18) Sky.DUSK else if (h == 19) Sky.GLOW else Sky.NIGHT, cover = 0.4f) }

        /** What's out there this minute: the two skies that's between, and how far it is from the one to the other. */
        private fun out(): Triple<Scene, Scene, Float> {
            val w = way
            val from = here?.at
            if (w == null || from == null) return nice().let { Triple(it, it, 0f) }
            return w.at(((Clock.now() - from).toFloat() / (hour + 3600 - from).coerceAtLeast(1)).coerceIn(0f, 1f))
        }

        private fun outside(e: WindowEngine) = out().let { (a, b, t) -> e.set(a, b, t) }

        /** It has been raining for a while already when the screen comes on. */
        private suspend fun settle() {
            if (wide <= 0f) return
            val e = withContext(Dispatchers.Default) {
                WindowEngine(skies).apply {
                    resize(wide, tall)
                    ground = engine.ground
                    outside(this)
                    settle(if (lively) 700 else 2)
                    polished()
                }
            }
            engine = e
        }

        // Whether it says anything, and what.

        private fun look() {
            // One that's only for the lock screen is never anywhere else.
            val only = Build.VERSION.SDK_INT >= 34 && !isPreview && runCatching { wallpaperFlags == WallpaperManager.FLAG_LOCK }.getOrDefault(false)
            saying = app.prefs.wall.value > 0 && (only || isPreview || guard?.isKeyguardLocked == true)
        }

        private var face: Typeface? = null
        private var plain: Typeface? = null
        private var faces: Theme? = null
        private val pen = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply { hinting = Paint.HINTING_OFF }

        private fun words(c: Canvas) {
            val m = here ?: return
            if (said <= 0.01f) return
            val theme = app.prefs.theme.value
            if (faces != theme) {
                fun font(id: Int) = runCatching { ResourcesCompat.getFont(this@Wall, id) }.getOrNull() ?: Typeface.DEFAULT_BOLD
                face = font(when (theme) { Theme.GLASS -> R.font.google_sans_round_580; Theme.ORIGINAL -> R.font.google_sans_display_630; Theme.SEA -> R.font.newsreader_display })
                plain = font(when (theme) { Theme.GLASS -> R.font.google_sans_600; Theme.ORIGINAL -> R.font.google_sans_700; Theme.SEA -> R.font.figtree_semibold })
                faces = theme
            }
            // Between two skies it's as far along as they are, or it could be dark on dark.
            val look = out().let { (a, b, t) -> mix(lookOf(a.sky, theme), lookOf(b.sky, theme), t * t * (3 - 2 * t)) }
            val ink = look.ink.toArgb()
            val ground = look.ground.toArgb()
            val dark = !look.light
            fun color(a: Float) = (ink and 0xFFFFFF) or ((255 * a * said.coerceIn(0f, 1f)).roundToInt() shl 24)
            // On a tablet it's as much bigger as the clock is.
            val k = (minOf(wide, tall) / 411f).coerceIn(1f, 1.5f)
            val wide = wide / k
            c.save()
            c.scale(k, k)
            var y = tall / k * high(app.prefs.wall.value) + (1 - said) * 10f
            // Stars and city lights behind the letters step back a little.
            if (dark) pen.setShadowLayer(16f, 0f, 0f, (ground and 0xFFFFFF) or ((150 * said.coerceIn(0f, 1f)).roundToInt() shl 24)) else pen.clearShadowLayer()
            // The little circle hangs over on the right, or the number wouldn't be in the middle.
            pen.typeface = face
            pen.textSize = 76f
            pen.letterSpacing = -0.03f
            pen.color = color(1f)
            val box = Rect().also { pen.getTextBounds("0", 0, 1, it) }
            val number = m.temp.removeSuffix("°")
            val w = pen.measureText(number)
            c.drawText(m.temp, (wide - w) / 2, y - box.top, pen)
            y += box.height() + 9f
            pen.typeface = plain
            pen.textSize = 18f
            pen.letterSpacing = 0f
            val line = knit(m.line)
            val l = StaticLayout.Builder.obtain(line, 0, line.length, pen, (wide - 64f).roundToInt().coerceAtLeast(1)).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setMaxLines(2).setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED).build()
            c.save()
            c.translate(32f, y)
            l.draw(c)
            c.restore()
            c.restore()
        }

        // Moving, and coming to rest.

        private val tick = object : Choreographer.FrameCallback {
            override fun doFrame(t: Long) {
                if (!going) return
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceIn(0f, 0.1f)
                last = t
                due += dt
                val pace = if (engine.lively || held) 0.030f else 0.062f
                if (due < pace) return beat.postFrameCallback(this)
                since += due
                asked += due
                if (asked > 0.4f) { asked = 0f; look() }
                said = (said + due * (if (saying) 3.2f else -5f)).coerceIn(0f, 1f)
                // The last few seconds everything gets slower and slower.
                val left = ((AWAKE - since) / 4f).coerceIn(0f, 1f)
                paint(due * 30f * left * left * (3 - 2 * left))
                due = 0f
                if (since >= AWAKE && (said == 0f || said == 1f)) return stop()
                beat.postFrameCallback(this)
            }
        }

        private fun wake() {
            since = 0f
            if (going || !seen) return
            going = true
            last = 0L
            due = 0f
            beat.postFrameCallback(tick)
        }

        private fun stop() {
            going = false
            beat.removeFrameCallback(tick)
        }

        private fun paint(f: Float) {
            if (wide <= 0f) return
            val h = surfaceHolder ?: return
            if (!h.surface.isValid) return
            if (Clock.now() / 3600 * 3600 != hour && report != null) scope.launch { sky() }
            engine.resize(wide, tall)
            // The moon makes room for what's written, and stays there when that's gone: it would jump otherwise.
            engine.words = if (app.prefs.wall.value > 0) high(app.prefs.wall.value) else 0f
            // Where the words are further down they need that part for themselves.
            engine.stood = if (app.prefs.wall.value == 2) 1f - said.coerceIn(0f, 1f) else 1f
            outside(engine)
            if (f > 0f) engine.step(f)
            val c = runCatching { h.lockHardwareCanvas() }.getOrNull() ?: return
            try {
                c.save()
                c.scale(density, density)
                val (a, b) = out()
                if (skies[a.sky] == null && skies[b.sky] == null) {
                    // Only its color, for as long as the pictures take.
                    c.drawColor(lookOf(a.sky, app.prefs.theme.value).ground.toArgb())
                } else {
                    engine.draw(c)
                    words(c)
                }
                c.restore()
            } finally {
                runCatching { h.unlockCanvasAndPost(c) }
            }
        }

        // A finger takes the fog off here too, wherever the phone lets it through.

        private var held = false
        private var fx = 0f
        private var fy = 0f

        override fun onTouchEvent(e: MotionEvent) {
            val x = e.x / density
            val y = e.y / density
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { fx = x; fy = y; held = true; engine.held = true }
                MotionEvent.ACTION_MOVE -> if (held) { engine.wipe(fx, fy, x, y, 40f); fx = x; fy = y }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { held = false; engine.held = false }
            }
            wake()
        }

        /** What the phone may take its own colors from. */
        override fun onComputeColors(): WallpaperColors? = (here?.scene ?: nice()).sky.let { skies[it]?.mini }?.let { runCatching { WallpaperColors.fromBitmap(it) }.getOrNull() }
    }

    companion object {
        /** Where the words are, in parts of the screen's height: in the middle, or further down. */
        fun high(where: Int) = if (where == 2) 0.65f else 0.45f

        /** Where a landmark stands: above what a phone has at the foot of both of its screens. */
        fun stands(w: Float, h: Float) = Ground(w * 0.71f, h * 0.885f, 1.12f * (minOf(w, h) / 411f).coerceIn(0.85f, 1.9f))

        /** How long it moves without anybody touching it, in seconds. */
        private const val AWAKE = 30f

        /** Whether it's up, on the home screen or the lock screen. */
        fun on(context: Context): Boolean = runCatching {
            val m = WallpaperManager.getInstance(context)
            m.wallpaperInfo?.packageName == context.packageName || Build.VERSION.SDK_INT >= 34 && m.getWallpaperInfo(WallpaperManager.FLAG_LOCK)?.packageName == context.packageName
        }.getOrDefault(false)

        /** Opens the phone's own page where it can be put up. False if this phone has none. */
        fun choose(context: Context): Boolean = listOf(
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, Wall::class.java)),
            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        ).any { runCatching { context.startActivity(it) }.isSuccess }
    }
}
