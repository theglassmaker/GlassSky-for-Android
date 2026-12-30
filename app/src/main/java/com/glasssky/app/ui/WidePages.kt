package com.glasssky.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.zIndex
import com.glasssky.app.data.Details.Kind
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onGloballyPositioned
import com.glasssky.app.data.Depth
import com.glasssky.app.data.Heat
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Speed
import com.glasssky.app.data.Updates
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/*
 * The pages as they are on a TV or a tablet that's lying down: what it says
 * on the left, what it's made of on the right, and the hours still under it.
 */

@Composable
fun WidePage(state: SkyState, page: Page, look: Look, steer: Steer, tv: Boolean, pad: Boolean, pads: Pads, roll: (Int) -> Boolean, typing: (Boolean) -> Unit, keys: () -> Unit) {
    if (page == Page.PLACES) return WidePlaces(state, look, steer, tv, pads, typing, keys)
    val m = state.moment ?: return
    val h = state.hours ?: return
    when (page) {
        Page.DAY -> WideDay(state, h, m, look, steer, tv, pads, roll)
        Page.WARMTH -> WideStage(
            look, if (m.label == "Now") "Right now, ${m.temp}" else "${m.label}, ${m.temp}", "Feels like ${h.units.degrees(m.hour.feels)}", h.details.feelsMore(m.at), pulls(h, m), tv, pad, pads,
            { foot, side, high -> WarmHills(state, look, foot, side, high) }, named = false
        ) { _, room -> Wardrobe(h, m, look, room.padding(start = 20.dp, end = if (tv) 0.dp else 70.dp), 280.dp) }
        Page.PAST -> WidePast(state, h, m, look, tv, pad, pads)
        Page.WHO -> WideWho(state, h, m, look, tv, pads)
        Page.RIGHT -> WideRight(h, look, tv, pads)
        Page.GROUND -> WideGround(state, h, m, look, tv, pad, pads)
        Page.POLLEN -> WidePollen(state, h, m, look, tv, pads)
        Page.RAIN -> WideRain(state, h, m, look, tv, pads)
        Page.WIND -> WideWind(state, h, m, look, tv, pad, pads)
        Page.DUST -> WideDust(state, h, m, look, tv, pads)
        Page.SUN -> WideSun(state, h, m, look, tv, pad, pads)
        Page.MOON -> WideMoon(state, h, m, look, tv, pads)
        else -> WideCourse(state, h, kindOf(page), m, look, tv, pad, pads)
    }
}

/** What a page is about, small, and what it says, big. Both of them can come [from] the tile, where the big one is a [part] that [was] smaller. */
@Composable
private fun Heads(look: Look, small: String, big: String?, from: Boolean = false, head: Boolean = false, size: Float = 46f, part: Part? = if (head) Part.HEAD else null, was: Float = 24f) {
    if (from) Say(small, words(22, 28, FontWeight.SemiBold), look.ink, Modifier.goes(Part.LABEL, 14f / 22f), lines = 1) else Say(small, words(22, 28, FontWeight.SemiBold), look.ink, lines = 1)
    if (big != null) (if (from) Modifier.goes(part, was / size) else Modifier).let { m -> Box(m) { Tell(big, round(size, size * 1.17f, (-0.014f).em), look.ink, Modifier.padding(top = 4.dp).lower(8)) } }
}

/**
 * A page with a picture: what it says and the facts on the left, the picture on
 * the right, and the hours as low hills that the bar stands in.
 */
@Composable
private fun WideStage(look: Look, small: String, big: String, more: String, facts: List<Fact>, tv: Boolean, pad: Boolean, pads: Pads, hills: (@Composable (foot: Dp, side: Float, high: Dp) -> Unit)?, behind: @Composable (Scenery) -> Unit = {}, extra: (@Composable () -> Unit)? = null, named: Boolean = true, picture: @Composable (Scenery, Modifier) -> Unit) {
    val on = remember { Scenery() }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { on.page = it }) {
        val high = if (hills == null) 0.dp else if (pad) 96.dp else 62.dp
        behind(on)
        if (hills != null) Goes(Modifier.fillMaxSize(), late = 1) { hills(pads.foot - 6.dp, pads.start.value + 47f, high) }
        Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end, top = pads.top, bottom = pads.foot + (if (hills == null) 0 else 12).dp + high)) {
            // A picture may go on behind this.
            Column(Modifier.zIndex(1f).width(room(tv, pad)).fillMaxHeight()) {
                if (named) Heads(look, small, big, true, size = 42f) else Goes { Column { Heads(look, small, big, size = 42f) } }
                if (more.isNotEmpty()) Goes(Modifier.padding(top = 8.dp), late = 1) { Tell(more, words(19, 27), look.ink) }
                Spacer(Modifier.fillMaxWidth().height(4.dp).onGloballyPositioned { on.words = on.place(it).top })
                Spacer(Modifier.weight(1f))
                if (extra != null) Goes(Modifier.fillMaxWidth(), late = 2) { extra() }
                if (facts.isNotEmpty()) Goes(Modifier.fillMaxWidth().onGloballyPositioned { on.facts = on.place(it).top }, late = 2) { Trio(facts, look, tall = 72.dp) }
            }
            picture(on, Modifier.weight(1f).fillMaxHeight().padding(start = 24.dp))
        }
    }
}

/** Moves a list so that what the remote went to can be seen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.found(steer: Steer, key: Any, grow: Float = 0.035f, side: ((Int) -> Boolean)? = null, ok: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val view = remember { BringIntoViewRequester() }
    val more = 26f
    return this.bringIntoViewRequester(view).steer(steer, key, grow, side, { r -> scope.launch { view.bringIntoView(Rect(0f, -more, r.width, r.height + more)) } }, ok)
}

@Composable
private fun WideDay(state: SkyState, h: Hours, m: Moment, look: Look, steer: Steer, tv: Boolean, pads: Pads, roll: (Int) -> Boolean) = Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end, top = pads.top)) {
    val days = h.report.days
    val now = days.indexOfFirst { it.date == state.day }.coerceAtLeast(0)
    LaunchedEffect(Unit) { if (steer.on == null) steer.on = "d$now" }
    Column(Modifier.weight(1.12f).padding(end = 48.dp, bottom = pads.foot)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Little(state, look, 30f, Modifier.padding(end = 12.dp))
            Say(title(state, h), words(22, 28, FontWeight.SemiBold), look.ink, Modifier.goes(late = 4), lines = 1)
        }
        Goes(late = 2) { Story(state, h, m, look, 30f, Modifier.padding(top = 10.dp)) }
    }
    val least = days.minOf { it.low }
    val most = days.maxOf { it.high }
    val far = rememberScrollState()
    Column(Modifier.weight(1f).padding(top = if (tv) 0.dp else 66.dp).goes(late = 1)) {
        // It ends above the bar, and fades out there.
        Column(Modifier.fillMaxHeight().padding(bottom = pads.foot - 8.dp).bleed(12.dp).fades(far).verticalScroll(far).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((i, d) in days.withIndex()) {
                val lit by steer.glow("d$i")
                DayRow(state, d, i, days.size, least, most, look.lifted(lit), 42.dp, Modifier.found(steer, "d$i", 0.03f, roll) { state.show(d.date) })
            }
            Spacer(Modifier.height(26.dp))
        }
    }
}

/** What's going out of a list at its ends does so softly. */
private fun Modifier.fades(far: ScrollState): Modifier = this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val h = 22.dp.toPx()
    val top = (far.value / h).coerceIn(0f, 1f)
    val low = ((far.maxValue - far.value) / h).coerceIn(0f, 1f)
    fun at(a: Float) = Color.Black.copy(alpha = a)
    drawRect(Brush.verticalGradient(0f to at(1f - top), h / size.height to at(1f), 1f - h / size.height to at(1f), 1f to at(1f - low)), blendMode = BlendMode.DstIn)
}

@Composable
private fun WideWho(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pads: Pads) = Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end, top = pads.top, bottom = pads.foot)) {
    val nine = rememberNine(h)
    Column(Modifier.weight(1f).fillMaxHeight().padding(end = 32.dp)) {
        Heads(look, "${number(nine.models.size)} weather services", m.agree, true, true, if (tv) 38f else 42f, was = 15f)
        Goes(Modifier.padding(top = 8.dp), late = 1) { Tell(remember(nine) { "${whose(h)} ${nine.differs(h.words, h.from, h.now)}" }, if (tv) words(17, 23) else words(18, 25), look.ink) }
        Spacer(Modifier.weight(1f))
        Goes(Modifier.fillMaxWidth(), late = 2) { Ribbon(state, h, nine, look, tall = if (tv) 58.dp else 130.dp) }
    }
    BoxWithConstraints(Modifier.weight(1.1f).fillMaxHeight().padding(end = if (tv) 0.dp else 76.dp)) {
        // As high as there's room for, with what they've been like under it.
        val each = ((maxHeight - 134.dp) / nine.order.size).coerceIn(20.dp, 40.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Goes(Modifier.fillMaxWidth(), late = 1) { Strips(state, h, nine, look, tall = each, names = 156.dp, size = 16) }
            Goes(Modifier.fillMaxWidth(), late = 3) { Say(SIGNS + (if (h.skill() != null) " $FIRST" else ""), words(15, 20), look.ink, Modifier.padding(horizontal = 18.dp), lines = 4) }
        }
    }
}

/** The days they had right on the left, and each of them by itself on the right. */
@Composable
private fun WideRight(h: Hours, look: Look, tv: Boolean, pads: Pads) = Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end, top = pads.top, bottom = pads.foot)) {
    val s = h.skill()
    Column(Modifier.weight(1f).fillMaxHeight().padding(end = 32.dp)) {
        Heads(look, RIGHT, s?.let { kept(it) } ?: "Nobody knows yet", true, true, 42f)
        Goes(Modifier.padding(top = 8.dp), late = 1) { Say(if (s == null) stood(h) else together(h), words(18, 25), look.ink) }
        if (s != null) {
            Spacer(Modifier.weight(1f))
            Goes(Modifier.fillMaxWidth(), late = 2) { Calendar(h, look, rows = if (tv) 3 else 4, touch = !tv) }
        }
    }
    if (s != null) BoxWithConstraints(Modifier.weight(1.1f).fillMaxHeight().padding(end = beside(tv))) {
        // As high as there's room for, with what else there is to say under it.
        val n = (h.report.record?.models?.size ?: 9)
        val each = ((maxHeight - 98.dp - 5.dp * n) / (n + 1.4f)).coerceIn(18.dp, 42.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Goes(Modifier.fillMaxWidth(), late = 2) { Standings(h, look, tall = each, first = each * 1.4f) }
            Goes(Modifier.fillMaxWidth(), late = 3) { Say("That’s on how many days each one got the rain wrong. Whoever’s been right counts for more. ${closest(h)}", words(15, 20), look.ink, Modifier.padding(horizontal = 18.dp), lines = 4) }
        }
    }
}

/** A day next to the one before it: the hills go from one side to the other, and what there is to say is over them. */
@Composable
private fun WidePast(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pad: Boolean, pads: Pads) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val big = h.details.past(m.at)?.first ?: return@BoxWithConstraints
    val ridge = constraints.maxHeight * (if (pad) 0.50f else 0.56f)
    Landscape(state, h, look, pads.foot - 20.dp, pads.start.value + 47f) { ridge }
    Column(Modifier.padding(start = pads.start, top = pads.top).width(room(tv, pad))) {
        Heads(look, h.details.than(m.at), big, true, part = Part.NUMBER, was = if (big.length > 8) 21.5f else 25f)
        Goes(Modifier.padding(top = 8.dp), late = 1) { Tell(pastMore(h, m.at), words(19, 27), look.ink) }
    }
    Goes(Modifier.align(Alignment.TopEnd).padding(top = pads.top + 4.dp, end = pads.end + beside(tv)).width(392.dp), late = 2) { Boths(both(h, m.at, state.time), look, tall = 88.dp) }
}

/** The snow goes from one side to the other as well, and the stick stands in it. */
@Composable
private fun WideGround(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pad: Boolean, pads: Pads) = Box(Modifier.fillMaxSize()) {
    val (big, more) = h.details.snow(m.at)
    val top = with(androidx.compose.ui.platform.LocalDensity.current) { (pads.top + 100.dp).toPx() }
    Snowed(state, h, look, pads.foot - 20.dp, pads.start + 4.dp) { top }
    Column(Modifier.padding(start = pads.start, top = pads.top).width(room(tv, pad))) {
        Heads(look, GROUND, big, true)
        Goes(Modifier.padding(top = 8.dp), late = 1) { Tell(more, words(19, 27), look.ink) }
    }
    Goes(Modifier.align(Alignment.TopEnd).padding(top = pads.top + 4.dp, end = pads.end + beside(tv)).width(392.dp), late = 2) { Trio(snowFacts(h, m), look, tall = 72.dp) }
}

@Composable
private fun WidePollen(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pads: Pads) = Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end + beside(tv), top = pads.top, bottom = pads.foot)) {
    val first = h.details.pollen(m.at).firstOrNull()
    Column(Modifier.weight(1.06f).padding(end = 40.dp)) {
        Heads(look, "Pollen", first?.let { h.details.pollenWord(it.third) } ?: "None", true)
        if (first != null) {
            Goes(Modifier.padding(top = 8.dp, bottom = 18.dp), late = 1) { Tell(pollenMore(h, m.at), words(19, 27), look.ink) }
            Goes(Modifier.fillMaxWidth().weight(1f), late = 2) { PollenHours(state, h, first.first, look, Modifier.fillMaxSize()) }
        }
    }
    Column(Modifier.weight(1f).fillMaxHeight().goes(late = 2)) {
        if (first != null) {
            Stuffs(pollens(h, m.at), look, tall = if (tv) 43.dp else 50.dp)
            Say(GRAINS, words(15, 21), look.ink, Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp))
        }
    }
}

@Composable
private fun WideRain(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pads: Pads) {
    var failed by remember { mutableStateOf(false) }
    val behind = rememberBehind()
    BoxWithConstraints(Modifier.fillMaxSize().goes()) {
        val wide = 404f
        val tall = 218f
        val eye = rememberEye(state, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), 0.44f, 0.68f)
        // The words on the left, and the cross.
        val covered = listOfNotNull(Rect(0f, 0f, pads.start.value + wide, pads.top.value + tall), if (tv) null else Rect((maxWidth - pads.end).value - 60f, 0f, maxWidth.value, pads.top.value + 60f))
        if (eye != null) {
            Box(Modifier.fillMaxSize().behind(behind)) { RainMap(state, look, eye, Modifier.fillMaxSize(), !tv, covered) { failed = it } }
            Credit(look, Modifier.align(Alignment.BottomEnd).padding(end = pads.end + 4.dp, bottom = pads.foot + 4.dp))
            if (!tv) Row(Modifier.align(Alignment.BottomEnd).padding(end = pads.end, bottom = pads.foot + 26.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Exactly(state, look, behind, high = 54.dp)
                Near(look, behind, eye, high = 54.dp)
            }
        }
        Box(Modifier.padding(start = pads.start - 8.dp, top = pads.top - 2.dp).size(wide.dp, tall.dp)) {
            // The map only moves when somebody moves it, so a TV can do real glass here.
            Box(Modifier.fillMaxSize().glass(behind, { Made(look.pane, look.ink, look.dark) }, 38.dp, 7.dp))
            Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 18.dp)) {
                Heads(look, if (m.hour.snow && (m.hour.wet || h.report.next(m.at, 12)?.snow == true)) "Snow" else "Rain", h.words.over(m.at))
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.padding(end = 18.dp)) {
                        Say(if (failed) "The rain on the map is late" else "Forecast, next 12 hours", words(15, 20), look.ink)
                        Say(m.rain, words(20, 26, FontWeight.SemiBold), look.ink, lines = 1)
                    }
                    Bars(m.bars, look.bar, Modifier.weight(1f).height(60.dp))
                }
            }
        }
    }
}

/** Where the cookie that closes a page leaves room for what's beside it. A TV has none. */
private fun beside(tv: Boolean) = if (tv) 0.dp else 76.dp

/** How wide the words on the left can be before they get to the facts on the right. */
private fun room(tv: Boolean, pad: Boolean) = if (tv || pad) 430.dp else 372.dp

@Composable
private fun WideWind(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pad: Boolean, pads: Pads) =
    WideStage(look, "Wind", h.words.from(m.hour), h.words.gust(m.at), windFacts(h, m).drop(1), tv, pad, pads, { foot, side, high -> WindHills(state, h, look, foot, side, high) }, { WindBack(state, m, look, it) }) { on, room -> WindPicture(state, h, m, look, on, room, 400.dp) }

@Composable
private fun WideCourse(state: SkyState, h: Hours, k: Kind, m: Moment, look: Look, tv: Boolean, pad: Boolean, pads: Pads) = WideStage(
    look, k.title, h.details.head(k, m.at), courseMore(state, h, k, m), if (k == Kind.UV) emptyList() else threeFacts(h, k, m), tv, pad, pads,
    if (k == Kind.SIGHT) null else { foot, side, high -> CourseHills(state, h, k, look, foot, side, high) },
    {}, if (k == Kind.UV) ({ SkinRow(h, m, look, dot = 32.dp) }) else null
) { on, room ->
    if (k == Kind.CLOUDS) Column(room.padding(end = beside(tv))) {
        Box(Modifier.padding(start = 21.dp).goes(Part.NUMBER)) { CourseLabel(state, h, k, look, 54f) }
        CoursePicture(state, h, k, m, look, on, pads.foot, Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp))
    } else CoursePicture(state, h, k, m, look, on, if (k == Kind.SIGHT) pads.foot else 0.dp, room.padding(end = beside(tv)))
}

@Composable
private fun WideSun(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pad: Boolean, pads: Pads) = Box(Modifier.fillMaxSize()) {
    SunWay(state, h, look, Modifier.fillMaxSize(), if (pad) 0.70f else 0.66f, if (pad) 0.34f else 0.405f, 54.dp, true)
    val (head, note) = h.details.sun(m.at)
    Column(Modifier.padding(start = pads.start, top = pads.top).width(room(tv, pad))) {
        Heads(look, "Sun", head, true, true)
        Goes(Modifier.padding(top = 8.dp), late = 1) { Tell(note, words(20, 28), look.ink) }
    }
    Goes(Modifier.align(Alignment.TopEnd).padding(top = pads.top + 4.dp, end = pads.end + beside(tv)).width(392.dp), late = 1) { Facts(sunFacts(h, m), look) }
}

@Composable
private fun WideMoon(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pads: Pads) = Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end + beside(tv), top = pads.top, bottom = pads.foot), verticalAlignment = Alignment.CenterVertically) {
    val nights = rememberNights()
    val n = nights.days
    val at = m.at + n * 86400L
    Box(Modifier.width(380.dp), contentAlignment = Alignment.Center) { MoonPicture(state, h, m, look, nights, Modifier.size(320.dp)) }
    Column(Modifier.weight(1f).padding(start = 30.dp)) {
        Heads(look, if (n == 0) "Moon" else h.report.local(at).let { "${it.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.US)} ${it.dayOfMonth}" }, com.glasssky.app.data.Moon.name(if (n == 0) m.scene.moon.ahead.toDouble() else com.glasssky.app.data.Moon.ahead(at)), true, true)
        Goes(Modifier.padding(top = 18.dp), late = 1) { Moons(h, m, look) }
        Goes(Modifier.padding(top = 6.dp), late = 2) { Facts(moonFacts(h, m), look, tall = 46.dp) }
    }
}

@Composable
private fun WideDust(state: SkyState, h: Hours, m: Moment, look: Look, tv: Boolean, pads: Pads) = Row(Modifier.fillMaxSize().padding(start = pads.start, end = pads.end + beside(tv), top = pads.top, bottom = pads.foot)) {
    val d = m.dust ?: return@Row
    Column(Modifier.weight(1.06f).padding(end = 40.dp)) {
        Heads(look, air(state), d.word.replaceFirstChar { it.uppercase() }, true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            Column {
                Rolling({ state.flow { it.dust?.ug?.toInt()?.toFloat() ?: Float.NaN } }, h, round(98f, 92f, (-0.042f).em), look.ink, Modifier.goes(Part.NUMBER))
                Say(MUCH, words(15, 19, FontWeight.SemiBold), look.ink, Modifier.padding(start = 4.dp).goes(late = 1), lines = 1)
            }
            DustPicture(state, look, dustColor(d.level), Modifier.size(112.dp))
            Goes(Modifier.weight(1f), late = 1) { Tell(h.words.breathe(m.at), words(17, 24), look.ink) }
        }
        Scale(d, look, Modifier.padding(top = 6.dp).goes(late = 1))
        Goes(Modifier.padding(top = 10.dp).fillMaxWidth().weight(1f), late = 2) { AirHours(state, h, look, Modifier.fillMaxSize()) }
    }
    val far = rememberScrollState()
    Column(Modifier.weight(1f).fillMaxHeight().goes(late = 2).fades(far).verticalScroll(far)) {
        AirParts(h, m, look, tall = 52.dp)
        // A remote has nothing to choose with here. On a TV it's in the settings.
        if (!tv) {
            Say("Whose grades", words(18, 23, FontWeight.SemiBold), look.ink, Modifier.padding(start = 14.dp, top = 18.dp, bottom = 10.dp))
            Grades(state, look)
        }
        Say(GRADES, words(15, 21), look.ink, Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 20.dp))
    }
}

@Composable
private fun WidePlaces(state: SkyState, look: Look, steer: Steer, tv: Boolean, pads: Pads, typing: (Boolean) -> Unit, keys: () -> Unit) = Row(Modifier.fillMaxSize().goes().padding(start = pads.start, end = pads.end, top = pads.top)) {
    val search = rememberSearch(state)
    var edit by remember { mutableStateOf(false) }
    val places by state.prefs.places.collectAsState()
    val find = finder(state)
    val focus = LocalFocusManager.current
    val board = LocalSoftwareKeyboardController.current
    val field = remember { FocusRequester() }
    Others(state, places)
    LaunchedEffect(Unit) { if (steer.on == null) steer.on = places.indexOfFirst { it.id == state.place?.id }.let { if (it < 0) "find" else "p$it" } }
    // The search can't be told from the rest of the page by a key any more once it's gone.
    val list = search.found
    Column(Modifier.weight(1f).padding(end = 44.dp)) {
        Say("Your places", words(22, 28, FontWeight.SemiBold), look.ink, Modifier.padding(bottom = 14.dp), lines = 1)
        val far = rememberScrollState()
        Column(Modifier.fillMaxHeight().imePadding().bleed(14.dp).fades(far).verticalScroll(far).padding(horizontal = 14.dp)) {
            val lit by steer.glow("find")
            Finder(
                search, look.copy(card = lerp(look.card, look.step, lit)), Modifier.found(steer, "find", 0.02f) { runCatching { field.requestFocus() }; board?.show() },
                Modifier.focusRequester(field).onFocusChanged { typing(it.isFocused) }
            ) {
                board?.hide()
                focus.clearFocus()
                keys()
                if (search.found?.isNotEmpty() == true) steer.on = "f0"
            }
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (list != null) {
                    list.forEachIndexed { i, p ->
                        val on by steer.glow("f$i")
                        fun go() { focus.clearFocus(); state.add(p) }
                        key(p.id) { Found(p, i, list.size, look.lifted(on), Modifier.found(steer, "f$i") { go() }) { go() } }
                    }
                    if (list.isEmpty()) Nothing(search, look, Modifier.padding(horizontal = 8.dp))
                } else {
                    PlaceList(places) { p, i, n ->
                        val on by steer.glow("p$i")
                        // They're pictures, so instead of a color the others step back.
                        PlaceCard(state, p, i, n, edit, look, 108.dp, Modifier.found(steer, "p$i", 0.05f) { if (edit) state.remove(p) else state.choose(p) }) { if (steer.shown) 0.4f * (1f - on.coerceIn(0f, 1f)) else 0f }
                    }
                }
            }
            if (list == null) Row(Modifier.padding(top = 14.dp, bottom = 40.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (places.none { it.here }) {
                    val on by steer.glow("here")
                    Box(Modifier.found(steer, "here", 0.06f) { find() }) { Pill(if (state.finding) "Looking around" else "Where I am", look.lifted(on)) { find() } }
                }
                if (places.size > 1) {
                    val on by steer.glow("edit")
                    Box(Modifier.found(steer, "edit", 0.06f) { edit = !edit }) { Pill(if (edit) "Done" else "Edit", look.lifted(on)) { edit = !edit } }
                }
            }
        }
    }
    val far = rememberScrollState()
    Column(Modifier.weight(1f).fillMaxHeight().padding(end = if (tv) 0.dp else 60.dp).bleed(14.dp).fades(far).verticalScroll(far).padding(horizontal = 14.dp)) {
        if (!tv) Choices(state, look, 4.dp) else WideChoices(state, look, steer)
        Spacer(Modifier.height(40.dp))
    }
}

/** A small window that a remote can go to: then there's something behind it. */
@Composable
private fun Framed(steer: Steer, key: String, look: Look, on: () -> Unit, content: @Composable () -> Unit) {
    val lit by steer.glow(key)
    Box(Modifier.found(steer, key, 0.03f) { on() }.drawBehind {
        val o = 5.dp.toPx()
        if (lit > 0.01f) drawRoundRect(look.step, Offset(-o, -o), Size(size.width + 2 * o, size.height + 2 * o), CornerRadius(28.dp.toPx()), alpha = lit.coerceIn(0f, 1f))
    }) { content() }
}

/** What there is to set on a TV: how it looks, how to count, and where it all comes from. */
@Composable
private fun WideChoices(state: SkyState, look: Look, steer: Steer) {
    val units by state.prefs.units.collectAsState()
    val context = LocalContext.current
    Say("Theme", words(22, 28, FontWeight.SemiBold), look.ink, Modifier.padding(bottom = 14.dp))
    Looks(state, look, 132.dp, 0.dp) { key, on, content -> Framed(steer, key, look, on, content) }
    Cards(state, look, 104.dp, 0.dp) { key, on, content -> Framed(steer, key, look, on, content) }
    Say("Weather", words(22, 28, FontWeight.SemiBold), look.ink, Modifier.padding(top = 28.dp, bottom = 14.dp))
    Kinds(state, look, 104.dp, 0.dp) { key, on, content -> Framed(steer, key, look, on, content) }
    val sights by state.prefs.sights.collectAsState()
    val lit by steer.glow("sights")
    Box(Modifier.padding(top = 12.dp).found(steer, "sights", 0.03f) { state.prefs.setSights(!sights) }) { Switch("Landmarks", "They come out when the TV’s left alone", sights, Corners(28.dp), look.copy(card = lerp(look.card, look.step, lit))) { state.prefs.setSights(it) } }
    Say("Units", words(22, 28, FontWeight.SemiBold), look.ink, Modifier.padding(top = 28.dp, bottom = 14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val rows = listOf<Triple<List<String>, Int, (Int) -> Unit>>(
            Triple(listOf("°C", "°F"), if (units.heat == Heat.C) 0 else 1) { state.prefs.set(Heat.entries[it]) },
            Triple(Speed.entries.map { it.sign }, units.speed.ordinal) { state.prefs.set(Speed.entries[it]) },
            Triple(listOf("mm", "inches"), units.depth.ordinal) { state.prefs.set(Depth.entries[it]) },
            Triple(listOf("Dust graded as in Korea", "As in the US"), if (units.grades == "US") 1 else 0) { state.prefs.grades(if (it == 1) "US" else "KR") }
        )
        for ((i, row) in rows.withIndex()) {
            val (all, at, set) = row
            val on by steer.glow("u$i")
            // Left of the first one is where the places are.
            Box(Modifier.found(steer, "u$i", side = { d -> (at + d in all.indices).also { if (it) set(at + d) } || d > 0 }) { set((at + 1) % all.size) }) { Pick(all, at, stacked(i, rows.size), look.copy(card = lerp(look.card, look.step, on)), set) }
        }
    }
    Say("Where it comes from", words(22, 28, FontWeight.SemiBold), look.ink, Modifier.padding(top = 30.dp, bottom = 14.dp))
    val text = listOf(
        "Forecasts" to "The weather services of ${state.state.report?.said?.models?.map { it.who.substringBefore(',') }?.distinct()?.joinToString(", ") ?: "nine countries"}, passed on by Open-Meteo.com (CC BY 4.0).",
        "Right now" to "Airport weather stations, from the US National Weather Service. Older readings come from Iowa State University.",
        "Air" to "The Copernicus Atmosphere Monitoring Service of the European Union.",
        "Maps, type and glass" to MADE
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for ((i, t) in text.withIndex()) {
            val on by steer.glow("t$i")
            // Nothing happens here, but a remote has to be able to get to the end of the page.
            Box(Modifier.found(steer, "t$i", 0f) {}) { Text2(t.first, t.second, stacked(i, text.size), look.copy(card = lerp(look.card, look.step, on))) }
        }
    }
    Say("Updates", words(22, 28, FontWeight.SemiBold), look.ink, Modifier.padding(top = 30.dp, bottom = 14.dp))
    val s by Updates.state.collectAsState()
    val on by steer.glow("version")
    // On a TV the new one is right here, because nobody scrolls up again for it.
    if (Updates.release(s) != null) Box(Modifier.found(steer, "version", 0f) { if (s is Updates.State.Asking) Updates.allow(context) else Updates.install(context) }) { News(look.copy(step = lerp(look.card, look.step, on))) }
    else Box(Modifier.found(steer, "version", 0f) { Updates.look(context, true) }) { Version(look.copy(card = lerp(look.card, look.step, on)), stacked(0, 2)) }
    val twice by steer.glow("again")
    Box(Modifier.padding(top = 5.dp).found(steer, "again", 0f) { state.greet() }) { Again(state, look.copy(card = lerp(look.card, look.step, twice)), stacked(1, 2)) }
    Say("By The Glass Maker. No\u00A0account, no\u00A0ads, and nobody’s watching.", words(16, 23), look.ink, Modifier.padding(start = 8.dp, end = 8.dp, top = 20.dp))
}
