package com.glasssky.app.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Skies
import com.glasssky.app.sky.WindowEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/** The window, and what keeps it going. */
@Stable
class Pane(val skies: Skies) {
    var engine by mutableStateOf(WindowEngine(skies))
        private set

    /** Goes up by one whenever there's something new to see. */
    internal var frame by mutableIntStateOf(0)

    /** The same for what's seen through glass on a TV. Out of focus nobody can tell whether a cloud has moved, so a few times a second will do, unless it's becoming another sky. */
    internal var slow by mutableIntStateOf(0)
        private set

    internal fun next() {
        frame++
        if (way < 1f || quick || engine.there < 1f || frame % 12 == 0) slow = frame
    }

    /** Something else is in front of it, so nothing has to move. */
    var covered = false

    /** Somebody's moving through the day right now: as smooth as it gets. */
    var quick = false

    /** There's a finger on something that moves sideways by itself. */
    var busy = false

    /** How long it's been going, in seconds. */
    var time = 0f
        private set

    /** On a TV half as many pictures a second do. */
    var easy = false

    private var old: Scene? = null
    private var way = 1f
    private var last: Scene? = null

    /** What's outside, somewhere between two hours. */
    var outside: () -> Triple<Scene, Scene, Float>? = { null }

    /** The next thing that's outside comes in softly, because it's somewhere else or some other day. */
    fun elsewhere() {
        old = last
        way = 0f
    }

    /** The sky that's on its way out, which is still needed until it's gone. */
    fun leaving(): Set<com.glasssky.app.sky.Sky> = setOfNotNull(old?.sky, last?.sky)

    internal fun apply(f: Float) {
        time += f / 30f
        val (a, b, t) = outside() ?: return
        val now = if (t < 0.5f) a else b
        val from = old
        if (way < 1f && from != null) {
            // Not before there's something to come in.
            if (skies[now.sky] != null) way = (way + f / 18f).coerceAtMost(1f)
            engine.set(from, now, way)
            if (way >= 1f) old = null
        } else {
            engine.set(a, b, t)
            last = now
        }
        engine.step(f)
        if (engine.there < 1f) engine.there = (engine.there + f / 12f).coerceAtMost(1f)
    }

    /** Another kind of glass, or other pictures: what's on it is worked out anew. */
    suspend fun again() {
        settled = false
        settle()
    }

    /** Where the landmark stands: [x] and [y] are in dp, and [size] is how big a unit of it is. */
    fun stand(x: Float, y: Float, size: Float, density: Float) {
        val was = engine.ground
        if (was != null && kotlin.math.abs(was.x - x) < 0.5f && kotlin.math.abs(was.y - y) < 0.5f && kotlin.math.abs(was.size - size) < 0.005f || wide <= 0f) return
        val g = com.glasssky.app.sky.Ground(x, y, size)
        engine.ground = g
        engine.polished()
        skies.room(g, wide, density)
        scope?.launch { skies.raise() }
        frame++
    }

    /** How much of it there is, from 0 to 1. */
    fun stood(much: Float) {
        if (engine.stood == much) return
        engine.stood = much
        frame++
    }

    /** The same for the moon. */
    fun moonlight(much: Float) {
        if (engine.moonlight == much) return
        engine.moonlight = much
        frame++
    }

    /** Whether there's to be anything out there. */
    fun sights(on: Boolean) {
        if (skies.landmarks == on) return
        skies.landmarks = on
        scope?.launch { skies.raise() }
        frame++
    }

    internal var scope: kotlinx.coroutines.CoroutineScope? = null

    /** How big it is, in dp. */
    internal var wide = 0f
    internal var tall = 0f
    private var settled = false

    /**
     * It has been raining for a while already when somebody first looks out.
     * That takes a tenth of a second to work out, so not while a frame waits.
     */
    suspend fun settle(where: CoroutineContext = Dispatchers.Default) {
        val (a, b, t) = outside() ?: return
        if (settled || wide <= 0f) return
        settled = true
        val e = withContext(where) {
            WindowEngine(skies).apply {
                resize(wide, tall)
                ground = engine.ground
                stood = engine.stood
                set(a, b, t)
                if (lively || a.wet > 0f || a.snow > 0f) settle(700)
            }
        }
        e.there = 0f
        // That can have been laid out in the meantime.
        e.ground = engine.ground
        e.stood = engine.stood
        e.moonlight = engine.moonlight
        e.polished()
        engine = e
        frame++
    }
}

/**
 * Draws the window over all of the space there is. It moves at up to 60 frames
 * a second while something runs down it, and at half of that for clouds.
 */
@Composable
fun Modifier.window(pane: Pane): Modifier {
    LaunchedEffect(pane) {
        var was = 0L
        var due = 0f
        while (true) {
            withFrameNanos { t ->
                val dt = if (was == 0L) 0f else ((t - was) / 1e9f).coerceIn(0f, 0.1f)
                was = t
                due += dt
                val pace = if (pane.quick) 0f else if (pane.engine.lively && !pane.easy) 0.0155f else 0.032f
                if (!pane.covered && due >= pace) {
                    pane.apply(due * 30f)
                    due = 0f
                    pane.next()
                }
            }
        }
    }
    val density = LocalDensity.current.density
    val outside = LocalOutside.current
    val scope = rememberCoroutineScope()
    pane.scope = scope
    return this.onSizeChanged {
        pane.wide = it.width / density
        pane.tall = it.height / density
        scope.launch {
            pane.skies.turn(it.width > it.height * 1.15f)
            pane.settle()
        }
    }.drawBehind {
        pane.frame
        fun DrawScope.window() = drawIntoCanvas { canvas ->
            val c = canvas.nativeCanvas
            val e = pane.engine
            e.resize(size.width / density, size.height / density)
            c.save()
            c.scale(density, density)
            e.draw(c)
            c.restore()
        }
        // Glass that lies on it looks through it.
        if (outside != null) outside.take(this) { window() } else window()
    }.onGloballyPositioned { outside?.at = it.positionInRoot() }
}

/**
 * A finger on the glass takes the fog off, wherever it goes. Going sideways
 * that's all it does, and what it touches on the way isn't pressed. Up and
 * down it moves the page as well, and leaves its trace on the glass doing so.
 */
fun Modifier.wipe(pane: Pane, tap: (Offset) -> Boolean = { false }, on: () -> Boolean): Modifier = this.pointerInput(pane) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!on()) return@awaitEachGesture
        val wide = 42f
        var at = down.position
        var going = false
        var mine = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                // Only touched, and there was nothing to press there: that takes some off too, unless it was meant for what's outside.
                // What's on the window gets to say first if it was meant.
                if (!going && awaitPointerEvent(PointerEventPass.Final).changes.none { it.id == down.id && it.isConsumed } && !tap(at)) pane.engine.wipe(at.x / density, at.y / density, at.x / density, at.y / density, wide)
                break
            }
            val far = (change.position - down.position).getDistance()
            if (!going && far > viewConfiguration.touchSlop) {
                // Somebody else's finger, for something that goes sideways too.
                if (pane.busy || !on()) break
                going = true
                pane.engine.held = true
                val by = change.position - down.position
                mine = kotlin.math.abs(by.x) > kotlin.math.abs(by.y) * 1.2f
            }
            if (going) {
                if (change.positionChange() != Offset.Zero) {
                    pane.engine.wipe(at.x / density, at.y / density, change.position.x / density, change.position.y / density, wide)
                    at = change.position
                }
                if (mine) change.consume()
            }
        }
        pane.engine.held = false
    }
}
