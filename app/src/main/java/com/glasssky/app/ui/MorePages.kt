package com.glasssky.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.glasssky.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Details.Kind
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Moon
import com.glasssky.app.data.Sun
import com.glasssky.app.data.Theme
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** What a page follows through the day. */
fun kindOf(p: Page): Kind = when (p) { Page.UV -> Kind.UV; Page.CLOUDS -> Kind.CLOUDS; Page.PRESSURE -> Kind.PRESSURE; Page.SIGHT -> Kind.SIGHT; else -> Kind.DAMP }

/** The label over the cookie: the number, rolling along. */
@Composable
fun CourseLabel(state: SkyState, h: Hours, k: Kind, look: Look, size: Float) = h.details.sign(k).let { s ->
    // The unit is as big next to it as it is on the tile, since the one turns into the other.
    val unit = size * if (look.theme == Theme.SEA) 0.514f else 0.474f
    Rolling({ state.flow { h.details.whole(k, it.hour) } }, h, round(size, size * 1.1f, (-0.03f).em), look.ink, sign = s, signStyle = if (s == "%" || s.isEmpty()) null else words(unit.roundToInt(), (unit * 1.25f).roundToInt(), FontWeight.SemiBold), point = h.details.point(k), comes = false)
}

/** How much there has to be between the lowest and the highest of something for its hills to be as high as they get. */
fun courseRange(k: Kind, h: Hours): Pair<Float, Float> = when (k) { Kind.DAMP -> 30f to Float.NaN; Kind.UV -> 5f to 0f; Kind.CLOUDS -> 60f to 0f; Kind.PRESSURE -> (if (h.details.point(k) > 0) 30f else 10f) to Float.NaN; Kind.SIGHT -> 12f to 0f }

/** The three that are most worth knowing, for under the picture. */
fun threeFacts(h: Hours, k: Kind, m: Moment): List<Fact> {
    val d = h.details
    val (a, b) = d.span(k, h.moments.first().at, h.moments.last().at) ?: return emptyList()
    val most = Fact(if (k == Kind.SIGHT) "Farthest" else if (k == Kind.CLOUDS) "Most" else "Highest", d.text(k, b).substringBefore(' '), h.words.label(b.at))
    val least = Fact(if (k == Kind.SIGHT) "Nearest" else if (k == Kind.CLOUDS) "Least" else "Lowest", d.text(k, a).substringBefore(' '), h.words.label(a.at))
    val i = h.report.index(m.at)
    return listOfNotNull(most, least, when (k) {
        Kind.DAMP -> if (m.hour.dew.isNaN()) null else Fact("Dew point", h.units.degrees(m.hour.dew))
        Kind.CLOUDS -> Fact("Rain", "${m.chance}%")
        Kind.PRESSURE -> h.report.hours.getOrNull(i - 3)?.takeIf { d.has(k, it.at) }?.let { Fact("3 hours ago", d.text(k, it).substringBefore(' ')) }
        Kind.SIGHT -> if (m.hour.humid > 0) Fact("Humidity", "${m.hour.humid}%") else null
        Kind.UV -> null
    })
}

@Composable
fun CoursePicture(state: SkyState, h: Hours, k: Kind, m: Moment, look: Look, on: Scenery, foot: Dp, modifier: Modifier) = when (k) {
    Kind.DAMP -> DampPicture(state, h, look, modifier)
    Kind.UV -> SunPicture(state, h, look, modifier)
    Kind.CLOUDS -> CloudPicture(state, h, m, look, on, modifier)
    Kind.PRESSURE -> GlassPicture(state, h, m, look, modifier)
    Kind.SIGHT -> FarPicture(state, h, look, on, foot, modifier)
}

/** What its page says under the big words. As far as you can see has a name, if there's a town out there. */
@Composable
fun courseMore(state: SkyState, h: Hours, k: Kind, m: Moment): String = (if (k == Kind.SIGHT) seen(state, m) else if (k == Kind.DAMP && !m.hour.dew.isNaN()) h.details.dampMore(m.hour) else null) ?: h.details.more(k, m.at)

/** Something through the hours, as low hills. */
@Composable
fun CourseHills(state: SkyState, h: Hours, k: Kind, look: Look, foot: Dp, side: Float, high: Dp) = courseRange(k, h).let { (least, floor) ->
    Land(state, look, foot, 0f, side, { h.details.number(k, it) }, null, least, { "${it.roundToInt()}" }, floor, tall = (high - 14.dp).coerceAtLeast(26.dp), ball = 28.dp, peak = { h.details.text(k, it).substringBefore(' ') }, label = null)
}

@Composable
fun CoursePage(state: SkyState, k: Kind, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    Stage(
        look, k.title, h.details.head(k, m.at), courseMore(state, h, k, m), top, low, if (k == Kind.UV) emptyList() else threeFacts(h, k, m),
        // The far hills go down to the bar themselves.
        if (k == Kind.SIGHT) null else { foot, high -> CourseHills(state, h, k, look, foot, 43f + 16f, high) },
        {}, if (k == Kind.UV) ({ SkinRow(h, m, look) }) else null, if (k == Kind.DAMP) 72.dp else 48.dp
    ) { on, room ->
        if (k == Kind.CLOUDS) Column(room) {
            // It's as wide as the page, so the number gets a place of its own.
            Box(Modifier.padding(start = 21.dp, top = 6.dp).goes(Part.NUMBER)) { CourseLabel(state, h, k, look, 60f) }
            CoursePicture(state, h, k, m, look, on, 0.dp, Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp, bottom = 10.dp))
        } else CoursePicture(state, h, k, m, look, on, if (k == Kind.SIGHT) 200.dp else 0.dp, room.padding(bottom = 12.dp))
    }
}

/** First light, the way up, the way down, and when it's really dark. */
fun sunFacts(h: Hours, m: Moment): List<Fact> {
    val r = h.report
    val day = r.day(m.at)
    val (first, noon, last) = h.details.light(day)
    val p = r.place
    return buildList {
        first?.let { add(Fact("First light", h.words.minute(it))) }
        last?.let { add(Fact("Last light", h.words.minute(it))) }
        day.sunrise?.let { add(Fact("Sunrise", h.words.minute(it))) }
        day.sunset?.let { add(Fact("Sunset", h.words.minute(it))) }
        noon?.let { add(Fact("Highest", h.words.minute(it))); add(Fact("How high", "${Sun.height(it, p.lat, p.lon).roundToInt()}°")) }
    }
}

@Composable
fun SunPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val d = h.details
    val day = h.report.day(m.at)
    Sheet(look, "Sun", d.sun(m.at).first, top, low, named = true, from = true) {
        Goes(Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp), late = 1) { Tell(d.sun(m.at).second, words(17, 24), look.ink) }
        // As high as it's wide enough for.
        BoxWithConstraints { SunWay(state, h, look, Modifier.fillMaxWidth().padding(top = 10.dp).height((maxWidth * 0.61f).coerceIn(230.dp, 340.dp)), 0.72f, 0.16f, 46.dp, true) }
        Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), late = 1) { Facts(sunFacts(h, m), look) }
        Say("The year", words(20, 24, FontWeight.SemiBold), look.ink, Modifier.padding(start = 24.dp, top = 30.dp, bottom = 12.dp).goes(late = 2))
        Goes(Modifier.padding(horizontal = 16.dp), late = 2) { YearWay(h, day, look, Modifier.fillMaxWidth()) }
        Say(daylight(h, day), words(15, 21), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 16.dp).goes(late = 3))
    }
}

/** How long the days are all year, with this one on it. */
@Composable
fun YearWay(h: Hours, day: com.glasssky.app.data.Day, look: Look, modifier: Modifier = Modifier, tall: Dp = 148.dp) {
    val p = h.report.place
    val year = day.date.year
    // Every five days is close enough to draw it.
    val all = remember(p.id, year) {
        FloatArray(74) { i ->
            val a = java.time.LocalDate.of(year, 1, 1).plusDays(i * 5L).atStartOfDay(h.report.zone).toEpochSecond()
            val up = Sun.edge(a, a + 86400, p.lat, p.lon, true)
            val down = Sun.edge(a, a + 86400, p.lat, p.lon, false)
            if (up != null && down != null) ((down - up + 86400) % 86400) / 3600f else if (Sun.height(a + 43200, p.lat, p.lon) > 0) 24f else 0f
        }
    }
    val least = all.min()
    val most = all.max()
    val now = (day.date.dayOfYear - 1) / 365f * 73f
    val path = remember { Path() }
    fun long(v: Float) = "${v.toInt()} h ${((v % 1) * 60).roundToInt()} min"
    Box(modifier.fill({ look.card }, Corners(26.dp)).height(tall)) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(start = 26.dp, end = 26.dp, top = 46.dp, bottom = 52.dp)) {
            val density = LocalDensity.current.density
            fun y(v: Float, high: Float) = high * (1f - (v - least) / (most - least).coerceAtLeast(0.5f))
            fun at(x: Float) = x.toInt().coerceIn(0, 72).let { all[it] + (all[it + 1] - all[it]) * (x - it).coerceIn(0f, 1f) }
            Box(Modifier.fillMaxSize().drawBehind {
                path.rewind()
                for (i in 0..73) (i / 73f * size.width).let { x -> if (i == 0) path.moveTo(x, y(all[i], size.height)) else path.lineTo(x, y(all[i], size.height)) }
                drawPath(path, look.bar, alpha = 0.55f, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            })
            Box(Modifier.size(28.dp).graphicsLayer {
                translationX = now / 73f * constraints.maxWidth - size.width / 2
                translationY = y(at(now), constraints.maxHeight.toFloat()) - size.height / 2
            }.cookie({ look.hot }, { -90f }))
        }
        val short = all.indices.minBy { all[it] }
        val far = all.indices.maxBy { all[it] }
        fun date(i: Int) = java.time.LocalDate.of(year, 1, 1).plusDays(i * 5L).month.getDisplayName(TextStyle.FULL, Locale.US)
        Say("${long(most)} in ${date(far)}", words(14, 18, FontWeight.SemiBold), look.ink, Modifier.align(Alignment.TopCenter).padding(top = 14.dp), lines = 1)
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Say("January", words(13, 17), look.ink.copy(alpha = look.ink.alpha * 0.8f), Modifier.alignByBaseline(), lines = 1)
            Say("${long(least)} in ${date(short)}", words(14, 18, FontWeight.SemiBold), look.ink, Modifier.alignByBaseline(), lines = 1)
        }
    }
}

/** What the coming days have in store: how much light there'll be a week from now. */
fun daylight(h: Hours, day: com.glasssky.app.data.Day): String {
    val p = h.report.place
    val a = day.date.plusDays(7).atStartOfDay(h.report.zone).toEpochSecond()
    val up = Sun.edge(a, a + 86400, p.lat, p.lon, true) ?: return ""
    val down = Sun.edge(a, a + 86400, p.lat, p.lon, false) ?: return ""
    val m = ((down - up) - ((day.sunset ?: return "") - (day.sunrise ?: return ""))) / 60
    return if (m == 0L) "A week from then the days are just as long." else "A week from then there are ${kotlin.math.abs(m)} minutes ${if (m > 0) "more" else "less"} of it."
}

fun moonFacts(h: Hours, m: Moment): List<Fact> {
    val p = h.report.place
    val at = m.at
    fun date(t: Long) = h.report.local(t).let { "${it.month.getDisplayName(TextStyle.SHORT, Locale.US)} ${it.dayOfMonth}" }
    return buildList {
        add(Fact("Lit", "${(Moon.lit(at) * 100).roundToInt()}%"))
        add(Fact("Age", "${(Moon.ahead(at) / 360 * 29.53).roundToInt()} days"))
        Moon.edge(at, p.lat, p.lon, true)?.let { add(Fact("Rises", h.words.time(it))) }
        Moon.edge(at, p.lat, p.lon, false)?.let { add(Fact("Sets", h.words.time(it))) }
        add(Fact("Next full", date(Moon.next(at, 180.0))))
        add(Fact("Next new", date(Moon.next(at, 0.0))))
    }
}

/** Other nights, for as long as somebody drags the moon there. When it's let go it runs back to this one. */
@Stable
class Nights(private val scope: CoroutineScope, private val haptics: Haptics) {
    private val way = Animatable(0f)
    private var back: Job? = null

    /** How many days on from here. */
    val days: Int by derivedStateOf { way.value.roundToInt() }

    fun drag(by: Float) {
        back?.cancel()
        val was = days
        scope.launch(start = CoroutineStart.UNDISPATCHED) { way.snapTo((way.value + by).coerceIn(-60f, 400f)) }
        if (days != was) haptics.play(if (days % 7 == 0) Feel.STOP else Feel.TICK)
    }

    fun drop() {
        back = scope.launch { delay(900); way.animateTo(0f, spring(1f, 26f, 0.01f)) }
    }
}

@Composable
fun rememberNights(): Nights {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    return remember { Nights(scope, haptics) }
}

/** The moon on one of those nights: the way it looks, or drawn like everything else. */
@Composable
fun MoonPicture(state: SkyState, h: Hours, m: Moment, look: Look, nights: Nights, modifier: Modifier) {
    val n = nights.days
    val p = h.report.place
    val c = if (n == 0) m.scene.moon else remember(n, m.at) { Moon.course(m.at + n * 86400L, p.lat, p.lon) }
    val drawn by state.prefs.drawn.collectAsState()
    val unit = LocalDensity.current.density
    Box(modifier.goes(Part.SIGN).pointerInput(nights) { detectHorizontalDragGestures(onDragEnd = { nights.drop() }, onDragCancel = { nights.drop() }) { e, by -> e.consume(); nights.drag(-by / (15f * unit)) } }) {
        val real = if (drawn) null else rememberMoon(c.ahead, c.limb, if (n == 0) state.pane.skies.moon else null)
        val there by animateFloatAsState(if (real != null) 1f else 0f, spring(1f, 200f), label = "moon")
        if (there < 1f) Disc(c.ahead, c.limb, 0f, look.copy(tile = look.page), Modifier.fillMaxSize())
        if (real != null) Box(Modifier.fillMaxSize().graphicsLayer { alpha = there }.drawBehind {
            // Its dark side, and what the sun shines on.
            drawCircle(if (look.light) lerp(look.bar, look.ink, 0.72f) else lerp(look.page, Color.Black, 0.42f))
            drawImage(real, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.High)
        })
    }
}

/** The real one in the sun's light, worked out a moment later. While somebody drags it, only as often as there's time for. */
@Composable
private fun rememberMoon(ahead: Float, limb: Float, first: android.graphics.Bitmap?): ImageBitmap? {
    val context = LocalContext.current
    val want = rememberUpdatedState(ahead to limb)
    // The one that's up in the window will do until then.
    val made by produceState<ImageBitmap?>(remember { first?.asImageBitmap() }) {
        val map = withContext(Dispatchers.Default) { runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.orb_moon, BitmapFactory.Options().apply { inScaled = false }) }.getOrNull() } ?: return@produceState
        snapshotFlow { want.value }.conflate().collect { (a, l) -> value = withContext(Dispatchers.Default) { com.glasssky.app.sky.Moonlight.paint(map, a, l) }.asImageBitmap() }
    }
    return made
}

@Composable
fun MoonPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val nights = rememberNights()
    val n = nights.days
    val p = h.report.place
    val at = m.at + n * 86400L
    val name = Moon.name(if (n == 0) m.scene.moon.ahead.toDouble() else Moon.ahead(at))
    Sheet(look, if (n == 0) "Moon" else h.report.local(at).let { "${it.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}, ${it.month.getDisplayName(TextStyle.FULL, Locale.US)} ${it.dayOfMonth}" }, name, top, low, named = true, from = true) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 22.dp), contentAlignment = Alignment.Center) { MoonPicture(state, h, m, look, nights, Modifier.size((maxWidth * 0.62f).coerceIn(220.dp, 330.dp))) }
        Say("Drag it to see other nights.", words(15, 21), look.ink, Modifier.fillMaxWidth().padding(top = 18.dp).goes(late = 1), align = TextAlign.Center)
        Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp), late = 2) { Moons(h, m, look) }
        Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 5.dp), late = 2) { Facts(moonFacts(h, m), look) }
    }
}

/** The next week of it. */
@Composable
fun Moons(h: Hours, m: Moment, look: Look, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth().fill({ look.card }, Corners(26.dp)).padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
    val p = h.report.place
    val all = remember(h, m.at / 86400) { (0..6).map { i -> h.report.local(m.at).toLocalDate().plusDays(i.toLong()).let { d -> d to Moon.course(d.atTime(21, 0).atZone(h.report.zone).toEpochSecond(), p.lat, p.lon) } } }
    for ((d, c) in all) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Disc(c.ahead, c.limb, 0f, look.copy(tile = look.card), Modifier.size(32.dp))
        Say(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US), words(12, 14, FontWeight.SemiBold), look.ink, lines = 1, align = TextAlign.Center)
    }
}
