package com.glasssky.app.sky

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * A window: the sky behind it, fog on the glass, and drops that run down it.
 *
 * Everything is in dp. [step] moves it on, by about a thirtieth of a second at
 * 1, and [draw] draws what's there. The fog is a picture of the sky out of
 * focus with a mask over it: a finger or a running drop takes some of the mask
 * away, and it comes back by itself, slowly. A drop holds the whole view upside
 * down, as real ones do.
 */
class WindowEngine(private val skies: Skies, seed: Int = 5) {
    private class Drop(var x: Float, var y: Float, var r: Float, var hold: Float, val wide: Float) {
        var v = 0f
        var s = 1f
        var gone = 0f
        var drift = 0f
    }

    private class Line(var x: Float, var y: Float, val l: Float, val v: Float, val a: Int)
    private class Flake(var x: Float, var y: Float, val r: Float, val v: Float, var p: Float)

    private val dice = Random(seed)
    private var w = 0f
    private var h = 0f

    /** From the one sky to the other, and how far along that is. */
    private var a = Scene(Sky.CLEAR)
    private var b = a
    private var m = 0f

    var fog = 0f
        private set
    private var wet = 0f
    private var pour = 0f
    private var snow = 0f
    private var cover = 0f
    private var haze = 0f

    private val drops = ArrayList<Drop>()
    private val lines = ArrayList<Line>()
    private val flakes = ArrayList<Flake>()

    // The small ones that only sit there: x, y and how big, one after the other.
    private var beads = FloatArray(3 * BEADS)
    private var beadCount = 0

    private var mask: Bitmap? = null
    private var maskCanvas: Canvas? = null
    private var mist: Bitmap? = null
    private var small: Bitmap? = null

    // Where the sun and the moon are, and how fast the wind goes across.
    private var sunAlong = 0.5f
    private var sunHigh = -90f
    private var moonAlong = 0.5f
    private var moonHigh = -90f
    private var moonTurn = 0f
    private var moonLit = 0f
    private var wind = 1.6f
    private var blow = 2f

    // What stands out there: how far it is from the one to the other, what color its lamp is, and what its clock says.
    private var turn = 0f
    private var lamp: Signal? = null
    private var clock = 0f

    /** Where it stands, or null where there's no room for it. */
    var ground: Ground? = null

    /** It's only a picture of the window, and that can be up for an hour: nothing on it may say what time it is. */
    var picture = false

    /** How much of it there is: on a TV it only comes when nobody's doing anything. */
    var stood = 1f

    /** How much of the moon there is: none where something's written all over the window. */
    var moonlight = 1f

    /** How far the clouds have come. */
    private var drift = 0f

    /** How far the wind has turned a windmill since then, in turns. */
    private var blown = 0f

    // The stars that sparkle: where they are, how big, and each at its own pace. And one that falls, every now and then.
    private val stars = Array(STARS) { floatArrayOf(dice.nextFloat(), dice.nextFloat().pow(1.3f) * 0.62f, 0.5f + dice.nextFloat().pow(3) * 0.9f, dice.nextFloat() * 6.28f, 0.5f + dice.nextFloat() * 1.8f) }
    private var fall = 0f
    private var fallX = 0f
    private var fallY = 0f
    private var nextFall = 9f
    private var smallOf: Triple<Sky, Sky, Int>? = null
    private var smallShader: BitmapShader? = null
    private var time = 0f
    private var tick = 0f
    private var flash = 0f
    private var nextFlash = 6f
    private var bolt = 0
    private var boltX = 0.5f

    /** How much of what's on the glass can be seen: from 0 to 1 while it comes in. */
    var there = 1f

    /** Nothing fogs over again while this is on: somebody's drawing. */
    var held = false

    /** Whether there's anything to see moving. A clear, dry window only has its clouds. */
    val lively: Boolean get() = drops.isNotEmpty() || beadCount > 0 || lines.isNotEmpty() || flakes.isNotEmpty() || held || a.sky == Sky.STORM || b.sky == Sky.STORM

    fun resize(width: Float, height: Float) {
        if (width <= 0f || height <= 0f || (abs(width - w) < 0.5f && abs(height - h) < 0.5f)) return
        w = width
        h = height
        mask = Bitmap.createBitmap((w / 2).roundToInt(), (h / 2).roundToInt(), Bitmap.Config.ALPHA_8).also {
            maskCanvas = Canvas(it).apply { drawColor(-0x1000000) }
        }
        mist = null
        small = null
        smallOf = null
        drops.clear()
        lines.clear()
        flakes.clear()
        beadCount = 0
    }

    /** What's outside, somewhere between two hours. */
    fun set(one: Scene, two: Scene, along: Float) {
        val e = along * along * (3 - 2 * along)
        a = one
        b = two
        m = if (one.sky == two.sky) 0f else e
        fog = mix(one.fog, two.fog, e)
        wet = mix(one.wet, two.wet, e)
        pour = mix(one.pour, two.pour, e)
        snow = mix(one.snow, two.snow, e)
        cover = mix(one.cover, two.cover, e)
        // These go on at their own pace, whatever the clouds do.
        sunAlong = mix(one.sun.along, two.sun.along, along)
        sunHigh = mix(one.sun.height, two.sun.height, along)
        moonAlong = mix(one.moon.along, two.moon.along, along)
        moonHigh = mix(one.moon.height, two.moon.height, along)
        moonTurn = one.moon.turn + (((two.moon.turn - one.moon.turn) % 360 + 540) % 360 - 180) * along
        moonLit = mix(lit(one.moon), lit(two.moon), along)
        wind = mix(one.wind, two.wind, along)
        blow = mix(one.blow, two.blow, along)
        haze = mix(one.haze, two.haze, e)
        turn = e
        lamp = between(one.lamp, two.lamp, along)
        clock = (one.clock + (((two.clock - one.clock) % 24 + 36) % 24 - 12) * along + 24) % 24
        // An open window has nothing for anything to be on.
        if (skies.glass == Glass.OPEN) {
            fog = 0f
            wet = 0f
        }
    }

    private fun lit(c: Course) = (1 - cos(c.ahead / 180 * PI.toFloat())) / 2

    /** As it would be after a while, without anybody having to wait for it. */
    fun settle(n: Int) = repeat(n) { step(1f) }

    fun wipe(x0: Float, y0: Float, x1: Float, y1: Float, width: Float) {
        val c = maskCanvas ?: return
        clear.strokeWidth = width / 2
        c.drawLine(x0 / 2, y0 / 2, x1 / 2 + 0.01f, y1 / 2, clear)
        val r2 = width * width * 0.3f
        dropBeads { x, y -> (x - x1).let { it * it } + (y - y1).let { it * it } > r2 }
        drops.removeAll { d -> (d.x - x1).let { it * it } + (d.y - y1).let { it * it } <= r2 }
    }

    /**
     * Where a landmark stands the glass has been polished a little: otherwise
     * nobody would ever see it by day through glass that the sea has worn, or
     * through any glass once it has fogged up. There's no edge to that, and it
     * never gets quite clear by itself.
     */
    private fun polish(c: Canvas) {
        if (skies.glass == Glass.OPEN || stood <= 0f || !skies.landmarks) return
        val g = ground ?: return
        val s = (if (m > 0.5f) b else a).sight ?: return
        val rx = 78f * g.size / 2
        val ry = (s.tall * 0.70f + 22f) * g.size / 2
        c.save()
        c.translate((g.x + s.mid * g.size) / 2, (g.y - s.tall * 0.50f * g.size) / 2)
        c.scale(rx, ry)
        c.drawCircle(0f, 0f, 1f, polisher)
        c.restore()
    }

    /** It has just been put there: the glass has been like that for years. */
    fun polished() {
        maskCanvas?.let { c -> repeat(7) { polish(c) } }
        val g = ground
        // On a picture a drop stays where it is, so none of the big ones may be right in front of it.
        if (picture && g != null) a.sight?.let { s -> drops.removeAll { d -> d.r > 3f && abs(d.x - g.x - s.mid * g.size) < 34f * g.size + d.r && d.y > g.y - s.tall * g.size - d.r && d.y < g.y + d.r } }
    }

    private val polisher = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        // New fog keeps coming, so what's left of it at each of these is one part in eight, a fifth, two fifths and so on.
        shader = RadialGradient(0f, 0f, 1f, intArrayOf(0x52000000, 0x4A000000, 0x33000000, 0x16000000, 0x0A000000, 0x04000000, 0), floatArrayOf(0f, 0.30f, 0.46f, 0.62f, 0.75f, 0.88f, 1f), Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }

    private inline fun dropBeads(stays: (Float, Float) -> Boolean) {
        var n = 0
        for (i in 0 until beadCount) {
            val x = beads[i * 3]
            val y = beads[i * 3 + 1]
            if (stays(x, y)) {
                if (n != i) {
                    beads[n * 3] = x
                    beads[n * 3 + 1] = y
                    beads[n * 3 + 2] = beads[i * 3 + 2]
                }
                n++
            }
        }
        beadCount = n
    }

    private fun bead(x: Float, y: Float, r: Float) {
        if (beadCount >= BEADS) return
        beads[beadCount * 3] = x
        beads[beadCount * 3 + 1] = y
        beads[beadCount * 3 + 2] = r
        beadCount++
    }

    private fun r() = dice.nextFloat()

    /** [f] is how much time has gone by: 1 is a thirtieth of a second. */
    fun step(f: Float) {
        if (w <= 0f) return
        time += f / 30f
        tick += f
        // Real clouds hardly ever stand still.
        val way = (wind / 1.4f).coerceIn(-1f, 1f).let { if (abs(it) < 0.3f) (if (it < 0) -0.3f else 0.3f) else it }
        drift += (0.55f + abs(wind) * 0.30f).coerceAtMost(4.6f) * way * f / 30f
        // A real one makes about fifteen turns a minute in a good wind, and none if there's hardly any.
        blown = (blown + ((blow - 1.2f) / 40f).coerceIn(0f, 0.30f) * f / 30f) % 1f
        if ((if (m > 0.5f) b else a).sky == Sky.NIGHT) {
            nextFall -= f / 30f
            if (nextFall <= 0f) {
                nextFall = 16f + r() * 40f
                if (cover < 0.6f) {
                    fall = 1f
                    fallX = 0.25f + r() * 0.65f
                    fallY = 0.06f + r() * 0.30f
                }
            }
        }
        if (fall > 0f) fall = max(0f, fall - 0.045f * f)
        val c = maskCanvas ?: return
        if (tick >= 8f) {
            tick = 0f
            if (!held) c.drawColor(if (skies.glass == Glass.WORN) 0x10000000 else 0x09000000)
            polish(c)
        }

        // Small ones.
        val room = w * h / (390f * 844f)
        var want = (420 * wet * room).roundToInt().coerceAtMost(BEADS)
        var i = 0
        while (i < 6 * f && beadCount < want) {
            bead(r() * w, r() * h, 0.7f + r().pow(2.4f) * 2.3f)
            i++
        }
        if (beadCount > want) beadCount = max(want, beadCount - max(1, (6 * f).roundToInt()))

        // The ones that run.
        want = (64 * wet * room).roundToInt()
        if (drops.size < want && r() < 0.5f * f) drops += Drop(r() * w, r() * h * 0.92f, 2.6f + r().pow(2.1f) * 8.6f, 20 + r() * 160, 0.92f + r() * 0.16f)
        if (drops.size > want) drops[0].let { it.r *= 1f - 0.1f * f; if (it.r < 1.4f) drops.removeAt(0) }
        i = drops.size - 1
        while (i >= 0) {
            val d = drops[i]
            if (d.r > 6.4f) {
                if (d.hold > 0) {
                    d.hold -= f
                    d.v *= 1f - 0.2f * f
                } else {
                    d.v = min(d.v + 0.10f * f, (d.r - 5f) * 0.95f)
                    if (r() < 0.02f * f) d.hold = 10 + r() * 90
                }
            } else {
                d.v *= 1f - 0.2f * f
                d.r += 0.0035f * f
            }
            if (d.v > 0.05f) {
                d.drift = (d.drift + (r() - 0.5f) * 0.22f * f).coerceIn(-0.5f, 0.5f)
                val x0 = d.x
                val y0 = d.y
                d.y += d.v * f
                d.x += (d.drift + (wind * 0.045f).coerceIn(-0.6f, 0.6f)) * d.v * 0.34f * f
                d.gone += d.v * f
                clear.strokeWidth = d.r * (0.95f + 0.3f * sin(d.y * 0.05f + d.wide * 40)) / 2
                c.drawLine(x0 / 2, y0 / 2, d.x / 2, d.y / 2, clear)
                val near = d.r * d.r * 1.2f
                dropBeads { x, y -> (x - d.x) * (x - d.x) + (y - d.y) * (y - d.y) > near }
                if (d.gone > 12 + r() * 26) {
                    d.gone = 0f
                    bead(d.x + (r() - 0.5f) * d.r * 0.7f, d.y - d.r * 1.7f, d.r * (0.16f + r() * 0.17f))
                    d.r *= 0.985f
                }
                var j = drops.size - 1
                while (j >= 0) {
                    val e = drops[j]
                    if (e !== d && hypot(e.x - d.x, e.y - d.y) < (e.r + d.r) * 0.86f) {
                        d.r = min(13.5f, sqrt(d.r * d.r + e.r * e.r * 0.55f))
                        drops.removeAt(j)
                        if (j < i) i--
                    }
                    j--
                }
            }
            d.s += ((1 + d.v.coerceIn(0f, 6f) * 0.17f) - d.s) * 0.2f * f
            if (d.y - d.r > h + 10) drops.removeAt(i)
            i--
        }

        // Outside.
        val open = skies.glass == Glass.OPEN
        want = (46 * pour * room * (if (open) 2.1f else 1f)).roundToInt()
        val lean = lean()
        while (lines.size < want) lines += (if (open && lines.size % 5 == 0) Line(aside(lean), r() * h, 34 + r() * 40, 27 + r() * 12, ((0.26f + r() * 0.24f) * 255).toInt()) else Line(aside(lean), r() * h, 14 + r() * 26, 17 + r() * 13, ((0.12f + r() * 0.22f) * 255).toInt()))
        while (lines.size > want) lines.removeAt(lines.size - 1)
        for (q in lines) {
            q.y += q.v * f
            q.x += q.v * lean * f
            if (q.y > h + 40) {
                q.y = -40 - r() * 60
                q.x = aside(lean)
            }
        }
        want = (120 * snow * room).roundToInt()
        while (flakes.size < want) flakes += Flake(r() * w, r() * h, 0.8f + r() * r() * 3.2f, 0.5f + r() * 1.2f, r() * 6.28f)
        while (flakes.size > want) flakes.removeAt(flakes.size - 1)
        for (q in flakes) {
            q.p += 0.02f * f
            q.y += q.v * (0.6f + q.r * 0.3f) * f
            q.x += (sin(q.p) * 0.4f + wind * 0.16f * (0.6f + q.r * 0.25f)) * f
            if (q.x < -8f) q.x += w + 16 else if (q.x > w + 8) q.x -= w + 16
            if (q.y > h + 6) {
                q.y = -6f
                q.x = r() * w
            }
        }

        // Lightning, when there is some.
        if ((if (m > 0.5f) b else a).sky == Sky.STORM) {
            nextFlash -= f / 30f
            if (nextFlash <= 0f) {
                nextFlash = 5f + r() * 9f
                flash = 1f
                bolt = dice.nextInt(3)
                boltX = 0.12f + r() * 0.6f
            }
        }
        if (flash > 0f) flash = max(0f, flash - 0.045f * f)
    }

    /** How far the rain comes down sideways: a storm throws it at the window, and it never falls quite straight. */
    private fun lean() = (wind * 0.052f).let { if (abs(it) < 0.05f) (if (it < 0) -0.05f else 0.05f) else it }.coerceIn(-0.9f, 0.9f)
    private fun aside(lean: Float) = r() * (w + abs(lean) * h) - max(0f, lean) * h

    private val plain = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }
    private val inside = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val veil = Paint()
    private val view = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val at = Matrix()
    private val box = RectF()
    private val from = Rect()
    private val path = Path()

    /** Draws it on a canvas that counts in dp. */
    fun draw(c: Canvas) {
        moon = null
        sun = null
        val one = skies[a.sky]
        val two = skies[b.sky]
        if (one == null && two == null) return
        val mixed = m > 0.002f && two != null && a.sky != b.sky
        part = if (mixed && one != null) 1f - m else 1f
        sky(c, one ?: two!!, if (one == null) b.sky else a.sky, 255)
        if (mixed && one != null) {
            part = m
            c.saveLayerAlpha(0f, 0f, w, h, (m * 255).toInt())
            sky(c, two!!, b.sky, 255)
            c.restore()
        }

        if (lines.isNotEmpty()) {
            val flat = skies.drawn
            val lean = lean()
            for (q in lines) {
                // The long ones are close by.
                stroke.strokeWidth = (if (q.l > 41f) 2.3f else 1.3f) * if (flat) 1.6f else 1f
                stroke.color = ((if (flat) (q.a * 1.7f).toInt().coerceAtMost(210) else q.a) shl 24) or if (!flat) 0xD0E2F4 else if ((if (m > 0.5f) b else a).sky == Sky.STORM) 0xC6BCFF else 0x9CCBF7
                c.drawLine(q.x, q.y, q.x + q.l * lean, q.y + q.l, stroke)
            }
        }
        if (flakes.isNotEmpty()) {
            veil.color = 0xEBFFFFFF.toInt()
            veil.isAntiAlias = true
            val z = if (skies.drawn) 1.25f else 1f
            for (q in flakes) {
                if (!skies.drawn || q.r < 2.1f) { c.drawCircle(q.x, q.y, q.r * z, veil); continue }
                // The big ones have a shape, and turn.
                val r = q.r * 2.1f
                box.set(q.x - r, q.y - r, q.x + r, q.y + r)
                c.save()
                c.rotate(q.p * 57.3f, q.x, q.y)
                c.drawBitmap(skies.flake, null, box, plain)
                c.restore()
            }
        }

        // Fog that's out there, with nothing in front of it: it hangs over everything, and drifts.
        if (skies.glass == Glass.OPEN && haze > 0.01f) {
            whole(c, (one ?: two!!).fog, if (one == null) b.sky else a.sky, (haze * 150).toInt())
            for (n in 0..4) {
                val wide = w * (0.9f + n * 0.12f)
                val x = (n * w * 0.41f + drift * (9f + n * 4f)).mod(w + wide) - wide
                halo(c, x + wide / 2, h * (0.30f + n * 0.15f), wide * 0.62f, 0xF6F8FC, haze * 0.50f, 0.34f)
            }
        }

        // Glass that the sea has worn never clears up by itself, but water and fingers make it.
        val worn = skies.glass == Glass.WORN
        val fog = if (worn) 0.93f else fog
        val hidden = mask
        if (fog > 0.004f && hidden != null) {
            c.saveLayerAlpha(0f, 0f, w, h, (fog.coerceIn(0f, 1f) * there * 255).toInt())
            whole(c, (one ?: two!!).fog, if (one == null) b.sky else a.sky, 255)
            if (mixed) whole(c, two!!.fog, b.sky, (m * 255).toInt())
            shine(c, 1f)
            landmarks(c, 0.85f)
            veil.color = if (worn) pale() else breath()
            c.drawRect(0f, 0f, w, h, veil)
            if (worn) {
                sand.shader = sandy()
                c.drawRect(0f, 0f, w, h, sand)
            }
            if (wet > 0.02f && !worn) {
                plain.alpha = ((wet * 1.4f).coerceIn(0f, 1f) * 255).toInt()
                box.set(0f, 0f, w, h)
                c.drawBitmap(fine(), null, box, plain)
                plain.alpha = 255
            }
            box.set(0f, 0f, w, h)
            masked(c, hidden)
            c.restore()
        }

        if (beadCount > 0 || drops.isNotEmpty()) {
            if (there < 1f) c.saveLayerAlpha(0f, 0f, w, h, (there * 255).toInt())
            val near = (if (mixed && m > 0.5f) b else a).sky
            val sprite = if (skies.drawn) flatBead(near) else beadOf(near)
            for (i in 0 until beadCount) {
                val x = beads[i * 3]
                val y = beads[i * 3 + 1]
                val q = beads[i * 3 + 2] * 1.33f
                box.set(x - q, y - q, x + q, y + q)
                c.drawBitmap(sprite, null, box, plain)
            }
            if (skies.drawn) flat(c, near) else running(c, one ?: two!!, if (mixed) two else null, near)
            if (there < 1f) c.restore()
        }
        if (flash > 0f) {
            val shine = (flash * flash * 60 * (0.6f + 0.4f * sin(flash * 40))).coerceIn(0f, 255f).toInt()
            veil.color = (shine shl 24) or 0xDDD6FF
            c.drawRect(0f, 0f, w, h, veil)
        }
    }

    /**
     * Leaves only as much of a layer as there is of the mask. Without the
     * graphics chip a picture like that only says where to paint, and nothing
     * would ever be taken away. Painting with it works there.
     */
    private fun masked(c: Canvas, mask: Bitmap) {
        if (c.isHardwareAccelerated) return c.drawBitmap(mask, null, box, inside)
        inside.shader = BitmapShader(mask, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(w / mask.width, h / mask.height) }) }
        c.drawRect(box, inside)
        inside.shader = null
    }

    /**
     * The morning's and the evening's skies are brightest where the sun is. They
     * were made for the north, where it comes up on the left and goes down on
     * the right. In the south they're the other way round.
     */
    private fun turned(sky: Sky): Boolean = when (sky) { Sky.DAWN -> sunAlong > 0.5f; Sky.DUSK, Sky.GLOW -> sunAlong < 0.5f; else -> false }

    /** A sky and its clouds, over all of the window. */
    private fun sky(c: Canvas, art: Art, sky: Sky, alpha: Int) {
        whole(c, art.base, sky, alpha)
        // In a window that's wider than the sky is, only a part of its height can be seen.
        val high = max(h, w * TALL / art.wide)
        val k = high / TALL
        val left = (w - art.wide * k) / 2
        val up = (high - h) * focus(sky, high)
        if (sky == Sky.NIGHT) sparkle(c, high, up, 1f) else if (sky == Sky.GLOW) sparkle(c, high, up, ((-sunHigh - 2.4f) / 5f).coerceIn(0f, 0.8f), 5)
        orbs(c, art, sky, high, k, up)
        // Drawn clouds are farther away than the hills are.
        if (art.drawn) clouds(c, art, sky, k, left, up, alpha)
        art.front?.let {
            val land = art.land
            val turned = turned(sky)
            if (turned) { c.save(); c.scale(-1f, 1f, w / 2, 0f) }
            if (land == null) {
                box.set(left, HILLS * k - up, left + art.wide * k, high - up)
                c.drawBitmap(it, null, box, plain)
            } else {
                // They're as high as the city that stands on them is.
                val g = ground
                val sea = Drawn.stands(art.wide == LYING)
                val low = if (g != null) g.y else sea * k - up
                val v = if (g != null) k * (g.size / (1.12f * k)).coerceIn(0.45f, 1f) else k
                // A city has its own ground, so the nearest hills are only for where there's none.
                val city = (if (sky == a.sky) a else b).sight?.let { s -> ground != null && skies.stand(s, sky) != null } == true
                for (near in arrayOf(false, true)) if (!near || !city) {
                    box.set(left, low + ((if (near) land.under else land.top) - sea) * v, left + art.wide * k, low + (land.end - sea) * v)
                    c.drawBitmap(if (near) land.near else it, null, box, plain)
                }
                // Below that, there's nothing but the color it ends in.
                if (box.bottom < h) { veil.color = if (city) land.foot else land.nearFoot; c.drawRect(0f, box.bottom - 0.5f, w, h, veil) }
            }
            if (turned) c.restore()
        }
        if (sky == Sky.DUSK || sky == Sky.GLOW) flock(c, k, left, up, art.wide, art.drawn, if (sky == Sky.GLOW) 0xFF43245C.toInt() else 0xFFA8566A.toInt())
        if (sky == Sky.DAWN && art.drawn && (ground == null || (if (sky == a.sky) a else b).sight == null)) for (n in 0..1) skies.balloon(n)?.let { b ->
            // Two balloons, on the side where nothing's written.
            val lies = art.wide == LYING
            val x = left + ((if (lies) floatArrayOf(900f, 1080f) else floatArrayOf(394f, 318f))[n] + 7f * sin(time * 0.11f + n * 2f)) * k
            val y = ((if (lies) floatArrayOf(250f, 370f) else floatArrayOf(452f, 556f))[n] + 9f * sin(time * 0.23f + n)) * k - up
            val r = floatArrayOf(33f, 19f)[n] * k * if (lies) 1.3f else 1f
            box.set(x - r, y - r * b.height / b.width, x + r, y + r * b.height / b.width)
            c.drawBitmap(b, null, box, plain)
        }
        if (!art.drawn) clouds(c, art, sky, k, left, up, alpha)
        // The landmark is nearer than any cloud. When it's another city with the same sky, only that changes.
        if (a.sky == b.sky && a.sight !== b.sight) {
            landmark(c, a.sight, sky, 1f - turn)
            landmark(c, b.sight, sky, turn)
        } else landmark(c, if (sky == a.sky) a.sight else b.sight, sky, 1f)
    }

    /** The clouds there are, as far as they've come. */
    private fun clouds(c: Canvas, art: Art, sky: Sky, k: Float, left: Float, up: Float, alpha: Int) {
        val bolts = sky == Sky.STORM && flash > 0f
        for ((n, pair) in art.clouds.withIndex()) {
            val (q, bitmap) = pair
            if (bolts && n == art.clouds.size - 1) lightning(c, k, left, up, art.wide)
            val there = ((cover - q.from) / 0.10f).coerceIn(0f, 1f)
            if (there <= 0f) continue
            val x = if (q.speed == 0f) q.x + (if (art.drawn) 20f else 10f) * sin(time * 0.05f + n * if (art.drawn) 1.7f else 1f) else {
                val round = art.wide + q.w + 60f
                (q.x + q.w + 30f + q.speed * drift).mod(round) - q.w - 30f
            }
            // Drawn ones keep to the sky there is, however far down that goes.
            val down = if (art.drawn) (q.y + q.w * q.tall * 0.81f) * k * (sky(k, up) - 1f) - up else -up
            box.set(left + x * k, q.y * k + down, left + (x + q.w) * k, (q.y + q.w * q.tall) * k + down)
            plain.alpha = (alpha * there * q.alpha).toInt()
            if (q.flip) {
                c.save()
                c.scale(-1f, 1f, box.centerX(), 0f)
            }
            c.drawBitmap(bitmap, null, box, plain)
            if (q.flip) c.restore()
        }
        plain.alpha = 255
    }

    /** How much of the usual height a drawn sky has, down to where the land begins. */
    private fun sky(k: Float, up: Float): Float = ground?.takeIf { skies.drawn }?.let { ((it.y + up) / (Drawn.stands(skies.lying) * k)).coerceIn(0.5f, 1.4f) } ?: 1f

    /** How much lower than usual the hills of a drawn sky are: they go along with the ground that the landmark stands on. */
    private fun lift(high: Float, up: Float): Float {
        val g = ground ?: return 0f
        return if (skies.drawn) g.y - (Drawn.stands(skies.lying) * high / TALL - up) else 0f
    }

    /** What stands outside, in the light of a sky, with everything on it that moves or is lit. */
    private fun landmark(c: Canvas, s: Sight?, sky: Sky, much: Float) {
        val g = ground ?: return
        val it = skies.stand(s ?: return, sky) ?: return
        it.there = min(1f, it.there + 0.07f)
        // The worse the air, the less can be seen of it.
        val alpha = much * it.there * (1f - 0.5f * haze) * stood
        if (alpha < 0.01f) return
        val z = g.size
        val lamp = if (s.lamp != null) lamp else null
        // Whole towers shine in the color of what they say. On others that's only a small lamp.
        val color = if (lamp != null && it.shape.glows == null) lamp.color else s.glow
        // The light that hangs in the air around it.
        if (it.on > 0.5f) halo(c, g.x + s.mid * z, g.y - s.tall * 0.52f * z, s.tall * 0.74f * z, color and 0xFFFFFF, 0.30f * it.on * alpha)
        c.save()
        c.translate(g.x, g.y)
        c.scale(z, z)
        plain.alpha = (255 * alpha).toInt()
        c.drawBitmap(it.sharp, null, it.box, plain)
        plain.alpha = 255
        // On for a second, and off for one.
        val blink = if (lamp?.flashes == true && !picture) (0.5f + 1.6f * sin(time * PI.toFloat())).coerceIn(0.05f, 1f) else 1f
        it.lamp?.let { m ->
            tint.color = lamp?.color ?: s.glow
            tint.alpha = (255 * alpha * blink).toInt()
            c.drawBitmap(m, null, it.box, tint)
        }
        it.alive.draw(c, time, blown, alpha)
        val q = it.photo?.clocks ?: it.shape.clocks
        for (i in q.indices step 3) {
            if (it.photo != null) dial(c, q[i], q[i + 1], q[i + 2], alpha)
            hands(c, q[i], q[i + 1], q[i + 2], alpha)
        }
        if (!picture) (it.photo?.digits ?: it.shape.digits)?.let { d -> digits(c, d, alpha) }
        val dots = it.shape.sparks
        // In Paris that's the first five minutes of every hour in the evening, and the last time is at one.
        if (dots != null && !picture && it.on > 0.5f && clock % 1f < 0.084f && (clock > 15f || clock < 1.1f)) sparkles(c, dots, alpha)
        if (it.on > 0.4f) it.shape.runs?.let { d -> running(c, d, if (picture) 0 else lamp?.runs ?: 0, alpha) }
        c.restore()
        if (it.on > 0.4f && lamp != null) (it.photo?.glows ?: it.shape.glows)?.let { d -> halo(c, g.x + d[0] * z, g.y + d[1] * z, d[2] * z, lamp.color and 0xFFFFFF, 0.72f * blink * alpha) }
        if (it.on > 0.5f) {
            val q = it.photo?.beacons ?: it.shape.beacons
            for (i in q.indices step 3) {
                // They go on and off slowly, for those who fly.
                val on = (0.5f + 0.5f * sin(time * 2.2f + i)).let { x -> x * x * (3 - 2 * x) } * alpha
                val x = g.x + q[i] * z
                val y = g.y + q[i + 1] * z
                halo(c, x, y, q[i + 2] * 6.5f * z, 0xFF4A3A, (0.18f + 0.75f * on) * alpha)
                veil.isAntiAlias = true
                veil.color = (((0.25f + 0.75f * on) * alpha * 255).toInt() shl 24) or 0xFFC9BF
                c.drawCircle(x, y, q[i + 2] * 0.8f * z, veil)
            }
            (it.photo?.flame ?: it.shape.flame)?.let { f -> halo(c, g.x + f[0] * z, g.y + f[1] * z, f[2] * (2.1f + 0.18f * sin(time * 7f) + 0.12f * sin(time * 11.3f)) * z, 0xFFC860, (0.74f + 0.1f * sin(time * 9f)) * alpha) }
        }
    }

    /** Whether lights are on out there. */
    val lit: Boolean get() = (if (m > 0.5f) b else a).sky in setOf(Sky.NIGHT, Sky.GLOW, Sky.RAIN, Sky.STORM)

    /** The small lights on a mast: all of them on, or one after the other up or down. */
    private fun running(c: Canvas, q: FloatArray, way: Int, alpha: Float) {
        val n = q[3].toInt()
        veil.isAntiAlias = true
        for (i in 0 until n) {
            val on = if (way == 0) 1f else ((time * 0.8f - way * i.toFloat() / n) % 1f).let { x -> if (x < 0) x + 1 else x }.let { x -> 0.16f + 0.84f * (1f - x) * (1f - x) }
            veil.color = ((on * alpha * 255).toInt() shl 24) or 0xFFF3D0
            c.drawCircle(q[0], q[1] + i * q[2], q[4], veil)
        }
    }

    /** A clock that's lit: they count to 24 on those. */
    private fun digits(c: Canvas, q: FloatArray, alpha: Float) {
        val now = clock.mod(24f)
        val p = figures ?: Paint(Paint.ANTI_ALIAS_FLAG).also { p -> p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); p.textAlign = Paint.Align.CENTER; figures = p }
        p.textSize = q[3] * 1.28f
        p.color = ((255 * alpha).toInt() shl 24) or 0xFFC24A
        c.drawText("%d:%02d".format(java.util.Locale.US, now.toInt(), ((now % 1f) * 60).toInt()), q[0], q[1] + q[3] * 0.44f, p)
    }

    private var figures: Paint? = null

    /** The hours around a clock that's empty. */
    private fun dial(c: Canvas, x: Float, y: Float, r: Float, alpha: Float) {
        stroke.color = ((200 * alpha).toInt() shl 24) or 0x1D2433
        for (i in 0 until 12) {
            val a = i * PI.toFloat() / 6
            val long = i % 3 == 0
            stroke.strokeWidth = r * if (long) 0.11f else 0.07f
            c.drawLine(x + cos(a) * r * 0.90f, y + sin(a) * r * 0.90f, x + cos(a) * r * (if (long) 0.70f else 0.76f), y + sin(a) * r * (if (long) 0.70f else 0.76f), stroke)
        }
    }

    /** The time it is there, on a clock that's [r] wide from its middle. */
    private fun hands(c: Canvas, x: Float, y: Float, r: Float, alpha: Float) {
        stroke.color = ((255 * alpha).toInt() shl 24) or 0x2A2620
        // Ten past ten, like in every picture of a clock.
        val clock = if (picture) 10.15f else clock
        for (long in 0..1) {
            val t = (if (long == 0) clock / 12f else clock) * 2f * PI.toFloat()
            stroke.strokeWidth = (if (long == 0) 1.25f else 0.85f) * r / 7f
            val l = r * if (long == 0) 0.56f else 0.86f
            c.drawLine(x, y, x + sin(t) * l, y - cos(t) * l, stroke)
        }
    }

    private fun sparkles(c: Canvas, at: FloatArray, alpha: Float) {
        val now = (time * 13f).toInt()
        veil.isAntiAlias = true
        for (i in 0 until at.size / 2) {
            val q = ((i * 7919 + now * 104729 + i * now * 31) and 0x7FFFFFFF) % 100
            if (q >= 22) continue
            veil.color = ((alpha * (0.45f + q * 0.025f) * 255).toInt().coerceAtMost(255) shl 24) or 0xFFFBEF
            c.drawCircle(at[i * 2], at[i * 2 + 1], 0.55f + (q % 4) * 0.16f, veil)
        }
    }

    /** The same behind fogged up glass. */
    private fun landmarks(c: Canvas, much: Float) {
        val g = ground ?: return
        for ((q, part) in arrayOf(a to if (a.sky == b.sky) 1f - turn else 1f - m, b to if (a.sky == b.sky) turn else m)) {
            val s = q.sight ?: continue
            val it = skies.stand(s, q.sky) ?: continue
            val alpha = part * it.there * much * (1f - 0.5f * haze) * stood
            if (alpha < 0.01f) continue
            if (it.on > 0.5f) halo(c, g.x + s.mid * g.size, g.y - s.tall * 0.55f * g.size, s.tall * 0.66f * g.size, (lamp?.takeIf { _ -> s.lamp != null && it.shape.glows == null }?.color ?: s.glow) and 0xFFFFFF, 0.55f * it.on * alpha)
            box.set(g.x + it.box.left * g.size, g.y + it.box.top * g.size, g.x + it.box.right * g.size, g.y + it.box.bottom * g.size)
            plain.alpha = (255 * alpha).toInt()
            c.drawBitmap(it.soft, null, box, plain)
            plain.alpha = 255
        }
    }

    private val tint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** Where something is on the window that's this far along and this high: the sun takes all of its width, the moon stays where nothing's written. */
    private fun spot(along: Float, height: Float, high: Float, up: Float, moon: Boolean) {
        val lies = w > h * 1.15f
        atX = w * if (lies) (if (moon) 0.47f + 0.48f * along else 0.06f + 0.88f * along) else if (moon) 0.44f + 0.54f * along else 0.10f + 0.78f * along
        atY = high * level(height, moon) - up
        // It comes up from behind the hills, wherever those are.
        if (skies.drawn && !(moon && words > 0f)) atY += lift(high, up) * (1f - height / 75f).coerceIn(0f, 1f)
    }

    private var atX = 0f
    private var atY = 0f

    /** Where on the window something's written, in parts of its height, or 0 for nowhere. The moon stays above that, and below the clock. */
    var words = 0f

    private fun level(height: Float, moon: Boolean): Float =
        if (skies.drawn && !moon) (if (skies.lying) 0.695f else 0.592f).let { sea -> if (height < 0f) sea - height * 0.0085f else sea - (sea - 0.10f) * (height / 75f).coerceAtMost(1f) }
        else if (w > h * 1.15f) (0.735f - height * (if (moon) 0.0085f else 0.0098f)).coerceAtLeast(0.11f)
        else if (moon && words > 0f) 0.34f + (words - 0.075f - 0.34f) * (1f - height / 75f).coerceIn(0f, 1f)
        else (0.69f - height * (if (moon) 0.0036f else 0.0085f)).coerceAtLeast(0.10f)

    /** Where the moon can be seen right now, and how big it is, or null if it can't. The same for the sun. */
    class Spot(val x: Float, val y: Float, val r: Float)
    var moon: Spot? = null
        private set
    var sun: Spot? = null
        private set

    /** How much of what's outside is the sky that's being drawn, while one turns into another. */
    private var part = 1f

    /** The sun as it looks in this sky, or the moon as it is tonight. */
    private fun orbs(c: Canvas, art: Art, sky: Sky, high: Float, k: Float, up: Float) {
        val lies = art.wide == LYING
        // Not once it's light, though it may well still be up: half a moon in a bright sky only makes one wonder what that is.
        if (moonHigh > -3f && (sky == Sky.NIGHT || sky == Sky.GLOW)) skies.moon?.let { moon ->
            spot(moonAlong, moonHigh, high, up, true)
            val r = (if (lies) 50f else 38f) * k
            // Clouds take most of it away.
            val much = (1f - ((cover - 0.55f) / 0.4f).coerceIn(0f, 1f) * 0.86f) * (if (sky == Sky.NIGHT) 1f else 0.85f) * moonlight
            if (much < 0.004f) return@let
            // On a widget there are words where the hill is, and a moon behind those would only be in the way.
            if (picture && ground.let { g -> g != null && atY > g.y - r }) return@let
            if (much * part > 0.2f && fog < 0.5f) this.moon = Spot(atX, atY, r)
            if (sky == Sky.NIGHT) {
                if (art.drawn) rays(c, atX, atY, k, 0x9AA0FF, 0.22f, 0xC4C8FF, 0.24f, much * (0.45f + 0.55f * moonLit))
                else halo(c, atX, atY, r * (3.4f + 2.2f * moonLit), 0xB9C2F0, 0.34f * moonLit * much)
            }
            // The rest of it, just so that it's still a ball. Without that half of one looks like something that's been cut. A thin one doesn't need it.
            veil.isAntiAlias = true
            veil.color = if (sky == Sky.GLOW) ((0.34f * much * ((moonLit - 0.14f) / 0.26f).coerceIn(0.12f, 1f) * 255).toInt() shl 24) or (if (art.drawn) 0x4B2A7A else 0x2A1145)
                else if (art.drawn) ((0.5f * much * 255).toInt() shl 24) or 0x34336B else ((0.55f * much * 255).toInt() shl 24) or 0x0C0D26
            c.drawCircle(atX, atY, r - 0.6f, veil)
            box.set(atX - r, atY - r, atX + r, atY + r)
            plain.alpha = (255 * much).toInt()
            c.save()
            c.rotate(moonTurn, atX, atY)
            c.drawBitmap(moon, null, box, plain)
            c.restore()
            plain.alpha = 255
        }
        if (sky == Sky.GLOW) {
            // It's gone, but the sky is still the brightest there.
            spot(sunAlong, max(sunHigh, -1.5f), high, up, false)
            val left = ((sunHigh + 9f) / 8f).coerceIn(0f, 1f)
            if (art.drawn) rays(c, atX, atY, k, 0xFF9F98, 0.44f, 0xFFBB8E, 0.68f, left) else halo(c, atX, atY, (if (lies) 420f else 300f) * k, 0xFFC09A, 0.62f * left, 0.62f)
        }
        // Behind the clouds it can only be guessed.
        if (art.drawn && sky == Sky.CLOUDY) rays(c, w * 0.70f, high * (if (lies) 0.30f else 0.24f) - up, k, 0xFFFFFF, 0f, 0xFFFFFF, 0.62f, 1f - 0.5f * haze)
        val sun = art.sun ?: return
        if (sunHigh < -7f) return
        spot(sunAlong, sunHigh, high, up, false)
        val r = art.reach * k
        if (part > 0.5f) this.sun = Spot(atX, atY, r)
        box.set(atX - r, atY - r * sun.height / sun.width, atX + r, atY + r * sun.height / sun.width)
        if (art.drawn) {
            when (sky) {
                Sky.CLEAR -> rays(c, atX, atY, k, 0xFFFFFF, 0.45f, 0xFFFFFF, 0.56f, 1f)
                Sky.DAWN -> rays(c, atX, atY, k, 0xFFE4E2, 0.70f, 0xFFF4CA, 0.90f, 1f)
                Sky.DUSK -> rays(c, atX, atY, k, 0xFFDEAC, 0.68f, 0xFFE79A, 0.82f, 1f)
                else -> rays(c, atX, atY, k, 0xFFFAF0, 0.54f, 0xFFFAF0, 0.60f, 1f)
            }
            // The rings have used the same box.
            box.set(atX - r, atY - r, atX + r, atY + r)
            c.save()
            // It rocks a little, the way something does that's floating.
            c.rotate(7f * sin(time * 0.21f), atX, atY)
            c.drawBitmap(sun, null, box, plain)
            c.restore()
        } else c.drawBitmap(sun, null, box, plain)
    }

    /**
     * Light in a drawn sky: rings around it that go all the way out, the wide
     * ones one way round and the ones close by the other. Each of the two has
     * its own color, and how strong it is.
     */
    private fun rays(c: Canvas, x: Float, y: Float, k: Float, wide: Int, far: Float, close: Int, near: Float, much: Float, size: Float = 1f) {
        for (n in 0..1) {
            val strong = (if (n == 0) far else near) * much
            if (strong < 0.005f) continue
            val r = Drawn.REACH[n] * k * size * if (skies.lying) 1.3f else 1f
            tint.color = (if (n == 0) wide else close) or (255 shl 24)
            tint.alpha = (255 * strong).toInt().coerceIn(0, 255)
            box.set(x - r, y - r, x + r, y + r)
            c.save()
            c.rotate(time * if (n == 0) 0.24f else -0.50f, x, y)
            c.drawBitmap(skies.rings(n), null, box, tint)
            c.restore()
        }
    }

    /** The light around something. */
    private fun halo(c: Canvas, x: Float, y: Float, r: Float, color: Int, much: Float, tall: Float = 1f) {
        if (much <= 0.004f) return
        val g = glow ?: Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { q ->
            Canvas(q).drawCircle(48f, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(48f, 48f, 48f, intArrayOf(-1, 0x94FFFFFF.toInt(), 0x3DFFFFFF, 0x12FFFFFF, 0x00FFFFFF), floatArrayOf(0f, 0.24f, 0.5f, 0.76f, 1f), Shader.TileMode.CLAMP)
            })
            glow = q
        }
        if (glowOf != color) {
            glowOf = color
            tinted.colorFilter = PorterDuffColorFilter(color or (255 shl 24), PorterDuff.Mode.SRC_IN)
        }
        tinted.alpha = (much * 255).toInt().coerceIn(0, 255)
        box.set(x - r, y - r * tall, x + r, y + r * tall)
        c.drawBitmap(g, null, box, tinted)
    }

    private var glow: Bitmap? = null
    private var glowOf = 0
    private val tinted = Paint(Paint.FILTER_BITMAP_FLAG)

    /** What's left of the sun and the moon behind fogged up glass. */
    private fun shine(c: Canvas, much: Float) {
        for ((sky, part) in arrayOf(a.sky to 1f - m, b.sky to m)) {
            if (part < 0.01f) continue
            val wide = skies[sky]?.wide ?: continue
            val high = max(h, w * TALL / wide)
            val k = high / TALL
            val up = (high - h) * focus(sky, high)
            if (sky == Sky.NIGHT) {
                if (moonHigh > -2f && skies.moon != null) {
                    spot(moonAlong, moonHigh, high, up, true)
                    halo(c, atX, atY, 120f * k, 0xE4E6FA, 0.8f * moonLit * much * part * (1f - cover * 0.6f) * moonlight)
                }
            } else if (sky == Sky.GLOW) {
                spot(sunAlong, max(sunHigh, -1.5f), high, up, false)
                halo(c, atX, atY, 320f * k, 0xFFB08C, 0.6f * much * part * ((sunHigh + 9f) / 8f).coerceIn(0f, 1f), 0.7f)
            } else if (skies[sky]?.sun != null && sunHigh > -2f) {
                spot(sunAlong, sunHigh, high, up, false)
                halo(c, atX, atY, 210f * k, when (sky) { Sky.CLEAR -> 0xFFFAE8; Sky.DAWN -> 0xFFE7B4; Sky.DUST -> 0xFFF6E2; else -> 0xFF9B50 }, (if (sky == Sky.DUST) 0.5f else 0.95f) * much * part * ((sunHigh + 2f) / 5f).coerceIn(0f, 1f))
            }
        }
    }

    /** The stars, or only every so many of them, because it isn't really dark yet. */
    private fun sparkle(c: Canvas, high: Float, up: Float, much: Float, every: Int = 1) {
        val clear = (1f - (cover * 1.1f).coerceIn(0f, 0.94f)) * much
        if (clear <= 0.01f) return
        veil.isAntiAlias = true
        for ((n, s) in stars.withIndex()) {
            if (n % every != 0 || every > 1 && s[1] > 0.40f) continue
            val shines = sin(time * s[4] + s[3]).let { it * it }
            if (skies.drawn && (n % 3 == 0 || every > 1)) {
                // The drawn ones have four points.
                val q = (3.4f + s[2] * 4.2f) * (0.55f + 0.45f * shines)
                val x = s[0] * w
                val y = s[1] * high - up
                path.rewind()
                path.moveTo(x, y - q)
                path.quadTo(x, y, x + q, y)
                path.quadTo(x, y, x, y + q)
                path.quadTo(x, y, x - q, y)
                path.quadTo(x, y, x, y - q)
                veil.color = (((0.35f + 0.60f * shines) * clear * 255).toInt() shl 24) or 0xFFF3C9
                c.drawPath(path, veil)
                continue
            }
            veil.color = (((0.10f + 0.80f * shines) * clear * 255).toInt() shl 24) or 0xF4F2FF
            c.drawCircle(s[0] * w, s[1] * high - up, s[2] * (0.8f + 0.35f * shines), veil)
        }
        if (fall > 0f) {
            // It lights up fast, and is gone before anybody can point at it.
            val gone = 1f - fall
            val x = (fallX - 0.34f * gone) * w
            val y = (fallY + 0.13f * gone) * high - up
            val much = min(1f, gone * 6f) * min(1f, fall * 1.7f)
            stroke.strokeWidth = 1.5f
            for (q in 0 until 9) {
                stroke.color = ((much * (1f - q / 9f).pow(1.7f) * 255).toInt() shl 24) or 0xF6F4FF
                c.drawLine(x + q * 11f, y - q * 5.6f, x + (q + 1) * 11f, y - (q + 1) * 5.6f, stroke)
            }
        }
    }

    /** Three birds on their way somewhere. They glide, and beat their wings when they feel like it. */
    private fun flock(c: Canvas, k: Float, left: Float, up: Float, wide: Float, flat: Boolean, ink: Int) {
        // In a small window they'd only be specks.
        if (h < 240f) return
        val z = if (wide == LYING) 1.25f else 1f
        val all = wide + 260f
        val on = (wide * 0.74f - time * 5.2f).mod(all) - 130f
        for (n in 0..2) {
            val x = left + (on - n * 32f * z + 5f * sin(time * 0.31f + n)) * k
            // Where nothing's written: below the words on a phone.
            val y = ((if (wide == LYING) 300f else if (flat && sky(k, up) < 0.8f) 150f else 424f) + n * 21f - (n / 2) * 30f + 5f * sin(time * 0.43f + n * 1.9f)) * k - up
            val r = (15f - n * 2.4f) * z * k
            val beat = max(0f, sin(time * 0.55f + n * 1.3f)) * (0.5f + 0.5f * sin(time * 9f + n))
            if (flat) {
                // Two strokes of a pen, and the wings go up and down.
                val lift = 0.85f - 1.3f * beat
                path.rewind()
                path.moveTo(x - r, y - r * 0.40f * lift)
                path.quadTo(x - r * 0.46f, y - r * 0.85f * lift, x, y)
                path.quadTo(x + r * 0.46f, y - r * 0.85f * lift, x + r, y - r * 0.40f * lift)
                stroke.strokeWidth = 2.5f * k
                stroke.color = ink
                c.drawPath(path, stroke)
                continue
            }
            val art = skies.bird(n) ?: return
            val t = r * art.height / art.width * (1f - 0.62f * beat)
            box.set(x - r, y - t, x + r, y + t)
            c.drawBitmap(art, null, box, plain)
        }
    }

    /** What's outside as it looks when it's completely out of focus: for glass that's in front of it. */
    fun through(c: Canvas) {
        val one = skies[a.sky]
        val two = skies[b.sky]
        if (one == null && two == null) return
        whole(c, (one ?: two!!).fog, if (one == null) b.sky else a.sky, 255)
        if (m > 0.002f && one != null && two != null && a.sky != b.sky) whole(c, two.fog, b.sky, (m * 255).toInt())
        shine(c, 1f)
        landmarks(c, 1f)
    }

    /** Which part of a sky's height a window shows that's too low for all of it: where the sun or the moon is, or else the best of it. */
    private fun focus(sky: Sky, high: Float): Float {
        val y = when (sky) {
            Sky.CLEAR, Sky.DAWN, Sky.DUSK, Sky.DUST -> if (sunHigh > -1f) level(sunHigh, false) else null
            Sky.NIGHT -> if (moonHigh > 0f && moonLit > 0.03f && skies.moon != null) level(moonHigh, true) else null
            else -> null
        }
        if (y != null && high - h > 1f) return ((y * high - h * 0.42f) / (high - h)).coerceIn(0f, 1f)
        return when (sky) {
            Sky.CLEAR, Sky.DUST -> 0.20f
            Sky.NIGHT -> 0.62f
            Sky.DUSK -> 0.60f
            Sky.GLOW -> 0.57f
            Sky.CLOUDY -> 0.12f
            Sky.DAWN -> 0.66f
            Sky.STORM -> 0.8f
            Sky.SNOW, Sky.RAIN -> 0.88f
        }
    }

    private fun lightning(c: Canvas, k: Float, left: Float, up: Float, all: Float) {
        val art = skies.bolt(bolt) ?: return
        val x = left + (60 + boltX * (all - 161)) * k
        val shines = min(1f, flash * 1.6f)
        // A drawn one is smaller, and hangs lower. Light bursts out of it.
        val wide = (if (skies.drawn) 124 else 170) * k
        val top = (if (skies.drawn) 226 else 90) * k - up
        if (skies.drawn) rays(c, x + wide / 2, top + wide * 0.7f, k, 0xD6C6FF, 0f, 0xE4D8FF, 0.62f, shines, 1.35f - 0.55f * flash)
        box.set(x, top, x + wide, top + wide * art.height / art.width)
        plain.alpha = (255 * shines * (0.65f + 0.35f * sin(flash * 46))).coerceIn(0f, 255f).toInt()
        c.drawBitmap(art, null, box, plain)
        plain.alpha = 255
    }

    /** A picture over all of the window, cut at the sides if it has to be. */
    private fun whole(c: Canvas, bitmap: Bitmap, sky: Sky, alpha: Int) {
        val need = w / h
        val has = bitmap.width.toFloat() / bitmap.height
        if (has > need) {
            val wide = (bitmap.height * need).roundToInt()
            val x = (bitmap.width - wide) / 2
            from.set(x, 0, x + wide, bitmap.height)
        } else {
            val tall = (bitmap.width / need).roundToInt()
            val y = ((bitmap.height - tall) * focus(sky, w / has)).roundToInt()
            from.set(0, y, bitmap.width, y + tall)
        }
        box.set(0f, 0f, w, h)
        plain.alpha = alpha
        val turned = turned(sky)
        if (turned) { c.save(); c.scale(-1f, 1f, w / 2, 0f) }
        c.drawBitmap(bitmap, from, box, plain)
        if (turned) c.restore()
        plain.alpha = 255
    }

    private fun running(c: Canvas, one: Art, two: Art?, near: Sky) {
        // What they show: the view, small, and as far along as the sky is.
        val step = if (two == null) 0 else (m * 12).roundToInt()
        val key = Triple(a.sky, b.sky, step)
        var tiny = small
        if (tiny == null || smallOf != key) {
            tiny = tiny ?: Bitmap.createBitmap(200, (200 * h / w).roundToInt(), Bitmap.Config.ARGB_8888)
            val s = Canvas(tiny)
            fit(s, one.mini, tiny, 255)
            if (two != null && step > 0) fit(s, two.mini, tiny, 255 * step / 12)
            small = tiny
            smallOf = key
            smallShader = BitmapShader(tiny, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val shader = smallShader ?: return
        val sw = tiny.width.toFloat()
        val sh = tiny.height.toFloat()
        val shine = shineOf(near)
        for (d in drops) {
            val r = d.r
            val t = r * d.s
            val cy = d.y + (r - t) / 2
            shape(d.x, d.y, r * d.wide, r, t)
            // In a wide and low window it shows less of the width, so that it doesn't run out of height.
            val vw = min(sw * 0.62f, sh * 0.9f * 2 * r / (t + r))
            val vh = vw * (t + r) / (2 * r) * 1.02f
            val sx = (d.x / w * sw).coerceIn(vw / 2, sw - vw / 2)
            val sy = (d.y / h * sh).coerceIn(vh / 2, sh - vh / 2)
            val k = r * 2.24f / vw
            val kk = (r + t) * 1.06f / vh
            values[0] = -k
            values[2] = d.x + sx * k
            values[4] = -kk
            values[5] = cy + sy * kk
            at.setValues(values)
            shader.setLocalMatrix(at)
            view.shader = shader
            c.drawPath(path, view)
            box.set(d.x - r * d.wide, d.y - t, d.x + r * d.wide, d.y + r)
            c.drawBitmap(shine, null, box, plain)
        }
        view.shader = null
    }

    private val values = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

    private fun fit(c: Canvas, art: Bitmap, into: Bitmap, alpha: Int) {
        val need = into.width.toFloat() / into.height
        val wide = min(art.width, (art.height * need).roundToInt())
        val x = (art.width - wide) / 2
        from.set(x, 0, x + wide, art.height)
        box.set(0f, 0f, into.width.toFloat(), into.height.toFloat())
        plain.alpha = alpha
        c.drawBitmap(art, from, box, plain)
        plain.alpha = 255
    }

    /** The drops of a drawn window: one color, and a bit of light. */
    private fun flat(c: Canvas, near: Sky) {
        veil.isAntiAlias = true
        val color = flatInk(near)
        for (d in drops) {
            shape(d.x, d.y, d.r * d.wide, d.r, d.r * d.s)
            veil.color = color
            c.drawPath(path, veil)
            veil.color = 0xB3FFFFFF.toInt()
            box.set(d.x - d.r * 0.50f, d.y - d.r * 0.42f, d.x - d.r * 0.14f, d.y + d.r * 0.18f)
            c.drawOval(box, veil)
        }
    }

    private fun flatInk(sky: Sky): Int = when (sky) {
        Sky.STORM -> 0xC29C97F0.toInt()
        Sky.NIGHT -> 0xC28E8CDC.toInt()
        Sky.DAWN -> 0xC2A9B2F2.toInt()
        Sky.DUSK -> 0xC2F2A79A.toInt()
        Sky.GLOW -> 0xC2D98BB4.toInt()
        Sky.DUST -> 0xC2CDB887.toInt()
        Sky.RAIN -> 0xC27FB4E8.toInt()
        else -> 0xC27DB2E6.toInt()
    }

    private var flatOf: Pair<Sky, Bitmap>? = null
    private fun flatBead(sky: Sky): Bitmap {
        flatOf?.let { if (it.first == sky) return it.second }
        val q = Bitmap.createBitmap(36, 36, Bitmap.Config.ARGB_8888)
        Canvas(q).drawCircle(18f, 18f, 12.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = flatInk(sky) })
        flatOf = sky to q
        return q
    }

    // Worn glass is matte: a grain that's the same everywhere, and a little of the paper's own color.
    private val sand = Paint()
    private var sandy: BitmapShader? = null
    private fun sandy(): BitmapShader = sandy ?: run {
        val n = 128
        val d = Random(17)
        val b = Bitmap.createBitmap(IntArray(n * n) { val v = d.nextFloat() * 2 - 1; ((abs(v) * abs(v) * 30).toInt() shl 24) or (if (v > 0) 0xFFFFFF else 0x10201C) }, n, n, Bitmap.Config.ARGB_8888)
        BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).also { it.setLocalMatrix(Matrix().apply { setScale(0.55f, 0.55f) }); sandy = it }
    }

    private fun pale(): Int = when ((if (m > 0.5f) b else a).sky) {
        Sky.RAIN -> 0x2E9DB9C4
        Sky.STORM -> 0x2EA9A5C6
        Sky.NIGHT -> 0x2E8E95B4
        Sky.GLOW -> 0x38E8C9D2
        else -> 0x80F4F5F0.toInt()
    }

    /** Round below, narrower above, and longer the faster it goes. */
    private fun shape(x: Float, y: Float, q: Float, r: Float, t: Float) {
        path.rewind()
        path.moveTo(x, y + r)
        path.cubicTo(x + q * 0.56f, y + r, x + q, y + r * 0.55f, x + q, y)
        path.cubicTo(x + q, y - 0.62f * t, x + q * 0.44f, y - t, x, y - t)
        path.cubicTo(x - q * 0.44f, y - t, x - q, y - 0.62f * t, x - q, y)
        path.cubicTo(x - q, y + r * 0.55f, x - q * 0.56f, y + r, x, y + r)
        path.close()
    }

    /** The fog itself, seen close: thousands of drops too small to hold a view. */
    private fun fine(): Bitmap {
        mist?.let { return it }
        val k = 1.5f
        val bitmap = Bitmap.createBitmap((w * k).roundToInt(), (h * k).roundToInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val d = Random(41)
        repeat((w * h / 105).roundToInt()) {
            val x = d.nextFloat() * bitmap.width
            val y = d.nextFloat() * bitmap.height
            val q = (0.35f + d.nextFloat().pow(3) * 1.15f) * k
            p.color = (((0.10f + d.nextFloat() * 0.16f) * 255).toInt() shl 24) or 0x081424
            c.drawCircle(x, y - q * 0.3f, q, p)
            p.color = (((0.16f + d.nextFloat() * 0.26f) * 255).toInt() shl 24) or 0xDEECFA
            c.drawCircle(x, y + q * 0.42f, q * 0.72f, p)
        }
        return bitmap.also { mist = it }
    }

    private fun ink(sky: Sky): IntArray = when (sky) {
        Sky.DAWN, Sky.DUSK -> intArrayOf(0x574A3E8C, 0x4DAAA0DC, 0xCCFFFFFF.toInt())
        Sky.GLOW -> intArrayOf(0x73301C52, 0x57A874B0, 0xB3FFDCD0.toInt())
        Sky.DUST -> intArrayOf(0x5E4A3A20, 0x4DB9A77F, 0xCCFFFFFF.toInt())
        Sky.CLEAR, Sky.CLOUDY, Sky.SNOW -> intArrayOf(0x66284B78, 0x4D8CB0D8, 0xD9FFFFFF.toInt())
        else -> intArrayOf(0x8006101E.toInt(), 0x57607E98, 0x9ECEE2F4.toInt())
    }

    private var beadOf: Pair<Sky, Bitmap>? = null
    private fun beadOf(sky: Sky): Bitmap {
        beadOf?.let { if (it.first == sky) return it.second }
        val q = Bitmap.createBitmap(36, 36, Bitmap.Config.ARGB_8888)
        val i = ink(sky)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 3f, 0f, 33f, i, floatArrayOf(0f, 0.46f, 1f), Shader.TileMode.CLAMP) }
        shape(18f, 19.5f, 13.5f, 13.5f, 14.3f)
        Canvas(q).drawPath(path, p)
        beadOf = sky to q
        return q
    }

    private var shineOf: Pair<Sky, Bitmap>? = null

    /** Dark above and light below, in a drop's shape. */
    private fun shineOf(sky: Sky): Bitmap {
        shineOf?.let { if (it.first == sky) return it.second }
        val q = Bitmap.createBitmap(64, 72, Bitmap.Config.ARGB_8888)
        val i = ink(sky)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, 72f, intArrayOf(i[0], 0, 0x00FFFFFF, i[2]), floatArrayOf(0f, 0.42f, 0.62f, 1f), Shader.TileMode.CLAMP)
        }
        shape(32f, 40f, 32f, 32f, 40f)
        Canvas(q).drawPath(path, p)
        shineOf = sky to q
        return q
    }

    /** What the fog itself adds: a little of its own white. */
    private fun breath(): Int {
        val x = breath(a.sky)
        val y = breath(b.sky)
        fun at(shift: Int) = mix(((x ushr shift) and 255).toFloat(), ((y ushr shift) and 255).toFloat(), m).roundToInt() and 255
        return (at(24) shl 24) or (at(16) shl 16) or (at(8) shl 8) or at(0)
    }

    private fun breath(sky: Sky): Int = when (sky) {
        Sky.RAIN -> 0x29C4D4E6
        Sky.STORM -> 0x29B4B0E2
        Sky.NIGHT -> 0x33969CD6
        Sky.DAWN -> 0x94FFFFFF.toInt()
        Sky.DUSK -> 0x66FFF4E8
        Sky.GLOW -> 0x33FFD6DA
        Sky.CLEAR, Sky.SNOW -> 0x66FFFFFF
        Sky.CLOUDY -> 0x73F4F7FB
        Sky.DUST -> 0x66FFF6E2
    }

    private fun mix(p: Float, q: Float, t: Float) = p + (q - p) * t

    private companion object {
        const val BEADS = 760
        const val STARS = 34
    }
}
