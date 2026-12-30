package com.glasssky.app.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.glasssky.app.data.Clock
import com.glasssky.app.data.Gemini
import com.glasssky.app.data.Locate
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Place
import com.glasssky.app.data.Prefs
import com.glasssky.app.data.Report
import com.glasssky.app.data.Towns
import com.glasssky.app.data.Units
import com.glasssky.app.data.Weather
import com.glasssky.app.data.Words
import com.glasssky.app.data.far
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Sky
import com.glasssky.app.sky.Way
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.floor

/** What can be opened, each from what stands for it on the window. */
enum class Page { DAY, WARMTH, WHO, RAIN, WIND, DUST, PLACES, DAMP, UV, CLOUDS, PRESSURE, SIGHT, SUN, MOON, PAST, RIGHT, GROUND, POLLEN }

/** What the bar can show: the hours from a moment on, and what the window says for each. */
class Hours(val report: Report, val units: Units, val from: Long, val now: Boolean, val moments: List<Moment>, val words: Words) {
    val details = com.glasssky.app.data.Details(report, units, words)

    /** The time where the bar is. */
    fun at(p: Float): Long {
        val i = floor(p).toInt().coerceIn(0, (moments.size - 2).coerceAtLeast(0))
        val a = moments[i].at
        val b = moments.getOrElse(i + 1) { moments[i] }.at
        return a + ((b - a) * (p - i).coerceIn(0f, 1f)).toLong()
    }

    /** What's on the way from each hour to the next. */
    val ways: List<Way> by lazy { moments.zipWithNext { a, b -> Way(a.scene, b.scene, a.hour.sun.toFloat(), b.hour.sun.toFloat()) } }

    /** What's outside where the bar is: the two skies that's between, and how far it is from the one to the other. */
    fun outside(p: Float): Triple<Scene, Scene, Float> {
        val i = floor(p).toInt().coerceIn(0, ways.size - 1)
        return ways[i].at((p - i).coerceIn(0f, 1f))
    }

    companion object {
        /** From now on, or from the morning of a day. */
        fun of(r: Report, u: Units, now: Long, day: LocalDate? = null): Hours {
            val from = day?.atTime(6, 0)?.atZone(r.zone)?.toEpochSecond() ?: (now - now % 3600)
            val words = Words(r, u, now)
            return Hours(r, u, from, day == null, (0..SPAN).mapNotNull { k -> if (from + k * 3600L > r.hours.last().at) null else words.moment(from + k * 3600L, day == null && k == 0) }, words)
        }
    }
}

/** What each theme's window is made of. */
fun glassOf(t: com.glasssky.app.data.Theme) = when (t) {
    com.glasssky.app.data.Theme.GLASS -> com.glasssky.app.sky.Glass.CLEAR
    com.glasssky.app.data.Theme.ORIGINAL -> com.glasssky.app.sky.Glass.OPEN
    com.glasssky.app.data.Theme.SEA -> com.glasssky.app.sky.Glass.WORN
}

/** How many hours the bar covers. */
const val SPAN = 18

/**
 * Everything the screen is about: whose weather, which hour, and what's open.
 */
@Stable
class SkyState(val context: Context, val prefs: Prefs, val weather: Weather, private val scope: CoroutineScope, val tv: Boolean = false, private val clock: () -> Long = Clock::now) {
    var place by mutableStateOf(prefs.place())
        private set
    var state by mutableStateOf(Weather.State())
        private set
    var hours by mutableStateOf<Hours?>(null)
        private set
    var time by mutableLongStateOf(clock())
        private set

    /** The day that's on the bar, or null for the hours from now on. */
    var day by mutableStateOf<LocalDate?>(null)
        private set

    /** Where the bar is, in hours. */
    val along = Animatable(0f)

    /** The hour it's nearest to. */
    val near: Int by derivedStateOf { Math.round(along.value).coerceIn(0, SPAN) }
    val moment: Moment? get() = hours?.moments?.let { it.getOrNull(near) ?: it.lastOrNull() }
    val sky: Sky get() = moment?.scene?.sky ?: nice.sky

    /** What's outside when nobody knows yet: whatever fits the time of day. */
    private val nice: Scene = java.time.LocalTime.now().hour.let { h -> Scene(if (h in 5..7) Sky.DAWN else if (h in 8..16) Sky.CLEAR else if (h in 17..18) Sky.DUSK else if (h == 19) Sky.GLOW else Sky.NIGHT, cover = 0.5f) }

    /** It's somewhere that nobody knows the weather of yet. Then the window shows what it does before there's any, and not what it's like at the last place. */
    private var bare = false

    var page by mutableStateOf<Page?>(null)
        private set

    /** What Gemini wrote about the next day and a half, and a shorter one for the window. */
    var story by mutableStateOf<Gemini.Text?>(null)
        private set

    /** Looking for where the phone is. */
    var finding by mutableStateOf(false)
        private set
    var lost by mutableStateOf(false)
        private set

    /** Somebody has asked what that is out there. */
    var told by mutableStateOf(false)

    /** How much of the answer is there by now, and where it begins, in pixels from the top. */
    val saying = androidx.compose.animation.core.Animatable(0f)
    var said by androidx.compose.runtime.mutableFloatStateOf(Float.MAX_VALUE)

    /** Somebody's just being shown in, or null. */
    var greeting by mutableStateOf(if (prefs.greeted) null else Greeting(false))
        private set

    /** How much of what belongs on the window is there: all of it, except right after that. */
    val came = Animatable(1f)

    /** Whether the app has opened all the way. */
    var opened: () -> Boolean = { true }

    /** All of it once more. */
    fun greet() {
        open(null)
        greeting = Greeting(true)
    }

    fun greeted() {
        prefs.greeted = true
        greeting = null
    }

    /** They've said whether they want alerts. */
    var asked by mutableStateOf(prefs.asked)

    val pane = Pane(com.glasssky.app.sky.Skies(context.applicationContext, lies = context.resources.configuration.let { it.screenWidthDp > it.screenHeightDp * 1.15f }, flat = prefs.drawn.value).apply { glass = glassOf(prefs.theme.value); landmarks = prefs.sights.value }).apply { easy = tv }
    private var writing: Job? = null
    private var looking: Job? = null

    init {
        Faces.theme = prefs.theme.value
        if (place == null) scope.launch { pane.skies.load(nice.sky) }
        pane.outside = outside@{
            // Before there's any weather it's just nice out.
            val h = hours ?: return@outside if (place == null || bare) Triple(nice, nice, 0f) else null
            h.outside(along.value.coerceIn(0f, SPAN.toFloat()))
        }
    }

    /** Follows the weather for as long as somebody's there to see it. */
    suspend fun live() = kotlinx.coroutines.coroutineScope {
        launch { combine(prefs.current, prefs.places) { _, _ -> prefs.place() }.collectLatest { p -> settle(p) } }
        launch {
            while (isActive) {
                time = clock()
                delay(20_000)
                val h = hours ?: continue
                // The next hour, or the thermometer has moved on a little.
                if (h.now && (clock() / 3600 != h.from / 3600 || clock() - h.moments[0].at > 240)) make()
            }
        }
        launch { prefs.units.collectLatest { make() } }
        launch { prefs.drawn.collectLatest { pane.skies.kind(it); again(pane) } }
        launch { prefs.theme.collectLatest { t -> Faces.theme = t; pane.skies.glass = glassOf(t); again(pane) } }
        launch { prefs.sights.collectLatest { pane.sights(it) } }
    }

    /** The window's another one now: it has to rain on it for a while first, too. */
    private suspend fun again(pane: Pane) {
        if (hours != null) pane.again()
    }

    private suspend fun settle(p: Place?) {
        if (p == null) {
            place = null
            return
        }
        // The phone's own place is somewhere else as well once the phone has been taken there.
        if (p.id != place?.id || place?.let { far(it.lat, it.lon, p.lat, p.lon) > Weather.ELSEWHERE } == true) {
            // Its weather from last time first, if there is some: then the name, the sky and the numbers change at once.
            weather.load(p)
            val s = weather.state(p).value
            prefs.again()
            if (!make(null, 0f, p, s)) {
                if (hours != null) {
                    bare = true
                    pane.skies.load(nice.sky)
                }
                pane.elsewhere()
                along.snapTo(0f)
                Snapshot.withMutableSnapshot {
                    state = s
                    story = null
                    place = p
                    day = null
                    hours = null
                }
            }
        } else {
            place = p
            prefs.again()
            weather.load(p)
        }
        kotlinx.coroutines.coroutineScope {
            // What's up already doesn't have to be worked out twice.
            launch { weather.state(p).collectLatest { s -> if (s.report === state.report && hours != null || !make(s = s)) state = s } }
            launch { if (p.here) follow() }
            // Soon again while there's no answer, and less and less often if that goes on.
            var wait = 12_000L
            while (isActive) {
                val r = weather.refresh(p)
                if (r != null) scope.launch { runCatching { com.glasssky.app.data.Atlas.ahead(context.applicationContext, p) } }
                if (r != null && weather.state(p).value.let { it.problem == null && !it.partly }) {
                    weather.check(p)
                    wait = 12_000L
                    delay(5 * 60_000)
                } else {
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(5 * 60_000)
                }
            }
        }
    }

    /** One at a time, so that a day that's been left doesn't come back. */
    private val making = Mutex()

    /** Works out what's on the bar: the hours from now on, or [d]'s. With [at] it starts from there, and with [of] it's somewhere else. [s] is what's new about the weather. Whether that worked out. */
    private suspend fun make(d: LocalDate? = null, at: Float? = null, of: Place? = null, s: Weather.State? = null): Boolean = making.withLock {
        val r = (s ?: state).report ?: return@withLock false
        if (r.place.id != (of ?: place)?.id) return@withLock false
        val u = prefs.units.value
        val now = clock()
        val which = if (at == null) day else d
        val made = withContext(Dispatchers.Default) { Hours.of(r, u, now, which) }
        if (made.moments.size < 2) return@withLock false
        if (at != null) {
            pane.elsewhere()
            along.snapTo(at)
        }
        // It's coming out of the plain sky then, not all at once.
        if (bare) pane.elsewhere()
        bare = false
        // All of it at once, or for a moment it would be some hour of the wrong day.
        Snapshot.withMutableSnapshot {
            time = now
            if (s != null) state = s
            if (of != null) {
                place = of
                story = null
            }
            day = which
            hours = made
        }
        if (which == null) scope.launch(Dispatchers.Default) { runCatching { com.glasssky.app.widget.Widgets.update(context.applicationContext); com.glasssky.app.alerts.Quiet.update(com.glasssky.app.App.of(context)) } }
        look()
        scope.launch { pane.settle() }
        write()
        true
    }

    /** Has the skies there that are about to be needed. */
    private fun look() {
        val h = hours ?: return
        val now = near
        val need = LinkedHashSet<Sky>()
        for (k in 0..SPAN) for (i in intArrayOf(now + k, now - k)) {
            h.moments.getOrNull(i)?.let { need += it.scene.sky }
            h.ways.getOrNull(i)?.let { need += it.skies }
        }
        looking?.cancel()
        looking = scope.launch {
            if (h.moments.any { it.scene.moon.height > -3f }) launch { pane.skies.light(h.moments[now.coerceAtMost(h.moments.size - 1)].scene.moon) }
            pane.skies.want(need.take(if (tv) 4 else 5), h.report.sight) { pane.leaving() }
        }
    }

    fun nearer() = look()

    // The bar.

    suspend fun slide(to: Float) {
        along.snapTo(to.coerceIn(0f, SPAN.toFloat()))
    }

    suspend fun rest(to: Int, speed: Float = 0f) {
        along.animateTo(to.coerceIn(0, SPAN).toFloat(), spring(dampingRatio = 0.62f, stiffness = 260f), initialVelocity = speed)
    }

    /** Back to now. */
    fun home() {
        pane.quick = true
        scope.launch { rest(0); pane.quick = false }
    }

    /** Another day on the bar, or null to come back to now. */
    fun show(date: LocalDate?) {
        val today = state.report?.local(clock())?.toLocalDate()
        val d = date.takeIf { it != today }
        scope.launch { make(d, if (d == null) 0f else 6f) }
        open(null)
    }

    fun open(p: Page?) {
        page = p
    }

    /** From a widget: to its place, and there to an hour or a day. */
    fun go(id: String?, hour: Int, date: LocalDate?) {
        prefs.places.value.firstOrNull { it.id == id }?.let { if (it.id != place?.id) prefs.show(it) }
        open(null)
        if (date != null) show(date) else {
            if (day != null) show(null)
            scope.launch { if (hour > 0) delay(350); rest(hour) }
        }
    }

    // Places.

    fun choose(p: Place) {
        prefs.show(p)
        open(null)
    }

    fun add(p: Place) {
        prefs.add(p)
        open(null)
    }

    fun remove(p: Place) {
        prefs.remove(p)
        scope.launch { weather.forget(p) }
    }

    /** Finds out where the phone is, once that's allowed. */
    fun here() {
        if (finding) return
        finding = true
        lost = false
        scope.launch {
            val l = Locate.here(context, true)
            if (l == null) lost = true else add(Towns.name(context, l.latitude, l.longitude).copy(within = l.accuracy.toInt()))
            finding = false
        }
    }

    /** The very spot, now that the phone may say it. */
    fun exactly() {
        if (finding) return
        finding = true
        scope.launch {
            Locate.here(context, true)?.let { l -> prefs.move(Towns.name(context, l.latitude, l.longitude).copy(within = l.accuracy.toInt())) }
            finding = false
        }
    }

    /** Whether what it's called has been looked up since the app was opened. */
    private var named = false

    /** The phone may be somewhere else by now, if only down the street. */
    private suspend fun follow() {
        while (true) {
            val l = Locate.here(context)
            val p = prefs.places.value.firstOrNull { it.here } ?: return
            if (l != null) far(l.latitude, l.longitude, p.lat, p.lon).let { d ->
                val within = l.accuracy.toInt()
                // Better to stay with a close one than to jump to a rough one that's in the same area.
                val rough = within > 400 && p.within in 1..400 && d * 1000 < within
                if (!named || (d > 0.4 && !rough)) {
                    val new = Towns.name(context, l.latitude, l.longitude)
                    named = true
                    prefs.move(if (d > 0.03 && !rough) new.copy(within = within) else new.copy(lat = p.lat, lon = p.lon, within = p.within))
                } else if (d > 0.03 && !rough) prefs.move(p.copy(lat = l.latitude, lon = l.longitude, within = within))
            }
            delay(2 * 60_000)
        }
    }

    // The summary.

    private fun write() {
        val h = hours ?: return
        if (!h.now || !prefs.gemini.value) {
            if (!prefs.gemini.value) story = null
            return
        }
        if (writing?.isActive == true) return
        writing = scope.launch {
            Gemini.about(prefs, h.report, h.words, clock())?.let { if (it.place == place?.id) story = it }
        }
    }

    /** After it was switched on or off. */
    fun again() {
        if (!prefs.gemini.value) story = null else write()
    }

    companion object {
        val bouncy = spring<Float>(dampingRatio = 0.72f, stiffness = 330f)
        val soft = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    }
}
