package com.glasssky.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Day
import com.glasssky.app.data.Dust
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import com.glasssky.app.data.Moment
import kotlinx.coroutines.launch
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** What's on a page. */
@Composable
fun PageOf(state: SkyState, page: Page, look: Look, top: Dp, low: Dp) {
    if (page == Page.PLACES) return PlacesPage(state, look, top, low)
    val m = state.moment ?: return
    when (page) {
        Page.DAY -> DayPage(state, m, look, top, low)
        Page.WARMTH -> WarmthPage(state, m, look, top, low)
        Page.PAST -> PastPage(state, m, look, top, low)
        Page.WHO -> WhoPage(state, m, look, top, low)
        Page.RIGHT -> RightPage(state, look, top, low)
        Page.GROUND -> GroundPage(state, m, look, top, low)
        Page.POLLEN -> PollenPage(state, m, look, top, low)
        Page.RAIN -> RainPage(state, m, look, top, low)
        Page.WIND -> WindPage(state, m, look, top, low)
        Page.DUST -> DustPage(state, m, look, top, low)
        Page.SUN -> SunPage(state, m, look, top, low)
        Page.MOON -> MoonPage(state, m, look, top, low)
        else -> CoursePage(state, kindOf(page), m, look, top, low)
    }
}

/** In Original every page has the color of its tile, if that has one. The other two themes have one for all of them. */
fun Look.paged(p: Page?): Look {
    if (theme != com.glasssky.app.data.Theme.ORIGINAL || many < 0.5f) return this
    val b = when (p) {
        Page.RAIN -> Block.RAIN
        Page.WIND -> Block.WIND
        Page.DUST -> Block.AIR
        Page.WARMTH -> Block.FEELS
        Page.PAST -> Block.PAST
        Page.GROUND -> Block.SNOW
        Page.POLLEN -> Block.POLLEN
        Page.SUN -> Block.SUN
        Page.MOON -> Block.MOON
        Page.DAMP -> Block.DAMP
        Page.UV -> Block.UV
        Page.CLOUDS -> Block.CLOUDS
        Page.PRESSURE -> Block.PRESSURE
        Page.SIGHT -> Block.SIGHT
        else -> return this
    }
    val own = tile(b)
    val strong = bar(b)
    return copy(page = own, sheet = own, tile = own, bar = strong, hot = strong, onHot = own, card = Color.White.copy(alpha = if (light) 0.52f else 0.10f), step = Color.White.copy(alpha = if (light) 0.86f else 0.22f))
}

/** What scrolls up fades out below the phone's own signs, and what's still to come only comes out from behind the hours, which end [foot] above the edge. It gets thinner itself: there's no color that could go over it on a page that's made of glass. */
fun Modifier.under(far: androidx.compose.foundation.ScrollState, look: Look, top: Dp, foot: Dp? = null): Modifier = this.graphicsLayer { compositingStrategy = if (far.value > 0 || foot != null) androidx.compose.ui.graphics.CompositingStrategy.Offscreen else androidx.compose.ui.graphics.CompositingStrategy.Auto }.drawWithContent {
    drawContent()
    if (foot != null) {
        val b = size.height - foot.toPx()
        val y = b - 26.dp.toPx()
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = y, endY = b + 8.dp.toPx()), Offset(0f, y), Size(size.width, size.height - y), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }
    val much = (far.value / 40.dp.toPx()).coerceIn(0f, 1f)
    if (much > 0f) {
        // Nothing's left of it by the time it gets to the clock.
        val h = (top + 36.dp).toPx()
        fun at(a: Float) = Color.Black.copy(alpha = 1f - a * much)
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to at(1f), (top.toPx() / h).coerceIn(0f, 1f) to at(1f), ((top + 16.dp).toPx() / h).coerceIn(0f, 1f) to at(0.66f), 1f to at(0f), endY = h), size = Size(size.width, h), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }
}

/** Room at the bottom for the bar. */
fun under(low: Dp) = barLow(low) + (BAR + 24).dp

/** How far down a page something's written. It only ever gets lower, or a longer sentence would push the hills around. */
class Foot { var at by mutableFloatStateOf(0f) }

/** Finds that out. What it's in begins [top] below the edge. */
@Composable
fun Modifier.measures(foot: Foot, top: Dp): Modifier = with(LocalDensity.current) { top.toPx() }.let { over -> this.onPlaced { foot.at = maxOf(foot.at, it.positionInParent().y + over) } }

/** What the pages have in common: what it's about, small, and what it says, big. Both of them can come [from] the tile, where the big one [was] smaller. */
@Composable
fun Sheet(look: Look, small: String, big: String?, top: Dp, low: Dp, scroll: Boolean = true, foot: Foot? = null, named: Boolean = false, from: Boolean = false, was: Float = 24f, much: SkyState? = null, content: @Composable ColumnScope.() -> Unit) {
    val far = rememberScrollState()
    Column((if (scroll) Modifier.fillMaxSize().under(far, look, top, barLow(low) + BAR.dp).verticalScroll(far) else Modifier.fillMaxSize()).padding(top = top)) {
        Heading(look, small, big, named, if (from) Part.HEAD else null, was, much)
        content()
        if (foot != null) Spacer(Modifier.measures(foot, top))
        if (scroll) Spacer(Modifier.height(under(low)))
    }
}

/** The first two lines of a page. The big one can be a [part] of the tile, where it [was] smaller. If it's about the whole window, how warm it is comes along from there and says [much]. */
@Composable
internal fun Heading(look: Look, small: String, big: String?, named: Boolean, part: Part? = null, was: Float = 24f, much: SkyState? = null) {
    val slim = slim()
    Row(Modifier.height(56.dp).padding(start = 24.dp, end = if (slim) 78.dp else 90.dp), verticalAlignment = Alignment.CenterVertically) {
        if (much != null) Little(much, look, 27f, Modifier.padding(end = 11.dp))
        Say(small, words(if (slim && much != null) 18 else 20, 24, FontWeight.SemiBold), look.ink, Modifier.goes(if (named) Part.LABEL else null, 14f / 20f, late = if (much != null) 4 else 0), lines = 1)
    }
    if (big != null) Goes(Modifier.padding(start = 23.dp, end = 23.dp), part, was / 36f) { Tell(big, round(36f, 42f, (-0.014f).em), look.ink, Modifier.lower(6)) }
}

/** How warm it is, small, at the top of a page. */
@Composable
internal fun Little(state: SkyState, look: Look, size: Float, modifier: Modifier = Modifier) {
    val h = state.hours ?: return
    Rolling({ state.flow { h.units.whole(it.hour.temp).toFloat() } }, h, round(size, size * 1.1f, (-0.02f).em), look.ink, modifier.goes(Part.NUMBER), sign = "°")
}

/**
 * A page with a picture on it: the words are over that, the facts below it, and
 * at the very bottom the hours are low hills that the bar stands in. What's
 * [behind] all of it goes over the whole page.
 */
@Composable
fun Stage(look: Look, small: String, big: String, more: String, top: Dp, low: Dp, facts: List<Fact>, hills: (@Composable (foot: Dp, high: Dp) -> Unit)?, behind: @Composable (Scenery) -> Unit = {}, extra: (@Composable () -> Unit)? = null, least: Dp = 48.dp, named: Boolean = true, picture: @Composable (Scenery, Modifier) -> Unit) {
    val on = remember { Scenery() }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { on.page = it }) {
        // On a small phone the picture needs the room more than the hills do.
        val high = if (hills == null) 0.dp else ((maxHeight - 640.dp) * 0.40f).coerceIn(34.dp, 92.dp)
        behind(on)
        if (hills != null) Goes(Modifier.fillMaxSize(), late = 1) { hills(barLow(low) + BAR.dp + 6.dp, high) }
        Column(Modifier.fillMaxSize().padding(top = top, bottom = barLow(low) + BAR.dp + (if (hills == null) 12 else 22).dp + high)) {
            Heading(look, small, big, named)
            // There's always room for two lines, or everything would move whenever there's a second one.
            if (more.isNotEmpty()) Goes(Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp).heightIn(min = least), late = 1) { Tell(more, words(17, 24), look.ink) }
            Spacer(Modifier.fillMaxWidth().height(4.dp).onGloballyPositioned { on.words = on.place(it).top })
            picture(on, Modifier.weight(1f).fillMaxWidth())
            if (extra != null) Goes(Modifier.fillMaxWidth().padding(horizontal = 16.dp), late = 2) { extra() }
            if (facts.isNotEmpty()) Goes(Modifier.fillMaxWidth().padding(horizontal = 16.dp).onGloballyPositioned { on.facts = on.place(it).top }, late = 2) { Trio(facts, look) }
        }
    }
}

/** Up to three facts next to each other: what it's called, and under that the number and when it is. */
@Composable
fun Trio(facts: List<Fact>, look: Look, modifier: Modifier = Modifier, tall: Dp = 68.dp) {
    val d = LocalDensity.current
    val slim = slim()
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale.coerceAtMost(1.1f))) { Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        facts.forEachIndexed { i, f ->
            val a = if (i == 0) 26.dp else 10.dp
            val b = if (i == facts.size - 1) 26.dp else 10.dp
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}.fill({ look.card }, Corners(a, b, b, a)).height(tall).padding(start = if (slim) 13.dp else 16.dp, end = 3.dp), verticalArrangement = Arrangement.Center) {
                Say(f.name, words(14, 18), look.ink, lines = 1)
                Row {
                    Tell(f.much, words(if (f.much.length > 7) 18 else 21, 26, FontWeight.SemiBold), look.ink, Modifier.alignByBaseline(), lines = 1)
                    if (f.at != null) Tell(f.at, words(13, 17), look.ink.copy(alpha = look.ink.alpha * 0.80f), Modifier.alignByBaseline().padding(start = if (slim) 5.dp else 7.dp), lines = 1)
                }
            }
        }
    } }
}

// The day.

@Composable
private fun DayPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    Sheet(look, title(state, h), null, top, low, much = state) {
        Goes(late = 2) { Story(state, h, m, look, 33f, Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp)) }
        Say("Next ten days", words(20, 24, FontWeight.SemiBold), look.ink, Modifier.padding(start = 24.dp, top = 34.dp, bottom = 12.dp).goes(late = 1))
        val days = h.report.days
        val least = days.minOf { it.low }
        val most = days.maxOf { it.high }
        Column(Modifier.padding(horizontal = 16.dp).goes(late = 2), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((i, d) in days.withIndex()) DayRow(state, d, i, days.size, least, most, look)
        }
    }
}

/** What the day's called. */
fun title(state: SkyState, h: Hours) = if (h.now) h.words.title(state.time) else state.day?.dayOfWeek?.getDisplayName(TextStyle.FULL, Locale.US).orEmpty()

/** The day in a few sentences, and who wrote them. */
@Composable
fun Story(state: SkyState, h: Hours, m: Moment, look: Look, size: Float, modifier: Modifier = Modifier) = Column(modifier) {
    val gemini = state.story?.takeIf { h.now }
    val lines = remember(h) { h.words.story(if (h.now) state.time else h.from) }
    val big = round(size, size * 1.3f, (-0.012f).em)
    if (gemini != null) Rise(gemini.long) { Say(knit(gemini.long), big, look.ink) }
    else androidx.compose.foundation.text.BasicText(
        androidx.compose.ui.text.buildAnnotatedString {
            for ((i, l) in lines.withIndex()) {
                // The part that's about the hour on the bar stands out.
                val on = m.at in l.from until l.until || (m.label == "Now" && i == 0)
                val a by animateFloatAsState(if (on) 1f else 0.6f, SkyState.soft, label = "line")
                pushStyle(androidx.compose.ui.text.SpanStyle(color = look.ink.copy(alpha = a)))
                append(knit(l.text))
                if (i < lines.size - 1) append(" ")
                pop()
            }
        }, Modifier, big
    )
    Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (gemini != null) Sign(Glyphs.spark, look.ink, 18.dp)
        Say(if (gemini != null) "Gemini wrote this on your phone" else "From ${h.report.said.models.size} forecasts", words(16, 23), look.ink)
    }
}

fun sources(state: SkyState): String {
    val r = state.state.report ?: return ""
    val s = r.station ?: return "There’s no weather station near here to check them against, so they all count the same."
    return "Checked every day against the weather station at ${s.name}, ${s.km.roundToInt().coerceAtLeast(1)} km from here."
}

@Composable
fun DayRow(state: SkyState, d: Day, i: Int, n: Int, least: Float, most: Float, look: Look, tall: Dp = 52.dp, modifier: Modifier = Modifier) {
    val u = state.hours!!.units
    val on = d.date == (state.day ?: state.hours!!.report.days.first().date)
    val name = if (i == 0) "Today" else d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
    val sure = state.hours!!.words.percent(d.sure)
    val k = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Row(
        modifier.fillMaxWidth().press("${if (i == 0) "Today" else d.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}, ${u.degrees(d.low)} to ${u.degrees(d.high)}, $sure percent chance of ${if (d.snow) "snow" else "rain"}", feel = Feel.OPEN) { state.show(d.date) }
            .fill({ if (on) look.step else look.card }, stacked(i, n)).height(tall).padding(start = 20.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Say(name, words(17, 24, FontWeight.SemiBold), look.ink, Modifier.width(58.dp * k), lines = 1)
        Sign(Glyphs.of(d.glyph), look.ink, 25.dp)
        Say(if (sure >= 20) "$sure%" else "", words(14, 18, FontWeight.SemiBold), look.ink, Modifier.width(52.dp * k).padding(start = 8.dp), lines = 1)
        Say(u.degrees(d.low), words(17, 24, FontWeight.SemiBold), look.ink.copy(alpha = 0.7f), Modifier.width(38.dp * k), lines = 1, align = TextAlign.End)
        Box(Modifier.weight(1f).height(10.dp).padding(horizontal = 10.dp).drawBehind {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(look.ink.copy(alpha = 0.14f), cornerRadius = r)
            val a = (d.low - least) / (most - least).coerceAtLeast(1f)
            val b = (d.high - least) / (most - least).coerceAtLeast(1f)
            val x = a * (size.width - size.height)
            drawRoundRect(look.bar, Offset(x, 0f), Size(((b - a) * (size.width - size.height)) + size.height, size.height), r)
        })
        Say(u.degrees(d.high), words(17, 24, FontWeight.SemiBold), look.ink, Modifier.width(36.dp * k), lines = 1, align = TextAlign.End)
    }
}

// How warm it is.

@Composable
private fun WarmthPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    Stage(
        look, if (m.label == "Now") "Right now, ${m.temp}" else "${m.label}, ${m.temp}", "Feels like ${h.units.degrees(m.hour.feels)}", h.details.feelsMore(m.at), top, low, pulls(h, m),
        { foot, high -> WarmHills(state, look, foot, 43f + 16f, high) }, named = false
    ) { _, room -> Wardrobe(h, m, look, room.padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)) }
}

/** The hours at the foot of the page: how warm it gets, and behind that how warm it feels. */
@Composable
fun WarmHills(state: SkyState, look: Look, foot: Dp, side: Float, high: Dp) = state.hours?.units?.let { u -> Land(state, look, foot, 0f, side, { it.temp }, { it.feels }, 4f, { u.degrees(it) }, tall = high, ball = 28.dp, label = null) }

/** What pulls at it, and how hard. */
fun pulls(h: Hours, m: Moment): List<Fact> {
    val p = h.details.pull(m.hour)
    fun say(d: Int) = if (d < 0) "−${-d}°" else if (d > 0) "+$d°" else "0°"
    return listOf(
        Fact("Wind", say(p.wind), h.units.speed(m.hour.wind) + " " + h.units.speed.sign),
        Fact(if (p.air > 0) "Damp air" else if (m.hour.humid >= 75) "Cold air" else "Dry air", say(p.air), "${m.hour.humid}%"),
        Fact("Sun", say(p.sun), if (m.hour.sun < 0) "down" else if (m.hour.cloud > 0.8f) "hidden" else null)
    )
}

/** Something there is to know: what it's called, the number, and when that is. */
class Fact(val name: String, val much: String, val at: String? = null)

/** A few facts, two in a row. Where there's room for three, the ones that belong together are over each other instead. */
@Composable
fun Facts(facts: List<Fact>, look: Look, modifier: Modifier = Modifier, tall: Dp = if (facts.any { it.at != null }) 60.dp else 50.dp, columns: Int = 2) {
    // Numbers and names have to fit next to each other, however big the letters are.
    val d = LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale.coerceAtMost(1.12f))) { BoxWithConstraints(modifier) { val three = maxWidth > 520.dp; Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val rows = if (three && facts.size == 6) listOf(0, 1).map { r -> listOf(0, 2, 4).map { facts[it + r] } } else facts.chunked(columns)
        for ((i, row) in rows.withIndex()) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((k, f) in row.withIndex()) {
                val first = i == 0
                val last = i == rows.size - 1
                val end = k == row.size - 1
                Row(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {}.fill({ look.card }, Corners(if (first && k == 0) 26.dp else 10.dp, if (first && end) 26.dp else 10.dp, if (last && end) 26.dp else 10.dp, if (last && k == 0) 26.dp else 10.dp)).height(tall).padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                ) {
                    Named(f, look, Modifier.weight(1f, false).padding(end = 6.dp))
                    Tell(f.much, words(if (f.much.length > 7) 16 else 18, 22, FontWeight.SemiBold), look.ink, lines = 1)
                }
            }
        }
    } } }
}

/** What a fact is called, and under that when it is. */
@Composable
private fun Named(f: Fact, look: Look, modifier: Modifier = Modifier) = Column(modifier) {
    Say(f.name, words(15, 19), look.ink, lines = 1)
    if (f.at != null) Tell(f.at, words(13, 17), look.ink.copy(alpha = look.ink.alpha * 0.78f), lines = 1)
}

/** What's between the numbers of single hours: it goes through every one of them and is round in between, but never lower than [low], because rain and wind can't be less than nothing. */
internal fun through(of: FloatArray, k: Float, low: Float, high: Float): Float {
    val i = kotlin.math.floor(k).toInt()
    val t = k - i
    fun v(j: Int) = of[j.coerceIn(0, of.size - 1)]
    val p = v(i - 1); val q = v(i); val c = v(i + 1); val d = v(i + 2)
    return (0.5f * (2 * q + (c - p) * t + (2 * p - 5 * q + 4 * c - d) * t * t + (3 * q - p - 3 * c + d) * t * t * t)).coerceIn(minOf(q, c, low + (q - low) * 0.5f), maxOf(q, c) + (high - low) * 0.05f)
}

/**
 * Something that goes up and down with the hours, as hills from one side of
 * the page to the other. The bar runs through them at their foot, and a
 * cookie walks along the ridge with [label] over it. [back] is another one
 * behind it, and [least] how much there has to be between low and high.
 * They're as high as [top] says, [tall] if that's given, or up to right [below]
 * what's written over them. Where they're the highest, [peak] says how much it is.
 */
@Composable
fun Land(state: SkyState, look: Look, foot: Dp, top: Float, side: Float, front: (com.glasssky.app.data.Hour) -> Float, back: ((com.glasssky.app.data.Hour) -> Float)?, least: Float, says: (Float) -> String, floor: Float = Float.NaN, below: Foot? = null, tall: Dp? = null, ball: Dp = 44.dp, peak: ((com.glasssky.app.data.Hour) -> String)? = null, label: (@Composable () -> Unit)?) {
    val h = state.hours ?: return
    val r = h.report
    // A few more than the bar has, because the land goes on at both sides.
    val near = remember(h) { (-3..SPAN + 3).map { k -> r.hours[r.index(h.from + k * 3600L)] } }
    fun clean(v: Float, i: Int): Float = if (!v.isNaN()) v else near.indices.sortedBy { kotlin.math.abs(it - i) }.map { front(near[it]) }.firstOrNull { !it.isNaN() } ?: 0f
    val a = remember(h, front) { FloatArray(near.size) { clean(front(near[it]), it) } }
    val b = remember(h, back) { back?.let { q -> FloatArray(near.size) { clean(q(near[it]), it) } } }
    val low = (if (floor.isNaN()) minOf(a.min(), b?.min() ?: Float.MAX_VALUE) else floor)
    val high = maxOf(a.max(), b?.max() ?: -Float.MAX_VALUE)
    // The first time it rises out of the ground.
    val rise = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { rise.animateTo(1f, spring(0.66f, 90f)) }
    val one = remember { Path() }
    val two = remember { Path() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current.density
        val wide = constraints.maxWidth - 2 * side * density
        fun x(k: Float) = side * density + wide * k / SPAN
        val y0 = with(LocalDensity.current) { (maxHeight - foot).toPx() }
        val y1 = with(LocalDensity.current) { (maxHeight * top).toPx() }.let { usual ->
            if (tall != null) y0 - tall.value * density else if (below == null) usual else {
                // The label needs some room as well.
                val to = (below.at + 92f * density).coerceIn(constraints.maxHeight * 0.36f, constraints.maxHeight * 0.76f)
                val moved by animateFloatAsState(to, if (below.at <= 0f) androidx.compose.animation.core.snap() else spring(0.9f, 160f), label = "ridge")
                moved
            }
        }
        fun y(t: Float) = y0 - (t - low) / (high - low).coerceAtLeast(least) * (y0 - y1) * rise.value
        fun at(k: Float, of: FloatArray): Float = through(of, k + 3, low, high)
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "From ${says(a.min())} to ${says(a.max())}" }) {
            fun trace(path: Path, of: FloatArray) {
                path.rewind()
                path.moveTo(0f, size.height)
                var px = 0f
                while (px <= size.width + 6f) {
                    path.lineTo(px, y(at((px - x(0f)) / wide * SPAN, of)))
                    px += 5f
                }
                path.lineTo(size.width, size.height)
                path.close()
            }
            trace(one, a)
            b?.let { trace(two, it) }
            // The lower one goes in front, or it wouldn't be seen.
            val under = b != null && near.indices.sumOf { (b[it] - a[it]).toDouble() } < 0
            if (under) drawPath(one, look.step)
            if (b != null) drawPath(two, look.card)
            if (!under) drawPath(one, look.step)
        }
        if (peak != null) {
            // The summit, or the middle of it if it's flat up there.
            val best = remember(h, front) { (3..SPAN + 3).filter { a[it] > low + (high - low) * 0.12f }.let { all -> all.maxOfOrNull { a[it] }?.let { most -> all.filter { a[it] >= most - 0.001f }.let { it[it.size / 2] } } } }
            if (best != null) Box(Modifier.size(64.dp, 18.dp).graphicsLayer {
                val k = best - 3f
                translationX = (x(k) - size.width / 2).coerceIn(-8 * density, constraints.maxWidth - size.width + 8 * density)
                translationY = y(at(k, a)) - 23 * density
                // The cookie comes by there as well.
                fade(soft(0.9f, 1.8f, abs(state.along.value - k)) * rise.value.coerceIn(0f, 1f))
            }, contentAlignment = Alignment.Center) { Say(peak(near[best]), words(14, 18, FontWeight.SemiBold), look.ink, lines = 1) }
        }
        // It walks along the ridge.
        Box(Modifier.size(ball).graphicsLayer {
            val k = state.along.value
            translationX = x(k) - size.width / 2
            translationY = y(at(k, a)) - size.height / 2
        }.cookie({ look.hot }, { -90f + state.along.value / 3f * 51.43f }))
        if (label != null) Box(Modifier.width(150.dp).graphicsLayer {
            val k = state.along.value
            translationX = (x(k) - size.width / 2).coerceIn(-34f * density, constraints.maxWidth - 116f * density)
            translationY = minOf(y(at(k, a)), b?.let { y(at(k, it)) } ?: Float.MAX_VALUE) - 66f * density
        }, contentAlignment = Alignment.Center) { label() }
    }
}

// What each of them says.

@Composable
private fun WhoPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val nine = rememberNine(h)
    Sheet(look, "${number(nine.models.size)} weather services", m.agree, top, low, from = true, was = 15f) {
        Say(remember(nine) { "${whose(h)} ${nine.differs(h.words, h.from, h.now)}" }, words(17, 24), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp).goes(late = 1))
        Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp), late = 1) { Strips(state, h, nine, look) }
        Say(SIGNS + (if (h.skill() != null) " $FIRST" else ""), words(15, 21), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 12.dp).goes(late = 2))
        Chapter("How warm", look, 2)
        Goes(Modifier.padding(horizontal = 16.dp), late = 2) { Ribbon(state, h, nine, look) }
    }
}

/** Why nobody knows yet how they've done here. */
fun stood(h: Hours): String = h.report.station?.let { "The last two months are being held against what the weather station at ${it.name} really had. That takes a moment, once." }
    ?: "There’s no weather station near here to check them against, so all of them count the same."

@Composable
internal fun Chapter(text: String, look: Look, late: Int) = Say(text, words(20, 24, FontWeight.SemiBold), look.ink, Modifier.padding(start = 24.dp, top = 30.dp, bottom = 12.dp).goes(late = late))

@Composable
fun Standing(name: String, wrong: Int, most: Int, i: Int, n: Int, look: Look, ours: Boolean, tall: Dp = if (ours) 62.dp else 42.dp) {
    val path = remember { Path() }
    val c = stacked(i, n, 26.dp)
    Box(Modifier.fillMaxWidth().height(tall).semantics(mergeDescendants = true) { contentDescription = "$name, wrong on $wrong days" }.drawBehind {
        path.box(size, c.topLeft.toPx(), c.topRight.toPx(), c.bottomRight.toPx(), c.bottomLeft.toPx())
        clipPath(path) {
            drawRect(look.card)
            drawRect(if (ours) look.hot else look.step, size = Size(size.width * (0.03f + 0.97f * wrong / most), size.height))
        }
    }) {
        Row(Modifier.fillMaxSize().padding(start = 20.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            val style = if (tall < 32.dp) words(if (ours) 17 else 15, 20, FontWeight.SemiBold) else words(if (ours) 20 else 17, 24, FontWeight.SemiBold)
            // On its own bar it has that bar's color, and that one is only as long as the days it got wrong.
            Two(name, style, look, wrong, most, ours, Modifier.weight(1f))
            Say("$wrong", style, if (ours && wrong >= most * 0.97f) look.onHot else look.ink)
        }
    }
}

/** A name that changes its color where the bar behind it ends. */
@Composable
private fun Two(name: String, style: androidx.compose.ui.text.TextStyle, look: Look, wrong: Int, most: Int, ours: Boolean, modifier: Modifier) = Box(modifier) {
    Say(name, style, look.ink, lines = 1)
    if (ours) Say(name, style, look.onHot, Modifier.fillMaxWidth().drawWithContent {
        val end = (size.width + 56.dp.toPx()) * (0.03f + 0.97f * wrong / most) - 20.dp.toPx()
        if (end > 0f) drawContext.canvas.let { c ->
            c.save()
            c.clipRect(0f, 0f, end, size.height)
            drawContent()
            c.restore()
        }
    }, lines = 1)
}

// Rain.

@Composable
private fun RainPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    var failed by remember { mutableStateOf(false) }
    val behind = rememberBehind()
    Column(Modifier.fillMaxSize()) {
        Sheet(look, if (m.hour.snow && (m.hour.wet || h.report.next(m.at, 12)?.snow == true)) "Snow" else "Rain", h.words.over(m.at), top, low, scroll = false) {
            Goes(Modifier.padding(top = 18.dp).fillMaxSize()) { BoxWithConstraints(Modifier.fillMaxSize()) {
                val path = remember { Path() }
                val foot = barLow(low) + (BAR + 6).dp
                val covered = Rect(0f, (maxHeight - foot - 160.dp).value, maxWidth.value, maxHeight.value)
                // The place is in the middle of what can be seen of it.
                val eye = rememberEye(state, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), ((maxHeight - foot - 88.dp) / 2 / maxHeight).coerceIn(0.2f, 0.5f), 0.5f)
                if (eye != null) {
                    Box(Modifier.fillMaxSize().behind(behind).drawWithContent { clipPath(path.box(size, 34.dp.toPx(), 34.dp.toPx(), 0f, 0f)) { this@drawWithContent.drawContent() } }) { RainMap(state, look, eye, Modifier.fillMaxSize(), covered = listOf(covered)) { failed = it } }
                    Credit(look, Modifier.align(Alignment.BottomStart).padding(start = 26.dp, bottom = foot + 94.dp))
                    Row(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = foot + (88 + 24).dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Exactly(state, look, behind)
                        Near(look, behind, eye)
                    }
                }
                Box(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = foot).fillMaxWidth().height(88.dp)) {
                    Box(Modifier.fillMaxSize().glass(behind, { Made(look.pane, look.ink, look.dark) }, 34.dp, 7.dp))
                    Row(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.padding(end = 16.dp)) {
                            Say(if (failed) "The rain on the map is late" else "Forecast, next 12 hours", words(14, 18), look.ink)
                            Say(m.rain, words(18, 24, FontWeight.SemiBold), look.ink, lines = 1)
                        }
                        Bars(m.bars, look.bar, Modifier.weight(1f).height(48.dp))
                    }
                }
            } }
        }
    }
}

// Wind.

/** A small arrow in the middle of something, pointing where the wind goes. */
@Composable
fun Needle(from: Int, color: Color, modifier: Modifier = Modifier) {
    val turn by animateFloatAsState(from.toFloat() + 180f, spring(0.55f, 200f), label = "wind")
    val path = remember { Path() }
    Canvas(modifier.graphicsLayer { rotationZ = turn }) {
        val s = size.width
        path.rewind()
        path.moveTo(s * 0.5f, s * 0.04f)
        path.lineTo(s * 0.90f, s * 0.92f)
        path.lineTo(s * 0.5f, s * 0.70f)
        path.lineTo(s * 0.10f, s * 0.92f)
        path.close()
        drawPath(path, color)
        drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(s * 0.10f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** What there is to know about the wind besides how strong it is right now. */
fun windFacts(h: Hours, m: Moment): List<Fact> {
    val u = h.units
    val all = h.moments.map { it.hour }
    val most = all.maxBy { it.gust }
    val calm = all.minBy { it.wind }
    return listOf(Fact("From", h.words.compass(m.hour)), Fact("Gusts", u.speed(m.hour.gust)), Fact("Strongest", u.speed(most.gust), h.words.label(most.at)), Fact("Calmest", u.speed(calm.wind), h.words.label(calm.at)))
}

@Composable
private fun WindPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    Stage(look, "Wind", h.words.from(m.hour), h.words.gust(m.at), top, low, windFacts(h, m).drop(1), { foot, high -> WindHills(state, h, look, foot, 43f + 16f, high) }, { WindBack(state, m, look, it) }) { on, room -> WindPicture(state, h, m, look, on, room) }
}

/** How strong it is through the hours, with the gusts behind. */
@Composable
fun WindHills(state: SkyState, h: Hours, look: Look, foot: Dp, side: Float, high: Dp) = Land(state, look, foot, 0f, side, { it.wind }, { it.gust }, 5f, { "${h.units.speed(it)} ${h.units.speed.sign}" }, 0f, tall = high, ball = 28.dp, label = null)

// What's in the air.

private val steps = listOf(Color(0xFF7CC4FF), Color(0xFF8BDC8F), Color(0xFFFFBB5E), Color(0xFFFF7A68))
private val parts = floatArrayOf(84f, 104f, 80f, 62f)

/** One of the things in the air: what it is, how much of it there is, and where on its own scale that is, from 0 to 1. */
class Stuff(val name: String, val much: String, val along: Float, val level: Int)

/** Everything that's measured in the air besides the finest dust. Each has its own scale: the dust goes by the grades that somebody wants, and the gases by the European index. */
fun parts(h: Hours, at: Long): List<Stuff> {
    val a = h.report.air ?: return emptyList()
    val i = a.at(at) ?: return emptyList()
    fun one(name: String, v: Float, vararg steps: Float): Stuff? = if (v.isNaN()) null else {
        val n = steps.count { v > it }.coerceAtMost(3)
        val from = if (n == 0) 0f else steps[n - 1]
        val to = if (n < steps.size) steps[n] else from * 2
        Stuff(name, "${v.roundToInt()}", ((n + ((v - from) / (to - from)).coerceIn(0f, 1f)) / 4f).coerceIn(0.03f, 1f), n)
    }
    return listOfNotNull(
        (if (h.units.grades == "US") one("Coarse dust", a.pm10[i], 54f, 154f, 254f) else one("Coarse dust", a.pm10[i], 30f, 80f, 150f)), one("Ozone", a.ozone[i], 60f, 120f, 180f), one("Nitrogen dioxide", a.nitrogen[i], 40f, 90f, 200f),
        one("Sulfur dioxide", a.sulfur[i], 50f, 125f, 350f), one("Carbon monoxide", a.carbon[i], 4000f, 10000f, 20000f)
    )
}

@Composable
private fun DustPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val d = m.dust ?: return
    Sheet(look, air(state), d.word.replaceFirstChar { it.uppercase() }, top, low, named = true) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 24.dp, top = 8.dp).height(150.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val three = h.moments.any { (it.dust?.ug ?: 0f) >= 100f }
            Column {
                Rolling({ state.flow { it.dust?.ug?.toInt()?.toFloat() ?: Float.NaN } }, h, (if (three) 104f else 132f).let { round(it, it * 0.94f, (-0.042f).em) }, look.ink, Modifier.goes(Part.NUMBER))
                Say(MUCH, words(17, 22, FontWeight.SemiBold), look.ink, Modifier.padding(start = 6.dp).goes(late = 1), lines = 1)
            }
            DustPicture(state, look, dustColor(d.level), Modifier.size(150.dp))
        }
        Scale(d, look, Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp).goes(late = 1))
        Goes(Modifier.padding(start = 24.dp, end = 30.dp, top = 20.dp), late = 1) { Tell(h.words.breathe(m.at), words(17, 24, FontWeight.SemiBold), look.ink) }
        Say("Through the hours", words(20, 24, FontWeight.SemiBold), look.ink, Modifier.padding(start = 24.dp, top = 30.dp, bottom = 12.dp).goes(late = 2))
        Goes(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(132.dp), late = 2) { AirHours(state, h, look, Modifier.fillMaxSize()) }
        Say("Also in the air", words(20, 24, FontWeight.SemiBold), look.ink, Modifier.padding(start = 24.dp, top = 30.dp, bottom = 12.dp).goes(late = 3))
        Goes(Modifier.padding(horizontal = 16.dp), late = 3) { AirParts(h, m, look) }
        Chapter("Whose grades", look, 4)
        Goes(Modifier.padding(horizontal = 16.dp), late = 4) { Grades(state, look) }
        Say(GRADES, words(15, 21), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 14.dp).goes(late = 4))
    }
}

/** Micrograms in a cubic meter of air. That's how much there is of all of it on this page. */
const val MUCH = "µg/m³"
const val GRADES = "Korea calls more than 35 bad, and the US more than 9 no longer good. All of it is in micrograms in a cubic meter of air ($MUCH), as Europe’s Copernicus service expects it."

/** The same air has another name somewhere else. */
@Composable
fun Grades(state: SkyState, look: Look) {
    val units by state.prefs.units.collectAsState()
    Pick(listOf("Korea", "United States"), if (units.grades == "US") 1 else 0, Corners(26.dp), look) { state.prefs.grades(if (it == 1) "US" else "KR") }
}

/** The color of one of the four steps. */
fun dustColor(level: Int) = steps[level.coerceIn(0, 3)]

/** The finest dust in each of the hours on the bar, in the color of its step. */
@Composable
fun AirHours(state: SkyState, h: Hours, look: Look, modifier: Modifier) = HourBars(state, h, remember(h) { h.moments.map { m -> m.dust?.let { it.ug to it.level } } }, 40f, look, modifier)

/** How much there is of something in each of the hours on the bar, in the color of its step. The hour that it's about stands out. [least] is what's as high as it gets when there's little of it. */
@Composable
private fun HourBars(state: SkyState, h: Hours, all: List<Pair<Float, Int>?>, least: Float, look: Look, modifier: Modifier) {
    val most = remember(all) { (all.maxOfOrNull { it?.first ?: 0f } ?: 0f).coerceAtLeast(least) }
    Box(modifier.fill({ look.card }, Corners(26.dp)).padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val foot = 20.dp.toPx()
            val step = size.width / all.size
            val w = step * 0.62f
            all.forEachIndexed { i, d ->
                if (d == null) return@forEachIndexed
                val high = w + (size.height - foot - w) * (d.first / most).coerceIn(0f, 1f)
                val near = (1f - kotlin.math.abs(state.along.value - i)).coerceIn(0f, 1f)
                drawRoundRect(steps[d.second], Offset(i * step + (step - w) / 2, size.height - foot - high), Size(w, high), CornerRadius(w / 2), alpha = 0.46f + 0.54f * near)
            }
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in listOf(0, 6, 12, 18)) Say(h.moments.getOrNull(i)?.label.orEmpty(), words(12, 14, FontWeight.SemiBold), look.ink, lines = 1)
        }
    }
}

// Pollen.

/** Every kind that's in the air, the one that bothers people the most first. */
fun pollens(h: Hours, at: Long): List<Stuff> = h.details.pollen(at).map { (n, v, l) -> Stuff(n, "${v.roundToInt()}", ((l + 0.5f) / 4f).coerceIn(0.03f, 1f), l) }

/** The one there's the most of, through the hours. */
@Composable
fun PollenHours(state: SkyState, h: Hours, name: String, look: Look, modifier: Modifier) =
    HourBars(state, h, remember(h, name) { h.moments.map { m -> h.details.pollen(m.at).firstOrNull { it.first == name }?.let { it.second to it.third } } }, 10f, look, modifier)

fun pollenMore(h: Hours, at: Long): String = h.details.pollen(at).firstOrNull()?.let { (n, v, l) -> "${if (l == 0) "There’s only a little" else "It’s mostly"} ${n.lowercase()}, with ${v.roundToInt()} grains in a cubic meter of air." }.orEmpty()

const val GRAINS = "Grains in a cubic meter of air, as Europe’s Copernicus service expects them. Grass bothers people from about 25 on, birch from 100."

@Composable
private fun PollenPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val first = h.details.pollen(m.at).firstOrNull()
    Sheet(look, "Pollen", first?.let { h.details.pollenWord(it.third) } ?: "None", top, low, named = true) {
        if (first == null) return@Sheet
        Goes(Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp), late = 1) { Tell(pollenMore(h, m.at), words(17, 24), look.ink) }
        Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).fillMaxWidth().height(132.dp), late = 1) { PollenHours(state, h, first.first, look, Modifier.fillMaxSize()) }
        Chapter("What’s in the air", look, 2)
        Goes(Modifier.padding(horizontal = 16.dp), late = 2) { Stuffs(pollens(h, m.at), look) }
        Say(GRAINS, words(15, 21), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 14.dp).goes(late = 3))
    }
}

/** What else is in the air, each on a scale of its own. */
@Composable
fun AirParts(h: Hours, m: Moment, look: Look, modifier: Modifier = Modifier, tall: Dp = 56.dp) = Stuffs(parts(h, m.at), look, modifier, tall)

@Composable
fun Stuffs(all: List<Stuff>, look: Look, modifier: Modifier = Modifier, tall: Dp = 56.dp) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        all.forEachIndexed { i, p ->
            val way by animateFloatAsState(p.along, spring(0.7f, 200f), label = "part")
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.fill({ look.card }, stacked(i, all.size, 26.dp)).height(tall).padding(horizontal = 20.dp), verticalArrangement = Arrangement.Center) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Say(p.name, words(16, 21, FontWeight.SemiBold), look.ink, lines = 1)
                    Tell(p.much, words(16, 21, FontWeight.SemiBold), look.ink, lines = 1)
                }
                Canvas(Modifier.padding(top = 6.dp).fillMaxWidth().height(7.dp)) {
                    drawRoundRect(look.ink, cornerRadius = CornerRadius(size.height / 2), alpha = 0.13f)
                    drawRoundRect(steps[p.level], size = Size(size.height + (size.width - size.height) * way, size.height), cornerRadius = CornerRadius(size.height / 2))
                }
            }
        }
    }
}

@Composable
fun Scale(d: Dust, look: Look, modifier: Modifier) {
    val at by animateFloatAsState(d.along, spring(0.55f, 220f), label = "dust")
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(46.dp)) {
        val all = constraints.maxWidth.toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val gap = 4.dp.toPx()
            val k = (size.width - 3 * gap) / parts.sum()
            val t = 10.dp.toPx()
            val b = 26.dp.toPx()
            var x = 0f
            val path = Path()
            for (i in 0..3) {
                val w = parts[i] * k
                path.rewind()
                path.addRoundRect(RoundRect(x, t, x + w, t + b, CornerRadius(if (i == 0) b / 2 else 5.dp.toPx()), CornerRadius(if (i == 3) b / 2 else 5.dp.toPx()), CornerRadius(if (i == 3) b / 2 else 5.dp.toPx()), CornerRadius(if (i == 0) b / 2 else 5.dp.toPx())))
                drawPath(path, steps[i])
                x += w + gap
            }
        }
        Box(Modifier.size(46.dp).graphicsLayer {
            val gap = 4.dp.toPx()
            val k = (all - 3 * gap) / parts.sum()
            val i = at.toInt().coerceIn(0, 3)
            val r = size.width / 2
            translationX = ((0 until i).sumOf { (parts[it] * k + gap).toDouble() }.toFloat() + (at - i) * parts[i] * k).coerceIn(r * 0.7f, all - r * 0.7f) - r
        }.cookie({ if (look.theme == com.glasssky.app.data.Theme.SEA) look.tint else look.ink }, { -90f + at * 40f }))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // What it's called, and from where on.
            for ((i, n) in listOf("Good", "Fair", "Bad", "Very bad").withIndex()) Column(Modifier.weight(parts[i]).let { m -> if (i < 3) m else m.layout { what, room ->
                // The last one's the narrowest. On a small phone its words begin a little earlier, so they fit.
                val it = what.measure(room.copy(minWidth = 0, maxWidth = androidx.compose.ui.unit.Constraints.Infinity))
                layout(room.maxWidth, it.height) { it.place(minOf(0, room.maxWidth - it.width), 0) }
            } }) {
                Say(n, words(14, 19, FontWeight.SemiBold), look.ink, lines = 1)
                Tell(if (i == 0) "up to ${d.steps[0].toInt()}" else if (i == 3) "over ${d.steps[2].toInt()}" else "to ${d.steps[i].toInt()}", words(13, 17), look.ink.copy(alpha = look.ink.alpha * 0.80f), lines = 1)
            }
        }
    }
}
