package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The four corners of something, each as round as it is. */
data class Corners(val topLeft: Dp, val topRight: Dp, val bottomRight: Dp, val bottomLeft: Dp) {
    constructor(all: Dp) : this(all, all, all, all)
    fun shape() = RoundedCornerShape(topLeft, topRight, bottomRight, bottomLeft)
}

/** One of a stack: round at the ends of it, and nearly square where it meets the next. */
fun stacked(i: Int, n: Int, big: Dp = 28.dp, small: Dp = 10.dp) = Corners(if (i == 0) big else small, if (i == 0) big else small, if (i == n - 1) big else small, if (i == n - 1) big else small)

fun Path.box(size: Size, a: Float, b: Float, c: Float, d: Float): Path = apply {
    rewind()
    addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(a), CornerRadius(b), CornerRadius(c), CornerRadius(d)))
}

/** A flat shape behind something. */
fun Modifier.fill(color: () -> Color, corners: Corners): Modifier = composed {
    val path = remember { Path() }
    this.drawBehind { drawPath(path.box(size, corners.topLeft.toPx(), corners.topRight.toPx(), corners.bottomRight.toPx(), corners.bottomLeft.toPx()), color()) }
}

@Composable
fun Say(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, lines: Int = Int.MAX_VALUE, align: TextAlign = TextAlign.Start) = remember(text) { whole(text) }.let { t ->
    // Whoever has it read out loud gets it the way it's written.
    BasicText(t, if (t == text) modifier else modifier.clearAndSetSemantics { this.text = androidx.compose.ui.text.AnnotatedString(text) }, style.copy(color = color, textAlign = align), overflow = TextOverflow.Ellipsis, maxLines = lines)
}

/** Goes [by] further out on both sides than there's room for, so that what grows in a list isn't cut off by it. */
fun Modifier.bleed(by: Dp): Modifier = this.layout { it, limits ->
    val e = by.roundToPx()
    val p = it.measure(limits.copy(minWidth = limits.minWidth + 2 * e, maxWidth = limits.maxWidth + 2 * e))
    layout(p.width - 2 * e, p.height) { p.place(-e, 0) }
}

/** Gives in a little under a finger, and comes back with a bounce. */
fun Modifier.press(says: String?, deep: Float = 0.965f, feel: Feel? = Feel.TAP, on: () -> Unit): Modifier = composed {
    val size = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val act by rememberUpdatedState(on)
    fun go() {
        feel?.let { haptics.play(it) }
        act()
    }
    this.graphicsLayer {
        scaleX = size.value
        scaleY = size.value
    }.semantics(mergeDescendants = true) {
        role = Role.Button
        if (says != null) contentDescription = says
        onClick { go(); true }
    }.pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                val down = scope.launch { size.animateTo(deep, spring(0.7f, 900f)) }
                tryAwaitRelease()
                scope.launch { down.join(); size.animateTo(1f, spring(0.42f, 520f)) }
            },
            onTap = { go() }
        )
    }
}

/**
 * How much of something there is to see, for words and for whatever else
 * doesn't lie on top of each other. Each piece fades by itself then. A picture
 * of all of them that fades as one has nothing in it yet the first time it's
 * drawn, so new words would be gone for a moment before they're there.
 */
fun GraphicsLayerScope.fade(much: Float) {
    alpha = much.coerceIn(0f, 1f)
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/**
 * Comes up from a little below whenever [key] changes, without waiting for
 * what was there to leave. If it changes again right away, because somebody
 * goes through the hours, it only gives a little: something that comes in anew
 * all the time can't be read. [late] is how far it is on its way when there's
 * something to see of it, so that what was there can go first.
 */
@Composable
fun Rise(key: Any?, modifier: Modifier = Modifier, late: Float = 0f, content: @Composable () -> Unit) {
    val first = remember { booleanArrayOf(true) }
    val last = remember { longArrayOf(0L) }
    // A new one for every new key, that begins where it should. Set back to that first, the old one would still be where it was for a moment, and there'd be nothing to see.
    val way = remember(key) {
        val now = android.os.SystemClock.uptimeMillis()
        val from = if (first[0]) 1f else if (now - last[0] < 420) 0.62f else 0f
        if (!first[0]) last[0] = now
        first[0] = false
        Animatable(from)
    }
    LaunchedEffect(way) { if (way.value < 1f) way.animateTo(1f, spring(if (way.value > 0f) 1f else 0.6f, 300f)) }
    val low = with(LocalDensity.current) { 12.dp.toPx() }
    Box(modifier.graphicsLayer {
        val v = way.value
        fade((v - late) * 1.7f / (1f - late))
        translationY = (1f - v) * low
    }) { content() }
}

/**
 * Only [say]s something new when there is something new: the same words stay
 * where they are. The old ones go up and away while the new ones come, so
 * there's never a moment without any. Not when somebody goes through the hours,
 * though, or there would be nothing but words on their way.
 */
@Composable
fun Tell(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, lines: Int = Int.MAX_VALUE) {
    val shown = remember { arrayOf(text) }
    val last = remember { longArrayOf(0L) }
    val old = remember(text) {
        val now = android.os.SystemClock.uptimeMillis()
        shown[0].takeIf { it != text && it.isNotEmpty() && now - last[0] >= 420 }.also { if (shown[0] != text) last[0] = now; shown[0] = text }
    }
    val out = remember(text) { Animatable(if (old != null) 1f else 0f) }
    LaunchedEffect(text) { if (old != null) out.animateTo(0f, tween(105, easing = LinearEasing)) }
    Box(modifier) {
        Rise(text, late = if (old != null) 0.36f else 0f) { Say(remember(text) { knit(text) }, style, color, lines = lines) }
        val there by remember(text) { derivedStateOf { out.value > 0f } }
        // It takes no room, or everything below would wait for it to be gone.
        if (old != null && there) Box(Modifier.clearAndSetSemantics { }.layout { it, limits ->
            val p = it.measure(limits.copy(minWidth = 0, minHeight = 0))
            layout(0, 0) { p.placeWithLayer(0, 0) { fade(out.value); translationY = -(1f - out.value) * 9.dp.toPx() } }
        }) { Say(remember(old) { knit(old) }, style, color, lines = lines) }
    }
}

/** Whether this is one of the narrow phones, where three things next to each other have to move closer together. */
@Composable
fun slim(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 384

/** A single letter never ends a line, and a number stays with the words it belongs to. */
fun knit(s: String): String = whole(s.replace(Lone, "$1\u00A0").replace(Before, "$1\u00A0").replace(Sizes, "\u00A0"))

/**
 * With an apostrophe that's a letter, not a quotation mark. It looks the same,
 * and it's the only one that no phone ends a line at: Android 17 writes
 * "there’" on one line and "s" on the next, whatever else it's told.
 */
fun whole(s: String): String = if ('’' in s) s.replace(Inside, "\u02BC") else s
private val Inside = Regex("(?<=[A-Za-z])’(?=[A-Za-z])")
private val Lone = Regex("(?<![^ ])([AaI]) ")
private val Before = Regex("(?<![^ ])(at|by|to|until|around|about|from|of|over|than) (?=[−0-9])")
private val Sizes = Regex("(?<=[0-9]) (?=(mm|cm|m|km|in|ft|mi|m/s|km/h|mph|h|min|hours?|minutes?|days?|AM|PM)(?![A-Za-z]))")
