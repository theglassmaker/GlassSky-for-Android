package com.glasssky.app.sky

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import com.glasssky.app.data.far
import java.util.Collections
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * What stands outside the window of a big city. It's drawn in units of its
 * own, about 200 for something tall, on a ground that's where y is 0.
 */
class Sight(
    val id: String, val name: String,
    /** The middle of the city, and how many kilometers around it that still counts as being there. */
    val lat: Double, val lon: Double, val km: Float,
    val tall: Float,
    /** What color it's lit in. */
    val glow: Int,
    /** What its light says, if it says something. */
    val lamp: Lamp? = null,
    /** How far its middle is from where a tall one would have it, for the wide ones. */
    val aside: Float = 0f,
    /** Where the middle of its light is, from left to right. */
    val mid: Float = 0f,
    /** Where it stands itself. Some are all over town, and those have no place of their own. */
    val itsLat: Double = Double.NaN, val itsLon: Double = Double.NaN,
    /** A sentence about it. {this|that} is metric and what they use in the US. */
    val says: String? = null
) {
    companion object {
        /** The one that belongs to a place, if there is one. */
        fun near(lat: Double, lon: Double): Sight? = Everywhere.map { it to far(lat, lon, it.lat, it.lon) / it.km }.filter { it.second <= 1 }.minByOrNull { it.second }?.first
    }
}

/** Some of them have a light that means something. These are real, and they do the same here. */
enum class Lamp {
    /** Seoul: how much fine dust is in the air. */
    DUST,
    /** Taipei: what day of the week it is. */
    WEEKDAY,
    /** Boston: what weather is on its way. */
    BOSTON,
    /** Toronto: the same, only with signs of its own, and whether it gets warmer or colder. */
    TORONTO
}

/** What such a light does right now: which color it has, whether it goes on and off, and which way the small ones under it run: up is above 0. */
data class Signal(val color: Int, val flashes: Boolean = false, val runs: Int = 0)

/** Where a landmark stands on the window, in dp, and how big a unit of it is there. */
class Ground(val x: Float, val y: Float, val size: Float)

/** One of the things it's made of. */
private class Part(
    /** f and s are filled and drawn, h is a hole that the sky shines through, w is a window, and l is a light. */
    val kind: Char,
    /** Its color by day, or 0 for the lamp's. */
    val color: Int,
    /** How much of the light at night falls on it, or how dark a window is by day. Things that are far away have less than 0. */
    val lit: Float,
    val width: Float, val path: Path
)

/** All of it, the way it's written in its file. */
internal class Shape(text: String) {
    private val parts = ArrayList<Part>()

    /** The red lights on top: x, y and how big, one after the other. */
    var beacons = FloatArray(0)
        private set
    /** Clocks: x, y and how big, one after the other. */
    var clocks = FloatArray(0)
        private set
    var flame: FloatArray? = null
        private set
    var sparks: FloatArray? = null
        private set

    /** Big wheels: x, y, how big, how many cabins, and both colors. */
    val wheels = ArrayList<FloatArray>()
    /** Windmills: x, y, how big, how far it's turned, and its color. */
    val mills = ArrayList<FloatArray>()
    /** A clock with digits: its middle, and how big it is. */
    var digits: FloatArray? = null
        private set
    /** Where a cable car goes, as a curve, how big it is, and its color. */
    var car: FloatArray? = null
        private set
    /** A lighthouse: where its lamp is, and how far it shines. */
    var beam: FloatArray? = null
        private set
    /** Small lights that run up or down: x, y, how far apart, how many and how big. */
    var runs: FloatArray? = null
        private set
    /** Where the lamp that says something is, if that's only a small part of it, and how far it glows. */
    var glows: FloatArray? = null
        private set

    /** Whether anything on it moves by itself, so that a picture of it isn't enough. */
    val moves: Boolean get() = wheels.isNotEmpty() || mills.isNotEmpty() || car != null

    init {
        for (line in text.lineSequence()) {
            if (line.length < 3) continue
            when (line[0]) {
                '.' -> beacons += numbers(line)
                'o' -> clocks += numbers(line)
                '@' -> wheels += numbers(line, 2)
                '+' -> mills += numbers(line, 1)
                '#' -> digits = numbers(line)
                '>' -> car = numbers(line, 1)
                '<' -> beam = numbers(line)
                '^' -> runs = numbers(line)
                '!' -> glows = numbers(line)
                '~' -> flame = numbers(line)
                '*' -> sparks = numbers(line)
                'h' -> parts += Part('h', 0, 0f, 0f, path(line, 2))
                else -> {
                    val q = line.split(' ', limit = if (line[0] == 'f' || line[0] == 'w') 4 else 5)
                    parts += Part(line[0], if (q[1] == "-") 0 else q[1].toInt(16) or (255 shl 24), q[2].toFloat(), if (q.size == 5) q[3].toFloat() else 0f, path(q.last(), 0))
                }
            }
        }
    }

    /** The last [colors] of them are colors. A float has room for one of those. */
    private fun numbers(line: String, colors: Int = 0) = line.substring(2).split(' ').let { q -> FloatArray(q.size) { i -> if (i >= q.size - colors) q[i].toInt(16).toFloat() else q[i].toFloat() } }

    /** Only what these files have in them: lines, curves, boxes and ovals. */
    private fun path(s: String, start: Int): Path {
        val p = Path()
        val v = FloatArray(6)
        var n = 0
        var kind = ' '
        var i = start
        while (i < s.length) {
            val ch = s[i]
            if (ch in 'A'..'Z') {
                if (ch == 'Z') p.close() else kind = ch
                n = 0
                i++
                continue
            }
            if (ch == ',' || ch == ' ') { i++; continue }
            // A number: a sign, digits, and one more after the point.
            var minus = false
            if (ch == '-') { minus = true; i++ }
            var x = 0
            while (i < s.length && s[i] in '0'..'9') x = x * 10 + (s[i++] - '0')
            var f = x.toFloat()
            if (i < s.length && s[i] == '.') {
                i++
                var part = 0.1f
                while (i < s.length && s[i] in '0'..'9') { f += (s[i++] - '0') * part; part /= 10 }
            }
            v[n++] = if (minus) -f else f
            when (kind) {
                'M' -> if (n == 2) { p.moveTo(v[0], v[1]); kind = 'L'; n = 0 }
                'L' -> if (n == 2) { p.lineTo(v[0], v[1]); n = 0 }
                'C' -> if (n == 6) { p.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]); n = 0 }
                'R' -> if (n == 4) { p.addRect(v[0], v[1], v[0] + v[2], v[1] + v[3], Path.Direction.CW); n = 0 }
                'O' -> if (n == 4) { p.addOval(v[0] - v[2], v[1] - v[3], v[0] + v[2], v[1] + v[3], Path.Direction.CW); n = 0 }
            }
        }
        return p
    }

    /**
     * Paints it in the light of a sky, on a canvas that counts in units. With
     * [lamp] it's only what the lamp shines on. If there's a [photo] of it,
     * that goes where the drawn one would be, and what's around it stays.
     */
    fun paint(c: Canvas, s: Sight, air: Air, bounds: RectF, lamp: Boolean, photo: Photo? = null) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xBD000000.toInt(); xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
        val q = FloatArray(3)
        // The lamp has a color of its own. Everything else that's lit there only gets a little white light.
        val flood = if (s.lamp != null) floatArrayOf(0.42f, 0.40f, 0.38f) else floatArrayOf(1f, 0.86f, 0.66f).also { f -> for (i in 0..2) f[i] += (of(s.glow, i) - f[i]) * 0.75f }
        for ((i, p) in parts.withIndex()) {
            if (photo != null) {
                if (photo.before(i)) if (!lamp) photo.paint(c, air) else if (s.lamp == Lamp.BOSTON) photo.lantern(c) else if (s.lamp != Lamp.TORONTO) photo.glow(c, s.lamp == Lamp.WEEKDAY)
                if (photo.has(i)) continue
            }
            if (p.kind == 'h') {
                if (!lamp) c.drawPath(p.path, hole)
                continue
            }
            if ((p.kind == 'l' && p.color == 0) != lamp) continue
            val how = if (p.width > 0f) pen.apply { strokeWidth = p.width } else fill
            when (p.kind) {
                'f', 's' -> {
                    val f = air.flood * max(0f, p.lit)
                    // Next to a photo, a drawn house is better off a bit farther away.
                    val much = (air.far + if (p.lit < 0f) 0.26f else if (photo != null && p.lit >= 0.3f && !photo.keeps(i)) 0.34f else 0f) * (1f - 0.55f * f)
                    for (k in 0..2) (of(p.color, k) * (air.light[k] + flood[k] * f)).let { v -> q[k] = v + (of(air.haze, k) - v) * much }
                    how.color = color(q, 1f)
                }
                'w' -> {
                    for (k in 0..2) (of(PANE, k) * air.light[k]).let { v -> (v + (of(air.haze, k) - v) * air.far).let { d -> q[k] = d + (of(p.color, k) - d) * air.on } }
                    how.color = color(q, p.lit + (1f - p.lit) * air.on * 0.96f)
                }
                else -> {
                    if (air.on <= 0f) continue
                    for (k in 0..2) q[k] = if (lamp) 1f else of(p.color, k)
                    how.color = color(q, air.on * p.lit)
                }
            }
            c.drawPath(p.path, how)
        }
        // The air gets thicker toward the ground, and in the end there's nothing but that.
        fill.color = -1
        if (!lamp) {
            fill.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            fill.shader = LinearGradient(0f, -s.tall * 0.62f, 0f, 0f, air.foot and 0xFFFFFF, air.foot and 0xFFFFFF or ((air.low * 255).toInt() shl 24), Shader.TileMode.CLAMP)
            c.drawRect(bounds, fill)
        }
        fill.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        fill.shader = LinearGradient(0f, 0f, 0f, FADE, -0x1000000, 0, Shader.TileMode.CLAMP)
        c.drawRect(bounds, fill)
    }

    /** Only its outline, in one color: far away there's nothing else to see of it. What's around it stays away. */
    fun flat(c: Canvas, color: Int) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = color }
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; this.color = color }
        for (p in parts) if ((p.kind == 'f' || p.kind == 's') && p.lit >= 0.3f) c.drawPath(p.path, if (p.width > 0f) pen.apply { strokeWidth = p.width } else fill)
    }

    private fun of(color: Int, i: Int) = (color shr (16 - 8 * i) and 255) / 255f
    private fun color(q: FloatArray, a: Float) = ((a.coerceIn(0f, 1f) * 255).roundToInt() shl 24) or ((q[0].coerceIn(0f, 1f) * 255).roundToInt() shl 16) or ((q[1].coerceIn(0f, 1f) * 255).roundToInt() shl 8) or (q[2].coerceIn(0f, 1f) * 255).roundToInt()

    companion object {
        /** How far below the ground it's gone. */
        const val FADE = 62f
        private const val PANE = 0xFF22324D.toInt()

        // The place that's up and the one from before.
        private val kept = Collections.synchronizedMap(object : LinkedHashMap<String, Shape>(4, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Shape>?) = size > 3
        })

        fun of(context: Context, s: Sight): Shape? = kept[s.id] ?: runCatching { Shape(context.assets.open("sights/${s.id}.txt").use { it.readBytes().decodeToString() }) }.onFailure { android.util.Log.w("GlassSky", "No ${s.id}", it) }.getOrNull()?.also { kept[s.id] = it }
    }
}

/** What a sky makes of everything that's under it. */
internal class Air(
    r: Float, g: Float, b: Float,
    /** The color of the air, up there and at the ground, and how much of it lies between here and there. */
    val haze: Int, val foot: Int, val far: Float, val low: Float,
    /** How many of the lights are on, and how much of it is lit from below. */
    val on: Float = 0f, val flood: Float = 0f
) {
    val light = floatArrayOf(r, g, b)

    companion object {
        private val real = mapOf(
            Sky.CLEAR to Air(1f, 0.99f, 1f, 0x8CBDEC, 0xB9DBF9, 0.27f, 0.62f),
            Sky.CLOUDY to Air(0.78f, 0.81f, 0.87f, 0xAAB4C3, 0xC6CDD7, 0.32f, 0.70f),
            Sky.RAIN to Air(0.40f, 0.50f, 0.60f, 0x34546D, 0x3F6079, 0.32f, 0.66f, 0.90f, 0.62f),
            Sky.STORM to Air(0.30f, 0.34f, 0.48f, 0x2D3F5A, 0x3B4467, 0.30f, 0.66f, 0.90f, 0.62f),
            Sky.SNOW to Air(0.90f, 0.95f, 1.02f, 0xB4CDEA, 0xD6E6F7, 0.36f, 0.74f, 0.25f),
            Sky.NIGHT to Air(0.13f, 0.15f, 0.30f, 0x141738, 0x1A1E46, 0.18f, 0.62f, 1f, 1f),
            Sky.DAWN to Air(0.62f, 0.56f, 0.86f, 0xB79BDD, 0xE9B0C4, 0.30f, 0.62f, 0.12f),
            Sky.DUSK to Air(0.70f, 0.44f, 0.40f, 0xF6B98A, 0xFFD7A0, 0.24f, 0.60f, 0.20f),
            Sky.GLOW to Air(0.36f, 0.22f, 0.42f, 0x8F4A80, 0xE2728A, 0.24f, 0.58f, 0.85f, 0.55f),
            Sky.DUST to Air(0.78f, 0.70f, 0.58f, 0xD9CBB0, 0xDDD0B8, 0.52f, 0.86f)
        )
        private val flat = mapOf(
            Sky.CLEAR to Air(1f, 1f, 1f, 0xB0D5FA, 0xBFDCF8, 0.14f, 0.46f),
            Sky.CLOUDY to Air(0.84f, 0.87f, 0.92f, 0xBFCEDE, 0xB4C6D9, 0.22f, 0.50f),
            Sky.RAIN to Air(0.46f, 0.55f, 0.68f, 0x2E4C6E, 0x305373, 0.26f, 0.54f, 0.90f, 0.60f),
            Sky.STORM to Air(0.42f, 0.40f, 0.62f, 0x443C80, 0x463D80, 0.26f, 0.54f, 0.90f, 0.60f),
            Sky.SNOW to Air(0.94f, 0.97f, 1.02f, 0xCCDFF4, 0xF4F9FE, 0.24f, 0.54f, 0.25f),
            Sky.NIGHT to Air(0.21f, 0.21f, 0.45f, 0x232459, 0x2F3073, 0.16f, 0.52f, 1f, 1f),
            Sky.DAWN to Air(0.86f, 0.78f, 0.98f, 0xD3C4F2, 0xC6B3EA, 0.24f, 0.52f, 0.12f),
            Sky.DUSK to Air(0.96f, 0.64f, 0.62f, 0xEC9C8E, 0xECA496, 0.30f, 0.56f, 0.20f),
            Sky.GLOW to Air(0.50f, 0.30f, 0.55f, 0x8A488C, 0xB05B8A, 0.20f, 0.50f, 0.85f, 0.60f),
            Sky.DUST to Air(0.95f, 0.87f, 0.74f, 0xE4D2A6, 0xE2CD9C, 0.36f, 0.60f)
        )

        fun of(sky: Sky, drawn: Boolean): Air = (if (drawn) flat else real).getValue(sky)
    }
}

/** A landmark in the light of one sky, ready to be put up. */
class Stand internal constructor(
    val sight: Sight, val sky: Sky, val drawn: Boolean, val fine: Float, val from: Float, val until: Float,
    internal val shape: Shape, internal val photo: Photo?, internal val sharp: Bitmap,
    /** What the lamp shines on, without a color. */
    internal val lamp: Bitmap?,
    /** The way it looks through fogged up glass. */
    internal val soft: Bitmap,
    /** Everything on it that moves. */
    internal val alive: Alive,
    internal val box: RectF, internal val on: Float,
    /** How much of it can be seen yet. */
    internal var there: Float
) {
    companion object {
        /** [fine] is how many pixels there are to a unit, and [from] and [until] are how far to the left and the right of its middle there's any window. */
        fun of(context: Context, s: Sight, sky: Sky, drawn: Boolean, fine: Float, from: Float, until: Float, soft: Boolean): Stand? {
            val shape = Shape.of(context, s) ?: return null
            val air = Air.of(sky, drawn)
            val photo = if (drawn) null else Photo.of(context, s)
            val box = RectF(from, -s.tall - 12f, until, Shape.FADE)
            val w = (box.width() * fine).roundToInt().coerceIn(1, 4096)
            val h = (box.height() * fine).roundToInt().coerceIn(1, 4096)
            val alive = Alive(shape, s, air, photo)
            fun make(kind: Bitmap.Config, lamp: Boolean, still: Boolean = false, k: Float = 1f): Bitmap = Bitmap.createBitmap(max(1, (w * k).roundToInt()), max(1, (h * k).roundToInt()), kind).also { b ->
                Canvas(b).run {
                    scale(b.width / box.width(), b.height / box.height())
                    translate(-box.left, -box.top)
                    shape.paint(this, s, air, box, lamp, photo)
                    if (still) alive.draw(this, 0f, 0f, 1f)
                }
            }
            val sharp = make(Bitmap.Config.ARGB_8888, false)
            // Out of focus nobody sees whether it moves, but it has to be there.
            val small = (if (shape.moves) make(Bitmap.Config.ARGB_8888, false, true, 0.5f) else sharp).let { q -> blurred(q, max(2, (box.width() / 5f).roundToInt()), max(2, (box.height() / 5f).roundToInt())).also { if (q !== sharp) q.recycle() } }
            return Stand(s, sky, drawn, fine, from, until, shape, photo, if (soft) sharp else runCatching { sharp.copy(Bitmap.Config.HARDWARE, false) }.getOrNull()?.also { sharp.recycle() } ?: sharp,
                if (s.lamp != null && air.on > 0f) make(Bitmap.Config.ALPHA_8, true) else null, small, alive, box, air.on, if (soft) 1f else 0f)
        }

        /** Small, and with nothing sharp left in it. */
        private fun blurred(b: Bitmap, w: Int, h: Int): Bitmap {
            var t = b
            // By halves, so that no pixel's left out.
            while (t.width > w * 2 && t.height > h * 2) t = Bitmap.createScaledBitmap(t, t.width / 2, t.height / 2, true)
            t = Bitmap.createScaledBitmap(t, w, h, true)
            val px = IntArray(w * h)
            t.getPixels(px, 0, w, 0, 0, w, h)
            val a = Array(4) { FloatArray(w * h) }
            for (i in px.indices) { val k = (px[i] ushr 24) / 255f; a[3][i] = k; for (j in 0..2) a[j][i] = (px[i] shr (16 - 8 * j) and 255) * k }
            val r = 1
            repeat(3) {
                for (q in a) {
                    val o = q.copyOf()
                    for (y in 0 until h) for (x in 0 until w) { var sum = 0f; for (d in -r..r) (x + d).let { if (it in 0 until w) sum += o[y * w + it] }; q[y * w + x] = sum / (2 * r + 1) }
                    val p = q.copyOf()
                    for (y in 0 until h) for (x in 0 until w) { var sum = 0f; for (d in -r..r) (y + d).let { if (it in 0 until h) sum += p[it * w + x] }; q[y * w + x] = sum / (2 * r + 1) }
                }
            }
            for (i in px.indices) {
                val k = a[3][i]
                px[i] = if (k < 0.004f) 0 else ((k * 255).roundToInt().coerceIn(0, 255) shl 24) or ((a[0][i] / k).roundToInt().coerceIn(0, 255) shl 16) or ((a[1][i] / k).roundToInt().coerceIn(0, 255) shl 8) or (a[2][i] / k).roundToInt().coerceIn(0, 255)
            }
            return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        }
    }
}
