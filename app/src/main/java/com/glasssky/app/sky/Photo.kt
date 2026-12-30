package com.glasssky.app.sky

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import java.util.Collections

/**
 * A landmark the way it really looks, by day and at night. Both pictures have
 * exactly the same outline, so the one can turn into the other. [box] is where
 * they are, in the landmark's own units. What's around it stays drawn.
 */
internal class Photo private constructor(val box: RectF, private val day: Bitmap, private val night: Bitmap, of: Spec) {
    /** Where its clock is: x, y and how big. The picture only has an empty dial. */
    val clocks = of.clocks
    val flame = of.flame

    /** Its own red lights, if they aren't where the drawn one has them. */
    val beacons = of.beacons

    /** The same for a lamp that says something, a lighthouse, a cable car, and a clock with digits. */
    val glows = of.glows
    val beam = of.beam
    val car = of.car
    val digits = of.digits

    private val instead = of.instead
    private val keeps = of.keeps
    private val first = of.first

    /** How much farther down its walls go than the picture does. */
    private val deep = of.deep
    private val last = Rect(0, day.height - 2, day.width, day.height - 1)
    private val under = RectF(box.left, box.bottom - 0.2f, box.right, box.bottom + deep)

    private val how = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private fun put(c: Canvas, b: Bitmap) {
        c.drawBitmap(b, null, box, how)
        if (deep > 0f) c.drawBitmap(b, last, under, how)
    }

    /** Whether it stands in for the drawn part number [i]. */
    fun has(i: Int) = instead.holds(i)

    /** Whether number [i] is what it stands on, or in front of it. That isn't any farther away than the picture. */
    fun keeps(i: Int) = keeps.holds(i)

    /** Whether it goes behind number [i]. */
    fun before(i: Int) = i == first

    private fun IntArray.holds(i: Int): Boolean { for (k in indices step 2) if (i >= this[k] && i <= this[k + 1]) return true; return false }

    /** In the light of a sky: by day it takes that on, and the darker it gets, the more there is of the night. */
    fun paint(c: Canvas, air: Air) {
        val n = night(air)
        if (n < 0.995f) {
            how.colorFilter = through(air, air.light, air.far * 0.92f)
            how.alpha = 255
            put(c, day)
        }
        if (n > 0f) {
            how.colorFilter = through(air, WHOLE, air.far * 0.45f)
            how.alpha = (255 * n).toInt()
            put(c, night)
        }
    }

    private fun night(air: Air) = if (air.on > 0.5f) (0.12f + air.flood).coerceAtMost(1f) else 0f

    /** Colored light is on a pane of air as well: [much] of what comes through is only that. */
    private fun through(air: Air, light: FloatArray, much: Float): ColorMatrixColorFilter {
        val m = FloatArray(20)
        for (i in 0..2) {
            m[i * 5 + i] = light[i] * (1f - much)
            m[i * 5 + 4] = (air.haze shr (16 - 8 * i) and 255) * much
        }
        m[18] = 1f
        return ColorMatrixColorFilter(ColorMatrix(m))
    }

    /** Only the lantern on top of it, as if there was a light in it. */
    fun lantern(c: Canvas) {
        val g = glows ?: return
        c.save()
        c.clipRect(g[0] - 6f, g[1] - 7.4f, g[0] + 6f, g[1] + 7.4f)
        how.alpha = 255
        how.colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(0f, 0f, 0f, 0f, 255f, 0f, 0f, 0f, 0f, 255f, 0f, 0f, 0f, 0f, 255f, 0f, 0f, 0f, 0.94f, 0f)))
        c.drawBitmap(day, null, box, how)
        how.colorFilter = null
        c.restore()
    }

    /** Only what's bright at night, for a lamp to give it another color. [top] is for the ones where that's mostly the upper part of it. */
    fun glow(c: Canvas, top: Boolean) {
        val all = c.saveLayer(box, null)
        how.alpha = 255
        // How bright it is says how much there is of it.
        how.colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(0f, 0f, 0f, 0f, 255f, 0f, 0f, 0f, 0f, 255f, 0f, 0f, 0f, 0f, 255f, 0.40f, 0.52f, 0.12f, 0f, -34f)))
        c.drawBitmap(night, null, box, how)
        how.colorFilter = null
        how.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        c.drawBitmap(day, null, box, how)
        if (top) {
            how.shader = LinearGradient(0f, box.top, 0f, box.bottom, intArrayOf(-0x1000000, -0x1a000000, 0x38000000), floatArrayOf(0f, 0.30f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(box, how)
            how.shader = null
        }
        how.xfermode = null
        c.restoreToCount(all)
    }

    /** A line of the list: its name, its box, and what there is on it. */
    private class Spec(line: String) {
        val id: String
        val box: RectF
        var clocks = FloatArray(0)
        var flame: FloatArray? = null
        var beacons: FloatArray? = null
        var glows: FloatArray? = null
        var beam: FloatArray? = null
        var car: FloatArray? = null
        var digits: FloatArray? = null
        var instead = IntArray(0)
        var keeps = IntArray(0)
        var first = 0
        var deep = 0f

        init {
            val q = line.split(' ')
            id = q[0]
            box = RectF(q[1].toFloat(), q[2].toFloat(), q[3].toFloat(), q[4].toFloat())
            var i = 5
            while (i < q.size) {
                // A sign, and the numbers that belong to it.
                val kind = q[i++]
                val from = i
                while (i < q.size && (q[i].length > 1 || q[i][0].isDigit())) i++
                val all = q.subList(from, i)
                fun numbers() = FloatArray(all.size) { all[it].toFloat() }
                fun whole() = IntArray(all.size) { all[it].toInt() }
                when (kind) {
                    "o" -> clocks += numbers()
                    "~" -> flame = numbers()
                    "." -> beacons = (beacons ?: FloatArray(0)) + numbers()
                    "x" -> deep = numbers()[2]
                    "!" -> glows = numbers()
                    "<" -> beam = numbers()
                    // The last one is a color. A float has room for one of those.
                    ">" -> car = FloatArray(all.size) { if (it == all.size - 1) all[it].toInt(16).toFloat() else all[it].toFloat() }
                    "#" -> digits = numbers()
                    "n" -> instead = whole()
                    "k" -> keeps = whole()
                    "b" -> first = whole()[0]
                }
            }
            if ("b" !in q) first = instead.firstOrNull() ?: 0
        }
    }

    companion object {
        private val WHOLE = floatArrayOf(1f, 1f, 1f)

        @Volatile
        private var all: Map<String, Spec>? = null

        /** The place that's up and the one from before. */
        private val kept = Collections.synchronizedMap(object : LinkedHashMap<String, Photo>(4, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Photo>?) = size > 2
        })

        fun of(context: Context, s: Sight): Photo? {
            val spec = (all ?: runCatching { context.assets.open("real/list.txt").use { it.readBytes().decodeToString() }.lines().filter { it.isNotBlank() }.map { Spec(it) }.associateBy { it.id } }.getOrDefault(emptyMap()).also { all = it })[s.id] ?: return null
            return kept[s.id] ?: runCatching {
                fun read(name: String) = context.assets.open("real/$name.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false })!! }
                Photo(spec.box, read(s.id), read("${s.id}-night"), spec)
            }.onFailure { android.util.Log.w("GlassSky", "No picture of ${s.id}", it) }.getOrNull()?.also { kept[s.id] = it }
        }
    }
}
