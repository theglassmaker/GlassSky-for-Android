package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Moment
import kotlin.coroutines.cancellation.CancellationException

/** How wide a tablet is that lies down, and one that stands up, in whatever its own measure is worth: that way both are always laid out the same. */
private const val PAD_LIES = 1000f
private const val PAD_STANDS = 600f

/** The letters grow with the phone's setting, up to where the layout still holds. */
@Composable
fun Screen(state: SkyState, tv: Boolean = false) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val d = LocalDensity.current
    val w = maxWidth.value
    val h = maxHeight.value
    val lies = w > h * 1.15f
    @Composable
    fun at(much: Float, letters: Float, what: @Composable () -> Unit) = CompositionLocalProvider(LocalDensity provides Density(d.density * much, d.fontScale.coerceAtMost(letters))) {
        // Glass on the window looks through it from everywhere.
        CompositionLocalProvider(LocalOutside provides rememberOutside(state, tv), content = what)
    }
    when {
        !tv && lies && w >= 860f && h >= 540f -> at(w / PAD_LIES, 1.15f) { WideScreen(state, false, true) }
        !tv && w >= 540f && h >= 480f -> at((w / PAD_STANDS).coerceIn(0.9f, 1.6f), 1.2f) { All(state, true) }
        // A TV has 960 by 540, and a phone that's lying down gets the same, only smaller.
        lies -> at(minOf(w / 960f, h / 540f), 1.12f) { WideScreen(state, tv, false) }
        else -> at(1f, 1.3f) { All(state, false) }
    }
}

/** The window on something that's taller than wide: a phone, or a tablet that stands up ([pad]) and has room for three tiles next to each other. */
@Composable
private fun All(state: SkyState, pad: Boolean) {
    val look = rememberLook(state)
    val behind = rememberBehind()
    val spots = remember { Spots() }
    val haptics = rememberHaptics()
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val top = safe.calculateTopPadding()
    val low = safe.calculateBottomPadding()
    val scope = rememberCoroutineScope()

    val opening = rememberOpening(state, spots)
    val shown = opening.shown
    val hi = state.greeting
    // Nothing's on the window before somebody has been shown in.
    val met = hi == null || hi.over
    Clears(state)
    val far = rememberScrollState()
    val up by remember { derivedStateOf { far.value > 0 } }
    remember(behind) { behind.moves += listOf({ opening.way.value }, { far.value }, { state.along.value }, { state.pane.frame }); behind }
    // Somewhere else, or some other day: from the top again.
    LaunchedEffect(state.place?.id, state.day) { if (far.value > 0) far.animateScrollTo(0, spring(0.9f, 260f)) }

    BoxWithConstraints(Modifier.fillMaxSize().background(look.ground)) {
        val m = state.moment
        val tall = maxHeight
        val size = if (pad) 190f else (164f * maxWidth.value / 390f).coerceIn(120f, 176f)
        val small = 27f / size
        val d = LocalDensity.current
        val done = with(d) { 150.dp.toPx() }
        // From 0, where it's as big as it gets, to 1, where it's in the pill.
        fun gone(): Float = (far.value / done).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        fun pill(): Float = ((gone() - 0.62f) / 0.32f).coerceIn(0f, 1f)
        var wide by remember { mutableIntStateOf(0) }
        /** It runs in once, and is just there again after a page has had it. */
        val ran = remember { booleanArrayOf(false) }
        /** The big number: it leaves its place when the page goes up, and gets smaller on its way into the pill. */
        @Composable
        fun Warmth(modifier: Modifier, color: Color, comes: Boolean) = Warm(state, look, size, color, modifier.onSizeChanged { wide = it.width }.graphicsLayer {
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
            val g = gone()
            val k = 1f + (small - 1f) * g
            scaleX = k
            scaleY = k
            translationX = (if (pad) 19 else 22).dp.toPx() * (1 - g) + 33.dp.toPx() * g
            translationY = (top + 62.dp).toPx() * (1 - g) + ((top + 28.dp).toPx() - this.size.height * k / 2) * g
        }, comes)
        if (!pad) PlacesAhead(state, maxWidth.value)
        with(d) { MapAhead(state, maxWidth.toPx(), maxHeight.toPx() * 0.7f, 0.4f, 0.5f) }
        Box(Modifier.fillMaxSize().behind(behind)) {
            Box(Modifier.fillMaxSize().window(state.pane).wipe(state.pane, { met && (moonAt(it, state, spots, haptics, d.density) || sightAt(it, state, haptics, d.density)) }) { state.page == null }) {
                Box(Modifier.fillMaxSize().back(opening).onGloballyPositioned { spots.frame = it }) {
                    if (met) { if (state.place == null) Welcome(state, look, top, low)
                    else if (m != null) Box(Modifier.fillMaxSize().comes(state)) {
                        Words(state, m, look, spots, far, top, low, tall, size, pad)
                        // Where it is stays put until there's something else in that place.
                        Column(Modifier.padding(start = 24.dp, end = 140.dp, top = top).height(56.dp).graphicsLayer { fade(1f - gone() * 2.6f); translationY = -gone() * 14.dp.toPx() }, verticalArrangement = Arrangement.Center) {
                            Name(state, look, 20)
                            below(state)?.let { Say(it, words(14, 18), look.ink, lines = 1) }
                        }
                        // It goes in the same moment in which the page's own is there, and that's sooner than anything could be taken out.
                        Warmth(Modifier.graphicsLayer { alpha = if (pill() < 1f && spots.shown != "day") 1f else 0f }, look.ink, !ran[0])
                        LaunchedEffect(Unit) { ran[0] = true }
                    } else Waiting(state, look, top) }
                    hi?.let { Hello(state, it, look, top, low) }
                }
            }
            shown?.let { p -> look.paged(p).let { own -> Grown(state, own, spots, opening) { PageOf(state, p, own, top, low) } } }
        }
        val places = shown == Page.PLACES
        if (met && state.place != null || shown != null) {
            fun here() = opening.left > 0.004f
            // How it is, small, on a piece of glass, once the rest of it has gone up. A tap brings it back down.
            if (m != null && up) Box(Modifier.there(::here).padding(start = 16.dp, top = top + 2.dp, end = if (state.day != null) 142.dp else 82.dp).height(52.dp).graphicsLayer { fade(opening.left * pill()); scaleX = 0.94f + 0.06f * pill(); scaleY = scaleX }.press("${state.place?.full}, ${m.temp}, ${m.line}. Back up", 0.96f) { scope.launch { far.animateScrollTo(0, spring(0.86f, 220f)) } }) {
                Box(Modifier.matchParentSize().glass(behind, { look.floats() }, 26.dp))
                Row(Modifier.fillMaxHeight().padding(start = 17.dp + with(d) { (wide * small).toDp() } + 11.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Say(title(state.place), words(15, 19, FontWeight.SemiBold), look.on, lines = 1)
                        Tell(m.line, words(13, 17), look.on, lines = 1)
                    }
                }
            }
            if (m != null && up) Warmth(Modifier.graphicsLayer { fade(opening.left * pill()) }, look.on, false)
            BackToNow(state, look, behind, Modifier.align(Alignment.TopEnd).padding(top = top + 2.dp, end = 20.dp)) { opening.left }
            Key(state, look, behind, spots, opening, Modifier.align(Alignment.TopEnd).padding(top = top + 2.dp, end = 20.dp).pops(state))
            if (!up) Told(state, look, behind) { opening.left }
            // The hours have to fit next to each other, however big the letters are.
            if (met && state.hours != null) CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.1f))) { TimeBar(state, look, behind, Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = barLow(low)).fillMaxWidth().graphicsLayer {
                // Places have no hours.
                val a = if (places) (opening.way.value * 1.5f).coerceIn(0f, 1f) else 0f
                translationY = (a + 1f - state.came.value) * (BAR.dp + barLow(low) + 24.dp).toPx()
            }, pad) }
        }
    }
}

/** From another day back to this one. It comes out from behind the round button, and goes back there. */
@Composable
fun BackToNow(state: SkyState, look: Look, behind: Behind, modifier: Modifier = Modifier, high: Dp = 52.dp, much: () -> Float = { 1f }) {
    val way = remember { Animatable(0f) }
    LaunchedEffect(state.day != null) { way.animateTo(if (state.day != null) 1f else 0f, spring(if (state.day != null) 0.62f else 0.9f, 320f)) }
    val there by remember { derivedStateOf { way.value > 0.004f } }
    if (there) Box(modifier.there { much() > 0.004f }.size(high).graphicsLayer {
        val v = way.value
        translationX = -(high + 8.dp).toPx() * v
        fade((v * 1.6f).coerceIn(0f, 1f) * much())
        val k = (0.6f + 0.4f * v) * (0.7f + 0.3f * much())
        scaleX = k
        scaleY = k
    }.press("Back to now", 0.9f) { state.show(null) }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().glass(behind, { look.floats() }, high / 2))
        Sign(Glyphs.back, look.on, high * 0.44f)
    }
}

/** Where it is. A part of a town says which town, unless that gets too long. */
fun title(p: com.glasssky.app.data.Place?): String = p?.let { if (it.full.length > 26) it.name else it.full }.orEmpty()

@Composable
fun Name(state: SkyState, look: Look, size: Int, modifier: Modifier = Modifier) = Say(title(state.place), words(size, size + 4, FontWeight.SemiBold), look.ink, modifier, lines = 1)

/** How far the bar is from the bottom edge. */
fun barLow(low: androidx.compose.ui.unit.Dp) = maxOf(low + 4.dp, 22.dp)

/** What's written on the window, the days under it, and further down everything else there is to know. It all goes up together. */
@Composable
private fun Words(state: SkyState, m: Moment, look: Look, spots: Spots, far: ScrollState, top: Dp, low: Dp, tall: Dp, size: Float, pad: Boolean) {
    val h = state.hours ?: return
    val foot = barLow(low) + BAR.dp
    val floor = remember(state.pane) { Floor(state.pane) }
    val unit = LocalDensity.current.density
    Column(Modifier.fillMaxSize().thins(far, top, foot).verticalScroll(far)) {
        // On a tablet the first row of tiles is there from the start, too.
        Column(Modifier.fillMaxWidth().heightIn(min = tall - foot - PEEK - (if (pad) HALF + 10 else 5).dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.padding(top = top + 60.dp)) {
                // The number itself is drawn over this, because it stays when the rest goes. That's why nothing gives in here under a finger.
                Card(state, look, spots, "day", Corners(30.dp), Modifier.padding(horizontal = 14.dp).fillMaxWidth(), page = Page.DAY, says = "${m.temp}. ${m.line}. ${m.sub} Read about the whole day", bare = true, deep = 1f) { l ->
                    Column {
                        Box(Modifier.padding(start = (if (pad) 5 else 8).dp, top = 2.dp).on(Part.NUMBER)) { if (LocalCopy.current) Warm(state, look, size, look.ink) else Spacer(Modifier.size(width = (size * 1.4f).dp, height = highOf(bigType(state, size)))) }
                        Head(state, m, l, pad)
                    }
                }
                Spacer(Modifier.height(4.dp).onGloballyPositioned { floor.words = (y(it, spots) + far.value) / unit; floor.lay(unit) })
                if (m.agree.isNotEmpty()) Card(state, look, spots, "who", Corners(20.dp), Modifier.padding(start = 24.dp).yields(state, spots), page = Page.WHO, says = "${m.agree}. See what each of them says") { l -> Agree(m, l) }
                Spacer(Modifier.height(26.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp).onGloballyPositioned { floor.days = (y(it, spots) + far.value) / unit; floor.lay(unit) }) {
                if (!state.asked) {
                    AskAlerts(state, look)
                    Spacer(Modifier.height(10.dp))
                }
                Days(state, look, Corners(30.dp, 30.dp, near, near), all = pad)
            }
        }
        Spacer(Modifier.height(between))
        Grid(state, look, spots, if (pad) 3 else 2, true, Modifier.padding(horizontal = 16.dp), first = false, station = true)
        Spacer(Modifier.height(foot + 28.dp))
    }
}

/** How far down something is on the window, whatever a page does to that right now. */
internal fun y(it: LayoutCoordinates, spots: Spots): Float = spots.frame?.takeIf { f -> f.isAttached }?.localPositionOf(it, androidx.compose.ui.geometry.Offset.Zero)?.y ?: it.positionInRoot().y

/** What a landmark stands on: a little behind the days, and it never reaches up into what's written. Both are in dp from the top. */
internal class Floor(private val pane: Pane, /** How far to the right, and how big at most, in a window that wide. */ private val at: (Float) -> Float = { it * 0.71f }, private val most: (Float) -> Float = { 1.12f * (it / 411f).coerceIn(0.85f, 1.3f) }) {
    var words = 0f
    var days = 0f
    fun lay(density: Float) {
        val wide = pane.wide
        if (words <= 0f || days <= 0f || wide <= 0f) return
        val y = days + 24f
        pane.stand(at(wide), y, minOf(most(wide), (y - words) / 207f).coerceAtLeast(0.5f), density)
    }
}

/** How much of the next row of tiles there is to see before anybody goes there. */
private val PEEK = 47.dp

/** What goes up fades out below the phone's own signs, and what's further down only comes out from behind the hours. */
private fun Modifier.thins(far: ScrollState, top: Dp, foot: Dp): Modifier = this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val b = size.height - foot.toPx()
    val y = b - 24.dp.toPx()
    drawRect(Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = y, endY = b + 10.dp.toPx()), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, size.height - y), blendMode = BlendMode.DstIn)
    if (far.value > 0) {
        val h = (top + 72.dp).toPx()
        val a = 1f - (far.value / 60.dp.toPx()).coerceIn(0f, 1f)
        drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = a), (top + 26.dp).toPx() / h to Color.Black.copy(alpha = a), 1f to Color.Black, endY = h), size = androidx.compose.ui.geometry.Size(size.width, h), blendMode = BlendMode.DstIn)
    }
}

/** What's worth knowing about the place: which day this is, what time it is there, or that this isn't new any more. */
fun below(state: SkyState, clock: Boolean = false): String? {
    val r = state.state.report ?: return null
    state.day?.let { d -> return d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.US) + ", " + d.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.US) + " " + d.dayOfMonth }
    val old = (state.time - r.made) / 3600
    if (old >= 2) return "From $old hours ago"
    // A TV has no clock of its own, and somewhere far away it's another time.
    val there = r.zone.rules.getOffset(java.time.Instant.ofEpochSecond(state.time)) != java.time.ZoneId.systemDefault().rules.getOffset(java.time.Instant.ofEpochSecond(state.time))
    val h = state.hours ?: return null
    return if (clock || there) h.words.time(state.time) + (if (there) " there" else "") else null
}

fun air(state: SkyState) = state.hours?.units?.air ?: "Air"

/** How warm it is, as big as it gets. It rolls along with the hours. */
@Composable
fun Warm(state: SkyState, look: Look, size: Float, color: Color, modifier: Modifier = Modifier, comes: Boolean = true) {
    val h = state.hours ?: return
    Rolling({ state.flow { h.units.whole(it.hour.temp).toFloat() } }, h, bigType(state, size), color, modifier, sign = "°", comes = comes)
}

private fun bigType(state: SkyState, size: Float): androidx.compose.ui.text.TextStyle {
    // Three digits need some room.
    val three = state.hours?.let { h -> h.moments.any { h.units.whole(it.hour.temp).let { t -> t > 99 || t < -9 } } } == true
    return round(if (three) size * 0.88f else size, size, (-0.036f).em)
}

@Composable
fun Head(state: SkyState, m: Moment, look: Look, big: Boolean = false) = Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxWidth()) {
    Tell(m.line, if (big) round(37f, 44f, (-0.012f).em) else round(32f, 38f, (-0.012f).em), look.ink, Modifier.lower(5))
    val own = state.story?.short?.takeIf { it.isNotEmpty() && m.label == "Now" }
    Tell(own ?: m.sub, if (big) words(19, 26) else words(17, 24), look.ink, Modifier.padding(top = 5.dp))
}

@Composable
fun Agree(m: Moment, look: Look) = Row(Modifier.height(40.dp).padding(start = 15.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Votes(m.yes, m.of, look.bar)
    Say(m.agree, words(15, 20, FontWeight.SemiBold), look.ink, Modifier.on(Part.HEAD), lines = 1)
}

/** A dot for everybody who was asked, and bright ones for those who say so. */
@Composable
fun Votes(yes: Int, of: Int, color: Color) {
    val rows = if (of > 6) 3 else 2
    val columns = (of + rows - 1) / rows
    Box(Modifier.size((columns * 8 - 3).coerceAtLeast(5).dp, (rows * 8 - 3).dp).drawBehind {
        val r = 2.5.dp.toPx()
        val d = 8.dp.toPx()
        for (i in 0 until of) drawCircle(color, r, Offset(r + (i % columns) * d, r + (i / columns) * d), alpha = if (i < yes) 1f else 0.28f)
    })
}

/** How much comes down in each of the next twelve hours. */
@Composable
fun Bars(all: FloatArray, color: Color, modifier: Modifier = Modifier) {
    val high = all.map { v -> androidx.compose.animation.core.animateFloatAsState(v, spring(0.6f, 260f), label = "bar") }
    Box(modifier.drawBehind {
        val step = minOf(14.dp.toPx(), size.width / all.size)
        val w = step * 0.643f
        val left = size.width - step * all.size + (step - w)
        high.forEachIndexed { i, v ->
            val h = 8.dp.toPx() + (size.height - 8.dp.toPx()) * v.value.coerceIn(0f, 1.1f)
            drawRoundRect(color, Offset(left + i * step, size.height - h), androidx.compose.ui.geometry.Size(w, h), androidx.compose.ui.geometry.CornerRadius(w / 2))
        }
    })
}

/** Before there's anything to say. */
@Composable
fun Waiting(state: SkyState, look: Look, top: androidx.compose.ui.unit.Dp, start: androidx.compose.ui.unit.Dp = 24.dp) {
    Column(Modifier.fillMaxSize().padding(top = top, start = start, end = start)) {
        Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) { Name(state, look, 20) }
        Spacer(Modifier.heightIn(min = 24.dp))
        val p = state.state.problem
        if (p != null) {
            Say(if (p == com.glasssky.app.data.Weather.Problem.OFFLINE) "No connection" else "No answer", round(32f, 38f), look.ink)
            Say(if (p == com.glasssky.app.data.Weather.Problem.OFFLINE) "The weather comes in as soon as there’s one again." else "The forecasts can’t be reached right now. It keeps trying.", words(17, 24), look.ink, Modifier.padding(top = 6.dp).width(320.dp))
        } else Say("Asking around", round(32f, 38f), look.ink)
    }
}
