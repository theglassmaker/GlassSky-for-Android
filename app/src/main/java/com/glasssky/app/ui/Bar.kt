package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

/** How many hours there are between two of the seven stops, and on a tablet between two of ten. */
private const val STEP = 3f
private const val CLOSE = 2f
const val BAR = 86
private const val END = 43f

/**
 * The hours, on a piece of glass. A cookie rolls along it and says which one
 * it is, the ones beside it make room, and the window goes with it all the way.
 */
@Composable
fun TimeBar(state: SkyState, look: Look, behind: Behind, modifier: Modifier = Modifier, close: Boolean = false) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var held by remember { mutableStateOf(false) }
    val grow = remember { Animatable(1f) }
    LaunchedEffect(held) { grow.animateTo(if (held) 1.07f else 1f, SkyState.bouncy) }
    LaunchedEffect(state) {
        var was = state.near
        snapshotFlow { state.near }.collect { n ->
            if (n != was) {
                was = n
                if (held) haptics.play(if (n % 3 == 0) Feel.STOP else Feel.TICK)
                state.nearer()
            }
        }
    }
    val hours = state.hours
    val moment = state.moment
    BoxWithConstraints(
        modifier.height(BAR.dp).semantics {
            contentDescription = "Time of day"
            stateDescription = moment?.let { "${it.label}, ${it.temp}, ${it.line}" }.orEmpty()
            progressBarRangeInfo = ProgressBarRangeInfo(state.near.toFloat(), 0f..SPAN.toFloat(), SPAN - 1)
            setProgress { v -> scope.launch { state.rest(v.roundToInt()) }; true }
        }.rolls(state, scope, haptics, END, if (close) CLOSE else STEP) { held = it }
    ) {
        val step = if (close) CLOSE else STEP
        val n = (SPAN / step).toInt()
        // From the middle of the first stop to the middle of the last.
        val wide = constraints.maxWidth - 2 * END * LocalDensity.current.density
        // On a narrow phone it's a little smaller, or it would sit on the hour next to it.
        val ball = 78f * (maxWidth.value / 356f).coerceIn(0.88f, 1f)
        Box(Modifier.fillMaxSize().glass(behind, { look.floats() }, 43.dp))
        if (hours != null) {
            for (i in 0..n) hours.moments.getOrNull((i * step).toInt())?.let { m ->
                Stop(m, look.on, Modifier.graphicsLayer {
                    val d = i - state.along.value / step
                    val far = abs(d)
                    // Beside the cookie they make room for it, and right behind it they're gone.
                    val push = if (far < 1) 13f * far else 13f * 0.55f.pow(far - 1)
                    val x = END + wide / density * i / n
                    // The ones at the ends have nowhere to go.
                    val over = max(0f, if (d < 0) 31f - (x - push) else x + push - (wide / density + 2 * END - 31f))
                    translationX = (x - 24f + sign(d) * (push - over.coerceIn(0f, push))) * density
                    fade((far - 0.5f) / 0.35f)
                })
            }
            if (moment != null) Box(
                Modifier.size(ball.dp).align(Alignment.CenterStart).graphicsLayer {
                    translationX = (END - ball / 2) * density + state.along.value.coerceIn(-0.25f, SPAN + 0.25f) / SPAN * wide
                    scaleX = grow.value
                    scaleY = grow.value
                }, contentAlignment = Alignment.Center
            ) {
                Box(Modifier.fillMaxSize().strong(behind, look) { -90f + state.along.value / step * 51.43f })
                Stop(moment, look.onBubble, big = true)
            }
        }
    }
}

/** The piece among the glass that has nearly all of its own color. It's still glass. */
fun Modifier.strong(behind: Behind, look: Look, much: Float = 1f, turn: () -> Float): Modifier =
    if (look.theme == Theme.GLASS) this.glass(behind, { Made(look.bubble.copy(alpha = 0.90f), look.onBubble, look.dark, bend = 20.dp, edge = 16.dp) }, blur = 6.dp, cookie = { 1f }, turn = turn, strength = { much })
    else this.cookie({ look.bubble.copy(alpha = look.bubble.alpha * much) }, turn)

/** An hour on the bar: when it is, what it looks like and how warm it is. The one on the cookie says the last of that in big further up. */
@Composable
private fun Stop(m: Moment, color: Color, modifier: Modifier = Modifier, big: Boolean = false) {
    Column(modifier.width(48.dp).height(if (big) 78.dp else BAR.dp), verticalArrangement = Arrangement.spacedBy(if (big) 4.dp else 3.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!big) Say(m.label, words(11, 14, FontWeight.Medium), color, lines = 1)
        Sign(Glyphs.of(m.glyph), color, if (big) 26.dp else 21.dp)
        if (big) Say(m.label, words(12, 14, FontWeight.SemiBold), color, lines = 1)
        else Say(m.temp, words(15, 18, FontWeight.SemiBold), color, Modifier.offset(x = 1.5.dp), lines = 1)
    }
}

/** A finger on the hours takes the cookie along, or sends it to where it touched. [side] is where the first hour is, and [step] what's between two stops. */
fun Modifier.rolls(state: SkyState, scope: CoroutineScope, haptics: Haptics, side: Float, step: Float, held: (Boolean) -> Unit): Modifier = this.pointerInput(state) {
    val end = side * density
    awaitEachGesture {
        val down = awaitFirstDown()
        val wide = (size.width - 2 * end).coerceAtLeast(1f)
        fun hour(x: Float) = ((x - end) / wide * SPAN)
        val speed = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
        var moved = false
        val at = state.along.value
        // Picked up where it is, it stays under the finger; anywhere else it comes running.
        val grip = if (abs(hour(down.position.x) - at) < 2.4f) hour(down.position.x) - at else 0f
        while (true) {
            val e = awaitPointerEvent()
            val c = e.changes.firstOrNull { it.id == down.id } ?: break
            speed.addPosition(c.uptimeMillis, c.position)
            if (!moved && abs(c.position.x - down.position.x) > viewConfiguration.touchSlop) {
                moved = true
                held(true)
                state.pane.quick = true
            }
            if (!c.pressed) {
                if (moved) {
                    val v = speed.calculateVelocity().x / wide * SPAN
                    val to = (state.along.value + v * 0.09f).roundToInt()
                    scope.launch { state.rest(to, v.coerceIn(-60f, 60f)); state.pane.quick = false }
                } else {
                    // A tap goes to the stop that was meant.
                    haptics.play(Feel.STOP)
                    state.pane.quick = true
                    scope.launch { state.rest(((hour(down.position.x) / step).roundToInt() * step).toInt()); state.pane.quick = false }
                }
                break
            }
            if (moved) {
                val to = hour(c.position.x) - grip
                c.consume()
                scope.launch(start = CoroutineStart.UNDISPATCHED) { state.slide(to) }
            }
        }
        held(false)
    }
}
