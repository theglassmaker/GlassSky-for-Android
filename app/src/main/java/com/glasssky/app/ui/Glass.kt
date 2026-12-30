package com.glasssky.app.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Theme
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/*
 * Glass. In Material Glass everything on the window is a piece of it: the
 * tiles, the hours, the buttons, and the pages that grow out of them. It's
 * see-through and colored, what's behind it is out of focus and bent toward
 * its edge, and it catches a little light all the way round.
 *
 * The tiles and the pages look at the window ([Outside]): it's put out of
 * focus once, small, and every piece takes its part of that. What floats over
 * all of it, the hours and the buttons, looks at the page instead ([Behind]),
 * which is recorded once a frame. A piece must never be inside what it's drawn
 * from.
 */

/** What's behind the glass that floats over a page. */
@Stable
class Behind internal constructor(internal val layer: GraphicsLayer, internal val blurry: (DrawScope.() -> Unit)? = null) {
    internal var at = Offset.Zero
    internal var ready = false

    /**
     * What moves back there. Every piece of glass asks for all of it while it's
     * drawn, so it's drawn again whenever one of them changes. By itself it
     * would go on showing what was there before: Android only draws a blurred
     * layer again if somebody draws on that one, not if what's in it changed.
     */
    val moves = androidx.compose.runtime.mutableStateListOf<() -> Any>()
}

/**
 * [blurry] draws what's behind when that's out of focus already. Then nothing
 * has to be blurred, which is more than a TV can do sixty times a second.
 */
@Composable
fun rememberBehind(blurry: (DrawScope.() -> Unit)? = null): Behind {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Behind(layer, blurry) }
}

/** This is what the glass over it is looked at through. */
fun Modifier.behind(behind: Behind): Modifier = this.then(BehindElement(behind))

private data class BehindElement(val behind: Behind) : ModifierNodeElement<BehindNode>() {
    override fun create() = BehindNode(behind)
    override fun update(node: BehindNode) { node.behind = behind }
}

private class BehindNode(var behind: Behind) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { behind.at = coordinates.positionInRoot() }
    override fun ContentDrawScope.draw() {
        if (behind.blurry != null || !drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
            drawContent()
            return
        }
        behind.layer.record(IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())) { this@draw.drawContent() }
        behind.ready = true
        drawLayer(behind.layer)
    }
}

/** How many times smaller the window is when it's put out of focus. */
private const val SMALLER = 4f

/**
 * The window, for the glass that lies on it: as it is ([sharp]), a little out
 * of focus for the tiles ([soft]), and a lot for a page that has words all
 * over it ([hazy]). Each of them is only drawn again when the window is.
 *
 * On a TV and on old Androids nothing is blurred. [plain] draws the picture of
 * the sky out of focus that's there anyway.
 */
@Stable
class Outside internal constructor(private val sharp: GraphicsLayer, private val soft: GraphicsLayer, private val hazy: GraphicsLayer, private val tv: Boolean, private val plain: DrawScope.() -> Unit) {
    internal var at = Offset.Zero
    internal var ready by mutableStateOf(false)
        private set
    private var was = IntSize.Zero
    private var blurs = false

    /** Draws the window, and keeps it for the glass on it. */
    internal fun take(scope: DrawScope, window: DrawScope.() -> Unit) = with(scope) {
        val hard = drawContext.canvas.nativeCanvas.isHardwareAccelerated
        if (Faces.theme != Theme.GLASS || !hard || tv || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            blurs = false
            window()
        } else {
            val s = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())
            sharp.record(s) { window() }
            if (s != was) {
                was = s
                val small = IntSize(ceil(s.width / SMALLER).toInt(), ceil(s.height / SMALLER).toInt())
                soft.record(small) { scale(1f / SMALLER, Offset.Zero) { drawLayer(sharp) } }
                soft.renderEffect = BlurEffect(8.5.dp.toPx() / SMALLER / 0.577f, 8.5.dp.toPx() / SMALLER / 0.577f, TileMode.Clamp)
                hazy.record(IntSize(ceil(small.width / SMALLER).toInt(), ceil(small.height / SMALLER).toInt())) { scale(1f / SMALLER, Offset.Zero) { drawLayer(soft) } }
                hazy.renderEffect = BlurEffect(24.dp.toPx() / SMALLER / SMALLER / 0.577f, 24.dp.toPx() / SMALLER / SMALLER / 0.577f, TileMode.Clamp)
            }
            blurs = true
            drawLayer(sharp)
        }
        if (!ready) ready = true
    }

    /** What's behind a piece of glass whose corner is at [from]: out of focus, and more so the more [haze] there is. */
    internal fun show(scope: DrawScope, from: Offset, haze: Float) = with(scope) {
        translate(at.x - from.x, at.y - from.y) {
            if (!blurs) plain() else {
                if (haze < 0.999f) scale(SMALLER, Offset.Zero) { drawLayer(soft) }
                if (haze > 0.004f) {
                    hazy.alpha = haze.coerceAtMost(1f)
                    scale(SMALLER * SMALLER, Offset.Zero) { drawLayer(hazy) }
                }
            }
        }
    }
}

@Composable
fun rememberOutside(state: SkyState, tv: Boolean): Outside {
    val sharp = rememberGraphicsLayer()
    val soft = rememberGraphicsLayer()
    val hazy = rememberGraphicsLayer()
    val density = LocalDensity.current.density
    return remember(sharp, density) {
        Outside(sharp, soft, hazy, tv) {
            if (tv) state.pane.slow else state.pane.frame
            drawIntoCanvas {
                val c = it.nativeCanvas
                c.save()
                c.scale(density, density)
                state.pane.engine.through(c)
                c.restore()
            }
        }
    }
}

val LocalOutside = staticCompositionLocalOf<Outside?> { null }

/** What a piece of glass is like: its color and how much of that there is ([tint]'s alpha), what's written on it and has to be read, and how it takes light: 0 by day, 1 at night. */
@Immutable
data class Made(val tint: Color, val ink: Color, val night: Float, val light: Float = 1f, val bend: Dp = 26.dp, val edge: Dp = 20.dp, /** Another ink that it's on its way to, and how far. */ val inkTo: Color = ink, val turned: Float = 0f)

// How light [ink] lets a piece get, or how dark: 4.5 to 1, whatever is behind it. On their way from dark to light
// all letters are gray for a moment, and nothing would do for a gray. The glass doesn't try to then, or it would flash.
private fun room(ink: Color): Pair<Float, Float> {
    val l = ink.luminance()
    val dark = 1f - soft(0.035f, 0.16f, l)
    val pale = soft(0.35f, 0.90f, l)
    return (4.7f * (min(l, 0.035f) + 0.05f) - 0.05f).pow(1f / 2.2f) * dark to 1f - (1f - ((max(l, 0.90f) + 0.05f) / 4.7f - 0.05f).pow(1f / 2.2f)) * pale
}

// Between two inks it's between their two answers. What's halfway from a light one to a dark one is a gray that nothing would do for.
internal fun Made.room(): Pair<Float, Float> = room(ink).let { a -> if (turned <= 0f) a else room(inkTo).let { b -> a.first + (b.first - a.first) * turned to a.second + (b.second - a.second) * turned } }

private const val HEAD = """
uniform shader content;
uniform float density;
uniform float2 mid;
uniform float2 reach;
uniform float4 rad;
uniform float4 tint;
uniform float2 keep;
uniform float4 edge;
uniform float2 mood;
uniform float3 shape;

float speck(float2 p) {
    float3 q = fract(float3(p.x, p.y, p.x) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z) - 0.5;
}

// How much lighter it is [deep] dp in from its edge. At night that's a glow
// coming in from all of it, by day it's more on the side that faces the light.
float shine(float deep, float small, float seen, float from) {
    float glow = clamp(1.0 - deep / (clamp(small * 0.42, 3.5, 9.5) * 1.7), 0.0, 1.0);
    float dark = mix(0.62, 1.0, seen) * 0.21 * glow * glow * glow;
    float reach2 = clamp(small * 0.62, 5.0, 14.0);
    float lit = pow(clamp(1.0 - deep / reach2, 0.0, 1.0), 1.8) * (smoothstep(-0.15, 1.0, from) + 0.42 * smoothstep(-0.15, 1.0, -from) + 0.10);
    // A strong color hardly takes any, or it looks as if there was steam on it.
    float pale = smoothstep(0.30, 0.80, seen);
    lit *= mix(1.0, smoothstep(-0.35, 1.2, deep), pale);
    return mix(mix(0.17, 0.62, pale) * lit, dark, mood.x);
}

float side(float2 p) {
    float2 s = p.x > 0.0 ? rad.yz : rad.xw;
    float c = min(p.y > 0.0 ? s.y : s.x, min(reach.x, reach.y));
    float2 q = abs(p) - reach + c;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - c;
}
"""

private const val TAIL = """
half4 made(float2 at, float d, float2 n) {
    float cov = clamp(0.5 - d * density, 0.0, 1.0);
    if (cov < 0.004) { return half4(0.0); }
    float t = clamp(-d / edge.x, 0.0, 1.0);
    float slope = 1.0 - sqrt(max(1.0 - (1.0 - t) * (1.0 - t), 0.0));
    float2 o = n * (-slope * edge.y * density);
    float3 c = float3(content.eval(at + o * (1.0 - edge.z)).r, content.eval(at + o).g, content.eval(at + o * (1.0 + edge.z)).b);
    float3 weigh = float3(0.213, 0.715, 0.072);
    float l = dot(c, weigh);
    c = clamp(mix(float3(l, l, l), c, 1.3), 0.0, 1.0);
    c = mix(c, tint.rgb, tint.a);

    // Everything that can be behind it goes into the room its words leave it. Squeezed, not cut off.
    float s = dot(c, weigh);
    float own1 = dot(tint.rgb, weigh);
    float dim = own1 * tint.a;
    float bright = dim + 1.0 - tint.a;
    float lo = max(dim, keep.x);
    float hi = max(min(bright, keep.y), lo);
    float to = lo + clamp((s - dim) / max(bright - dim, 0.001), 0.0, 1.0) * (hi - lo);
    if (to < s) { c = c * (to / max(s, 0.001)); }
    else { c = float3(1.0, 1.0, 1.0) - (float3(1.0, 1.0, 1.0) - c) * ((1.0 - to) / max(1.0 - s, 0.001)); }
    float3 own = to < own1 ? tint.rgb * (to / max(own1, 0.001))
        : float3(1.0, 1.0, 1.0) - (float3(1.0, 1.0, 1.0) - tint.rgb) * ((1.0 - to) / max(1.0 - own1, 0.001));
    c = mix(c, own, 0.5 * tint.a);

    float light = mood.y * shine(max(-d, 0.0), min(reach.x, reach.y), own1, dot(n, float2(-0.419, -0.908)));
    c += (float3(1.0, 1.0, 1.0) - c) * clamp(light, 0.0, 1.0);
    c = clamp(c + speck(floor(at)) * 0.010, 0.0, 1.0);
    return half4(half3(c * cov * edge.w), half(cov * edge.w));
}
"""

/** A box with four corners, each as round as it is. */
private const val BOX = HEAD + TAIL + """
half4 main(float2 at) {
    float2 p = (at - mid) / density;
    float d = side(p);
    // Which way is out, as if its corners were rounder than they are: then there's no crease running in from them.
    float small = min(reach.x, reach.y);
    float2 s = p.x > 0.0 ? rad.yz : rad.xw;
    float c = min(max(p.y > 0.0 ? s.y : s.x, edge.x * 1.25), small);
    float2 q = max(abs(p) - reach + c, 0.0);
    float l = length(q);
    float2 n = l > 0.001 ? q / l * (step(0.0, p) * 2.0 - 1.0) : float2(0.0, 0.0);
    return made(at, d, n);
}
"""

/** On its way from a box to the cookie with seven sides ([shape].x), and turned. */
private const val COOKIE = HEAD + TAIL + """
float round7(float2 p, float big, float turn) {
    float2 q = p / big;
    float lobe = 0.8975979;
    float a = atan(q.y, q.x) - turn;
    a = abs(a - lobe * floor(a / lobe + 0.5));
    float r = length(q);
    float2 v = float2(r * cos(a), r * sin(a));
    float2 e = float2(0.56360, 0.56139);
    float2 w = v - float2(0.60223, 0.0);
    return (e.x * w.y - e.y * w.x > 0.0 ? 0.39777 - length(v - float2(1.16583, 0.56139)) : length(w) - 0.39777) * big;
}
float both(float2 p) { return mix(side(p), round7(p, min(reach.x, reach.y), shape.y), shape.x); }
half4 main(float2 at) {
    float2 p = (at - mid) / density;
    float2 g = float2(both(p + float2(0.6, 0.0)) - both(p - float2(0.6, 0.0)), both(p + float2(0.0, 0.6)) - both(p - float2(0.0, 0.6)));
    return made(at, both(p), g / max(length(g), 0.0001));
}
"""

/** One of each for all the glass there is: an effect takes its own copy of the numbers as it's made. */
private object Lenses {
    @Volatile
    var broken = false
    private val box: Any? by lazy { make(BOX) }
    private val cookie: Any? by lazy { make(COOKIE) }

    private fun make(code: String): Any? = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) null else runCatching { RuntimeShader(code) }.onFailure { broken = true; android.util.Log.w("GlassSky", "No lens", it) }.getOrNull()

    fun of(round: Boolean): Any? = if (broken) null else if (round) cookie else box
}

/** What draws one piece of glass, over and over. */
internal class Piece {
    private var layer: GraphicsLayer? = null
    private val now = FloatArray(27)
    private val was = FloatArray(27).apply { fill(Float.NaN) }
    private val path = Path()
    private var context: GraphicsContext? = null

    fun free() {
        layer?.let { l -> runCatching { context?.releaseGraphicsLayer(l) } }
        layer = null
        was.fill(Float.NaN)
    }

    /**
     * Draws it at [at], with [behind] drawn where it is and seen through it.
     * [corners] are in pixels: top left, top right, bottom right, bottom left.
     * [blur] is for what isn't out of focus yet, and [cookie] how much of one it is.
     */
    fun draw(scope: DrawScope, context: GraphicsContext, at: Rect, corners: FloatArray, made: Made, much: Float, blur: Float = 0f, cookie: Float = 0f, turn: Float = 0f, behind: (DrawScope.() -> Unit)?) = with(scope) {
        if (much <= 0.003f || at.width < 1f || at.height < 1f) return@with
        val hard = drawContext.canvas.nativeCanvas.isHardwareAccelerated
        val lens = if (behind != null && hard && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Lenses.of(cookie > 0.002f) else null
        if (lens == null || !runCatching { lensed(this, context, at, corners, made, much, blur, cookie, turn, lens, behind!!) }.onFailure { Lenses.broken = true }.isSuccess) {
            // Without a lens it's a clear piece with a color in it, and as much more of that as it takes to be read.
            path.rewind()
            if (cookie > 0.5f) path.addPath(cookie(at.size, Math.toDegrees(turn.toDouble()).toFloat()), at.topLeft)
            else path.addRoundRect(RoundRect(at, CornerRadius(corners[0]), CornerRadius(corners[1]), CornerRadius(corners[2]), CornerRadius(corners[3])))
            val clear = behind != null && blur <= 0f
            if (clear && much > 0.98f) clipPath(path) { behind!!() }
            drawPath(path, made.tint.copy(alpha = (if (clear) made.tint.alpha + 0.12f else made.tint.alpha + 0.34f).coerceAtMost(0.96f) * much))
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun lensed(scope: DrawScope, context: GraphicsContext, at: Rect, corners: FloatArray, made: Made, much: Float, blur: Float, cookie: Float, turn: Float, lens: Any, behind: DrawScope.() -> Unit) = with(scope) {
        this@Piece.context = context
        val l = layer?.takeUnless { it.isReleased } ?: context.createGraphicsLayer().also { layer = it; was.fill(Float.NaN) }
        // What's right beside it is blurred into it as well.
        val pad = if (blur > 0f) ceil(blur * 2.6f) else 1f
        val w = at.width
        val h = at.height
        val k = density
        val short = min(w, h) / 2 / k
        val (lo, hi) = made.room()
        var i = 0
        fun put(v: Float) { now[i++] = v }
        put(pad + w / 2); put(pad + h / 2); put(w / 2 / k); put(h / 2 / k)
        for (c in corners) put(c / k)
        put(made.tint.red); put(made.tint.green); put(made.tint.blue); put(made.tint.alpha)
        put(lo); put(hi)
        // A thin piece can't bend as far as a thick one.
        put(min(made.edge.value, short * 0.86f)); put(made.bend.value * min(1.1f, short / 28f)); put(0.13f); put(much.coerceAtMost(1f))
        put(made.night); put(made.light)
        put(cookie); put(turn); put(0f)
        put(k); put(blur); put(w + pad * 2); put(h + pad * 2)
        if (!now.contentEquals(was)) {
            val s = lens as RuntimeShader
            s.setFloatUniform("density", k)
            s.setFloatUniform("mid", now[0], now[1])
            s.setFloatUniform("reach", now[2], now[3])
            s.setFloatUniform("rad", now[4], now[5], now[6], now[7])
            s.setFloatUniform("tint", now[8], now[9], now[10], now[11])
            s.setFloatUniform("keep", now[12], now[13])
            s.setFloatUniform("edge", now[14], now[15], now[16], now[17])
            s.setFloatUniform("mood", now[18], now[19])
            s.setFloatUniform("shape", now[20], now[21], now[22])
            val e = RenderEffect.createRuntimeShaderEffect(s, "content")
            // Android's radius isn't the blur's own spread: it's turned into 0.577 of itself and a half.
            val r = (blur - 0.5f) / 0.57735f
            l.renderEffect = (if (r > 0.5f) RenderEffect.createChainEffect(e, RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)) else e).asComposeRenderEffect()
            now.copyInto(was)
        }
        l.record(IntSize(ceil(w + pad * 2).toInt(), ceil(h + pad * 2).toInt())) {
            // Past the edge of the screen there's nothing, and nothing would come out black.
            drawRect(made.tint.copy(alpha = 1f))
            translate(pad - at.left, pad - at.top) { behind() }
        }
        translate(at.left - pad, at.top - pad) { drawLayer(l) }
    }
}

/**
 * Glass that floats over a page: the hours, and the round buttons. [corner] is
 * as round as it gets if it's bigger than half of the box. On its way to a
 * cookie it's as much of one as [cookie] says, and turned by [turn] degrees.
 * What it's [made] of is only asked while it's drawn, so it can change without
 * anything being put together again.
 */
fun Modifier.glass(behind: Behind, made: () -> Made, corner: Dp = 100.dp, blur: Dp = 5.dp, cookie: () -> Float = { 0f }, turn: () -> Float = { 0f }, strength: () -> Float = { 1f }): Modifier = when (Faces.theme) {
    Theme.GLASS -> this.then(GlassElement(behind, made, corner, blur, cookie, turn, strength))
    // The other two don't let anything through: one's a solid color, and the other a thin piece that the sea has worn.
    Theme.ORIGINAL -> this.drawBehind {
        val tint = made().tint
        val a = tint.alpha * strength().coerceIn(0f, 1f)
        if (cookie() > 0.004f) drawPath(cookie(size, turn(), much = cookie()), tint.copy(alpha = a))
        else drawRoundRect(tint.copy(alpha = a), cornerRadius = CornerRadius(minOf(corner.toPx(), size.minDimension / 2)))
    }
    Theme.SEA -> composed {
        val path = remember { Path() }
        this.drawBehind {
            val tint = made().tint
            val a = strength().coerceIn(0f, 1f)
            if (a > 0f) with(Sea) { piece(size, tint.copy(alpha = 1f), if (tint.luminance() > 0.5f) Color.White else lerp(tint.copy(alpha = 1f), Color.White, 0.20f), Tumble.Quiet, path, minOf(corner.value, 60f), 3f, 0f, a) }
        }
    }
}

private data class GlassElement(val behind: Behind, val made: () -> Made, val corner: Dp, val blur: Dp, val cookie: () -> Float, val turn: () -> Float, val strength: () -> Float) : ModifierNodeElement<GlassNode>() {
    override fun create() = GlassNode(this)
    override fun update(node: GlassNode) {
        node.of = this
        node.invalidateDraw()
    }
}

private class GlassNode(var of: GlassElement) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private val piece = Piece()
    private var at = Offset.Zero
    private val corners = FloatArray(4)

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val p = coordinates.positionInRoot()
        if (p != at) {
            at = p
            invalidateDraw()
        }
    }
    override fun onDetach() = piece.free()

    override fun ContentDrawScope.draw() {
        val much = of.strength().coerceIn(0f, 1f)
        if (much > 0f) {
            val b = of.behind
            if (b.blurry == null) for (m in b.moves) m()
            corners.fill(min(of.corner.toPx(), size.minDimension / 2))
            val seen: (DrawScope.() -> Unit)? = if (b.blurry != null) { { translate(b.at.x - at.x, b.at.y - at.y) { b.blurry.invoke(this) } } } else if (b.ready) { { translate(b.at.x - at.x, b.at.y - at.y) { drawLayer(b.layer) } } } else null
            piece.draw(this, requireGraphicsContext(), Rect(Offset.Zero, size), corners, of.made(), much, if (b.blurry != null) 0f else of.blur.toPx(), of.cookie().coerceIn(0f, 1f), Math.toRadians(of.turn().toDouble()).toFloat(), seen)
        }
        drawContent()
    }
}

/** The glass that floats, in the colors of this look. */
fun Look.floats(tint: Color = this.tint, ink: Color = on) = Made(tint, ink, dark, bend = 35.dp, edge = 22.dp)

/** What lies on the window: in Material Glass it's a piece of glass, in the other two a shape in its color. */
fun Modifier.pane(color: () -> Color, corners: Corners, look: Look, light: Float = 1f): Modifier = if (Faces.theme == Theme.GLASS) this.then(PaneElement(color, corners, look.ink, look.dark, light)) else this.fill(color, corners)

private data class PaneElement(val color: () -> Color, val corners: Corners, val ink: Color, val dark: Float, val light: Float) : ModifierNodeElement<PaneNode>() {
    override fun create() = PaneNode(this)
    override fun update(node: PaneNode) {
        node.of = this
        node.invalidateDraw()
    }
}

private class PaneNode(var of: PaneElement) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    private val piece = Piece()
    private var at = Offset.Zero
    private val corners = FloatArray(4)

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val p = coordinates.positionInRoot()
        if (p != at) {
            at = p
            invalidateDraw()
        }
    }
    override fun onDetach() = piece.free()

    override fun ContentDrawScope.draw() {
        val out = currentValueOf(LocalOutside)
        val most = size.minDimension / 2
        corners[0] = min(of.corners.topLeft.toPx(), most)
        corners[1] = min(of.corners.topRight.toPx(), most)
        corners[2] = min(of.corners.bottomRight.toPx(), most)
        corners[3] = min(of.corners.bottomLeft.toPx(), most)
        piece.draw(this, requireGraphicsContext(), Rect(Offset.Zero, size), corners, Made(of.color(), of.ink, of.dark, of.light), 1f, behind = if (out != null && out.ready) { { out.show(this, at, 0f) } } else null)
        drawContent()
    }
}

/** A cookie with seven sides, as big as its box and turned by [turn] degrees: what's strong in this app has this shape. */
fun cookie(size: Size, turn: Float = 0f, path: Path = Path(), much: Float = 1f): Path = path.apply {
    rewind()
    val cx = size.width / 2
    val cy = size.height / 2
    val r = minOf(size.width, size.height) / 2
    for (i in 0 until 140) {
        val a = i / 140.0 * 2 * Math.PI
        val d = (1.0 + (cookieSide(a) - 1.0) * much) * r
        val x = cx + (kotlin.math.cos(a + Math.toRadians(turn.toDouble())) * d).toFloat()
        val y = cy + (kotlin.math.sin(a + Math.toRadians(turn.toDouble())) * d).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun cookieSide(a: Double): Double {
    val lobe = 0.8975979
    val t = kotlin.math.abs(a - lobe * kotlin.math.floor(a / lobe + 0.5))
    val r = 0.39777
    if (t <= 0.3076) {
        val s = 0.60223 * kotlin.math.sin(t)
        return 0.60223 * kotlin.math.cos(t) + kotlin.math.sqrt(maxOf(r * r - s * s, 0.0))
    }
    val f = lobe * 0.5 - t
    val q = 1.29396 * kotlin.math.sin(f)
    return 1.29396 * kotlin.math.cos(f) - kotlin.math.sqrt(maxOf(r * r - q * q, 0.0))
}

/** In Sea Glass it's a pebble, and instead of rolling it's turned over. A [flat] one is only its shape, for something that lies on a page. */
fun Modifier.cookie(color: () -> Color, turn: () -> Float = { 0f }, flat: Boolean = false): Modifier = if (Faces.theme == Theme.SEA) composed {
    val path = remember { Path() }
    this.drawWithContent {
        val body = color()
        if (flat) {
            drawPath(with(Sea) { outline(size, Tumble.Pebble, path, seed = 2f, turn = turn() / 154f) }, body)
            return@drawWithContent drawContent()
        }
        val edge = if (body.luminance() > 0.45f) lerp(body, Color.White, 0.62f) else lerp(body, Color.White, 0.52f)
        with(Sea) { piece(size, body.copy(alpha = 1f), edge, Tumble.Pebble, path, seed = 2f, turn = turn() / 154f, alpha = body.alpha) }
        drawContent()
    }
} else this.then(Modifier.drawWithContent {
    drawPath(cookie(size, turn()), color())
    drawContent()
})
