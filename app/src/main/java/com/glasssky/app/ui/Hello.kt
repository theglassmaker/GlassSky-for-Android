package com.glasssky.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.App
import com.glasssky.app.data.Theme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** What there is before somebody has a window of their own. */
enum class Step { RAIN, HELLO, WHERE, GLASS, TELL, IN }

/** Somebody's being shown in: the very first time, or once more from the settings ([again]). */
@Stable
class Greeting(val again: Boolean) {
    var step by mutableStateOf(Step.RAIN)

    /** It's on its way out, and everything that belongs on the window is on its way in. */
    var over by mutableStateOf(false)

    /** Whether the phone's own signs have to be dark ones, or null once that's up to the window. */
    var light by mutableStateOf<Boolean?>(false)
}

/** Waits by the same clock that everything here moves by, so that nothing's ever ahead of anything else, however slow or fast that goes. */
private suspend fun pause(ms: Int) { if (ms > 0) Animatable(0f).animateTo(1f, tween(ms, easing = LinearEasing)) }

/** Everything on the window comes up from a little below once somebody has been shown in. */
fun Modifier.comes(state: SkyState): Modifier = this.graphicsLayer { fade(state.came.value * 1.5f) }.drawWithContent {
    val v = state.came.value
    if (v == 1f) drawContent() else translate(0f, (1f - v) * 56.dp.toPx()) { this@drawWithContent.drawContent() }
}

/** The round button comes out at the same time. */
fun Modifier.pops(state: SkyState): Modifier = this.graphicsLayer {
    val v = state.came.value
    fade(v * 1.5f)
    scaleX = 0.4f + 0.6f * v
    scaleY = scaleX
}

/** There's no landmark behind all of that, and it comes in with everything else. The moon isn't there while there are words all over the window. */
@Composable
fun Clears(state: SkyState) {
    val hi = state.greeting
    LaunchedEffect(state.pane, hi) { snapshotFlow { if (hi == null) 1f else if (hi.over) state.came.value.coerceIn(0f, 1f) else 0f }.collect { state.pane.stood(it) } }
    val moon by animateFloatAsState(if (hi != null && hi.step == Step.GLASS) 0f else 1f, tween(320), label = "moon")
    LaunchedEffect(state.pane) { snapshotFlow { moon }.collect { state.pane.moonlight(it) } }
}

private val NAVY = Color(0xFF0A2D55)
private val STRONG = Color(0xFF1762B4)

/** How long it takes until the sun has the sky for itself, in seconds. */
private const val CLEARS = 0.86f

/**
 * Shows somebody in. A drop comes down a graph, hour by hour, and every one of
 * them gives in under it and gets its color. The last one throws it up, it
 * turns into the cloud that's on the icon, and the sun comes out behind it.
 * After that it's the same drop that asks where somebody is, as a pin, what
 * kind of glass they'd like, and whether they want to hear about the next one.
 * In the end the sun goes where it really is in the window.
 */
@Composable
fun Hello(state: SkyState, hi: Greeting, look: Look, top: Dp, low: Dp, main: Steer? = null, aside: Dp = 24.dp) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val w = maxWidth.value
    val h = maxHeight.value
    val lies = w > h * 1.15f
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val density = LocalDensity.current.density
    // The middle of the icon.
    val size = if (lies) min(h * 0.78f, w * 0.43f) else min(w * 0.90f, h * 0.41f)
    val mid = if (lies) Offset(w * 0.715f, h * 0.46f) else Offset(w / 2, h * 0.285f)
    val way = remember(w, h) { Fall(w, h, Rest(mid.x - Edges.MID_X * size, mid.y - Edges.MID_Y * size, size)) }
    val film = remember { Animatable(0f) }
    val open = remember { Animatable(0f) }
    val actor = remember(way) { Actor(way) }
    val clock = remember { mutableFloatStateOf(0f) }
    // The step that's really up: a page of its own can be in front of it.
    val step = hi.step

    LaunchedEffect(Unit) {
        val from = withFrameNanos { it }
        while (true) withFrameNanos { clock.floatValue = (it - from) / 1e9f }
    }
    LaunchedEffect(hi) {
        if (hi.step != Step.RAIN) return@LaunchedEffect
        // Not before the app has opened, and the first pictures that a new app draws take it longer: nobody should see that in the middle of a jump.
        snapshotFlow { state.opened() }.first { it }
        pause(if (hi.again) 480 else 220)
        film.animateTo(way.end, tween((way.end * 1000).roundToInt(), easing = LinearEasing))
        if (hi.step == Step.RAIN) hi.step = Step.HELLO
    }
    // Whoever's seen enough of it.
    fun skip() { if (hi.step == Step.RAIN && film.value > 0f) scope.launch { film.animateTo(way.end, tween(420, easing = LinearOutSlowInEasing)); if (hi.step == Step.RAIN) hi.step = Step.HELLO } }
    LaunchedEffect(way) {
        var n = 0
        snapshotFlow { film.value }.collect { t ->
            while (n < way.many && t >= way.hits[n]) haptics.play(if (++n == way.many) Feel.OPEN else Feel.STOP)
            if (n == way.many && t >= way.there) { n++; haptics.play(Feel.OPEN) }
        }
    }
    // Behind the graph nobody sees the window. After that it goes on, to be there when it's opened.
    LaunchedEffect(step == Step.RAIN) { state.pane.covered = step == Step.RAIN }
    DisposableEffect(state) { onDispose { state.pane.covered = false } }
    val clear by remember(way) { derivedStateOf { film.value > way.there + CLEARS * 0.4f } }
    LaunchedEffect(clear, step) { hi.light = if (step >= Step.GLASS) null else clear }

    /** What comes after a step. A TV doesn't tell anybody anything. */
    fun next() {
        hi.step = when (hi.step) {
            Step.RAIN, Step.HELLO -> Step.WHERE
            Step.WHERE -> Step.GLASS
            Step.GLASS -> if (state.tv) Step.IN else Step.TELL
            Step.TELL, Step.IN -> Step.IN
        }
    }
    BackHandler(state.page == null && !hi.over && step > Step.HELLO && step < Step.IN) {
        hi.step = when (step) { Step.TELL -> Step.GLASS; Step.GLASS -> Step.WHERE; else -> Step.HELLO }
    }

    // Where the samples are, for the drops that they come from.
    val spots = remember { arrayOfNulls<Offset>(3) }
    val split = remember { Animatable(0f) }
    // Where phones have their camera, and where the drops meet again before one of them jumps up there.
    val pill = Offset(w / 2, max(top.value / 2, 27f))
    val meet = Offset(mid.x, h * (if (lies) 0.46f else 0.33f))
    val wet = remember { Animatable(0f) }
    LaunchedEffect(step) { if (step != Step.TELL) wet.animateTo(0f, tween(220)) }
    val ground = mid.y + size * 0.26f
    LaunchedEffect(step, actor) {
        if (step != Step.RAIN) launch { open.animateTo(if (step >= Step.GLASS) 1f else 0f, tween(780, if (step == Step.GLASS) 120 else 0, FastOutSlowInEasing)) }
        when (step) {
            Step.RAIN -> {}
            Step.HELLO -> actor.home(clock.floatValue)
            Step.WHERE -> actor.pin(mid.x, ground, { clock.floatValue }) { haptics.play(Feel.STOP) }
            Step.GLASS -> {
                split.snapTo(0f)
                launch { actor.gone() }
                pause(230)
                split.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
            }
            Step.TELL -> {
                split.snapTo(1f)
                launch { split.animateTo(0f, tween(360, easing = FastOutSlowInEasing)) }
                actor.pill(meet, pill) { haptics.play(Feel.STOP) }
            }
            Step.IN -> {
                scope.launch { actor.home(clock.floatValue) }
                pause(620)
                val e = state.pane.engine
                val to = e.sun ?: e.moon
                state.came.snapTo(0f)
                hi.over = true
                launch { pause(240); state.came.animateTo(1f, spring(0.78f, 150f)) }
                actor.off(to?.let { Offset(it.x, it.y) }, to?.r ?: 0f, e.sun == null && e.moon != null, h)
                state.greeted()
            }
        }
    }
    // The next step comes by itself once it's known where they are.
    val first = remember(step == Step.WHERE) { state.place?.id }
    val found = step == Step.WHERE && state.page == null && state.place != null && state.place?.id != first
    LaunchedEffect(found) {
        if (!found) return@LaunchedEffect
        haptics.play(Feel.OPEN)
        launch { actor.hop() }
        pause(1500)
        next()
    }

    // The samples take a moment to paint, so that's done while there's something else to look at.
    val room = h - top.value - low.value
    val tall = if (lies) h * 0.34f else (room * 0.295f).coerceIn(150f, 300f)
    val drawn by state.prefs.drawn.collectAsState()
    val sharp = fine
    if (step == Step.HELLO || step == Step.WHERE) Ahead(remember(w, tall, drawn, sharp) {
        val each = ((if (lies) w * 0.47f - aside.value + 16f else w) - 32f - 18f) / 3
        Theme.entries.map { themed(it, drawn, state.sampled(), each, tall, sharp) }
    })

    val hours = remember(way) { hoursOf(way.many) }
    val measurer = rememberTextMeasurer()
    val units by state.prefs.units.collectAsState()
    val numbers = remember(way, units, Faces.theme) { hours.map { q -> measurer.measure(units.degrees(q.temp), round(way.each * (if (lies) 0.36f else 0.40f), way.each * 0.48f, (-0.02f).em)) } }
    val paint = remember { Stage(hours) }

    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Welcome to GlassSky" }.pointerInput(Unit) { detectTapGestures { skip() } }) {
        scale(density, density, Offset.Zero) {
            val s = clock.floatValue
            val t = if (step == Step.RAIN) film.value else way.end
            val pin = Offset(mid.x, ground - 97f)
            with(paint) {
                all(way, t, s, numbers, open.value, pin, density)
                if (step == Step.WHERE) rings(s - actor.landed, Offset(mid.x, ground), state.finding)
                if (step == Step.RAIN) way.at(t, pose) else actor.at(s, pose)
                if (wet.value > 0f) wet(s, w, h, if (look.light) look.bar else Color.White, wet.value)
                if ((step == Step.GLASS || step == Step.TELL) && split.value < 1f && split.value > 0f) for (q in spots) if (q != null) drops(if (step == Step.GLASS) pin else meet, q, split.value)
                drop(way, t, s, open.value <= 0f)
            }
        }
    }

    // What's written, and what there is to press.
    val ink = lerp(NAVY, look.ink, ((open.value - 0.2f) / 0.4f).coerceIn(0f, 1f))
    val said by remember(way) { derivedStateOf { film.value >= way.there + 0.46f } }
    val place = Modifier.align(if (lies) Alignment.CenterStart else Alignment.BottomCenter)
        .padding(start = if (lies) aside else 24.dp, end = if (lies) 0.dp else 24.dp, bottom = if (lies) 14.dp else barLow(low))
        .then(if (lies) Modifier.width((w * 0.455f).dp - aside) else Modifier.fillMaxWidth())
    val big = if (lies) round(54f, 60f, (-0.016f).em) else round(43f, 49f, (-0.016f).em)
    val small = if (lies) words(21, 30) else words(18, 26)

    Block(step == Step.HELLO || step == Step.RAIN && said) { on ->
        val strong = STRONG
        LaunchedEffect(Unit) { main?.on = "go" }
        Column(place) {
            Arrive(on, 0) { Say("Welcome to", if (lies) round(33f, 39f, (-0.01f).em) else round(29f, 35f, (-0.01f).em), NAVY) }
            Letters("GlassSky", on, NAVY, (if (lies) w * 0.455f - aside.value else w - 48f), measurer, 90, Modifier.padding(top = 1.dp))
            Arrive(on, 330) { Say("Your weather, the way it really looks outside.", small, NAVY, Modifier.padding(top = 12.dp)) }
            Arrive(on, 430) { Go("Let’s go", strong, Color.White, main, "go", Modifier.padding(top = if (lies) 34.dp else 30.dp)) { if (hi.step <= Step.HELLO) next() } }
        }
    }
    Block(step == Step.WHERE) { on ->
        val known = state.place != null
        // It has only just been found, and then it goes on by itself. That's still so while all of this leaves.
        var found by remember { mutableStateOf(false) }
        if (known && step == Step.WHERE && state.place?.id != first) found = true
        LaunchedEffect(on, known) { if (on) main?.on = 0 }
        val find = finder(state)
        Column(place) {
            Arrive(on, 60) { Tell(if (known) title(state.place) else "Where are you?", big, NAVY) }
            Arrive(on, 130) {
                Tell(
                    if (found) "There you are. You can add more places later." else if (known) "That’s where your window is. You can add more places later." else if (state.lost) "Your ${if (state.tv) "TV" else "phone"} doesn’t know where it is right now. Type a town instead."
                    else "GlassSky asks nine forecasts, and checks them against the weather station nearest to you.", small, NAVY, Modifier.padding(top = 9.dp)
                )
            }
            Spacer(Modifier.height(if (lies) 30.dp else 26.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (known && !found) Arrive(on, 200) { Pick("That’s right", Glyphs.check, stacked(0, 2, 34.dp), main, 0) { if (hi.step == Step.WHERE) next() } }
                else Arrive(on && !found, 200) { Pick(if (state.finding) "Looking around" else "Use my location", Glyphs.here, stacked(0, 2, 34.dp), main, 0) { find() } }
                Arrive(on && !found, 260) { Pick(if (known && !found) "Somewhere else" else "Find a place", Glyphs.find, stacked(1, 2, 34.dp), main, 1) { state.open(Page.PLACES) } }
            }
        }
    }
    Block(step == Step.GLASS) { on ->
        // Dark letters until the window's own color is behind them.
        val own = if (open.value < 1f) look.copy(ink = ink) else look
        LaunchedEffect(on) { if (on) main?.on = "theme-${state.prefs.theme.value.name}" }
        val each: @Composable (String, () -> Unit, @Composable () -> Unit) -> Unit = { key, act, what ->
            val i = Theme.entries.indexOfFirst { key == "theme-${it.name}" }
            Out(on, if (i >= 0) 600 + 45 * i else 760) {
                Box(Modifier.onGloballyPositioned { if (i >= 0) spots[i] = it.localPositionOfRoot(density) }.then(if (main != null) Modifier.steer(main, key, side = { d -> (d < 0 && i == 0).also { if (it) main.on = "go" } }) { act() } else Modifier)) { what() }
            }
        }
        if (lies) {
            Column(place) {
                Arrive(on, 160) { Say("Pick your glass", big, own.ink) }
                Arrive(on, 220) { Say("It’s what everything in here is made of. You can change it whenever you like.", small, own.ink, Modifier.padding(top = 9.dp)) }
                Arrive(on, 520) { Go("This one", look.hot, look.onHot, main, "go", Modifier.padding(top = 30.dp), { d -> (d > 0).also { if (it) main?.on = "theme-${state.prefs.theme.value.name}" } }) { if (hi.step == Step.GLASS) next() } }
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = aside - 16.dp, bottom = 14.dp).width((w * 0.47f).dp - aside + 16.dp)) {
                Looks(state, own, tall = tall.dp, about = { Arrive(on, 680) { it() } }, each = each)
                Spacer(Modifier.height(14.dp))
                Kinds(state, own, tall = (h * 0.17f).dp, each = each)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(top = top + (room * 0.035f).dp)) {
                Arrive(on, 160) { Say("Pick your glass", big, own.ink, Modifier.padding(horizontal = 24.dp)) }
                Spacer(Modifier.height((room * 0.022f).dp))
                Looks(state, own, tall = tall.dp, about = { Arrive(on, 680) { it() } }, each = each)
                Spacer(Modifier.height((room * 0.026f).dp))
                Arrive(on, 720) { Say("Weather", words(18, 24, FontWeight.SemiBold), own.ink, Modifier.padding(start = 24.dp, bottom = 9.dp)) }
                Kinds(state, own, tall = (room * 0.18f).coerceIn(84f, 200f).dp, each = each)
            }
            Box(place) { Arrive(on, 780) { Go("This one", look.hot, look.onHot, main, "go") { if (hi.step == Step.GLASS) next() } } }
        }
    }
    Block(step == Step.TELL) { on ->
        val context = LocalContext.current
        fun yes() {
            state.prefs.setTold(true)
            App.of(context).watch()
            state.asked = true
            if (hi.step == Step.TELL) next()
        }
        fun no() {
            state.prefs.asked = true
            state.asked = true
            if (hi.step == Step.TELL) next()
        }
        val ask = asking(Manifest.permission.POST_NOTIFICATIONS) { if (it) yes() else no() }
        Capsule(on, Modifier.offset((pill.x - PILL / 2).dp, (pill.y - PILL_TALL / 2).dp)) { scope.launch { wet.animateTo(1f, tween(500)) } }
        Column(place) {
            Arrive(on, 160) { Say("Want to know before it rains?", big, look.ink) }
            Arrive(on, 220) { Say(if (counts) "GlassSky counts down to it at the top of your screen, and on the lock screen." else "You get one message before it starts, and none if it stays dry.", small, look.ink, Modifier.padding(top = 9.dp)) }
            Spacer(Modifier.height(26.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Arrive(on, 290) {
                    Choice("Yes, tell me", Glyphs.check, look, stacked(0, 2, 34.dp)) {
                        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) ask() else yes()
                    }
                }
                Arrive(on, 350) { Choice("Not now", Glyphs.cross, look, stacked(1, 2, 34.dp)) { no() } }
            }
        }
    }
}

/** A countdown at the camera or at the top of the screen is something phones have had since Android 16. */
private val counts = Build.VERSION.SDK_INT >= 36

private const val PILL = 212f
private const val PILL_TALL = 37f

/** What's written in the drop once it's what's at the camera: the minutes go by a lot faster here. */
@Composable
private fun Capsule(on: Boolean, modifier: Modifier, now: () -> Unit) {
    val much = remember { Animatable(0f) }
    var left by remember { mutableIntStateOf(12) }
    LaunchedEffect(on) {
        if (!on) { much.animateTo(0f, tween(80)); return@LaunchedEffect }
        left = 12
        pause(980)
        much.animateTo(1f, tween(200))
        pause(800)
        while (left > 0) { left--; pause(330) }
        now()
    }
    Row(modifier.size(PILL.dp, PILL_TALL.dp).graphicsLayer { fade(much.value) }.padding(start = 13.dp, end = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Sign(Glyphs.of(com.glasssky.app.data.Glyph.RAIN), Color(0xFF8CC6FF), 22.dp)
        Say("Rain", words(15, 19, FontWeight.SemiBold), Color.White, Modifier.padding(start = 7.dp).weight(1f))
        Rise(left) { Say(if (left > 0) "$left min" else "Now", words(15, 19, FontWeight.SemiBold), Color(0xFF8CC6FF)) }
    }
}

/** What's written for a step: it stays until all of it has left. */
@Composable
private fun Block(on: Boolean, content: @Composable (Boolean) -> Unit) {
    var there by remember { mutableStateOf(on) }
    LaunchedEffect(on) { if (on) there = true else { pause(420); there = false } }
    if (on || there) content(on)
}

/** Comes up from below with a bounce, [late] milliseconds after the first, and is gone quicker than that. */
@Composable
private fun Arrive(on: Boolean, late: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val way = remember { Animatable(0f) }
    LaunchedEffect(on) { if (on) { pause(late); way.animateTo(1f, spring(0.62f, 230f)) } else way.animateTo(0f, tween(170, easing = FastOutLinearInEasing)) }
    Box(modifier.graphicsLayer {
        val v = way.value
        fade(v * 1.5f)
        translationY = (1f - v) * (if (on) 54.dp else (-22).dp).toPx()
    }) { content() }
}

/** Grows out of a drop. */
@Composable
private fun Out(on: Boolean, late: Int, content: @Composable () -> Unit) {
    val way = remember { Animatable(0f) }
    LaunchedEffect(on) { if (on) { pause(late); way.animateTo(1f, spring(0.70f, 260f)) } else way.animateTo(0f, tween(170, easing = FastOutLinearInEasing)) }
    Box(Modifier.graphicsLayer {
        val v = way.value
        fade(v * 4f)
        val k = if (on) 0.12f + 0.88f * v else 0.86f + 0.14f * v
        scaleX = k
        scaleY = k
    }) { content() }
}

/** One word as wide as there's room for, a letter at a time. The letters stay as far apart as they are when it's written in one go. */
@Composable
private fun Letters(text: String, on: Boolean, color: Color, room: Float, measurer: TextMeasurer, late: Int, modifier: Modifier) {
    val d = LocalDensity.current
    val style = remember(room, Faces.theme) {
        val at = 60f
        val wide = measurer.measure(text, round(at, at * 1.12f, (-0.03f).em)).size.width / d.density
        (at * room / wide).coerceAtMost(104f).let { round(it, it * 1.12f, (-0.03f).em) }
    }
    val made: TextLayoutResult = remember(style) { measurer.measure(text, style) }
    val ways = remember { List(text.length) { Animatable(0f) } }
    LaunchedEffect(on) {
        for ((i, a) in ways.withIndex()) launch { if (on) { pause(late + 38 * i); a.animateTo(1f, spring(0.48f, 260f)) } else a.animateTo(0f, tween(150, easing = FastOutLinearInEasing)) }
    }
    Canvas(modifier.size((made.size.width / d.density).dp, (made.size.height / d.density).dp).semantics { contentDescription = text }) {
        for (i in text.indices) {
            val v = ways[i].value
            if (v <= 0.002f) continue
            val a = made.getHorizontalPosition(i, true)
            val b = if (i == text.length - 1) this.size.width + 20f else made.getHorizontalPosition(i + 1, true)
            translate(0f, (1f - v) * (if (on) 70.dp else (-20).dp).toPx()) {
                clipRect(if (i == 0) -40f else a, -400f, b, this.size.height + 400f) { drawText(made, color, alpha = (v * 1.8f).coerceIn(0f, 1f)) }
            }
        }
    }
}

/** The one thing to press. What's strong is on its right, and rolls along when it's touched. */
@Composable
private fun Go(text: String, color: Color, on: Color, main: Steer?, key: Any, modifier: Modifier = Modifier, side: ((Int) -> Boolean)? = null, act: () -> Unit) {
    val scope = rememberCoroutineScope()
    val turn = remember { Animatable(0f) }
    fun go() {
        scope.launch { turn.animateTo(turn.targetValue + 51.43f * 2, spring(0.5f, 200f)) }
        act()
    }
    Row(
        modifier.fillMaxWidth().then(if (main != null) Modifier.steer(main, key, side = side) { go() } else Modifier).press(text, 0.97f) { go() }.fill({ color }, Corners(36.dp)).height(72.dp).padding(start = 28.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Say(text, words(21, 27, FontWeight.SemiBold), on)
        Box(Modifier.size(54.dp).cookie({ on }, { -90f + turn.value }, flat = true), contentAlignment = Alignment.Center) { Sign(Glyphs.back, color, 24.dp, Modifier.graphicsLayer { rotationZ = 180f }) }
    }
}

/** One of a few things to press while there's no window yet that could be seen through it. */
@Composable
private fun Pick(text: String, sign: Path, corners: Corners, main: Steer?, key: Any, act: () -> Unit) {
    val lit = if (main != null) main.glow(key).value else 0f
    val ink = lerp(NAVY, Color.White, lit)
    Row(
        Modifier.fillMaxWidth().then(if (main != null) Modifier.steer(main, key) { act() } else Modifier).press(text) { act() }.fill({ lerp(Color.White.copy(alpha = 0.62f), STRONG, lit) }, corners).height(if (main != null) 78.dp else 72.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Say(text, words(if (main != null) 22 else 20, 28, FontWeight.SemiBold), ink)
        Sign(sign, lerp(STRONG, Color.White, lit), 26.dp)
    }
}

/** Where the middle of it is on the screen, in dp. */
private fun androidx.compose.ui.layout.LayoutCoordinates.localPositionOfRoot(density: Float): Offset = localToRoot(Offset(size.width / 2f, size.height / 2f)) / density

/** The drop after it's come down: it turns into one thing after another. */
private class Actor(private val way: Fall) {
    private val from = FloatArray(EDGE)
    private val to = FloatArray(EDGE).also { Edges.cloud(way.home.size, it) }
    private val much = Animatable(1f)
    private val x = Animatable(way.home.x)
    private val y = Animatable(way.home.y)
    private val r = Animatable(way.r)
    private val milk = Animatable(1f)
    private val ink = Animatable(0f)
    private val seen = Animatable(1f)
    private val sun = Animatable(1f)
    private val dot = Animatable(0f)
    /** Before a jump. */
    private val flat = Animatable(0f)
    /** How much of it is floating around. */
    private val loose = Animatable(1f)
    private var since = -1f

    /** When it came down on the ground, as a pin. */
    var landed by mutableFloatStateOf(Float.MAX_VALUE)
        private set

    /** The sun on its way to the real one. */
    private val fly = Animatable(0f)
    private var goal = Offset.Zero
    private var wide = 0f
    private var moon = false

    private suspend fun become(spec: AnimationSpec<Float>, shape: (FloatArray) -> Unit) {
        much.stop()
        val m = much.value
        for (i in 0 until EDGE) from[i] += (to[i] - from[i]) * m
        shape(to)
        much.snapTo(0f)
        much.animateTo(1f, spec)
    }

    /** The icon's cloud, with the sun behind it. */
    suspend fun home(now: Float) = coroutineScope {
        if (since < 0f) since = now
        launch { become(spring(0.55f, 200f)) { Edges.cloud(way.home.size, it) } }
        launch { x.animateTo(way.home.x, spring(0.7f, 170f)) }
        launch { y.animateTo(way.home.y, spring(0.6f, 170f)) }
        launch { milk.animateTo(1f, tween(160)) }
        launch { ink.animateTo(0f, tween(120)) }
        launch { seen.animateTo(1f, tween(120)) }
        launch { dot.animateTo(0f, tween(140)) }
        launch { loose.animateTo(1f, tween(900)) }
        pause(130)
        sun.animateTo(1f, spring(0.48f, 200f))
        Unit
    }

    /** A pin whose tip is at [ground]. It jumps first, and there's a wave where it comes down. */
    suspend fun pin(px: Float, ground: Float, now: () -> Float, down: () -> Unit) = coroutineScope {
        landed = Float.MAX_VALUE
        launch { sun.animateTo(0f, tween(200, easing = FastOutLinearInEasing)) }
        launch { loose.animateTo(0f, tween(200)) }
        launch { seen.animateTo(1f, tween(120)) }
        launch { ink.animateTo(0f, tween(120)) }
        launch { r.animateTo(PIN, spring(0.6f, 260f)) }
        launch { pause(150); dot.animateTo(1f, spring(0.45f, 240f)) }
        launch { x.animateTo(px, spring(0.75f, 180f)) }
        launch { become(spring(0.68f, 210f)) { Edges.drop(PIN, 0.98f, it, down = true) } }
        val at = ground - PIN * 1.86f
        y.animateTo(at - 74f, tween(270, easing = LinearOutSlowInEasing))
        y.animateTo(at, tween(230, easing = FastOutLinearInEasing))
        landed = now()
        down()
        y.animateTo(at - 15f, tween(120, easing = LinearOutSlowInEasing))
        y.animateTo(at, tween(120, easing = FastOutLinearInEasing))
        Unit
    }

    /** It's been found. */
    suspend fun hop() {
        val at = y.targetValue
        y.animateTo(at - 46f, tween(190, easing = LinearOutSlowInEasing))
        y.animateTo(at, tween(180, easing = FastOutLinearInEasing))
        y.animateTo(at - 10f, tween(90, easing = LinearOutSlowInEasing))
        y.animateTo(at, tween(90, easing = FastOutLinearInEasing))
    }

    /** Three small ones go on from here, and those become something else. */
    suspend fun gone() = coroutineScope {
        launch { sun.animateTo(0f, tween(220, easing = FastOutLinearInEasing)) }
        launch { dot.animateTo(0f, tween(180)) }
        launch { loose.animateTo(0f, tween(200)) }
        launch { y.animateTo(y.value - 20f, tween(240)) }
        launch { become(tween(300, easing = FastOutSlowInEasing)) { Edges.drop(9f, 0f, it) } }
        pause(230)
        seen.animateTo(0f, tween(100))
        Unit
    }

    /** The three are one again, and that jumps up to where a phone has its camera, and stays there. */
    suspend fun pill(from: Offset, to: Offset, down: () -> Unit) = coroutineScope {
        seen.snapTo(0f)
        r.snapTo(26f)
        milk.snapTo(0f)
        ink.snapTo(0f)
        sun.snapTo(0f)
        dot.snapTo(0f)
        loose.snapTo(0f)
        x.snapTo(from.x)
        y.snapTo(from.y)
        become(tween(1)) { Edges.drop(12f, 0f, it) }
        pause(290)
        seen.snapTo(1f)
        launch { become(spring(0.42f, 420f)) { Edges.drop(26f, 0f, it) } }
        pause(300)
        flat.animateTo(1f, tween(130, easing = FastOutSlowInEasing))
        launch { flat.animateTo(0f, tween(90)) }
        launch { x.animateTo(to.x, tween(230, easing = LinearEasing)) }
        launch { become(tween(110)) { Edges.drop(26f, 0.75f, it, down = true) } }
        y.animateTo(to.y, tween(230, easing = LinearEasing))
        down()
        launch { ink.animateTo(1f, tween(110)) }
        launch { milk.animateTo(1f, tween(110)) }
        become(spring(0.42f, 300f)) { Edges.pill(PILL, PILL_TALL, it) }
        Unit
    }

    /** The sun goes where it really is, or turns into the moon if that's what's there. The cloud drifts away. */
    suspend fun off(to: Offset?, r: Float, moon: Boolean, tall: Float) = coroutineScope {
        this@Actor.moon = moon
        goal = to ?: Offset(way.home.x + Edges.SUN_X * way.home.size, -tall * 0.1f)
        // What's in the window is mostly the light around it.
        wide = if (moon && r > 0f) r else 30f
        launch { y.animateTo(way.home.y - 70f, tween(520, easing = FastOutLinearInEasing)) }
        launch { pause(120); seen.animateTo(0f, tween(360)) }
        fly.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
        Unit
    }

    fun at(s: Float, p: Pose) {
        val m = much.value
        for (i in 0 until EDGE) p.edge[i] = from[i] + (to[i] - from[i]) * m
        val calm = if (since < 0f) 0f else ((s - since) / 1.6f).coerceIn(0f, 1f) * loose.value
        p.r = r.value
        p.size = way.home.size
        p.x = x.value
        p.y = y.value + calm * 4.5f * sin((s - since) * 1.5f)
        p.turn = 0f
        p.wide = 1f + 0.36f * flat.value
        p.tall = 1f - 0.36f * flat.value
        p.milk = milk.value
        p.ink = ink.value
        p.seen = seen.value
        p.rise(sun.value)
        p.sunTurn += calm * (s - since) * 7f
        p.dot = dot.value
        val f = fly.value
        if (f > 0f) {
            // Not straight there: up a little first, like something that's been thrown.
            val lift = -70f * sin(f * Math.PI.toFloat())
            p.sunX += (goal.x - p.sunX) * f
            p.sunY += (goal.y - p.sunY) * f + lift
            p.sunR += (wide - p.sunR) * f
            p.pale = if (moon) (f * 1.6f).coerceAtMost(1f) else 0f
            p.sunTurn += 160f * f
            p.shine = 1f - ((f - 0.80f) / 0.20f).coerceIn(0f, 1f)
        }
    }

    private companion object { const val PIN = 52f }
}

/** Everything that's painted: the rainy sky with the graph, the one that opens over it, and the drop. */
private class Stage(private val hours: List<Stop>) {
    val pose = Pose()
    private val water = Water()
    private val rain = Shower(34)
    private val path = Path()
    private val hole = Path()
    private var tall = 0f
    private var wide = 0f
    private var old: Brush = Brush.verticalGradient(listOf(Color.Black, Color.Black))
    private var new: Brush = old

    /** The skies. Of the new one there's as much as the sun has got to by now, and a hole in it once the real window comes out. */
    fun DrawScope.all(way: Fall, t: Float, s: Float, numbers: List<TextLayoutResult>, open: Float, pin: Offset, density: Float) {
        if (tall != way.tall || wide != way.wide) {
            tall = way.tall
            wide = way.wide
            old = Brush.verticalGradient(0f to Color(0xFF2C5890), 1f to Color(0xFF71A5DC), endY = tall)
            new = Brush.verticalGradient(0f to Color(0xFF4A95FF), 0.34f to Color(0xFF7DBBFF), 0.62f to Color(0xFFBCDFFF), 1f to Color(0xFFDDF0FF), endY = tall)
        }
        if (open >= 1f) return
        val q = ((t - way.there + 0.05f) / CLEARS).coerceIn(0f, 1f)
        if (q < 1f) {
            drawRect(old, size = Size(wide, tall))
            with(rain) { rain(s, wide, tall, Color.White, 1f) }
            graph(way, t, numbers, density)
        }
        if (q <= 0f) return
        val sun = Offset(way.home.x + Edges.SUN_X * way.home.size, way.home.y + Edges.SUN_Y * way.home.size)
        if (q < 1f) {
            // As far as the farthest corner. It opens in the shape of the sun.
            val far = hypot(max(sun.x, wide - sun.x), max(sun.y, tall - sun.y)) * 1.14f
            val e = q * q * (3f - 2f * q)
            burst(sun, 24f + far * e + 46f * sin(q * Math.PI.toFloat()), 70f * e) { drawPath(hole, Color(0xFFFFE070)) }
            burst(sun, far * e, 70f * e) { drawPath(hole, new) }
        } else if (open <= 0f) drawRect(new, size = Size(wide, tall))
        else {
            val far = hypot(max(pin.x, wide - pin.x), max(pin.y, tall - pin.y)) * 1.14f
            burst(pin, far * open, 80f * open) {
                path.rewind()
                path.fillType = PathFillType.EvenOdd
                path.addRect(Rect(0f, 0f, wide, tall))
                path.addPath(hole)
                drawPath(path, new)
                path.fillType = PathFillType.NonZero
            }
        }
    }

    private inline fun burst(at: Offset, r: Float, turn: Float, what: () -> Unit) {
        cookie(Size(2 * r, 2 * r), turn, hole)
        hole.translate(Offset(at.x - r, at.y - r))
        what()
    }

    /** The columns. One that's been hit has its color, which runs down it from where that was. */
    private fun DrawScope.graph(way: Fall, t: Float, numbers: List<TextLayoutResult>?, density: Float) {
        // What's splashed up falls behind them.
        if (numbers != null) for (i in 0 until way.many) {
            val s = t - way.hits[i]
            if (s <= 0f || s > 0.55f) continue
            val many = if (i == way.many - 1) 9 else 5
            for (k in 0 until many) {
                val a = (-0.5f + (k + 0.5f) / many) * 2.5f
                val v = (270f + 90f * ((k * 7 + i * 3) % 5) / 4f) * (if (i == way.many - 1) 1.35f else 1f)
                val x = way.mid(i) + sin(a) * (v * s + 12f)
                val y = way.top(i, way.hits[i]) - cos(a) * v * s + 1500f * s * s / 2
                drawCircle(Color.White.copy(alpha = 0.86f), 3.6f * (1f - s / 0.55f), Offset(x, y))
            }
        }
        val e = way.each
        for (i in 0 until way.many) {
            val x = way.left(i)
            val y = way.top(i, t)
            path.rewind()
            path.addRoundRect(RoundRect(x, y, x + e, tall + 80f, CornerRadius(e / 2)))
            drawPath(path, Color.White.copy(alpha = 0.20f))
            val s = t - way.hits[i]
            if (s <= 0f) continue
            val q = 1f - (1f - (s / 0.42f).coerceAtMost(1f)).pow(2.2f)
            if (q >= 1f) drawPath(path, hours[i].color) else clipPath(path) { drawCircle(hours[i].color, (tall - y + 120f) * q, Offset(x + e / 2, y - 10f)) }
            if (numbers == null) continue
            val pop = sprung(s - 0.04f, 17f, 0.42f)
            val ink = Color(0xFF10294D)
            val n = numbers[i]
            val at = Offset(x + e / 2, y + e * 0.52f)
            if (pop > 0.01f) scale(pop, pop, at) {
                scale(1f / density, 1f / density, at) { drawText(n, ink, Offset(at.x - n.size.width / 2f, at.y - n.size.height / 2f)) }
            }
            val later = sprung(s - 0.11f, 17f, 0.42f)
            if (later > 0.01f) {
                val g = e * 0.50f * later
                translate(x + e / 2 - g / 2, y + e * 1.14f - g / 2) { scale(g / 24f, g / 24f, Offset.Zero) { drawPath(Glyphs.of(hours[i].glyph), ink) } }
            }
        }
    }

    /** What it said would come. */
    fun DrawScope.wet(s: Float, w: Float, h: Float, color: Color, much: Float) = with(rain) { rain(s, w, h, color, much * 1.5f) }

    /** Waves around where a pin has come down. They come quicker while it's looking. */
    fun DrawScope.rings(s: Float, at: Offset, quick: Boolean) {
        if (s < 0f) return
        val long = 2.1f
        for (k in 0 until 3) {
            val q = s / long * (if (quick) 1.7f else 1f) - k / 3f
            if (q < 0f) continue
            val v = q % 1f
            val r = 18f + 176f * v.pow(0.8f)
            drawOval(Color.White.copy(alpha = 0.80f * (1f - v).pow(1.5f)), Offset(at.x - r, at.y - r * 0.30f), Size(2 * r, 0.60f * r), style = Stroke(5f - 3f * v))
        }
        drawOval(Color(0xFF2F6FB5).copy(alpha = 0.22f), Offset(at.x - 22f, at.y - 6.5f), Size(44f, 13f))
    }

    /** One of three that go from here to there. */
    fun DrawScope.drops(from: Offset, to: Offset, much: Float) {
        val lift = -36f * sin(much * Math.PI.toFloat())
        val at = Offset(from.x + (to.x - from.x) * much, from.y - 20f + (to.y - from.y + 20f) * much + lift)
        drawCircle(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.70f), 1f to Color.White, startY = at.y - 9f, endY = at.y + 9f), 9f, at)
    }

    fun DrawScope.drop(way: Fall, t: Float, s: Float, flat: Boolean) {
        val sky = if (!flat) null else if (t > way.there + 0.05f) new else old
        with(water) { water(pose, sky, if (pose.milk < 1f && flat && t < way.end) ({ world(way, t) }) else null) }
    }

    /** What can be seen in it on its way down. */
    private fun DrawScope.world(way: Fall, t: Float) {
        drawRect(old, Offset(-wide, -tall), Size(3 * wide, 3 * tall))
        graph(way, t, null, 1f)
    }
}
