package com.glasssky.app.sky

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** What the drawn skies are drawn with. Colors are written "#rrggbb" or "#rrggbbaa". */
internal class Pen(val c: Canvas) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()

    private fun ready(color: String, shader: Shader? = null) = ready(ink(color), shader)
    private fun ready(color: Int, shader: Shader? = null) = paint.apply {
        reset()
        isAntiAlias = true
        // Or a sky that goes slowly from one color to the next would do that in steps.
        isDither = true
        this.color = color
        this.shader = shader
    }

    inline fun at(x: Float, y: Float, turn: Float = 0f, size: Float = 1f, draw: Pen.() -> Unit) {
        c.save()
        c.concat(Matrix().apply { setScale(size, size); postRotate(turn); postTranslate(x, y) })
        draw()
        c.restore()
    }

    fun fill(color: String, shape: Path.() -> Unit) = c.drawPath(Path().apply(shape), ready(color))
    fun fill(color: Int, shape: Path.() -> Unit) = c.drawPath(Path().apply(shape), ready(color))
    fun fill(shader: Shader, shape: Path.() -> Unit) = c.drawPath(Path().apply(shape), ready("#000000", shader))
    fun line(color: String, w: Float, shape: Path.() -> Unit) = c.drawPath(Path().apply(shape), ready(color).apply { style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND })
    fun ell(color: String, x: Float, y: Float, a: Float, b: Float = a, turn: Float = 0f) {
        oval.set(x - a, y - b, x + a, y + b)
        c.save()
        c.rotate(turn, x, y)
        c.drawOval(oval, ready(color))
        c.restore()
    }

    fun bar(color: String, x: Float, y: Float, w: Float, h: Float) = c.drawRoundRect(x, y, x + w, y + h, h / 2, h / 2, ready(color))
    inline fun clip(shape: Path.() -> Unit, draw: Pen.() -> Unit) {
        c.save()
        c.clipPath(Path().apply(shape))
        draw()
        c.restore()
    }

    companion object {
        fun ink(hex: String): Int = hex.substring(1).toLong(16).let { v -> if (hex.length == 9) (((v and 0xff) shl 24) or (v shr 8)).toInt() else (v or 0xff000000L).toInt() }
        /** From one color at [from] down to another at [until], with more on the way if need be. */
        fun down(from: Float, until: Float, vararg stops: Pair<Float, Int>): Shader = LinearGradient(0f, from, 0f, until, IntArray(stops.size) { stops[it].second }, FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP)
        fun fade(hex: String, much: Float): Int = (ink(hex) and 0xffffff) or ((255 * much).roundToInt() shl 24)
        fun glow(x: Float, y: Float, r: Float, vararg stops: Pair<Float, String>): Shader = RadialGradient(x, y, r, IntArray(stops.size) { ink(stops[it].second) }, FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP)
    }
}

/**
 * The same ten skies in the other kind: drawn, out of flat shapes. Light
 * spreads out from the sun and the moon in rings, and each of those is the
 * cookie that's everywhere in this app, only a lot bigger. Clouds are three
 * sheets that lie on top of each other and are gone toward their foot, and the
 * land has three ridges with haze between them. Everything that moves in the
 * real ones moves in these too, so the window hardly has to know which it's
 * got.
 */
internal object Drawn {
    /** Where the pictures of the land begin and end, and where on them a landmark would stand. Below its end there's only one color. */
    private fun starts(lies: Boolean) = if (lies) 520f else 440f
    private fun ends(lies: Boolean) = if (lies) 860f else 770f
    fun stands(lies: Boolean) = if (lies) 690f else 593.7f

    private class Paper(
        val sky: List<Pair<Float, String>>,
        /** The sheets of the clouds, the one at the back first. A sky that's closed has a set for each of them. */
        val clouds: List<List<String>>,
        /** What they fade into. */
        val foot: String,
        /** The ridges, the farthest first: at the top, and where the haze has got them. */
        val land: List<Pair<String, String>>,
        val woods: String,
        val lights: Boolean = false,
        val thick: Float = 1f
    )

    private fun paper(sky: Sky): Paper = when (sky) {
        Sky.CLEAR -> Paper(
            listOf(0f to "#6fb4fb", 0.36f to "#a5d2ff", 0.62f to "#d9ecff", 1f to "#eaf5ff"), listOf(listOf("#d4e8fd", "#eef7ff", "#ffffff")), "#ffffff",
            listOf("#a9cdf3" to "#d3e7fb", "#86b7ea" to "#bfdcf8", "#5f9bdc" to "#a7cdf2"), "#4f8bd0"
        )
        Sky.DAWN -> Paper(
            listOf(0f to "#8ea9f7", 0.26f to "#bdb9fa", 0.46f to "#eccbf0", 0.60f to "#ffd9cf", 0.70f to "#ffe9c2", 1f to "#fff1d8"), listOf(listOf("#c9bdf6", "#f0d3f3", "#fff0ee")), "#ffe6e2",
            listOf("#b9b2f0" to "#e9c9ec", "#938fe0" to "#c6b3ea", "#6f6cc9" to "#a391dc"), "#615dbb"
        )
        Sky.DUSK -> Paper(
            listOf(0f to "#f79a7c", 0.30f to "#ffb68d", 0.55f to "#ffd3a3", 0.68f to "#ffe3b8", 1f to "#ffe9cc"), listOf(listOf("#f7a08a", "#ffbfa0", "#ffd9bb")), "#ffd9b4",
            listOf("#ee9a8d" to "#f8bfa0", "#d87f86" to "#eca496", "#b75f79" to "#dd8d8d"), "#a44f6c"
        )
        Sky.GLOW -> Paper(
            listOf(0f to "#33246b", 0.28f to "#6a3a8d", 0.50f to "#b45a93", 0.64f to "#f08a86", 1f to "#ffb08e"), listOf(listOf("#5a3486", "#7f4a97", "#b0629a")), "#ff9d8e",
            listOf("#a5538c" to "#df7f8a", "#7a3d80" to "#b05b8a", "#4d2767" to "#7a3f7c"), "#412059", true
        )
        Sky.NIGHT -> Paper(
            listOf(0f to "#0b0d2b", 0.34f to "#17194a", 0.60f to "#2a2a6b", 1f to "#3a3a86"), listOf(listOf("#26285f", "#33357a", "#454896")), "#3a3a86",
            listOf("#2a2b68" to "#3a3b82", "#1f2057" to "#2f3073", "#14153f" to "#23245c"), "#101134", true, 0.9f
        )
        Sky.CLOUDY -> Paper(
            listOf(0f to "#9db4cf", 0.4f to "#c3d2e3", 0.7f to "#e0e8f1", 1f to "#eaf0f6"),
            listOf(
                listOf("#8ea6c4", "#a4b9d2", "#b7c9dc"), listOf("#97aeca", "#adc0d6", "#c1d0e1"), listOf("#a2b7cf", "#b9c9dc", "#cedae7"), listOf("#adc0d5", "#c4d2e2", "#d9e3ed"), listOf("#b8c8db", "#d0dbe7", "#e6edf4")
            ), "#dfe7f0",
            listOf("#a5b8cd" to "#c9d6e4", "#8ba3bd" to "#b4c6d9", "#6d89a7" to "#9db4cc"), "#5f7c9b"
        )
        Sky.RAIN -> Paper(
            listOf(0f to "#13233b", 0.35f to "#24405f", 0.62f to "#3d648a", 1f to "#4a7399"),
            listOf(listOf("#0f1d32", "#172a44", "#203754"), listOf("#152742", "#1f3653", "#2a4766"), listOf("#1c3350", "#294664", "#375a7b"), listOf("#234060", "#325474", "#436a8d")), "#2b4a6b",
            listOf("#2b4c6d" to "#3f6689", "#1f3a57" to "#305373", "#152a43" to "#233f5d"), "#10233a", true
        )
        Sky.STORM -> Paper(
            listOf(0f to "#17163a", 0.35f to "#2f2b63", 0.62f to "#5a4d95", 1f to "#6f60ab"),
            listOf(listOf("#15133a", "#201d4c", "#2d295f"), listOf("#1d1a48", "#2a265e", "#393473"), listOf("#27235a", "#383272", "#4b4489"), listOf("#322d69", "#474083", "#5e569c")), "#3a3372",
            listOf("#3f3878" to "#5d5199", "#2c2760" to "#463d80", "#1d1a49" to "#302a66"), "#17143d", true
        )
        Sky.SNOW -> Paper(
            listOf(0f to "#a9caee", 0.4f to "#cfe2f7", 0.7f to "#eaf3fd", 1f to "#f6fafe"),
            listOf(listOf("#93b8e2", "#abc9ea", "#c3d9f1"), listOf("#9dc0e6", "#b8d1ee", "#d0e2f5"), listOf("#adcbeb", "#c8dcf3", "#e2edf9")), "#e4effb",
            listOf("#a9c7e8" to "#dce9f8", "#d8e7f7" to "#f4f9fe", "#ffffff" to "#e6f0fb"), "#7fa6d2"
        )
        Sky.DUST -> Paper(
            listOf(0f to "#dcc48e", 0.4f to "#ead7ab", 0.7f to "#f4e8cb", 1f to "#f8f0dc"), listOf(listOf("#e2cf9f", "#ecdeb9", "#f6ecd2")), "#f4e8cb",
            listOf("#dcc593" to "#ecdcb6", "#cdb279" to "#e2cd9c", "#b8995c" to "#d6bd85"), "#a98a4d"
        )
    }

    private inline fun paint(w: Float, h: Float, k: Float, kind: Bitmap.Config = Bitmap.Config.ARGB_8888, draw: Pen.() -> Unit): Bitmap {
        val b = Bitmap.createBitmap((w * k).roundToInt(), (h * k).roundToInt(), kind)
        Canvas(b).apply { scale(b.width / w, b.height / h) }.let { Pen(it).draw() }
        return b
    }

    private fun Bitmap.kept(soft: Boolean): Bitmap = if (soft) this else runCatching { copy(Bitmap.Config.HARDWARE, false) }.getOrNull() ?: this

    fun art(sky: Sky, lies: Boolean, soft: Boolean): Art {
        val wide = if (lies) LYING else WIDE
        val p = paper(sky)
        val top = starts(lies)
        // Nothing in it has an edge, so it doesn't have to be fine.
        val base = paint(wide, TALL, if (lies) 0.6f else 1.2f) { fill(Pen.down(0f, TALL, *p.sky.map { (t, c) -> t to Pen.ink(c) }.toTypedArray())) { addRect(0f, 0f, wide, TALL, Path.Direction.CW) } }
        val end = ends(lies)
        val front = paint(wide, end - top, if (lies) 1.2121f else 2.35f) { c.translate(0f, -top); land(sky, p, wide, lies) }
        // What's nearest is a picture of its own: where a city stands, that's what's there instead.
        val under = top + 96f
        val near = paint(wide, end - under, if (lies) 1.2121f else 2.35f) { c.translate(0f, -under); near(sky, p, wide, lies) }
        val spots = clouds(sky, lies)
        // One picture for every kind of cloud there is, as fine as the biggest of them needs it, up to a point.
        val made = HashMap<Int, Bitmap>()
        val clouds = spots.map { s ->
            val key = s.kind + 3 * s.set
            val b = made.getOrPut(key) { val w = spots.filter { it.kind == s.kind && it.set == s.set }.maxOf { it.w }; paint(BOX_W, BOX_H, (w * (if (lies) 1.5f else 2.6f)).coerceIn(300f, 940f)) { cloud(s.kind, p.clouds[s.set], p.foot, p.thick) } }
            Cloud(key, s.x - w(s.w) / 2, s.y - s.w * UP, w(s.w), BOX_H / BOX_W, s.speed, s.from, 1f, s.flip) to b
        }
        val (sun, reach) = sun(sky, lies)
        // How it looks out of focus: small, and blurred three times over.
        val small = Bitmap.createBitmap(if (lies) 320 else 164, if (lies) 180 else 298, Bitmap.Config.ARGB_8888)
        Canvas(small).apply {
            scale(small.width / wide, small.height / TALL)
            drawBitmap(base, null, RectF(0f, 0f, wide, TALL), smooth)
            for ((q, b) in clouds) if (q.from < 0.45f) drawBitmap(b, null, RectF(q.x, q.y, q.x + q.w, q.y + q.w * q.tall), smooth)
            drawBitmap(front, null, RectF(0f, top, wide, end), smooth)
            drawBitmap(near, null, RectF(0f, under, wide, end), smooth)
            drawRect(0f, end - 1f, wide, TALL, Paint().apply { color = Pen.ink(p.land[2].second) })
        }
        val fog = blurred(small, if (lies) 5 else 6)
        val mini = Bitmap.createScaledBitmap(small, small.width / 2 * 2 * 3 / 4, small.height * 3 / 4, true)
        val kept = made.mapValues { it.value.kept(soft) }
        return Art(base.kept(soft), front.kept(soft), sun?.kept(soft), fog.kept(soft), mini, clouds.map { (q, _) -> q to kept.getValue(q.res) }, wide, reach, true, Land(top, end, near.kept(soft), under, Pen.ink(p.land[1].second), Pen.ink(p.land[2].second)))
    }

    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

    // Light.

    /** A cookie: round, with [n] soft bumps all the way round. */
    private fun Path.cookie(x: Float, y: Float, r: Float, n: Int, bump: Float, turn: Float = 0f) {
        val m = maxOf(120, n * 32)
        for (i in 0..m) {
            val t = i / m.toFloat() * 2f * PI.toFloat()
            val q = r * (1f + bump * cos(n * t))
            val a = x + q * cos(t + turn)
            val b = y + q * sin(t + turn)
            if (i == 0) moveTo(a, b) else lineTo(a, b)
        }
        close()
    }

    /**
     * The rings that light spreads out in, without a color: the wide ones that
     * go all over the sky, and the ones close by. They're as strong as they
     * ever get, and the window makes them as faint as they should be. How far
     * they reach is [REACH].
     */
    fun rings(n: Int): Bitmap = if (n == 0) paint(REACH[0] * 2, REACH[0] * 2, 1f, Bitmap.Config.ALPHA_8) {
        ring(0, 760f, 20, 0.026f, 0.160f, 0.10f); ring(0, 570f, 17, 0.030f, 0.184f, -0.12f); ring(0, 412f, 14, 0.034f, 0.225f, 0.15f)
    } else paint(REACH[1] * 2, REACH[1] * 2, 2f, Bitmap.Config.ALPHA_8) {
        ring(1, 288f, 12, 0.038f, 0.24f, -0.20f); ring(1, 190f, 10, 0.042f, 0.36f, 0.25f); ring(1, 120f, 8, 0.046f, 0.62f, -0.30f)
    }

    val REACH = floatArrayOf(782f, 300f)
    private fun Pen.ring(n: Int, r: Float, bumps: Int, bump: Float, much: Float, turn: Float) = fill(Pen.fade("#ffffff", much)) { cookie(REACH[n], REACH[n], r, bumps, bump, turn) }

    /** The sun at that time of day, and how far it reaches from its middle. */
    private fun sun(sky: Sky, lies: Boolean): Pair<Bitmap?, Float> {
        val z = if (lies) 1.25f else 1f
        val k = if (lies) 2.2f else 3f
        fun one(r: Float, top: String, foot: String, ring: String? = null) = paint(192f, 192f, k) {
            if (ring != null) fill(Pen.ink(ring)) { cookie(96f, 96f, r * 1.5f, 7, 0.050f, 0.8f) }
            fill(Pen.down(96f - r, 96f + r, 0f to Pen.ink(top), 1f to Pen.ink(foot))) { cookie(96f, 96f, r, 7, 0.050f, 0.3f) }
        } to 96f * z
        return when (sky) {
            Sky.CLEAR -> one(56f, "#ffe06c", "#ffbd2b", "#fff2bdcc")
            Sky.DAWN -> one(66f, "#ffd978", "#ffb277")
            Sky.DUSK -> one(78f, "#ff9a5a", "#ff5f4e")
            // No more than a pale coin.
            Sky.DUST -> one(46f, "#fffaec", "#fff5dd")
            else -> null to 0f
        }
    }

    // Clouds.

    /** Where a cloud is: the middle of its foot, and how wide it is. [set] is which colors it has. */
    private class Spot(val x: Float, val y: Float, val w: Float, val kind: Int, val speed: Float, val from: Float, val flip: Boolean = false, val set: Int = 0)

    // The box that a cloud a unit wide fits into, and how far up its foot is.
    private const val BOX_W = 1.12f
    private const val BOX_H = 0.52f
    private const val UP = 0.42f
    private fun w(of: Float) = of * BOX_W

    /** Its heads from the left to the right: where, and how big. */
    private val Heads = arrayOf(
        floatArrayOf(-0.33f, 0.115f, -0.16f, 0.175f, 0.08f, 0.215f, 0.29f, 0.135f), floatArrayOf(-0.30f, 0.135f, -0.08f, 0.205f, 0.16f, 0.160f, 0.33f, 0.105f), floatArrayOf(-0.31f, 0.105f, -0.13f, 0.150f, 0.10f, 0.185f, 0.30f, 0.120f)
    )

    private fun Pen.sheet(x: Float, y: Float, w: Float, kind: Int, flip: Boolean, color: String, foot: String, much: Float, until: Float) {
        val h = Heads[kind % 3]
        val f = if (flip) -1f else 1f
        fill(Pen.down(y - w * 0.40f, y + w * 0.07f, 0f to Pen.fade(color, much), 0.36f to Pen.fade(color, much), until to Pen.fade(foot, 0f), 1f to Pen.fade(foot, 0f))) {
            for (i in h.indices step 2) addCircle(x + h[i] * w * f, y - h[i + 1] * w * 0.86f, h[i + 1] * w, Path.Direction.CW)
            addRoundRect(x - w * 0.47f, y - w * 0.13f, x + w * 0.47f, y + w * 0.07f, w * 0.10f, w * 0.10f, Path.Direction.CW)
        }
    }

    /** Three sheets on top of each other, each a bit lighter than the one behind it. */
    private fun Pen.cloud(kind: Int, colors: List<String>, foot: String, much: Float) = at(BOX_W / 2, UP) {
        val f = kind % 2 == 1
        val s = if (f) -1f else 1f
        sheet(-0.13f * s, -0.075f, 0.80f, kind + 1, !f, colors[0], foot, 0.85f * much, 0.98f)
        sheet(0f, 0f, 1f, kind, f, colors[1], foot, 0.95f * much, 0.99f)
        sheet(0.10f * s, 0.045f, 0.62f, kind + 2, f, colors[2], foot, much, 0.96f)
    }

    private fun clouds(sky: Sky, lies: Boolean): List<Spot> = when (sky) {
        // From the top down. Nothing shows through a head, and the next one always begins where one ends.
        Sky.CLOUDY -> if (lies) listOf(
            Spot(1240f, 150f, 1050f, 0, 0f, 0f, false, 0), Spot(250f, 190f, 1040f, 1, 0f, 0f, false, 1), Spot(1390f, 370f, 900f, 2, 0f, 0f, false, 2), Spot(640f, 420f, 900f, 0, 0f, 0f, false, 3), Spot(1180f, 580f, 820f, 1, 0f, 0f, false, 4), Spot(110f, 600f, 780f, 2, 0f, 0f, true, 4)
        ) else listOf(Spot(373f, 104f, 470f, 0, 0f, 0f, false, 0), Spot(39f, 150f, 470f, 1, 0f, 0f, false, 1), Spot(422f, 262f, 440f, 2, 0f, 0f, false, 2), Spot(79f, 352f, 430f, 0, 0f, 0f, false, 3), Spot(393f, 452f, 400f, 1, 0f, 0f, false, 4))
        Sky.RAIN, Sky.STORM -> if (lies) listOf(
            Spot(1180f, 70f, 1250f, 2, 0f, 0f, false, 0), Spot(270f, 120f, 1200f, 1, 0f, 0f, false, 1), Spot(1400f, 250f, 1000f, 0, 0f, 0f, false, 2), Spot(720f, 300f, 980f, 2, 0f, 0f, false, 3)
        ) else listOf(Spot(363f, 66f, 600f, 2, 0f, 0f, false, 0), Spot(69f, 112f, 580f, 1, 0f, 0f, false, 1), Spot(432f, 196f, 500f, 0, 0f, 0f, false, 2), Spot(128f, 262f, 520f, 2, 0f, 0f, false, 3))
        Sky.SNOW -> if (lies) listOf(Spot(1220f, 130f, 1080f, 0, 0f, 0f, false, 0), Spot(280f, 180f, 1060f, 1, 0f, 0f, false, 1), Spot(1330f, 360f, 880f, 2, 0f, 0f, false, 2), Spot(640f, 330f, 700f, 2, 0f, 0f, true, 2))
        else listOf(Spot(373f, 92f, 520f, 0, 0f, 0f, false, 0), Spot(49f, 142f, 500f, 1, 0f, 0f, false, 1), Spot(412f, 262f, 430f, 2, 0f, 0f, false, 2))
        else -> if (lies) listOf(
            Spot(1180f, 230f, 430f, 0, 2.6f, 0.08f), Spot(300f, 330f, 380f, 1, 3.2f, 0.16f), Spot(820f, 470f, 330f, 2, 2.2f, 0.26f), Spot(560f, 180f, 360f, 0, 1.8f, 0.36f, true), Spot(1430f, 460f, 460f, 1, 3.6f, 0.46f),
            Spot(90f, 170f, 480f, 2, 2.9f, 0.54f), Spot(880f, 260f, 520f, 1, 2.4f, 0.62f, true), Spot(480f, 520f, 460f, 0, 3.4f, 0.70f), Spot(1260f, 120f, 520f, 2, 3.0f, 0.78f, true)
        ) else listOf(
            Spot(452f, 205f, 230f, 0, 2.2f, 0.08f), Spot(59f, 446f, 210f, 1, 2.6f, 0.16f), Spot(344f, 372f, 150f, 2, 1.7f, 0.26f), Spot(150f, 330f, 130f, 0, 1.4f, 0.36f, true), Spot(400f, 470f, 240f, 1, 3.0f, 0.46f),
            Spot(90f, 170f, 260f, 2, 2.4f, 0.54f), Spot(300f, 120f, 300f, 1, 2.0f, 0.62f, true), Spot(210f, 440f, 260f, 0, 2.8f, 0.70f), Spot(430f, 300f, 280f, 2, 2.6f, 0.78f, true)
        )
    }

    // Land.

    private fun chance(n: Int): Float {
        var x = n * 0x27d4eb2d
        x = x xor (x ushr 15)
        x *= 0x2c1b3c6d
        x = x xor (x ushr 12)
        x *= 0x297a2d39
        x = x xor (x ushr 15)
        return (x ushr 1) / 2147483648f
    }

    /** One of the ridges, from one side to the other: how far down it is at any place. */
    private class Ridge(val y: Float, val tall: Float, val at: Float, val long: Float) : (Float) -> Float {
        override fun invoke(x: Float): Float = y + tall * (0.62f * sin(x / long * 2f + at) + 0.26f * sin(x / long * 4.7f + at * 2.3f) + 0.12f * sin(x / long * 11.3f + at * 5.1f))
    }

    private fun Pen.ridge(r: Ridge, w: Float, colors: Pair<String, String>): Ridge {
        fill(Pen.down(r.y - r.tall, r.y + 150f, 0f to Pen.ink(colors.first), 1f to Pen.ink(colors.second))) {
            moveTo(-8f, TALL + 4f)
            var x = -8f
            while (x <= w + 12f) { lineTo(x, r(x)); x += 4f }
            lineTo(w + 12f, TALL + 4f)
            close()
        }
        return r
    }

    /** Woods along a ridge: only their tops, one round one next to the other. */
    private fun Pen.woods(r: Ridge, w: Float, color: String, seed: Int, size: Float) {
        val n = (w / 54f).roundToInt()
        fill(color) {
            for (g in 0 until n) {
                val l = (0.35f + 0.65f * chance(seed + g * 11)) * w / n * 1.05f
                val from = (g + 0.2f + 0.6f * chance(seed + g * 7)) / n * w - l / 2
                var x = from
                var k = 0
                while (x < from + l) {
                    val e = sin((x - from) / l * PI.toFloat())
                    val q = size * (0.34f + 0.5f * e) * (0.75f + 0.5f * chance(seed + g * 31 + k++))
                    addCircle(x, r(x) - q * 0.35f * e, q, Path.Direction.CW)
                    x += q * 1.05f
                }
            }
        }
    }

    /** Somebody's still up. */
    private fun Pen.windows(r: Ridge, w: Float, color: String, seed: Int, each: Float, down: Float) = repeat((w / each).toInt()) { i ->
        val x = chance(seed + i) * w
        val y = r(x) + 8f + chance(seed + i * 3) * down
        val c0 = Pen.fade(color, 0.5f + 0.5f * chance(seed + i * 5))
        repeat(1 + (chance(seed + i * 9) * 3).toInt()) { k -> fill(c0) { addRoundRect(x + k * 5f, y, x + k * 5f + 3f, y + 3.8f, 0.9f, 0.9f, Path.Direction.CW) } }
    }

    /** Haze that lies in a valley. It thins out upwards and downwards as well: with an edge it looked like a ruler lying there. */
    private fun Pen.mist(x: Float, y: Float, w: Float, h: Float, color: String, much: Float) {
        val across = LinearGradient(x, 0f, x + w, 0f, intArrayOf(Pen.fade(color, 0f), Pen.fade(color, much), Pen.fade(color, much), Pen.fade(color, 0f)), floatArrayOf(0f, 0.22f, 0.78f, 1f), Shader.TileMode.CLAMP)
        val down = LinearGradient(0f, y - h * 0.8f, 0f, y + h * 1.9f, intArrayOf(0x00ffffff, 0x8cffffff.toInt(), -1, 0x8cffffff.toInt(), 0x00ffffff), floatArrayOf(0f, 0.24f, 0.46f, 0.70f, 1f), Shader.TileMode.CLAMP)
        fill(ComposeShader(across, down, PorterDuff.Mode.DST_IN)) { addRect(x, y - h * 0.8f, x + w, y + h * 1.9f, Path.Direction.CW) }
    }

    /** A pointed tree: three skirts, each with snow on it. */
    private fun Pen.pine(x: Float, y: Float, h: Float, body: String, snow: String) {
        fill(body) { addRoundRect(x - h * 0.03f, y - h * 0.12f, x + h * 0.03f, y + h * 0.02f, h * 0.02f, h * 0.02f, Path.Direction.CW) }
        for (i in 0..2) {
            val t = y - h * (0.96f - i * 0.23f)
            val b = y - h * (0.52f - i * 0.21f)
            val w = h * (0.15f + i * 0.065f)
            fun down(k: Float) = t + (b - t) * k
            val skirt: Path.() -> Unit = {
                moveTo(x, t)
                quadTo(x + w * 0.30f, down(0.62f), x + w, b - h * 0.02f)
                quadTo(x + w * 0.9f, b + h * 0.035f, x + w * 0.5f, b + h * 0.028f)
                quadTo(x, b + h * 0.012f, x - w * 0.5f, b + h * 0.028f)
                quadTo(x - w * 0.9f, b + h * 0.035f, x - w, b - h * 0.02f)
                quadTo(x - w * 0.30f, down(0.62f), x, t)
                close()
            }
            fill(body, skirt)
            clip(skirt) {
                fill(snow) {
                    moveTo(x - w * 1.2f, t - 4f)
                    lineTo(x + w * 1.2f, t - 4f)
                    lineTo(x + w * 0.62f, down(0.72f))
                    quadTo(x + w * 0.34f, down(0.50f), x + w * 0.10f, down(0.70f))
                    quadTo(x - w * 0.14f, down(0.86f), x - w * 0.34f, down(0.60f))
                    quadTo(x - w * 0.55f, down(0.52f), x - w * 0.80f, down(0.82f))
                    close()
                }
            }
        }
    }

    private fun Pen.pines(r: Ridge, w: Float, seed: Int, each: Float, h: Float, body: String) {
        val all = ArrayList<Pair<Float, Float>>()
        val n = (w / each).roundToInt()
        for (i in 0 until n) {
            val at = (i + 0.15f + 0.7f * chance(seed + i * 7)) / n * w
            val m = 1 + (chance(seed + i * 11) * 3.4f).toInt()
            for (k in 0 until m) all += at + (k - (m - 1) / 2f) * h * (0.40f + 0.16f * chance(seed + i * 5 + k)) to h * (0.66f + 0.5f * chance(seed + i * 13 + k * 3))
        }
        for ((x, t) in all.sortedByDescending { it.second }) pine(x, r(x) + t * 0.05f, t, body, "#ffffff")
    }

    /** Where in their waves the three ridges begin, so that no sky has the same hills as another. */
    private fun waves(sky: Sky): Triple<Float, Float, Float> = when (sky) {
        Sky.CLEAR -> Triple(0.7f, 2.6f, 0.3f)
        Sky.DUSK, Sky.GLOW -> Triple(2.0f, 0.5f, 1.7f)
        Sky.NIGHT -> Triple(1.4f, 0.2f, 2.3f)
        Sky.CLOUDY -> Triple(1.2f, 2.9f, 0.6f)
        Sky.RAIN -> Triple(0.6f, 2.2f, 1.1f)
        Sky.STORM -> Triple(1.6f, 0.2f, 1.1f)
        Sky.SNOW -> Triple(1.1f, 2.6f, 0.4f)
        Sky.DAWN, Sky.DUST -> Triple(0.9f, 2.4f, 0.3f)
    }

    // Lying down the land goes on farther to both sides, and the hills are longer.
    private fun down(lies: Boolean) = if (lies) 90f else 0f
    private fun long(lies: Boolean) = if (lies) 1.5f else 1f

    /** The two ridges that are farther away. */
    private fun Pen.land(sky: Sky, p: Paper, w: Float, lies: Boolean) {
        val down = down(lies)
        val z = long(lies)
        val (a, b) = waves(sky)
        if (sky == Sky.DUST) { mist(-60f, 452f + down, w * 0.9f, 28f, "#fff8e6", 0.42f) }
        ridge(Ridge(516f + down, (if (sky == Sky.SNOW) 38f else 29f) * z, a, 222f * z), w, p.land[0])
        if (sky == Sky.DAWN) { mist(-120f, 534f + down, w * 0.92f, 22f, "#fff6f0", 0.62f); mist(w * 0.42f, 552f + down, w * 0.8f, 18f, "#fff3f0", 0.50f) }
        if (sky == Sky.DUST) mist(-60f, 528f + down, w * 0.8f, 26f, "#fbf2dc", 0.50f)
        val middle = ridge(Ridge(560f + down, 25f * z, b, 198f * z), w, p.land[1])
        if (p.lights) windows(middle, w, "#ffd98a", 4, 41f, 24f)
        if (sky == Sky.SNOW) pines(middle, w, 4, 70f, 40f, "#7fa6d2")
        if (sky == Sky.DAWN) mist(w * 0.12f, 588f + down, w * 0.6f, 22f, "#ffeef2", 0.50f)
        if (sky == Sky.DUST) mist(w * 0.3f, 572f + down, w * 0.8f, 24f, "#fbf2dc", 0.40f)
    }

    /** And the one that's right in front, with woods on it. */
    private fun Pen.near(sky: Sky, p: Paper, w: Float, lies: Boolean) {
        val z = long(lies)
        val near = ridge(Ridge(607f + down(lies), 21f * z, waves(sky).third, 218f * z), w, p.land[2])
        if (sky == Sky.SNOW) pines(near, w, 9, 98f, 66f, "#5d8cc2") else woods(near, w, p.woods, 5, 12f)
        if (p.lights) windows(near, w, "#ffe3a6", 8, 30f, 60f)
    }

    // And what goes by.

    /** The moon, as much of it as there is: a circle, and the half that the shadow leaves. */
    fun moon(ahead: Float, limb: Float): Bitmap = paint(100f, 100f, 3f) {
        // The light comes from the limb, which is counted from the north over the left.
        at(50f, 50f, 270f - limb) {
            val r = 49f
            fill(Pen.ink("#ffedbd")) { lit(r, ahead) }
            clip({ lit(r, ahead) }) {
                // Its seas are cookies, too.
                for ((x, y, q) in listOf(Triple(-16f, -16f, 12f), Triple(17f, 9f, 9.5f), Triple(-7f, 23f, 7f), Triple(26f, -21f, 6f), Triple(-30f, 9f, 5f))) fill("#e8c07a6b") { cookie(x, y, q, 7, 0.05f) }
            }
        }
    }

    /** One color all over. */
    fun bolt(n: Int): Bitmap = paint(84f, 132f, 3f) {
        at(42f, 66f, floatArrayOf(6f, -8f, 9f)[n], 1.06f) {
            val shape: Path.() -> Unit = { moveTo(10f, -52f); lineTo(-22f, 8f); lineTo(-4f, 8f); lineTo(-13f, 52f); lineTo(24f, -10f); lineTo(6f, -10f); lineTo(19f, -52f); close() }
            line("#ffd95e", 7f, shape)
            fill("#ffd95e", shape)
        }
    }

    /** Snow that's close by. */
    fun flake(): Bitmap = paint(24f, 24f, 4f) { fill("#ffffff") { cookie(12f, 12f, 10f, 6, 0.16f) } }

    /** The lit part of a ball that's lit from the right. [ahead] is how far it's ahead of the sun. */
    fun Path.lit(r: Float, ahead: Float) {
        val k = cos(Math.toRadians(ahead.toDouble())).toFloat() * r
        moveTo(0f, -r)
        arcTo(-r, -r, r, r, -90f, 180f, false)
        // Back up along the line between day and night, which is half of an ellipse.
        for (i in 0..48) {
            val a = PI.toFloat() * (0.5f - i / 48f)
            lineTo(k * cos(a), r * sin(a))
        }
        close()
    }

    /** Somebody's up there already. */
    fun balloon(n: Int): Bitmap = paint(92f, 136f, 3f) {
        val (one, two) = if (n == 0) "#ff9d90" to "#fff1dc" else "#8f9ff0" to "#fdeef4"
        at(46f, 61f) {
            val skin: Path.() -> Unit = {
                moveTo(-10f, 44f); cubicTo(-16f, 28f, -42f, 14f, -42f, -14f); cubicTo(-42f, -40f, -23f, -58f, 0f, -58f)
                cubicTo(23f, -58f, 42f, -40f, 42f, -14f); cubicTo(42f, 14f, 16f, 28f, 10f, 44f); close()
            }
            line("#8a6f86", 1.8f) { moveTo(-8f, 43f); lineTo(-6f, 60f); moveTo(8f, 43f); lineTo(6f, 60f) }
            fill("#a9785f") { addRoundRect(-8f, 58f, 8f, 71f, 4f, 4f, Path.Direction.CW) }
            fill(one, skin)
            clip(skin) { ell(two, 0f, -10f, 27f, 62f); ell(one, 0f, -10f, 12f, 60f); ell("#ffffff55", -20f, -34f, 8f, 15f, 29f) }
        }
    }

    /** Taken out of focus: three passes of a plain average are as good as a real blur. */
    fun blurred(b: Bitmap, r: Int): Bitmap {
        val w = b.width
        val h = b.height
        val px = IntArray(w * h)
        b.getPixels(px, 0, w, 0, 0, w, h)
        val a = FloatArray(w * h * 3)
        for (i in px.indices) { a[i * 3] = (px[i] shr 16 and 255).toFloat(); a[i * 3 + 1] = (px[i] shr 8 and 255).toFloat(); a[i * 3 + 2] = (px[i] and 255).toFloat() }
        fun pass(n: Int, lines: Int, step: Int, next: Int) {
            val line = FloatArray(n)
            for (l in 0 until lines) for (j in 0..2) {
                val o = l * next * 3 + j
                for (i in 0 until n) line[i] = a[o + i * step * 3]
                var sum = 0f
                for (i in -r..r) sum += line[i.coerceIn(0, n - 1)]
                for (i in 0 until n) {
                    a[o + i * step * 3] = sum / (2 * r + 1)
                    sum += line[(i + r + 1).coerceAtMost(n - 1)] - line[(i - r).coerceAtLeast(0)]
                }
            }
        }
        repeat(3) { pass(w, h, 1, w); pass(h, w, w, 1) }
        for (i in px.indices) px[i] = (255 shl 24) or (a[i * 3].roundToInt().coerceIn(0, 255) shl 16) or (a[i * 3 + 1].roundToInt().coerceIn(0, 255) shl 8) or a[i * 3 + 2].roundToInt().coerceIn(0, 255)
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }
}
