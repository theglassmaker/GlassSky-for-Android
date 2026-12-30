package com.glasssky.app.widget

import android.graphics.Bitmap
import android.graphics.RectF
import com.glasssky.app.ui.Made
import com.glasssky.app.ui.room
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The glass of ui/Glass.kt, worked out pixel by pixel. A widget is a picture
 * that's painted while nobody's looking, and there's no graphics chip to help
 * with that. It's the same sums as in the shader over there: whatever changes
 * in the one has to change in the other.
 */
internal object Carved {
    /** What's behind a piece, out of focus and a few times smaller. */
    private class Soft(val x: Int, val y: Int, val f: Int, val w: Int, val h: Int, val c: Array<FloatArray>) {
        fun at(n: Int, px: Float, py: Float): Float {
            val a = ((px - x) / f - 0.5f).coerceIn(0f, w - 1f)
            val b = ((py - y) / f - 0.5f).coerceIn(0f, h - 1f)
            val i = a.toInt()
            val j = b.toInt()
            val u = a - i
            val v = b - j
            val r = if (i < w - 1) 1 else 0
            val d = if (j < h - 1) w else 0
            val o = j * w + i
            val q = c[n]
            val top = q[o] + (q[o + r] - q[o]) * u
            return top + (q[o + d] + (q[o + d + r] - q[o + d]) * u - top) * v
        }
    }

    private fun soft(o: Bitmap, l: Int, t: Int, r: Int, b: Int, spread: Float): Soft {
        val x = l.coerceIn(0, o.width - 1)
        val y = t.coerceIn(0, o.height - 1)
        val w = min(r, o.width) - x
        val h = min(b, o.height) - y
        val f = (spread / 2.2f).toInt().coerceIn(1, 12)
        val sw = (w + f - 1) / f
        val sh = (h + f - 1) / f
        val px = IntArray(w * h)
        o.getPixels(px, 0, w, x, y, w, h)
        val c = Array(3) { FloatArray(sw * sh) }
        for (j in 0 until sh) for (i in 0 until sw) {
            var red = 0
            var green = 0
            var blue = 0
            var n = 0
            for (v in j * f until min((j + 1) * f, h)) for (u in i * f until min((i + 1) * f, w)) {
                val p = px[v * w + u]
                red += (p shr 16) and 255
                green += (p shr 8) and 255
                blue += p and 255
                n++
            }
            val k = 1f / (255f * n)
            c[0][j * sw + i] = red * k
            c[1][j * sw + i] = green * k
            c[2][j * sw + i] = blue * k
        }
        // Three times the average of its neighbors comes very close to what a lens does.
        val s = spread / f
        val reach = ((sqrt(4 * s * s + 1) - 1) / 2).roundToInt().coerceAtLeast(1)
        val line = FloatArray(max(sw, sh))
        for (q in c) repeat(3) {
            for (j in 0 until sh) run(q, j * sw, 1, sw, reach, line)
            for (i in 0 until sw) run(q, i, sw, sh, reach, line)
        }
        return Soft(x, y, f, sw, sh, c)
    }

    private fun run(q: FloatArray, from: Int, step: Int, n: Int, r: Int, line: FloatArray) {
        var sum = 0f
        fun at(i: Int) = q[from + i.coerceIn(0, n - 1) * step]
        for (i in -r..r) sum += at(i)
        val k = 1f / (2 * r + 1)
        for (i in 0 until n) {
            line[i] = sum * k
            sum += at(i + r + 1) - at(i - r)
        }
        for (i in 0 until n) q[from + i * step] = line[i]
    }

    /**
     * Puts a piece over what's in [o] already. [r] and [corners] are in dp, and
     * so is [blur]. As a [cookie] it has seven sides and is turned by [turn] degrees.
     */
    fun piece(o: Bitmap, r: RectF, corners: FloatArray, made: Made, density: Float, blur: Float, cookie: Boolean = false, turn: Float = 0f) {
        val k = density
        val left = floor(r.left * k).toInt().coerceAtLeast(0)
        val top = floor(r.top * k).toInt().coerceAtLeast(0)
        val right = ceil(r.right * k).toInt().coerceAtMost(o.width)
        val bottom = ceil(r.bottom * k).toInt().coerceAtMost(o.height)
        val w = right - left
        val h = bottom - top
        if (w < 3 || h < 3) return
        val pad = (blur * k * 2f).roundToInt()
        val s = soft(o, left - pad, top - pad, right + pad, bottom + pad, blur * k)
        val out = IntArray(w * h)
        o.getPixels(out, 0, w, left, top, w, h)

        val mx = (r.left + r.right) / 2 * k
        val my = (r.top + r.bottom) / 2 * k
        val rx = r.width() / 2
        val ry = r.height() / 2
        val short = min(rx, ry)
        val edge = min(made.edge.value, short * 0.86f)
        val bend = made.bend.value * min(1.1f, short / 28f) * k
        val (keep0, keep1) = made.room()
        val tr = made.tint.red
        val tg = made.tint.green
        val tb = made.tint.blue
        val ta = made.tint.alpha
        val own1 = tr * 0.213f + tg * 0.715f + tb * 0.072f
        val dim = own1 * ta
        val bright = dim + 1f - ta
        val lo = max(dim, keep0)
        val hi = max(min(bright, keep1), lo)
        val night = made.night
        val spin = Math.toRadians(turn.toDouble()).toFloat()

        // How much light comes in at its edge, as far as that doesn't depend on where on it that is.
        val small = clamp(short * 0.42f, 3.5f, 9.5f) * 1.7f
        val reach2 = clamp(short * 0.62f, 5f, 14f)
        val pale = step(0.30f, 0.80f, own1)
        val dayly = 0.17f + (0.62f - 0.17f) * pale

        fun side(px: Float, py: Float): Float {
            val c = min(if (px > 0) (if (py > 0) corners[2] else corners[1]) else (if (py > 0) corners[3] else corners[0]), short)
            val a = abs(px) - rx + c
            val b = abs(py) - ry + c
            val u = max(a, 0f)
            val v = max(b, 0f)
            return sqrt(u * u + v * v) + min(max(a, b), 0f) - c
        }

        for (y in 0 until h) {
            val py = (top + y + 0.5f - my) / k
            for (x in 0 until w) {
                val px = (left + x + 0.5f - mx) / k
                val d: Float
                var nx = 0f
                var ny = 0f
                if (cookie) {
                    d = seven(px, py, short, spin)
                    if (d > 0.6f) continue
                    if (-d < edge) {
                        nx = seven(px + 0.6f, py, short, spin) - seven(px - 0.6f, py, short, spin)
                        ny = seven(px, py + 0.6f, short, spin) - seven(px, py - 0.6f, short, spin)
                        val l = sqrt(nx * nx + ny * ny).coerceAtLeast(0.0001f)
                        nx /= l
                        ny /= l
                    }
                } else {
                    d = side(px, py)
                    if (d > 0.6f) continue
                    val c = min(max(if (px > 0) (if (py > 0) corners[2] else corners[1]) else (if (py > 0) corners[3] else corners[0]), edge * 1.25f), short)
                    val a = max(abs(px) - rx + c, 0f)
                    val b = max(abs(py) - ry + c, 0f)
                    val l = sqrt(a * a + b * b)
                    if (l > 0.001f) {
                        nx = if (px >= 0) a / l else -a / l
                        ny = if (py >= 0) b / l else -b / l
                    }
                }
                val cov = clamp(0.5f - d * k, 0f, 1f)
                if (cov < 0.004f) continue
                val t = clamp(-d / edge, 0f, 1f)
                val ax = left + x + 0.5f
                val ay = top + y + 0.5f
                var cr: Float
                var cg: Float
                var cb: Float
                if (t < 0.985f) {
                    val slope = 1f - sqrt(max(1f - (1f - t) * (1f - t), 0f))
                    val ox = -nx * slope * bend
                    val oy = -ny * slope * bend
                    cr = s.at(0, ax + ox * 0.87f, ay + oy * 0.87f)
                    cg = s.at(1, ax + ox, ay + oy)
                    cb = s.at(2, ax + ox * 1.13f, ay + oy * 1.13f)
                } else {
                    cr = s.at(0, ax, ay)
                    cg = s.at(1, ax, ay)
                    cb = s.at(2, ax, ay)
                }
                val gray = cr * 0.213f + cg * 0.715f + cb * 0.072f
                cr = clamp(gray + (cr - gray) * 1.3f, 0f, 1f)
                cg = clamp(gray + (cg - gray) * 1.3f, 0f, 1f)
                cb = clamp(gray + (cb - gray) * 1.3f, 0f, 1f)
                cr += (tr - cr) * ta
                cg += (tg - cg) * ta
                cb += (tb - cb) * ta
                val l = cr * 0.213f + cg * 0.715f + cb * 0.072f
                val to = lo + clamp((l - dim) / max(bright - dim, 0.001f), 0f, 1f) * (hi - lo)
                if (to < l) {
                    val m = to / max(l, 0.001f)
                    cr *= m
                    cg *= m
                    cb *= m
                } else {
                    val m = (1f - to) / max(1f - l, 0.001f)
                    cr = 1f - (1f - cr) * m
                    cg = 1f - (1f - cg) * m
                    cb = 1f - (1f - cb) * m
                }
                val u = 0.5f * ta
                if (to < own1) {
                    val m = to / max(own1, 0.001f)
                    cr += (tr * m - cr) * u
                    cg += (tg * m - cg) * u
                    cb += (tb * m - cb) * u
                } else {
                    val m = (1f - to) / max(1f - own1, 0.001f)
                    cr += (1f - (1f - tr) * m - cr) * u
                    cg += (1f - (1f - tg) * m - cg) * u
                    cb += (1f - (1f - tb) * m - cb) * u
                }
                val deep = max(-d, 0f)
                if (deep < 17f) {
                    val glow = clamp(1f - deep / small, 0f, 1f)
                    val dark = (0.62f + 0.38f * own1) * 0.21f * glow * glow * glow
                    val from = nx * -0.419f + ny * -0.908f
                    var lit = clamp(1f - deep / reach2, 0f, 1f).pow(1.8f) * (step(-0.15f, 1f, from) + 0.42f * step(-0.15f, 1f, -from) + 0.10f)
                    lit *= 1f + (step(-0.35f, 1.2f, deep) - 1f) * pale
                    val light = clamp(made.light * (dayly * lit + (dark - dayly * lit) * night), 0f, 1f)
                    cr += (1f - cr) * light
                    cg += (1f - cg) * light
                    cb += (1f - cb) * light
                }
                val was = out[y * w + x]
                fun mix(v: Float, s: Int): Int { val a = (was ushr s) and 255; return (a + (v * 255f - a) * cov + 0.5f).toInt().coerceIn(0, 255) shl s }
                out[y * w + x] = (max((was ushr 24), (cov * 255).toInt()) shl 24) or mix(cr, 16) or mix(cg, 8) or mix(cb, 0)
            }
        }
        o.setPixels(out, 0, w, left, top, w, h)
    }

    private fun clamp(v: Float, a: Float, b: Float) = if (v < a) a else if (v > b) b else v
    private fun step(a: Float, b: Float, v: Float) = clamp((v - a) / (b - a), 0f, 1f).let { it * it * (3 - 2 * it) }

    /** How far a spot is outside of a cookie with seven sides. */
    private fun seven(px: Float, py: Float, big: Float, turn: Float): Float {
        val x = px / big
        val y = py / big
        val lobe = 0.8975979f
        var a = atan2(y, x) - turn
        a = abs(a - lobe * floor(a / lobe + 0.5f))
        val r = sqrt(x * x + y * y)
        val vx = r * cos(a)
        val vy = r * sin(a)
        val wx = vx - 0.60223f
        return (if (0.56360f * vy - 0.56139f * wx > 0f) 0.39777f - sqrt((vx - 1.16583f) * (vx - 1.16583f) + (vy - 0.56139f) * (vy - 0.56139f)) else sqrt(wx * wx + vy * vy) - 0.39777f) * big
    }
}
