package com.glasssky.app.ui

import android.os.Build
import android.view.RoundedCorner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Theme
import com.glasssky.app.data.Updates
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min

/*
 * How a page opens and closes. The tile that was tapped gets bigger until it's
 * the page. What's on both of them, its name, the number and the picture, goes
 * from its place on the one to its place on the other. Everything else is only
 * there while there's room for it. It's the same piece all the way: in
 * Material Glass that's a piece of glass, with the sky out of focus behind it.
 */

/** Slow enough to be followed, and it only just goes past its end. */
private val In: AnimationSpec<Float> = spring(0.80f, 240f, 0.0004f)
private val Out: AnimationSpec<Float> = spring(0.84f, 260f, 0.0012f)

/** What's on a tile and on its page too: what it's called, the number, the big words, and the picture. */
enum class Part { LABEL, NUMBER, HEAD, SIGN }

/** The tile that something's on, and whether that's only a copy of it that's on its way to being a page. */
val LocalSpot = staticCompositionLocalOf<Spot?> { null }
val LocalCopy = staticCompositionLocalOf { false }

/** What everything on a page has to know while that's on its way: where it comes from, and how far it is. */
@Stable
class Travel(val spot: Spot, val rect: () -> Rect, val open: () -> Float, val full: () -> Size) {
    /** The page itself. */
    var root: LayoutCoordinates? = null

    /** It's there, and nothing has to go anywhere any more. */
    val done: Boolean get() = open().let { it >= 0.9996f && it <= 1.0004f }

    /** Where something is on the page once that's open. */
    fun home(of: LayoutCoordinates?): Rect? = root?.takeIf { it.isAttached }?.let { r -> of?.takeIf { it.isAttached }?.let { r.localBoundingBoxOf(it, false) } }

    /** Where it is on the tile. */
    fun from(part: Part): Rect? = spot.part(part)

    /** How much bigger the tile already is, and how much smaller the page still. */
    val up: Float get() = rect().width / spot.own.width.coerceAtLeast(1f)
    val down: Float get() = rect().width / full().width.coerceAtLeast(1f)

    /**
     * How far a part of the tile is on its way. At first it stays right where
     * it is, until the words next to it are gone: it doesn't go through them.
     * And it's there before the page's own words come, for the same reason.
     */
    val part: Float get() = soft(0.08f, 0.72f, open())

    /** Where something is right now that was at [a] on the tile and goes [to] a place on the page. Both of them move themselves. */
    fun fly(a: Rect, to: Rect): Rect {
        val r = rect()
        val own = spot.own
        val u = up
        val d = down
        val e = part
        // What fills the tile also fills the glass while that's on its way to another shape.
        val foot = if (a.width > own.width * 0.97f && a.height > own.height * 0.97f) r.bottom else r.top + a.bottom * u
        return Rect(
            mix(r.left + a.left * u, r.left + to.left * d, e), mix(r.top + a.top * u, r.top + to.top * d, e),
            mix(r.left + a.right * u, r.left + to.right * d, e), mix(foot, r.top + to.bottom * d, e)
        )
    }

    /** The same for one of the parts. */
    fun now(part: Part, to: Rect): Rect? = from(part)?.let { fly(it, to) }
}

val LocalTravel = staticCompositionLocalOf<Travel?> { null }

/**
 * How far the page is open when it has a part of the tile all to itself. Up to
 * there both of them are in the same place, and the one goes over into the
 * other: a number without its unit into the one with it, for example. If one
 * of them were only swapped for the other, that would be a jump.
 */
private const val HANDS = 0.05f

/** Says that this is one of the parts of a tile that its page has as well. The one on the copy stays until the one on the page is there. */
@Composable
fun Modifier.on(part: Part): Modifier {
    val spot = LocalSpot.current ?: return this
    if (!LocalCopy.current) return this.onGloballyPositioned { spot.parts[part] = it }
    return this.graphicsLayer { fade(if (spot.takes[part] == true) 0f else if (spot.homes[part] == true) 1f - soft(HANDS, HANDS * 1.5f, spot.travel?.open?.invoke() ?: 0f) else 1f) }
}

/** Only so that where something is can be told apart from where it's drawn. */
private val Plain = Modifier.layout { it, limits -> it.measure(limits).let { p -> layout(p.width, p.height) { p.place(0, 0) } } }

/**
 * Something on a page. A [part] comes from where it is on the tile, and is
 * [scale] times as big there. If it isn't quite the [same] thing, it comes in
 * on its way. Everything else grows along with the page once there's room for
 * it, and what's [late] comes a little after the rest.
 */
@Composable
fun Modifier.goes(part: Part? = null, scale: Float = 0f, same: Boolean = true, late: Int = 0): Modifier {
    val t = LocalTravel.current ?: return this
    val own = part?.takeIf { t.spot.has(it) }
    if (own != null && same) DisposableEffect(t.spot, own) { onDispose { t.spot.homes.remove(own) } }
    var at by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // The tile only lets go of it once there's a place for it here.
    return this.onGloballyPositioned { at = it; if (own != null && same) t.spot.homes[own] = true }.then(Plain).graphicsLayer {
        val p = t.open()
        if (t.done) return@graphicsLayer
        val to = t.home(at)
        if (to == null || to.height <= 0f) {
            alpha = 0f
            return@graphicsLayer
        }
        transformOrigin = TransformOrigin(0f, 0f)
        val a = own?.let { t.from(it) }
        if (a != null) {
            val now = t.fly(a, to)
            val small = if (scale > 0f) scale else a.height / to.height
            val k = mix(small * t.up, t.down, t.part)
            // The same words are a little wider or narrower at another size. Every letter starts out on top of the one that it was.
            val like = same && to.width > 0f && a.width / to.width / small in 0.8f..1.25f
            scaleX = if (like) now.width / to.width else k
            scaleY = k
            translationX = now.left - to.left
            translationY = now.center.y - to.height * k / 2 - to.top
            fade(if (same) soft(0f, HANDS, p) else soft(0.03f, 0.42f, p))
        } else {
            val r = t.rect()
            val k = r.width / t.full().width.coerceAtLeast(1f)
            // It starts coming when the last of the tile's own words are about to go, so that there's never a page with nothing on it.
            val seen = soft(0.26f + late * 0.045f, (0.80f + late * 0.045f).coerceAtMost(0.98f), p)
            scaleX = k
            scaleY = k
            translationX = r.left + k * to.left - to.left
            translationY = r.top + k * to.top - to.top + (1f - seen) * 12.dp.toPx()
            fade(seen)
        }
    }
}

/** The same for several things at once that go together. */
@Composable
fun Goes(modifier: Modifier = Modifier, part: Part? = null, scale: Float = 0f, same: Boolean = true, late: Int = 0, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.goes(part, scale, same, late)) { val all = this; CompositionLocalProvider(LocalTravel provides null) { all.content() } }

/**
 * A picture on a page that the small one on the tile turns into. [draw] gets
 * where it is right now, and how much of a page this is already.
 */
@Composable
fun Turns(modifier: Modifier, part: Part = Part.SIGN, content: @Composable BoxScope.() -> Unit = {}, draw: DrawScope.(Rect, Float) -> Unit) {
    val t = LocalTravel.current
    if (t == null || !t.spot.has(part)) return Box(modifier.goes().drawBehind { draw(Rect(Offset.Zero, size), 1f) }, content = content)
    DisposableEffect(t.spot, part) { onDispose { t.spot.homes.remove(part) } }
    var at by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // It's drawn where it is right now, and that's not where the box is. So each piece of it fades by itself.
    Box(modifier.onGloballyPositioned { at = it; t.spot.homes[part] = true }.graphicsLayer { fade(soft(0f, HANDS, t.open())) }.drawBehind {
        if (t.done) return@drawBehind draw(Rect(Offset.Zero, size), 1f)
        val to = t.home(at) ?: return@drawBehind
        val now = t.now(part, to) ?: return@drawBehind
        draw(now.translate(-to.left, -to.top), t.part)
    }, content = content)
}

/** The page that's open, and how far. */
@Stable
class Opening(page: Page?) {
    /** The one that's there, even if nothing of it can be seen yet or any more. */
    var shown by mutableStateOf(page)

    /** It has taken the place of what it grows out of. */
    var on by mutableStateOf(page != null)
    val way = Animatable(if (page != null) 1f else 0f, 0.0004f)

    /** How much of what's under it there still is, for what goes away when a page comes. */
    val left: Float get() = if (on) (1f - way.value * 3f).coerceIn(0f, 1f) else 1f
}

@Composable
fun rememberOpening(state: SkyState, spots: Spots, away: Boolean = false, home: () -> Unit = { state.home() }): Opening {
    val page = state.page
    val o = remember { Opening(page) }
    val focus = LocalFocusManager.current
    LaunchedEffect(page) {
        if (page != null) {
            if (o.shown != page) {
                o.on = false
                spots.shown = null
                o.way.snapTo(0f)
                o.shown = page
            }
            if (!o.on) {
                // It's put together while nothing moves yet, and only then does it take the tile's place.
                repeat(2) { withFrameNanos { } }
                o.on = true
                spots.shown = spots.from
            }
            o.way.animateTo(1f, In)
            state.pane.covered = true
        } else {
            state.pane.covered = false
            // The keyboard goes with the page, and not after it.
            focus.clearFocus()
            o.way.animateTo(0f, Out)
            o.on = false
            spots.shown = null
            o.shown = null
        }
    }
    PredictiveBackHandler(page != null || state.day != null || away) { swipe ->
        try {
            swipe.collect { if (page != null) o.way.snapTo(1f - it.progress * 0.13f) }
            if (page != null) state.open(null) else if (state.day != null) state.show(null) else home()
        } catch (e: CancellationException) {
            o.way.animateTo(1f, In)
            throw e
        }
    }
    return o
}

/** A tap on the moon leads to its page, and the page comes out of it. Whether it was the moon that was meant. */
fun moonAt(at: Offset, state: SkyState, spots: Spots, haptics: Haptics, density: Float): Boolean {
    val m = state.pane.engine.moon ?: return false
    val c = Offset(m.x, m.y) * density
    if ((at - c).getDistance() > (m.r + 12) * density) return false
    haptics.play(Feel.OPEN)
    spots["luna"].let { it.at = Rect(c, m.r * density); it.corners = Corners(m.r.dp); it.whole = Part.SIGN }
    spots.from = "luna"
    state.open(Page.MOON)
    return true
}

/** Only there while [on] says so. When it isn't, nobody can touch it either: something that can't be seen would still take what's meant for the thing under it. */
fun Modifier.there(on: () -> Boolean): Modifier = this.layout { it, limits ->
    val p = it.measure(limits)
    layout(p.width, p.height) { if (on()) p.place(0, 0) }
}

/** What's behind a page goes back a little and away while it comes. */
fun Modifier.back(opening: Opening): Modifier = this.graphicsLayer {
    val p = if (opening.on) opening.way.value.coerceIn(0f, 1f) else 0f
    if (p > 0f) {
        val k = 1f - 0.055f * p
        scaleX = k
        scaleY = k
        fade(1f - soft(0.12f, 0.72f, p))
    }
}

fun soft(from: Float, to: Float, v: Float): Float = ((v - from) / (to - from)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/** How round the corners of the screen are, in pixels. */
@Composable
private fun rememberScreenCorner(): Float {
    val view = LocalView.current
    val usual = with(LocalDensity.current) { 30.dp.toPx() }
    return remember(view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) usual
        else view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()?.takeIf { it > 0f } ?: usual
    }
}

/**
 * The page that's open. [content] is what's on it, as big as the screen: it's
 * drawn as much smaller as the page still is, and what was on the tile as much
 * bigger, until the one has become the other.
 */
@Composable
fun Grown(state: SkyState, look: Look, spots: Spots, opening: Opening, content: @Composable () -> Unit) {
    val spot = spots[spots.from ?: "places"]
    val screen = rememberScreenCorner()
    var pull by remember { mutableFloatStateOf(0f) }
    // Lists also move by themselves, when a remote goes through them. That's not somebody pulling.
    val finger = remember { booleanArrayOf(false) }
    val scope = rememberCoroutineScope()
    val far = with(LocalDensity.current) { 96.dp.toPx() }
    // Pulled down from its top, it lets go.
    val drag = remember(opening.shown) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pull <= 0f || available.y >= 0f) return Offset.Zero
                val take = maxOf(available.y, -pull)
                pull += take
                return Offset(0f, take)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput || !finger[0]) return Offset.Zero
                pull += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull <= 0f) return Velocity.Zero
                val lets = pull > far || available.y > 1800f
                // It goes on from where it was let go.
                if (lets) {
                    opening.way.snapTo((opening.way.value - lift(pull, far)).coerceIn(0f, 1f))
                    pull = 0f
                    state.open(null)
                } else scope.launch { androidx.compose.animation.core.animate(pull, 0f, animationSpec = spring(0.8f, 380f)) { v, _ -> pull = v } }
                return available
            }
        }
    }
    var full by remember { mutableStateOf(Size.Zero) }
    fun open(): Float = opening.way.value - lift(pull, far)
    fun rect(): Rect {
        val from = spot.now() ?: Rect(full.width * 0.4f, full.height * 0.4f, full.width * 0.6f, full.height * 0.6f)
        val p = open()
        return Rect(mix(from.left, 0f, p), mix(from.top, 0f, p), mix(from.right, full.width, p), mix(from.bottom, full.height, p))
    }
    val travel = remember(spot, opening) { Travel(spot, ::rect, ::open) { full } }
    DisposableEffect(travel) { spot.travel = travel; onDispose { spot.travel = null } }
    Box(
        Modifier.fillMaxSize().onSizeChanged { full = Size(it.width.toFloat(), it.height.toFloat()) }.pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }.pointerInput(Unit) {
            awaitPointerEventScope { while (true) finger[0] = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed } }
        }.then(BodyElement(spot, look, screen, opening, ::rect, ::open))
    ) {
        // What was on the tile stays with it while it leaves.
        if (spot.now() != null && spot.content != null) with(LocalDensity.current) {
            val own = spot.own
            Box(Modifier.size(own.width.toDp(), own.height.toDp()).graphicsLayer {
                val r = rect()
                val k = r.width / own.width
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = k
                scaleY = k
                translationX = r.left
                translationY = r.top
                fade(1f - soft(0.03f, 0.30f, open()))
            }) { CompositionLocalProvider(LocalStill provides true, LocalCopy provides true, LocalSpot provides spot) { spot.content?.invoke() } }
        }
        // Not every page has something on it that scrolls. This takes a pull wherever nobody else does, and passes all of it on.
        val any = rememberScrollableState { 0f }
        Box(Modifier.fillMaxSize().graphicsLayer {
            // The moon on the window may be behind something. This one is in front of everything, so it has to go before it gets there.
            fade(if (spot.whole != null) soft(0f, 0.2f, open()) else 1f)
        }.onGloballyPositioned { travel.root = it }.nestedScroll(drag).scrollable(any, Orientation.Vertical)) { CompositionLocalProvider(LocalStill provides true, LocalTravel provides travel, content = content) }
    }
}

/** How much of the way back a pull is. */
private fun lift(pull: Float, far: Float) = (pull / far * 0.09f).coerceAtMost(0.2f)

private data class BodyElement(val spot: Spot, val look: Look, val screen: Float, val opening: Opening, val rect: () -> Rect, val open: () -> Float) : ModifierNodeElement<BodyNode>() {
    override fun create() = BodyNode(this)
    override fun update(node: BodyNode) {
        node.of = this
        node.invalidateDraw()
    }
}

/** What a page is made of while it's on its way, and once it's there. */
private class BodyNode(var of: BodyElement) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private val piece = Piece()
    private val path = Path()
    private val corners = FloatArray(4)
    override fun onDetach() = piece.free()

    override fun ContentDrawScope.draw() {
        if (!of.opening.on) return
        val p = of.open()
        val r = of.rect()
        val look = of.look
        val spot = of.spot
        val done = p >= 0.9996f && p <= 1.0004f
        val t = soft(0f, 0.7f, p)
        val most = min(r.width, r.height) / 2
        val c = spot.corners
        corners[0] = mix(c.topLeft.toPx(), of.screen, t).coerceIn(0f, most)
        corners[1] = mix(c.topRight.toPx(), of.screen, t).coerceIn(0f, most)
        corners[2] = mix(c.bottomRight.toPx(), of.screen, t).coerceIn(0f, most)
        corners[3] = mix(c.bottomLeft.toPx(), of.screen, t).coerceIn(0f, most)
        // Words have no tile under them, and the round button stays where it is: there it has to come from nothing.
        val bare = spot.color.alpha <= 0.01f || spot.content == null
        val much = if (bare) soft(-0.02f, 0.10f, p) else 1f
        val out = if (Faces.theme == Theme.GLASS) currentValueOf(LocalOutside) else null
        if (out != null && out.ready) {
            val from = if (bare) look.sheet.copy(alpha = look.tile.alpha) else spot.color
            if (done) corners.fill(0f)
            piece.draw(
                this, requireGraphicsContext(), if (done) Rect(Offset.Zero, size) else r, corners,
                Made(lerp(from, look.sheet, soft(0f, mix(0.8f, 0.45f, spot.lit), p)), look.ink, look.dark, 1f - soft(0.82f, 0.99f, p)), much
            ) { out.show(this, Offset.Zero, soft(0.04f, 0.8f, p)) }
        } else if (done) drawRect(look.page) else drawPath(path.over(r, corners), lerp(if (bare) look.page else spot.color, look.page, soft(0f, 0.5f, p)), alpha = much)
        if (done) drawContent() else clipPath(path.over(r, corners)) { this@draw.drawContent() }
    }

    private fun Path.over(r: Rect, c: FloatArray): Path = apply {
        rewind()
        addRoundRect(RoundRect(r, CornerRadius(c[0]), CornerRadius(c[1]), CornerRadius(c[2]), CornerRadius(c[3])))
    }
}

/**
 * The round button at the top. It leads to the places, and while there's a
 * page up it closes that: its two bars turn into a cross, and it gets the
 * shape and the color everything strong has here. It's always in the same
 * place, and there to be touched from the first moment on.
 */
@Composable
fun Key(state: SkyState, look: Look, behind: Behind, spots: Spots, opening: Opening, modifier: Modifier = Modifier, high: Dp = 52.dp, lit: Float = 0f, shut: Boolean = true, own: Boolean = true, strength: () -> Float = { 1f }) {
    fun k() = if (shut && opening.on) opening.way.value.coerceIn(0f, 1.15f) else 0f
    // [own] is whether the places grow out of this one.
    val spot = spots["places"].also { if (own) { it.color = look.tint; it.corners = Corners(high / 2) } }
    val there = { if (shut) strength() else strength() * opening.left }
    val tint = lerp(look.tint, look.bubble, lit)
    val ink = lerp(look.on, look.onBubble, lit)
    val strong = if (look.theme == Theme.GLASS) look.hot.copy(alpha = 0.94f) else look.hot
    Box(modifier.there { there() > 0.01f }.size(high).graphicsLayer {
        val a = there()
        fade(a)
        val big = (0.6f + 0.4f * a) * (1f + 0.08f * k())
        scaleX = big
        scaleY = big
    }.onGloballyPositioned { if (own) spot.at = it.boundsInRoot() }.press(if (state.page == null) "Your places and settings" else "Close", 0.9f, if (state.page == null) Feel.OPEN else Feel.SHUT) {
        if (state.page != null) state.open(null) else {
            spots.from = "places"
            state.open(Page.PLACES)
        }
    }, contentAlignment = Alignment.Center) {
        if (look.theme == Theme.SEA) {
            Box(Modifier.fillMaxSize().glass(behind, { Made(tint, ink, look.dark) }, high / 2, strength = { 1f - k() }))
            Box(Modifier.fillMaxSize().cookie({ strong.copy(alpha = strong.alpha * soft(0f, 0.6f, k())) }, { -90f }))
        } else Box(Modifier.fillMaxSize().glass(behind, { soft(0f, 0.8f, k()).let { t -> Made(lerp(tint, strong, t), ink, look.dark, bend = 35.dp, edge = 22.dp, inkTo = look.onHot, turned = t) } }, high / 2, cookie = { soft(0.05f, 0.85f, k()) }, turn = { -90f - 77f * (1f - k()) }))
        val news by Updates.state.collectAsState()
        val told by animateFloatAsState(if (own && Updates.release(news) != null) 1f else 0f, spring(0.5f, 300f), label = "news")
        if (told > 0.01f) Box(Modifier.align(Alignment.TopEnd).size(high * 0.28f).graphicsLayer { val a = told * (1f - k()).coerceIn(0f, 1f); scaleX = a; scaleY = a }.cookie({ look.hot }, { -90f }))
        Box(Modifier.size(high * 0.46f).drawBehind {
            val t = k()
            val color = lerp(ink, look.onHot, soft(0f, 0.6f, t))
            val u = size.width / 24f
            val w = mix(17.6f, 19.5f, t) * u
            val h = mix(7f, 3.1f, soft(0f, 0.8f, t)).coerceAtLeast(3f) * u
            for (n in 0..1) rotate((if (n == 0) 45f else -45f) * t + 90f * t) {
                val y = (if (n == 0) -4.75f else 4.75f) * (1f - t.coerceAtMost(1f)) * u
                drawRoundRect(color, Offset(center.x - w / 2, center.y + y - h / 2), Size(w, h), CornerRadius(min(h / 2, 2.7f * u)))
            }
        })
    }
}
