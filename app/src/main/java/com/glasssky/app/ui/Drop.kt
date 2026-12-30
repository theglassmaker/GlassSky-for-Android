package com.glasssky.app.ui

import android.graphics.Paint
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import com.glasssky.app.data.Glyph
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The drop that shows somebody in: it comes down a graph, turns into the cloud
 * on the icon, and later into whatever else is needed. Everything here is in
 * dp, and in seconds.
 */

/** How many points there are around something that can turn into something else. */
internal const val EDGE = 180
private const val TURN = 2 * PI.toFloat() / EDGE

/**
 * What a drop can turn into. Each of these is only how far its edge is from its
 * middle, all the way round from the top. So there's something between any two
 * of them, and nobody has to draw how the one becomes the other.
 */
internal object Edges {
    /** A ball with a tip, which is as far out again as the ball is wide if it's one [long]. That's at the top, or at the bottom if it points [down]. */
    fun drop(r: Float, long: Float, to: FloatArray, down: Boolean = false) {
        val open = acos(1f / (1f + long.coerceAtLeast(0f)))
        for (i in 0 until EDGE) {
            val a = min(i, EDGE - i) * TURN
            // Water doesn't have a sharp tip either.
            val s = sqrt(a * a + 0.022f * long.coerceAtLeast(0f))
            to[if (down) (i + EDGE / 2) % EDGE else i] = if (s < open) r / cos(open - s) else r
        }
    }

    /** The cloud on the icon, if that's so big. */
    fun cloud(size: Float, to: FloatArray) { for (i in 0 until EDGE) to[i] = CLOUD[i] * size / 10240f }

    /** What's at the camera of a phone. */
    fun pill(wide: Float, tall: Float, to: FloatArray) {
        val r = tall / 2
        val c = (wide - tall) / 2
        for (i in 0 until EDGE) {
            val x = abs(sin(i * TURN))
            val y = abs(cos(i * TURN))
            val flat = if (y > 1e-4f) r / y else Float.MAX_VALUE
            to[i] = if (flat * x <= c) flat else c * x + sqrt(max(0f, r * r - c * c * y * y))
        }
    }

    /** Puts it somewhere, squeezed and turned. [turn] goes around like a clock, in radians. */
    fun path(p: Path, edge: FloatArray, x: Float, y: Float, turn: Float = 0f, wide: Float = 1f, tall: Float = 1f): Path {
        p.rewind()
        val c = cos(turn)
        val s = sin(turn)
        for (i in 0 until EDGE) {
            val a = sin(i * TURN) * edge[i] * wide
            val b = -cos(i * TURN) * edge[i] * tall
            if (i == 0) p.moveTo(x + a * c - b * s, y + a * s + b * c) else p.lineTo(x + a * c - b * s, y + a * s + b * c)
        }
        p.close()
        return p
    }

    // Measured on the icon, in tenths, and that's 10240 of those wide.
    private val CLOUD = intArrayOf(
        2492, 2492, 2492, 2492, 2492, 2491, 2490, 2489, 2487, 2485, 2483, 2481, 2478, 2475, 2472, 2468, 2464, 2460, 2456, 2451, 2446, 2441, 2436, 2430, 2425, 2419, 2412, 2406, 2400, 2393, 2386, 2379, 2372, 2365, 2358, 2358,
        2399, 2588, 2811, 2991, 3145, 3281, 3402, 3510, 3607, 3693, 3769, 3836, 3894, 3943, 3983, 4015, 4039, 4054, 4061, 4060, 4051, 4034, 4008, 3974, 3932, 3880, 3821, 3752, 3673, 3585, 3485, 3375, 3259, 3155, 3061, 2975,
        2898, 2828, 2765, 2707, 2655, 2608, 2566, 2529, 2495, 2465, 2439, 2416, 2397, 2381, 2368, 2357, 2350, 2346, 2344, 2346, 2350, 2357, 2368, 2381, 2397, 2416, 2439, 2465, 2495, 2529, 2566, 2603, 2638, 2671, 2701, 2728,
        2753, 2775, 2794, 2811, 2824, 2835, 2844, 2849, 2852, 2851, 2848, 2842, 2833, 2822, 2807, 2790, 2770, 2747, 2722, 2694, 2664, 2631, 2596, 2558, 2518, 2475, 2431, 2389, 2354, 2328, 2309, 2296, 2289, 2289, 2294, 2302,
        2310, 2318, 2326, 2333, 2341, 2348, 2356, 2363, 2370, 2378, 2384, 2391, 2398, 2405, 2411, 2417, 2423, 2429, 2434, 2440, 2445, 2450, 2454, 2459, 2463, 2467, 2471, 2474, 2477, 2480, 2483, 2485, 2487, 2489, 2490, 2491
    )

    /** Where the icon's sun is from the middle of its cloud, and how big it is. */
    const val SUN_X = 273.7f / 1024
    const val SUN_Y = -160.4f / 1024
    const val SUN_R = 196.5f / 1024

    /** Where the icon's own middle is from there. */
    const val MID_X = 105f / 1024
    const val MID_Y = -61f / 1024
}

/** What a spring does that's been let go at 0 and wants to be at 1. */
internal fun sprung(t: Float, speed: Float, damp: Float): Float {
    if (t <= 0f) return 0f
    val d = sqrt(1 - damp * damp)
    return 1f - exp(-damp * speed * t) * (cos(speed * d * t) + damp / d * sin(speed * d * t))
}

/** The drop at one moment. */
internal class Pose {
    val edge = FloatArray(EDGE)
    var x = 0f
    var y = 0f
    /** The one it's round about: how wide it would be as a ball, and how wide the icon would be that it's the cloud of. */
    var r = 20f
    var size = 300f
    var turn = 0f
    var wide = 1f
    var tall = 1f
    /** From clear water to the glass of the cloud, and from there to the black of what's at a camera. */
    var milk = 0f
    var ink = 0f
    var seen = 1f

    /** The sun behind it: how much of it is out, where it is, and what it has of a moon. */
    var sun = 0f
    var sunX = 0f
    var sunY = 0f
    var sunR = 0f
    var sunTurn = 0f
    var pale = 0f
    var shine = 1f

    /** The sun when it's in the middle of a pin. */
    var dot = 0f

    /** The sun in its place behind the cloud. */
    fun rise(much: Float) {
        sun = much
        sunX = x + Edges.SUN_X * size * much
        sunY = y + Edges.SUN_Y * size * much
        sunR = Edges.SUN_R * size * much.coerceAtLeast(0f)
        sunTurn = 8f - 150f * (1f - much)
        pale = 0f
        shine = 1f
    }
}

/** Where the cloud ends up, and how wide the icon is that it's part of. */
internal class Rest(val x: Float, val y: Float, val size: Float)

/**
 * The way down the graph, hour by hour. It's worked out once, with one
 * gravity for all of it, and then it can be asked for any moment.
 */
internal class Fall(val wide: Float, val tall: Float, val home: Rest) {
    private val lies = wide > tall * 1.15f
    val many = if (lies) 8 else 6
    private val side = if (lies) wide * 0.13f else wide * 0.055f
    private val gap = if (lies) 13f else 9f
    val each = (wide - 2 * side - (many - 1) * gap) / many
    val r = (each * 0.41f).coerceIn(17f, 32f)
    private val tops = FloatArray(many) { tall * (if (lies) 0.40f + 0.42f * it / (many - 1) else 0.475f + 0.29f * it / (many - 1)) }

    /** When it lands on each of them, and how fast it's thrown up again. */
    val hits = FloatArray(many)
    private val ups = FloatArray(many)

    /** When it leaves the last one, when it's as high as it gets, and when all of it's over. */
    val leap: Float
    val there: Float
    val end: Float
    private val last: Float

    init {
        val high = if (lies) tall * 0.21f else tall * 0.165f
        hits[0] = START + sqrt(2 * (tops[0] - r + ABOVE) / G)
        for (i in 0 until many - 1) {
            val from = rest(i, TOUCH, TOUCH)
            // It loses some of it every time.
            val top = tops[i] - r - high * exp(-0.21f * i)
            ups[i] = sqrt(2 * G * (from - top))
            hits[i + 1] = hits[i] + TOUCH + ups[i] / G + sqrt(2 * (tops[i + 1] - r - top) / G)
        }
        leap = hits[many - 1] + CROUCH
        last = rest(many - 1, CROUCH, CROUCH)
        ups[many - 1] = sqrt(2 * G * (last - home.y + OVER))
        there = leap + ups[many - 1] / G
        end = there + 1.25f
    }

    fun left(i: Int) = side + i * (each + gap)
    fun mid(i: Int) = left(i) + each / 2

    /** How far down a column has been pushed, [s] seconds after it was hit. */
    private fun dip(i: Int, s: Float): Float = if (s <= 0f) 0f else (if (i == many - 1) 46f else 30f) * exp(-5.5f * s) * sin(19f * s)

    /** Where the top of a column is. At first they come up from below, one after the other. */
    fun top(i: Int, t: Float): Float = tall + 30f + (tops[i] - tall - 30f) * sprung(t - 0.05f - i * 0.05f, 11f, 0.66f) + dip(i, t - hits[i])

    private fun squeezed(i: Int, s: Float, long: Float): Float = if (i == many - 1) 1f - abs(2 * s / long - 1f).let { it * it * it } else sin(PI.toFloat() * s / long)
    private fun rest(i: Int, s: Float, long: Float) = tops[i] + dip(i, s) - r * (1f - 0.42f * squeezed(i, s, long))

    private val water = FloatArray(EDGE)
    private val cloud = FloatArray(EDGE).also { Edges.cloud(home.size, it) }

    fun at(t: Float, p: Pose) {
        p.r = r
        p.size = home.size
        p.turn = 0f
        p.wide = 1f
        p.tall = 1f
        p.milk = 0f
        p.ink = 0f
        p.dot = 0f
        p.seen = 1f
        p.sun = 0f
        if (t >= leap) return up(t - leap, p)
        val vx: Float
        val vy: Float
        if (t < hits[0]) {
            val s = (t - START).coerceAtLeast(0f)
            p.x = mid(0)
            p.y = -ABOVE + G * s * s / 2
            vx = 0f
            vy = G * s
        } else {
            var i = 0
            while (i < many - 1 && hits[i + 1] <= t) i++
            val s = t - hits[i]
            val long = if (i == many - 1) CROUCH else TOUCH
            if (s < long) {
                val q = squeezed(i, s, long)
                p.tall = 1f - 0.42f * q
                p.wide = 1f + 0.44f * q
                p.x = mid(i)
                p.y = rest(i, s, long)
                Edges.drop(r, 0f, p.edge)
                return
            }
            val f = s - long
            val all = hits[i + 1] - hits[i] - long
            p.x = mid(i) + (mid(i + 1) - mid(i)) * f / all
            p.y = rest(i, long, long) - ups[i] * f + G * f * f / 2
            vx = (mid(i + 1) - mid(i)) / all
            vy = G * f - ups[i]
            // It's still shaking from that.
            val q = 0.17f * exp(-9f * f) * sin(42f * f)
            p.tall = 1f + q
            p.wide = 1f - q
        }
        val k = min(hypot(vx, vy) / 3200f, 0.42f)
        p.turn = atan2(-vx, vy)
        p.tall *= 1f + 0.46f * k
        p.wide *= 1f - 0.46f * k
        Edges.drop(r, 1.9f * k, p.edge)
    }

    /** Up from the last one, and it's a cloud before it's there. */
    private fun up(s: Float, p: Pose) {
        val v = ups[many - 1]
        val top = v / G
        p.y = if (s < top) last - v * s + G * s * s / 2 else (s - top).let { q -> home.y - OVER * exp(-4.2f * q) * cos(8.5f * q) }
        val a = (s / (top + 0.14f)).coerceIn(0f, 1f)
        p.x = mid(many - 1) + (home.x - mid(many - 1)) * (1f - (1f - a) * (1f - a) * (1f - a))
        val k = min(max(0f, v - G * s) / 3200f, 0.42f)
        val m = sprung(s - 0.11f, 13.5f, 0.50f)
        Edges.drop(r, 1.9f * k, water, down = true)
        for (i in 0 until EDGE) p.edge[i] = water[i] + (cloud[i] - water[i]) * m
        val left = (1f - m).coerceIn(0f, 1f)
        p.tall = 1f + 0.46f * k * left
        p.wide = 1f - 0.46f * k * left
        p.milk = ((m - 0.08f) / 0.6f).coerceIn(0f, 1f)
        if (s > top - 0.03f) p.rise(sprung(s - top + 0.03f, 11.5f, 0.48f))
    }

    companion object {
        /** A tenth of what it really is on something this small. Nobody could follow the real one. */
        const val G = 6500f
        private const val START = 0.42f
        private const val ABOVE = 60f
        private const val TOUCH = 0.07f
        private const val CROUCH = 0.20f
        private const val OVER = 26f
    }
}

/** What there is to see on a column: a color that goes from warm to cold, how warm it is, and the weather. */
internal class Stop(val color: Color, val temp: Float, val glyph: Glyph)

internal fun hoursOf(many: Int): List<Stop> {
    val colors = longArrayOf(0xFFFFD23F, 0xFFFFBC55, 0xFFFFA069, 0xFFFF8C86, 0xFFEE92C4, 0xFFC6A0F0, 0xFFA8B9FF, 0xFFC4E9FF).map { Color(it) }
    val signs = listOf(Glyph.SUN, Glyph.PARTLY, Glyph.CLOUD, Glyph.CLOUD, Glyph.RAIN, Glyph.RAIN)
    return List(many) { i ->
        val q = i * (colors.size - 1f) / (many - 1)
        val k = q.toInt().coerceAtMost(colors.size - 2)
        Stop(lerp(colors[k], colors[k + 1], q - k), 18f - 9f * i / (many - 1), signs[(i * (signs.size - 1f) / (many - 1) + 0.5f).toInt()])
    }
}

/** Paints the drop, whatever it is right now. */
internal class Water {
    private val path = Path()
    private val round = Path()
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x01FFFFFF }

    /** [sky] is what's behind it, or null if that shows through anyway, and [world] is what can be seen in clear water: upside down, and small. */
    fun DrawScope.water(p: Pose, sky: Brush?, world: (DrawScope.() -> Unit)?) {
        val u = p.size / 1024f
        if (p.sun > 0.01f && p.shine > 0.004f) sun(p, p.sunX, p.sunY, p.sunR, p.sunTurn, 1f)
        if (p.seen <= 0.004f) return
        Edges.path(path, p.edge, p.x, p.y, p.turn, p.wide, p.tall)
        val a = p.seen
        val rim = (1f - p.ink) * a
        // A soft shadow, like the one on the icon.
        if (p.milk > 0.02f && Build.VERSION.SDK_INT >= 28) drawIntoCanvas {
            shade.setShadowLayer(62f * u, 9f * u, 34f * u, ((0.30f * p.milk * a * (1f - p.ink) * 255).toInt() shl 24) or 0x0A2F6E)
            it.nativeCanvas.drawPath(path.asAndroidPath(), shade)
        }
        clipPath(path) {
            if (sky != null) drawRect(sky, alpha = a)
            val clear = 1f - p.milk
            if (clear > 0.01f && world != null) {
                scale(-0.5f, -0.5f, Offset(p.x, p.y)) { world() }
                val r = p.r * 1.3f
                drawRect(Brush.verticalGradient(0f to Color(0xFF0B3564).copy(alpha = 0.42f * clear), 0.45f to Color(0xFF9CCBFF).copy(alpha = 0.16f * clear), 1f to Color.White.copy(alpha = 0.72f * clear), startY = p.y - r, endY = p.y + r))
            }
            if (p.milk > 0.004f) {
                val sun = if (p.sun > 0f) p.sun.coerceAtMost(1f) * p.shine else 0f
                val at = Offset(p.sunX, p.sunY)
                // The sun through it, out of focus.
                if (sun > 0f && p.sunR > 1f) drawRect(Brush.radialGradient(0f to GOLD2.copy(alpha = sun), 0.52f to GOLD2.copy(alpha = 0.92f * sun), 0.76f to GOLD2.copy(alpha = 0.42f * sun), 1f to GOLD2.copy(alpha = 0f), center = at, radius = p.sunR * 1.5f))
                val m = p.milk * a
                drawRect(Brush.linearGradient(0f to Color(0xFFF4F7FF).copy(alpha = 0.95f * m), 1f to Color(0xFFBCD3EA).copy(alpha = 0.70f * m), start = Offset(p.x - 190f * u, p.y - 225f * u), end = Offset(p.x + 330f * u, p.y + 224f * u)))
                if (sun > 0f && p.sunR > 1f) drawRect(Brush.radialGradient(0f to Color(0xFFFFE04A).copy(alpha = 0.80f * sun), 0.45f to Color(0xFFFFDC55).copy(alpha = 0.60f * sun), 0.75f to Color(0xFFFFE28A).copy(alpha = 0.24f * sun), 1f to Color(0x00FFF0C0), center = at, radius = p.sunR * 1.75f))
            }
            // Light gathers at the edge of glass.
            if (rim > 0.01f) for (i in 0 until RIM.size - 3 step 3) drawPath(path, Color(0xFFFFFDF2).copy(alpha = RIM[i + 2] * rim), style = Stroke(line(p, i)))
        }
        // The brightest of it is half outside: what's cut off along a line has steps on some phones, and this lies over them.
        if (rim > 0.01f) (RIM.size - 3).let { i -> drawPath(path, Color(0xFFFFFDF2).copy(alpha = RIM[i + 2] * rim), style = Stroke(line(p, i) * 0.56f)) }
        if (p.ink > 0.004f) drawPath(path, Color(0xFF0B0B0E).copy(alpha = p.ink * a))
        // The window that everybody sees in a drop.
        val spot = (1f - p.milk) * a
        if (spot > 0.02f) rotate(-38f, Offset(p.x, p.y)) { drawOval(Color.White.copy(alpha = 0.92f * spot), Offset(p.x - p.r * 0.30f, p.y - p.r * 0.66f * p.tall), Size(p.r * 0.60f, p.r * 0.27f)) }
        if (p.dot > 0.01f) sun(p, p.x, p.y, p.r * 0.46f * p.dot, 8f - 200f * (1f - p.dot), 0.5f)
    }

    /** How wide one of the lines at the edge is. */
    private fun line(p: Pose, i: Int): Float = p.r * RIM[i] + (RIM[i + 1] * p.size / 1024f - p.r * RIM[i]) * p.milk

    private fun DrawScope.sun(p: Pose, x: Float, y: Float, r: Float, turn: Float, glow: Float) {
        if (r < 0.5f) return
        val a = p.shine
        val warm = lerp(Color(0xFFFFE15A), Color(0xFFFFF3CF), p.pale)
        drawCircle(Brush.radialGradient(0f to warm.copy(alpha = 0.62f * glow * a), 0.55f to warm.copy(alpha = 0.40f * glow * a), 1f to warm.copy(alpha = 0f), center = Offset(x, y), radius = r * 1.62f), r * 1.62f, Offset(x, y))
        cookie(Size(2 * r, 2 * r), turn, round, 1f - p.pale)
        translate(x - r, y - r) {
            drawPath(round, Brush.linearGradient(0.1f to lerp(GOLD1, Color(0xFFFFF6CF), p.pale).copy(alpha = a), 0.95f to lerp(GOLD2, Color(0xFFFFD98C), p.pale).copy(alpha = a), start = Offset.Zero, end = Offset(2 * r, 2 * r)))
        }
    }

    private companion object {
        val GOLD1 = Color(0xFFFCE94A)
        val GOLD2 = Color(0xFFFEB80C)

        /** How wide each line is on a drop of 1, how wide on the icon, and how much of it there is. Half of every one is outside and isn't seen, except for the last. */
        val RIM = floatArrayOf(0.95f, 108f, 0.07f, 0.70f, 80f, 0.08f, 0.48f, 56f, 0.10f, 0.30f, 36f, 0.16f, 0.17f, 21f, 0.24f, 0.09f, 11.5f, 0.86f)
    }
}

/** Rain that falls by itself, all of it at a slant, the far one slower and smaller. */
internal class Shower(many: Int, seed: Int = 7) {
    private val at = kotlin.random.Random(seed).let { r -> FloatArray(many * 3) { r.nextFloat() } }
    fun DrawScope.rain(t: Float, wide: Float, tall: Float, color: Color, much: Float) {
        for (i in at.indices step 3) {
            val near = 0.35f + 0.65f * at[i + 2]
            val long = 34f * near
            val all = tall + 2 * long
            val y = (at[i + 1] * all + t * 980f * near).mod(all) - long
            val x = at[i] * (wide + tall * SLANT) - (y + long) * SLANT
            drawLine(color.copy(alpha = ((0.10f + 0.24f * near) * much).coerceAtMost(1f)), Offset(x, y), Offset(x - long * SLANT, y + long), 4.6f * near, StrokeCap.Round)
        }
    }

    private companion object { const val SLANT = 0.16f }
}
