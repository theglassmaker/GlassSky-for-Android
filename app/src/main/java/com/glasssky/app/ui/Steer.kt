package com.glasssky.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.abs

/** Something a remote can go to. */
private class Thing(var at: Rect, val ok: () -> Unit, val side: ((Int) -> Boolean)?, val seen: ((Rect) -> Unit)?)

/**
 * Goes from one thing on the screen to the next with a remote, by where they
 * are: down is whatever's below. What it's on grows a little and has the
 * strong color, there's no frame around anything.
 */
@Stable
class Steer(first: Any? = null, tv: Boolean = false, private val loose: Boolean = false) {
    private val all = LinkedHashMap<Any, Thing>()
    var on by mutableStateOf(first)

    /** Away from a TV nothing's marked before a key has been pressed: with a finger there's no need to. */
    var shown by mutableStateOf(tv)

    fun put(key: Any, at: Rect, ok: () -> Unit, side: ((Int) -> Boolean)?, seen: ((Rect) -> Unit)?) {
        all[key] = Thing(at, ok, side, seen)
    }

    fun drop(key: Any) {
        all.remove(key)
        if (on == key) on = null
    }

    val empty: Boolean get() = all.isEmpty()
    operator fun contains(key: Any) = key in all

    fun ok(): Boolean {
        val t = all[on] ?: return false
        t.ok()
        return true
    }

    /** Whether there was anywhere to go. */
    fun go(dx: Int, dy: Int): Boolean {
        val from = all[on]
        if (from == null) {
            // The one that's the farthest up, and there the farthest left.
            val (k, t) = all.entries.minByOrNull { it.value.at.top * 4 + it.value.at.left }?.toPair() ?: return false
            on = k
            t.seen?.invoke(t.at)
            return true
        }
        if (dx != 0 && from.side?.invoke(dx) == true) return true
        val a = from.at
        val there = all.entries.filter { (k, t) ->
            k != on && when {
                dx > 0 -> t.at.center.x > a.center.x && t.at.left >= a.right - a.width * 0.3f
                dx < 0 -> t.at.center.x < a.center.x && t.at.right <= a.left + a.width * 0.3f
                dy > 0 -> t.at.center.y > a.center.y && t.at.top >= a.bottom - a.height * 0.4f
                else -> t.at.center.y < a.center.y && t.at.bottom <= a.top + a.height * 0.4f
            }
        }
        // Sideways it's only what's really beside it, unless there's nothing and [loose] says to look further.
        val beside = if (dx == 0) there else there.filter { gap(a.top, a.bottom, it.value.at.top, it.value.at.bottom) <= 0f }.ifEmpty { if (loose) there else emptyList() }
        val (k, t) = beside.minByOrNull { (_, t) ->
            val b = t.at
            // How far it is that way, and how far off to the side.
            val (far, off) = if (dx != 0) (if (dx > 0) b.left - a.right else a.left - b.right) to gap(a.top, a.bottom, b.top, b.bottom) + abs(a.center.y - b.center.y) * 0.05f
            else (if (dy > 0) b.top - a.bottom else a.top - b.bottom) to gap(a.left, a.right, b.left, b.right) + abs(a.center.x - b.center.x) * 0.05f
            far.coerceAtLeast(0f) + off * 2f
        }?.toPair() ?: return false
        on = k
        t.seen?.invoke(t.at)
        return true
    }

    private fun gap(a0: Float, a1: Float, b0: Float, b1: Float) = maxOf(0f, b0 - a1, a0 - b1)
}

/** From 0 to 1 as the remote gets to [key]. */
@Composable
fun Steer.glow(key: Any): State<Float> = animateFloatAsState(if (shown && on == key) 1f else 0f, spring(0.9f, 700f), label = "glow")

/**
 * Lets a remote go here. [side] is asked first when it's left or right, and
 * says whether that meant something, and [seen] is told where this is when
 * it's gone to, so that a list can move.
 */
fun Modifier.steer(steer: Steer, key: Any, grow: Float = 0.045f, side: ((Int) -> Boolean)? = null, seen: ((Rect) -> Unit)? = null, ok: () -> Unit): Modifier = composed {
    val act by rememberUpdatedState(ok)
    val turn by rememberUpdatedState(side)
    val look by rememberUpdatedState(seen)
    val far by animateFloatAsState(if (steer.shown && steer.on == key) 1f else 0f, spring(0.55f, 420f), label = "steer")
    DisposableEffect(steer, key) { onDispose { steer.drop(key) } }
    this.onGloballyPositioned { c -> steer.put(key, Rect(c.positionInRoot(), androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat())), { act() }, if (side == null) null else { d -> turn?.invoke(d) == true }, if (seen == null) null else { r -> look?.invoke(r) }) }.graphicsLayer {
        scaleX = 1f + grow * far
        scaleY = 1f + grow * far
    }
}

/** The colors of something the remote is on. */
fun Look.lit(much: Float): Look = if (much <= 0f) this else copy(ink = lerp(ink, onBubble, much), bar = lerp(bar, onBubble, much), tile = lerp(tile, bubble, much))

/** The same on a page. */
fun Look.lifted(much: Float): Look = if (much <= 0f) this else copy(ink = lerp(ink, onHot, much), bar = lerp(bar, onHot, much), card = lerp(card, hot, much), step = lerp(step, hot, much))
