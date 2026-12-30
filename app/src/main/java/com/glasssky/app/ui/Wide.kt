package com.glasssky.app.ui

import android.view.KeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Moment
import com.glasssky.app.sky.Sky
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

/** What a remote can go to besides the tiles. */
private enum class Key { BAR, PLACES, NOW }

/** How tall the bar is here, and where its first hour is. */
const val WIDE_BAR = 92
private const val WIDE_END = 47f

/** After how many milliseconds without a key a TV goes quiet. */
var alone = 75_000L

/** Two hours between two stops. A tablet has all of them. */
private const val PACE = 2f

/** How wide the words are on a tablet that's lying down. The tiles have the rest. */
private val ASIDE = 362.dp

/** How far everything is from the edges. A TV may cut off a little there. */
class Pads(val start: Dp, val top: Dp, val end: Dp, val bottom: Dp) {
    /** Where the bar begins, and a little more. */
    val foot: Dp get() = bottom + WIDE_BAR.dp + 20.dp
}

/**
 * The window on a TV, and on a tablet that's lying down: the words on the
 * left, the tiles on the right, and the hours along the whole of its foot.
 * With a remote, left and right go through the day from the start, up goes to
 * everything else, and OK opens what it's on. On a tablet ([pad]) the words
 * stay where they are, and all of the tiles go by next to them.
 */
@Composable
fun WideScreen(state: SkyState, tv: Boolean, pad: Boolean) {
    val look = rememberLook(state)
    // Not the one of what's drawing, which goes around in circles while a layer is recorded.
    val unit = LocalDensity.current.density
    val behind = if (tv) rememberBehind {
        // The window out of focus is a picture that's there anyway.
        state.pane.frame
        drawIntoCanvas {
            val c = it.nativeCanvas
            c.save()
            c.scale(unit, unit)
            state.pane.engine.through(c)
            c.restore()
        }
    } else rememberBehind()
    val spots = remember { Spots() }
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val main = remember { Steer(Key.BAR, tv) }
    val inside = remember(state.page) { Steer(null, tv, state.page == Page.PLACES) }
    // Everything that isn't on the first screen is further down.
    val far = rememberScrollState()
    val up by remember { derivedStateOf { far.value > 0 } }
    fun top() { main.on = Key.BAR; scope.launch { far.animateScrollTo(0, spring(0.9f, 260f)) } }
    val hi = state.greeting
    // Nothing's on the window before somebody has been shown in.
    val met = hi == null || hi.over
    val opening = rememberOpening(state, spots, tv && state.near > 0 || up && !pad) { if (up) top() else state.home() }
    // Somewhere else, or some other day: from the top again.
    if (pad) LaunchedEffect(state.place?.id, state.day) { if (far.value > 0) far.animateScrollTo(0, spring(0.9f, 260f)) }
    val shown = opening.shown
    val focus = LocalFocusManager.current
    val keys = remember { FocusRequester() }
    var typing by remember { mutableStateOf(false) }

    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val side = LocalLayoutDirection.current
    val pads = if (pad) Pads(
        (safe.calculateStartPadding(side) + 10.dp).coerceAtLeast(26.dp), (safe.calculateTopPadding() + 6.dp).coerceAtLeast(22.dp),
        (safe.calculateEndPadding(side) + 10.dp).coerceAtLeast(26.dp), barLow(safe.calculateBottomPadding())
    ) else Pads(
        (safe.calculateStartPadding(side) + 16.dp).coerceAtLeast(48.dp), (safe.calculateTopPadding() + 4.dp).coerceAtLeast(26.dp),
        (safe.calculateEndPadding(side) + 16.dp).coerceAtLeast(48.dp), (safe.calculateBottomPadding() + 6.dp).coerceAtLeast(28.dp)
    )

    // Left alone for a while, a TV is only a window.
    var tick by remember { mutableIntStateOf(0) }
    var still by remember { mutableStateOf(false) }
    LaunchedEffect(tick, state.page, state.place, state.greeting == null) {
        still = false
        if (tv && state.page == null && state.place != null && state.greeting == null) {
            delay(alone)
            far.scrollTo(0)
            main.on = Key.BAR
            state.home()
            still = true
        }
    }
    val rest = remember { Animatable(0f) }
    // Somewhere else is up: it starts with the hours again.
    LaunchedEffect(state.place?.id, met) { if (state.place != null && met) main.on = Key.BAR }
    LaunchedEffect(still) { rest.animateTo(if (still) 1f else 0f, spring(1f, if (still) 60f else 260f)) }
    // Then there's room for what stands outside. On a phone that's lying down there never is.
    if (pad) Clears(state) else LaunchedEffect(state.pane) { snapshotFlow { rest.value to state.pane.engine }.collect { (v, _) -> state.pane.stood(soft(0.25f, 1f, v)) } }

    LaunchedEffect(state) {
        var was = state.near
        snapshotFlow { state.near }.collect { n -> if (n != was) { was = n; state.nearer() } }
    }

    /** One hour on, from wherever it's headed already. */
    fun roll(by: Int): Boolean {
        val from = if (state.along.isRunning) state.along.targetValue.roundToInt() else state.near
        val to = (from + by).coerceIn(0, SPAN)
        if (to != from) {
            state.pane.quick = true
            scope.launch { state.rest(to); state.pane.quick = false }
        }
        return true
    }

    fun key(code: Int, down: Boolean, again: Boolean): Boolean {
        val (dx, dy) = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> -1 to 0
            KeyEvent.KEYCODE_DPAD_RIGHT -> 1 to 0
            KeyEvent.KEYCODE_DPAD_UP -> 0 to -1
            KeyEvent.KEYCODE_DPAD_DOWN -> 0 to 1
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> 0 to 0
            else -> return false
        }
        // While something's typed, only up and down lead out of it.
        if (typing && dy == 0) return false
        if (!down) return true
        tick++
        if (still) {
            still = false
            return true
        }
        val steer = if (state.page == null) main else inside
        val fresh = !steer.shown
        steer.shown = true
        if (typing) {
            focus.clearFocus()
            keys.requestFocus()
        }
        if (dx == 0 && dy == 0) {
            // Held down it still only counts once.
            if (again) return true
            // The first press only shows where it is, unless that's plain to see.
            if (fresh && state.page == null && main.on != Key.BAR) return true
            steer.ok()
            return true
        }
        if (dy > 0 && state.page == null && main.on == Key.BAR) {
            // Below the hours there's everything else.
            if (!up) spots.first?.let { k -> if (k in main) { main.on = k; scope.launch { far.animateScrollTo(spots.start, spring(0.9f, 220f)) } } }
            return true
        }
        if (steer.go(dx, dy)) return true
        // On a page with nothing to go to, left and right are the hours.
        if (dx != 0 && state.page != null && state.page != Page.PLACES) roll(dx)
        return true
    }

    LaunchedEffect(Unit) { runCatching { keys.requestFocus() } }

    Box(Modifier.fillMaxSize().background(look.ground).focusRequester(keys).onPreviewKeyEvent { key(it.nativeKeyEvent.keyCode, it.type == KeyEventType.KeyDown, it.nativeKeyEvent.repeatCount > 0) }.focusable()) {
        val m = state.moment
        Box(Modifier.fillMaxSize().behind(behind)) {
            Box(Modifier.fillMaxSize().window(state.pane).wipe(state.pane, { !tv && met && (moonAt(it, state, spots, haptics, unit) || pad && sightAt(it, state, haptics, unit)) }) { state.page == null }) { Box(Modifier.fillMaxSize().back(opening).onGloballyPositioned { spots.frame = it }) {
                if (met) { if (state.place == null) WideWelcome(state, look, main, pads)
                else if (m != null) Box(Modifier.fillMaxSize().comes(state)) {
                    WideName(state, look, tv, pads, if (pad) Modifier.width(ASIDE + pads.start - 64.dp) else Modifier.graphicsLayer { fade(1f - far.value / 90.dp.toPx()) })
                    val gone = (rest.value * 1.8f).coerceIn(0f, 1f)
                    if (gone < 1f) Box(Modifier.fillMaxSize().graphicsLayer { fade(1f - gone) }) { if (pad) PadWords(state, m, look, spots, main, far, pads) else WideWords(state, m, look, spots, main, far, tv, pads) }
                    if (rest.value > 0.02f) Still(state, m, look, behind, pads) { ((rest.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                } else Waiting(state, look, pads.top, pads.start) }
                hi?.let { Hello(state, it, look, pads.top, pads.bottom, main, pads.start) }
            } }
            shown?.let { p -> val own = look.paged(p); Grown(state, own, spots, opening) { WidePage(state, p, own, inside, tv, pad, pads, ::roll, { typing = it }) { runCatching { keys.requestFocus() } } } }
        }
        if (met && state.place != null || shown != null) {
            val quiet = { 1f - (rest.value * 1.8f).coerceIn(0f, 1f) }
            val dim = { opening.left * quiet() }
            val lit by main.glow(Key.PLACES)
            // How it is, small, on a piece of glass, while the rest of it is further up.
            fun pill() = ((far.value - 80 * unit) / (56 * unit)).coerceIn(0f, 1f)
            if (m != null && up && !pad) Box(Modifier.there { dim() > 0.004f }.padding(start = pads.start - 14.dp, top = pads.top).height(60.dp).graphicsLayer { fade(dim() * pill()); translationY = (1f - pill()) * -10.dp.toPx() }.press("${state.place?.full}, ${m.temp}, ${m.line}. Back up", 0.97f) { top() }) {
                Box(Modifier.matchParentSize().glass(behind, { look.floats() }, 30.dp))
                Row(Modifier.fillMaxHeight().padding(start = 22.dp, end = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Warm(state, look, 36f, look.on, comes = false)
                    Column {
                        Say(title(state.place), words(18, 22, FontWeight.SemiBold), look.on, lines = 1)
                        Tell(m.line, words(15, 19), look.on, lines = 1)
                    }
                }
            }
            fun open() { if (state.page == null) { spots.from = "places"; state.open(Page.PLACES) } }
            if (!tv) BackToNow(state, look, behind, if (pad) Modifier.padding(start = pads.start + ASIDE - 56.dp, top = pads.top) else Modifier.align(Alignment.TopEnd).padding(top = pads.top, end = pads.end), 56.dp) { dim() }
            // On a tablet it belongs to the words, and the tiles have all of the height. While a page is up it's where that ends.
            Key(
                state, look, behind, spots, opening, (if (pad) Modifier.padding(start = pads.start + ASIDE - 56.dp, top = pads.top) else Modifier.align(Alignment.TopEnd).padding(top = pads.top, end = pads.end)).pops(state)
                    .steer(main, Key.PLACES, 0.12f, seen = { if (up) scope.launch { far.animateScrollTo(0, spring(0.9f, 260f)) } }) { open() },
                56.dp, lit, shut = !tv && !pad, strength = quiet
            )
            if (pad) Told(state, look, behind) { opening.left }
            if (pad && shown != null) Key(state, look, behind, spots, opening, Modifier.align(Alignment.TopEnd).padding(top = pads.top, end = pads.end), 56.dp, own = false, strength = { soft(0.1f, 0.6f, opening.way.value) })
            if (met && state.hours != null) {
                val none = shown == Page.PLACES
                WideBar(
                    state, look, behind, main,
                    Modifier.align(Alignment.BottomCenter).padding(start = pads.start, end = pads.end, bottom = pads.bottom).fillMaxWidth().graphicsLayer {
                        val a = max(if (none) (opening.way.value * 1.5f).coerceIn(0f, 1f) else 0f, rest.value.coerceIn(0f, 1f)) + 1f - state.came.value
                        translationY = a * (WIDE_BAR + pads.bottom.value + 20).dp.toPx()
                    }, if (pad) 1f else PACE, ::roll
                )
            }
        }
    }
}

/** Where it is, and what time it is there. */
@Composable
private fun WideName(state: SkyState, look: Look, tv: Boolean, pads: Pads, modifier: Modifier) = Column(modifier.padding(start = pads.start, top = pads.top).height(56.dp), verticalArrangement = Arrangement.Center) {
    Name(state, look, 24)
    below(state, tv)?.let { Say(it, words(17, 22), look.ink, lines = 1) }
}

/** The tiles are a little larger here than on a phone: they're looked at from farther away. */
@Composable
private fun Larger(content: @Composable () -> Unit) = LocalDensity.current.let { d -> CompositionLocalProvider(LocalDensity provides Density(d.density * 1.14f, d.fontScale), content = content) }

/** The hour's own words on the left, the days and the rain on the right, and under all of that everything else. */
@Composable
private fun WideWords(state: SkyState, m: Moment, look: Look, spots: Spots, main: Steer, far: ScrollState, tv: Boolean, pads: Pads) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val scope = rememberCoroutineScope()
    val high = constraints.maxHeight
    val first = maxHeight - pads.foot - 6.dp
    val d = LocalDensity.current
    val topPx = with(d) { (pads.top + 72.dp).toPx() }
    val lowPx = high - with(d) { (pads.foot + 4.dp).toPx() }
    fun back(r: Rect) { scope.launch { far.animateScrollTo(0, spring(0.9f, 260f)) } }
    // What the remote goes to comes to where it can be seen.
    fun show(r: Rect) {
        val by = if (r.top < topPx) r.top - topPx else if (r.bottom > lowPx) r.bottom - lowPx else return
        scope.launch { far.animateScrollTo((far.value + by).roundToInt().coerceAtLeast(0), spring(0.9f, 260f)) }
    }
    Column(Modifier.fillMaxSize().fades(far, pads.top + 66.dp, pads.bottom + WIDE_BAR.dp).verticalScroll(far)) {
        Row(Modifier.height(first).padding(start = pads.start - 14.dp, end = pads.end), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.width(456.dp)) {
                Card(state, look, spots, "day", Corners(34.dp), Modifier, main, ::back, Page.DAY, "${m.temp}. ${m.line}. ${m.sub} Read about the whole day", true, 0.985f) { l ->
                    Column {
                        Box(Modifier.padding(start = 14.dp).on(Part.NUMBER)) { Warm(state, l, 162f, l.ink) }
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Tell(m.line, round(38f, 45f, (-0.012f).em), l.ink, Modifier.lower(6))
                            val own = state.story?.short?.takeIf { it.isNotEmpty() && m.label == "Now" }
                            Tell(own ?: m.sub, words(20, 28), l.ink, Modifier.padding(top = 5.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (m.agree.isNotEmpty()) Card(state, look, spots, "who", Corners(23.dp), Modifier.padding(start = 14.dp), main, ::back, Page.WHO, "${m.agree}. See what each of them says") { l -> Larger { Agree(m, l) } }
            }
            Column(Modifier.width(408.dp)) {
                if (!state.asked && !tv) {
                    AskAlerts(state, look)
                    Spacer(Modifier.height(10.dp))
                }
                Larger {
                    Column(verticalArrangement = Arrangement.spacedBy(between)) {
                        Days(state, look, Corners(30.dp, 30.dp, near, near), Modifier, main, ::back)
                        Card(state, look, spots, Block.RAIN, Corners(near, near, 30.dp, 30.dp), Modifier.fillMaxWidth().height(92.dp), main, ::back, says = "Rain, ${m.rain}. Open the map") { l -> RainTile(m, l) }
                    }
                }
            }
        }
        spots.first = Block.WIND
        spots.start = (with(d) { (first + 22.dp).toPx() } - topPx).roundToInt()
        Spacer(Modifier.height(22.dp))
        Larger { Grid(state, look, spots, 4, false, Modifier.padding(start = pads.start / 1.14f, end = pads.end / 1.14f), main, station = true, seen = ::show) }
        Spacer(Modifier.height(pads.foot + 20.dp))
    }
}

/** On a tablet that's lying down: the hour's own words on the left, where they stay, and next to them the ten days and everything else. */
@Composable
private fun PadWords(state: SkyState, m: Moment, look: Look, spots: Spots, main: Steer, far: ScrollState, pads: Pads) = Row(Modifier.fillMaxSize().padding(start = pads.start - 14.dp)) {
    val scope = rememberCoroutineScope()
    val d = LocalDensity.current
    var high by remember { mutableIntStateOf(0) }
    val topPx = with(d) { (pads.top + 16.dp).toPx() }
    val lowPx = with(d) { (pads.foot + 4.dp).toPx() }
    fun show(r: Rect) {
        val by = if (r.top < topPx) r.top - topPx else if (r.bottom > high - lowPx) r.bottom - (high - lowPx) else return
        scope.launch { far.animateScrollTo((far.value + by).roundToInt().coerceAtLeast(0), spring(0.9f, 260f)) }
    }
    // What stands outside has the rest of that side for itself, down to the hours.
    val floor = remember(state.pane, pads.start) { Floor(state.pane, { pads.start.value + ASIDE.value * 0.68f }, { 1.15f }) }
    Column(Modifier.width(ASIDE + 14.dp).padding(top = pads.top + 62.dp)) {
        Card(state, look, spots, "day", Corners(34.dp), Modifier.fillMaxWidth(), main, null, Page.DAY, "${m.temp}. ${m.line}. ${m.sub} Read about the whole day", true, 0.985f) { l ->
            Column {
                Box(Modifier.padding(start = 9.dp).on(Part.NUMBER)) { Warm(state, l, 172f, l.ink) }
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Tell(m.line, round(37f, 44f, (-0.012f).em), l.ink, Modifier.lower(6))
                    val own = state.story?.short?.takeIf { it.isNotEmpty() && m.label == "Now" }
                    Tell(own ?: m.sub, words(19, 26), l.ink, Modifier.padding(top = 5.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp).onGloballyPositioned { floor.words = y(it, spots) / d.density; floor.days = state.pane.tall - (pads.bottom.value + WIDE_BAR); floor.lay(d.density) })
        if (m.agree.isNotEmpty()) Card(state, look, spots, "who", Corners(20.dp), Modifier.padding(start = 14.dp).yields(state, spots), main, null, Page.WHO, "${m.agree}. See what each of them says") { l -> Agree(m, l) }
    }
    spots.first = null
    Column(Modifier.weight(1f).fillMaxHeight().onSizeChanged { high = it.height }.passes(far, pads.top, pads.bottom + WIDE_BAR.dp).verticalScroll(far).padding(start = 20.dp, end = pads.end, top = pads.top)) {
        if (!state.asked) {
            AskAlerts(state, look)
            Spacer(Modifier.height(10.dp))
        }
        Days(state, look, Corners(30.dp, 30.dp, near, near), Modifier, main, ::show, all = true)
        Spacer(Modifier.height(between))
        Grid(state, look, spots, 3, true, Modifier, main, first = false, station = true, seen = ::show)
        Spacer(Modifier.height(pads.foot + 8.dp))
    }
}

/** What goes up fades out on its way past the edge of the screen, and what's further down comes out from behind the hours. */
private fun Modifier.passes(far: ScrollState, top: Dp, foot: Dp): Modifier = this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val b = size.height - foot.toPx()
    val y = b - 24.dp.toPx()
    drawRect(Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = y, endY = b + 10.dp.toPx()), Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, size.height - y), blendMode = BlendMode.DstIn)
    if (far.value > 0) {
        val h = (top + 20.dp).toPx()
        val a = 1f - (far.value / 40.dp.toPx()).coerceIn(0f, 1f)
        drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = a), 0.42f to Color.Black.copy(alpha = a), 1f to Color.Black, endY = h), size = androidx.compose.ui.geometry.Size(size.width, h), blendMode = BlendMode.DstIn)
    }
}

/** What goes up fades out before it gets to the name, and what's further down only comes out from behind the hours, which end [foot] above the edge. */
private fun Modifier.fades(far: ScrollState, top: Dp, foot: Dp): Modifier = this.graphicsLayer { compositingStrategy = if (far.value > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto }.drawWithContent {
    val end = size.height - foot.toPx()
    if (far.value == 0) return@drawWithContent clipRect(bottom = end - 6.dp.toPx()) { this@drawWithContent.drawContent() }
    drawContent()
    val y = end - 22.dp.toPx()
    drawRect(Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = y, endY = end + 14.dp.toPx()), Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, size.height - y), blendMode = BlendMode.DstIn)
    run {
        val h = top.toPx()
        val a = 1f - (far.value / 60.dp.toPx()).coerceIn(0f, 1f)
        drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = a), 0.45f to Color.Black.copy(alpha = a), 1f to Color.Black, endY = h), size = androidx.compose.ui.geometry.Size(size.width, h), blendMode = BlendMode.DstIn)
    }
}

/** Nobody has touched anything for a while: how warm it is, what that means, and the next five days. */
@Composable
private fun Still(state: SkyState, m: Moment, look: Look, behind: Behind, pads: Pads, there: () -> Float) = Box(Modifier.fillMaxSize().graphicsLayer {
    fade(there())
    translationY = (1f - there()) * 14.dp.toPx()
}) {
    // It's written on the hills here, and those are dark when the sun is low.
    val dark = state.sky == Sky.DAWN || state.sky == Sky.DUSK
    val ink = if (dark) Color.White else look.ink
    if (dark) Box(Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(0.62f to look.tint.copy(alpha = 0f), 1f to look.tint.copy(alpha = 0.5f))) })
    // Whatever is said there ends before the days begin.
    Row(Modifier.align(Alignment.BottomStart).padding(start = pads.start - 5.dp, end = pads.end + 424.dp + 16.dp, bottom = pads.bottom).height(104.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Warm(state, look, 136f, ink)
        Column(Modifier.weight(1f)) {
            Say(m.line, round(31f, 37f, (-0.012f).em), ink)
            Say(m.sub.substringBefore(". ").trimEnd('.') + ".", words(18, 24), ink, Modifier.padding(top = 3.dp), lines = 2)
        }
    }
    val unit = LocalDensity.current.density
    LaunchedEffect(state.pane, state.pane.engine) { state.pane.stand(state.pane.wide * 0.70f, state.pane.tall - pads.bottom.value - 104f + 6f, 1.72f, unit) }
    val h = state.hours ?: return@Box
    Box(Modifier.align(Alignment.BottomEnd).padding(end = pads.end, bottom = pads.bottom).size(424.dp, 104.dp)) {
        Box(Modifier.fillMaxSize().glass(behind, { look.floats() }, 52.dp, strength = there))
        Row(Modifier.fillMaxSize().padding(horizontal = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            for (d in h.report.days.drop(1).take(5)) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Say(d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US), words(15, 18), look.on, lines = 1)
                Sign(Glyphs.of(d.glyph), look.on, 27.dp)
                Say(h.units.degrees(d.high), words(18, 21, FontWeight.SemiBold), look.on, Modifier.offset(x = 2.dp), lines = 1)
            }
        }
    }
}

/** The hours over all of the width, with how warm it gets under each. */
@Composable
private fun WideBar(state: SkyState, look: Look, behind: Behind, main: Steer, modifier: Modifier, pace: Float, roll: (Int) -> Boolean) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var held by remember { mutableStateOf(false) }
    val lit by main.glow(Key.BAR)
    val grow by animateFloatAsState(if (held) 1.08f else 1f, SkyState.bouncy, label = "held")
    val hours = state.hours
    val moment = state.moment
    BoxWithConstraints(
        modifier.height(WIDE_BAR.dp).semantics {
            contentDescription = "Time of day"
            stateDescription = moment?.let { "${it.label}, ${it.temp}, ${it.line}" }.orEmpty()
            progressBarRangeInfo = ProgressBarRangeInfo(state.near.toFloat(), 0f..SPAN.toFloat(), SPAN - 1)
            setProgress { v -> scope.launch { state.rest(v.roundToInt()) }; true }
        }.rolls(state, scope, haptics, WIDE_END, pace) { held = it }
    ) {
        val density = LocalDensity.current.density
        val wide = constraints.maxWidth - 2 * WIDE_END * density
        // A TV only knows what the window looks like out of focus, and not the map that's in front of it.
        val over = state.tv && state.page == Page.RAIN
        Box(Modifier.fillMaxSize().glass(behind, { look.floats(if (over) look.tint.copy(alpha = 0.93f) else look.tint) }, 46.dp))
        if (hours == null) return@BoxWithConstraints
        val on = look.on
        val n = (SPAN / pace).toInt()
        // Closer together they have to make more room for the cookie.
        val aside = if (pace < PACE) 21f else 12f
        for (i in 0..n) hours.moments.getOrNull((i * pace).toInt())?.let { m ->
            Column(Modifier.width(64.dp).height(WIDE_BAR.dp).graphicsLayer {
                val d = i - state.along.value / pace
                val far = abs(d)
                val push = if (far < 1) aside * far else aside * 0.5f.pow(far - 1)
                val x = WIDE_END + wide / density * i / n
                val over = max(0f, if (d < 0) 40f - (x - push) else x + push - (wide / density + 2 * WIDE_END - 40f))
                translationX = (x - 32f + sign(d) * (push - over.coerceIn(0f, push))) * density
                fade((far - 0.42f) / 0.3f)
            }, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                Say(if (pace < PACE) m.label.removeSuffix(" AM").removeSuffix(" PM").let { t -> if (i == 0 || (i % 3 == 0)) m.label else t } else m.label, words(if (pace < PACE) 13 else 14, 17, FontWeight.Medium), on, lines = 1)
                Sign(Glyphs.of(m.glyph), on, 24.dp)
                Say(m.temp, words(if (pace < PACE) 16 else 17, 20, FontWeight.SemiBold), on, Modifier.offset(x = 2.dp), lines = 1)
            }
        }
        if (moment != null) Box(
            // Where the remote goes up from is where the cookie is, not the middle of the bar.
            Modifier.align(Alignment.CenterStart).offset { androidx.compose.ui.unit.IntOffset(((WIDE_END - 42f) * density + state.along.value.coerceIn(-0.25f, SPAN + 0.25f) / SPAN * wide).roundToInt(), 0) }
                .steer(main, Key.BAR, 0.10f, side = roll) { if (state.page == null) state.open(Page.DAY) }.size(84.dp).graphicsLayer { scaleX = grow; scaleY = grow },
            contentAlignment = Alignment.Center
        ) {
            val ink = look.onBubble
            // When the remote is somewhere else it steps back.
            Box(Modifier.fillMaxSize().strong(behind, look, if (main.shown && state.page == null) 0.72f + 0.28f * lit else 1f) { -90f + state.along.value / pace * 51.43f })
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Sign(Glyphs.of(moment.glyph), ink, 30.dp)
                Say(moment.label, words(14, 17, FontWeight.SemiBold), ink, lines = 1, align = TextAlign.Center)
            }
        }
    }
}

/** The very first thing there is. */
@Composable
private fun WideWelcome(state: SkyState, look: Look, main: Steer, pads: Pads) = Box(Modifier.fillMaxSize()) {
    val find = finder(state)
    LaunchedEffect(Unit) { if (Key.BAR == main.on) main.on = 0 }
    Column(Modifier.align(Alignment.CenterStart).padding(start = pads.start, bottom = 40.dp).width(440.dp)) {
        Say("Where are you?", round(56f, 62f, (-0.016f).em), look.ink)
        Say("It asks nine forecasts, and checks them against the weather station nearest to you.", words(21, 30), look.ink, Modifier.padding(top = 12.dp))
        if (state.lost) Say("Nothing here knows where it is right now. Type a town instead.", words(18, 26, FontWeight.SemiBold), look.ink, Modifier.padding(top = 14.dp))
    }
    Column(Modifier.align(Alignment.CenterEnd).padding(end = pads.end, bottom = 40.dp).width(352.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((i, t) in listOf(if (state.finding) "Looking around" else "Use my location", "Find a place").withIndex()) {
            val lit by main.glow(i)
            val own = look.lit(lit)
            fun go() = if (i == 0) find() else state.open(Page.PLACES)
            Row(Modifier.fillMaxWidth().steer(main, i) { go() }.press(t) { go() }.pane({ own.tile }, stacked(i, 2, 36.dp), own).height(80.dp).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Say(t, words(22, 28, FontWeight.SemiBold), own.ink)
                Sign(if (i == 0) Glyphs.here else Glyphs.find, own.bar, 28.dp)
            }
        }
    }
}
