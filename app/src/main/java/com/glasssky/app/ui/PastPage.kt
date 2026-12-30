package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Depth
import com.glasssky.app.data.Moment
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * A day next to the one before it. Both are hills in one landscape: the day
 * that it's about, and a line of dots where the one before it went. The two
 * bars on the tile come along and turn into the markers that walk on them.
 */

/** How warm it is at every hour on the bar, and how warm it was a day earlier. A few more hours than there are, because the land goes on at both sides. */
private class TwoDays(h: Hours) {
    private val now = FloatArray(SPAN + 1 + 2 * MORE) { h.report.temp(h.from + (it - MORE) * 3600L) }
    private val then = FloatArray(SPAN + 1 + 2 * MORE) { h.report.temp(h.from + (it - MORE) * 3600L - 86400) }
    val low = minOf(now.min(), then.min())
    val high = maxOf(now.max(), then.max())

    fun now(k: Float) = through(now, k + MORE, low, high)
    fun then(k: Float) = through(then, k + MORE, low, high)

    companion object { const val MORE = 3 }
}

/** What a number is on the day that it's about, and on the one before it. */
class Both(val name: String, val now: String, val then: String)

/** The three that somebody would compare: how warm it gets, how cold, and what else is different. */
fun both(h: Hours, at: Long, now: Long): List<Both> {
    val d = h.details
    val u = h.units
    val (a, b) = d.two(at, now) ?: return emptyList()
    val day = h.words.which(at - 86400, true).let { if (it == "last night") "yesterday" else if (it == "tonight") "today" else it.removeSuffix(" night") }.replaceFirstChar { it.uppercase() }
    fun of(name: String, x: String, y: String) = Both(name, x, "$day ${y.replaceFirstChar { it.lowercase() }}")
    // Tenths of a millimeter don't tell anybody anything here.
    fun fell(mm: Float) = if (mm < 0.1f) "None" else if (u.depth == Depth.MM) (if (mm < 1f) "<1 mm" else "${mm.roundToInt()} mm") else u.depth(mm)
    return buildList {
        add(of("Warmest", u.degrees(a.high), u.degrees(b.high)))
        add(of("Coldest", u.degrees(a.low), u.degrees(b.low)))
        add(
            if (a.rain >= 0.1f || b.rain >= 0.1f) of("Rain", fell(a.rain), fell(b.rain))
            else if (!a.dust.isNaN() && !b.dust.isNaN()) of(u.air, "${a.dust.roundToInt()}", "${b.dust.roundToInt()}")
            else of("Gusts", u.speed(a.gust), u.speed(b.gust))
        )
    }
}

/** Each of them with what it was, small, under it. */
@Composable
fun Boths(all: List<Both>, look: Look, modifier: Modifier = Modifier, tall: Dp = 84.dp) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    val slim = slim()
    all.forEachIndexed { i, f ->
        val a = if (i == 0) 26.dp else 10.dp
        val b = if (i == all.size - 1) 26.dp else 10.dp
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}.fill({ look.card }, Corners(a, b, b, a)).height(tall).padding(start = if (slim) 13.dp else 16.dp, end = 3.dp), verticalArrangement = Arrangement.Center) {
            Say(f.name, words(14, 18), look.ink, lines = 1)
            Tell(f.now, words(if (f.now.length > 7) 18 else 22, 27, FontWeight.SemiBold), look.ink, lines = 1)
            Tell(f.then, words(if (f.then.length > 14) 11 else if (f.then.length > 13) 12 else 13, 17), look.ink.copy(alpha = look.ink.alpha * 0.80f), lines = 1)
        }
    }
}

/**
 * The two days themselves, over the whole page. They stand on the bar, which
 * ends [foot] above the edge, and don't get any higher than [ridge] says, in
 * pixels from the top. [side] is where the first hour is.
 */
@Composable
fun Landscape(state: SkyState, h: Hours, look: Look, foot: Dp, side: Float, ridge: () -> Float) {
    val two = remember(h) { TwoDays(h) }
    val r = h.report
    val u = h.units
    val density = LocalDensity.current.density
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, spring(0.66f, 90f)) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = constraints.maxWidth - 2 * side * density
        val tall = constraints.maxHeight.toFloat()
        // They keep to the middle of the room there is, and never get steeper than hills are.
        val room = tall - foot.value * density - ridge()
        val high = (room - 56f * density).coerceIn(60f * density, 250f * density)
        val y0 = tall - foot.value * density - (room - high) * 0.58f
        fun x(k: Float) = side * density + wide * k / SPAN
        // Seven degrees are as high as there's room for. Less than that is a flatter land, or half a degree would look like a mountain.
        fun y(t: Float) = y0 - (t - two.low) / (two.high - two.low).coerceAtLeast(7f) * high * rise.value
        val first = remember { Path() }
        val second = remember { Path() }

        /** Where it says how warm it was. The dots leave room for that. */
        var said by remember { mutableStateOf(Rect.Zero) }

        /** Whether this day is the warmer one at that hour. Its number is over it then, and under it if not, so that the two are never in each other's way. */
        val over by animateFloatAsState(if (two.now(state.near.toFloat()) >= two.then(state.near.toFloat())) 1f else 0f, spring(0.8f, 260f), label = "over")
        Goes(Modifier.fillMaxSize(), late = 1) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "From ${u.degrees(two.low)} to ${u.degrees(two.high)}" }) {
                fun trace(path: Path, of: (Float) -> Float) {
                    path.rewind()
                    path.moveTo(0f, size.height)
                    var px = 0f
                    while (px <= size.width + 6f) {
                        path.lineTo(px, y(of((px - x(0f)) / wide * SPAN)))
                        px += 5f
                    }
                    path.lineTo(size.width, size.height)
                    path.close()
                }
                trace(first, two::then)
                trace(second, two::now)
                drawPath(first, look.card)
                drawPath(second, look.step)
                // Where the day before went, as evenly spaced as if somebody had walked it.
                val step = 10 * density
                var px = 0f
                var last = Offset(0f, y(two.then((0f - x(0f)) / wide * SPAN)))
                var left = step / 2
                while (px <= size.width) {
                    px += 1.5f * density
                    val p = Offset(px, y(two.then((px - x(0f)) / wide * SPAN)))
                    left -= (p - last).getDistance()
                    last = p
                    if (left <= 0f) { if (!said.inflate(5 * density).contains(p)) drawCircle(look.ink, 1.9f * density, p, alpha = 0.55f); left += step }
                }
            }
            // How warm it is, and how warm it was, each next to its marker.
            Box(Modifier.follows({ x(state.along.value) }, { y(two.now(state.along.value)) + mix(41f, -41f, over) * density }, 14.dp).graphicsLayer { fade(abs(over * 2 - 1)) }) {
                Rolling({ state.flow { u.whole(it.hour.temp).toFloat() } }, h, round(34f, 38f), look.ink, sign = "°", comes = false)
            }
            Row(Modifier.follows({ x(state.along.value) }, { y(two.then(state.along.value)) + mix(-27f, 27f, over) * density }, 14.dp) { said = it }.graphicsLayer { fade(abs(over * 2 - 1)) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Rolling({ u.whole(r.temp(h.at(state.along.value) - 86400)).toFloat() }, h, words(17, 21, FontWeight.SemiBold), look.ink, sign = "°", comes = false)
                Say(state.moment?.let { h.words.which(it.at - 86400) }.orEmpty(), words(15, 20), look.ink, lines = 1)
            }
        }
        Markers(state, look, { k -> Offset(x(k), y(two.then(k))) }, { k -> Offset(x(k), y(two.now(k))) }, two)
    }
}

/** Puts something around a point, but never closer than [edge] to the sides, and says where that is. */
private fun Modifier.follows(x: () -> Float, y: () -> Float, edge: Dp, there: (Rect) -> Unit = {}): Modifier = this.layout { it, limits ->
    val p = it.measure(limits.copy(minWidth = 0, minHeight = 0))
    layout(limits.maxWidth, limits.maxHeight) {
        val e = edge.roundToPx()
        val a = (x() - p.width / 2f).roundToInt().coerceIn(e, (limits.maxWidth - p.width - e).coerceAtLeast(e))
        val b = (y() - p.height / 2f).roundToInt()
        there(Rect(Offset(a.toFloat(), b.toFloat()), Size(p.width.toFloat(), p.height.toFloat())))
        p.placeWithLayer(a, b)
    }
}

/** Where the two bars on the tile are, [at] being all of the sign: the day before first, and this one. */
internal fun pair(at: Rect, way: Float, density: Float): Pair<Rect, Rect> {
    val w = 11 * density
    val half = (way / 12f).coerceIn(-1f, 1f) * (at.height / 2 - w)
    fun one(i: Int): Rect {
        val y = at.center.y + (if (i == 0) half / 2 else -half / 2) - w / 2
        val x = at.left + i * (at.width - w)
        return Rect(x, y, x + w, at.bottom)
    }
    return one(0) to one(1)
}

/** The two that walk along the hills. While the page opens they're still the bars from the tile, on their way there. */
@Composable
private fun Markers(state: SkyState, look: Look, then: (Float) -> Offset, now: (Float) -> Offset, two: TwoDays) {
    val travel = LocalTravel.current
    val t = travel?.takeIf { it.spot.has(Part.SIGN) }
    if (t != null) DisposableEffect(t.spot) {
        t.spot.takes[Part.SIGN] = true
        onDispose { t.spot.takes.remove(Part.SIGN) }
    }
    var at by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val path = remember { Path() }
    // The day before is only as strong as its bar on the tile.
    val pale = lerp(look.page.copy(alpha = 1f), look.bar.copy(alpha = 1f), 0.52f)
    @Composable
    fun Marker(size: Dp, color: Color, turn: () -> Float, where: (Float) -> Offset) = Box(Modifier.size(size).graphicsLayer {
        val c = where(state.along.value)
        translationX = c.x - this.size.width / 2
        translationY = c.y - this.size.height / 2
        alpha = if (t != null && !t.done) 0f else 1f
    }.cookie({ color }, turn))
    Box((if (t == null) Modifier.fillMaxSize().goes() else Modifier.fillMaxSize()).onGloballyPositioned { at = it }.drawBehind {
        if (t == null || t.done) return@drawBehind
        val p = t.part
        val home = t.home(at) ?: return@drawBehind
        val from = t.from(Part.SIGN) ?: return@drawBehind
        val k = state.along.value
        val (x, y) = pair(from, two.now(k) - two.then(k), density)
        fun way(a: Rect, c: Offset, r: Float) = t.fly(a, Rect(c + home.topLeft, r)).translate(-home.left, -home.top)
        val soon = soft(0f, 0.6f, p)
        fun one(r: Rect, color: Color, strength: Float) {
            // Under the cookie the bar gets small enough not to be seen any more.
            val round = soft(0.55f, 0.86f, p)
            val less = min(r.width, r.height) * 0.09f * round
            drawRoundRect(color, r.topLeft + Offset(less, less), Size(r.width - 2 * less, r.height - 2 * less), CornerRadius(min(r.width, r.height) / 2), alpha = strength)
            if (round > 0.01f) drawPath(round(Rect(Offset(r.left, r.center.y - r.width / 2), Size(r.width, r.width)), -90f, path, look), color, alpha = round)
        }
        one(way(x, then(k), 11.dp.toPx()), lerp(look.bar, pale, soon), mix(0.4f, 1f, soon))
        one(way(y, now(k), 17.dp.toPx()), lerp(look.bar, look.hot, soon), 1f)
    }) {
        Marker(22.dp, pale, { -90f }, then)
        Marker(34.dp, look.hot, { -90f + state.along.value / 3f * 51.43f }, now)
    }
}

/** What it says about the two of them: how warm it was, and what that means for what to wear. */
fun pastMore(h: Hours, at: Long): String = listOfNotNull(h.details.past(at)?.second, h.details.like(at)).joinToString(" ")

@Composable
fun PastPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val big = h.details.past(m.at)?.first ?: return
    val facts = remember { Foot() }
    val d = LocalDensity.current.density
    Box(Modifier.fillMaxSize()) {
        // The numbers over the hills need some room as well.
        Landscape(state, h, look, barLow(low) + BAR.dp, 43f + 16f) { facts.at + 84f * d }
        Column(Modifier.fillMaxSize().padding(top = top)) {
            Heading(look, h.details.than(m.at), big, true, Part.NUMBER, if (big.length > 8) 21.5f else 25f)
            // There's always room for three lines, or the hills would move whenever there's one more.
            Goes(Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp).heightIn(min = 72.dp), late = 1) { Tell(pastMore(h, m.at), words(17, 24), look.ink) }
            Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), late = 2) { Boths(both(h, m.at, state.time), look) }
            Spacer(Modifier.height(1.dp).measures(facts, top))
        }
    }
}
