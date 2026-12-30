package com.glasssky.app.sky

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * What moves on a landmark: wheels, windmills, a cable car, the light of a
 * lighthouse. All of it is drawn over the picture of the rest, in its units.
 */
internal class Alive(private val shape: Shape, private val sight: Sight, private val air: Air, private val photo: Photo? = null) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val inks = HashMap<Int, Shader>()
    private val box = RectF()
    private val path = Path()

    /** A color in this light: the air between here and there is in it, and more of that toward the ground. */
    private fun ink(p: Paint, rgb: Float, alpha: Float) {
        val c = rgb.toInt()
        p.shader = inks.getOrPut(c) {
            val q = IntArray(2)
            for (n in 0..1) {
                var all = 255 shl 24
                for (i in 0..2) {
                    val own = part(c, i)
                    // Whatever has lights of its own at night has its own color.
                    var v = own * air.light[i]
                    v += (part(air.haze, i) - v) * air.far
                    v += (own - v) * air.on * 0.92f
                    if (n == 1) v += (part(air.foot, i) - v) * air.low
                    all = all or ((v.coerceIn(0f, 1f) * 255).toInt() shl (16 - 8 * i))
                }
                q[n] = all
            }
            LinearGradient(0f, -sight.tall * 0.62f, 0f, 0f, q[0], q[1], Shader.TileMode.CLAMP)
        }
        p.alpha = (255 * alpha.coerceIn(0f, 1f)).toInt()
    }

    private fun part(color: Int, i: Int) = (color shr (16 - 8 * i) and 255) / 255f

    /** [time] is in seconds, and [blown] says how far the wind has turned the windmills, in turns. */
    fun draw(c: Canvas, time: Float, blown: Float, alpha: Float) {
        // On a photo there's one already.
        for (w in shape.wheels) if (photo?.box?.contains(w[0], w[1]) != true) wheel(c, w, time, alpha)
        for (m in shape.mills) {
            ink(pen, m[4], alpha)
            for (i in 0..2) {
                val a = (m[3] / 360f + blown + i / 3f) * 2 * PI.toFloat()
                // They're thicker near the middle.
                val x = cos(a) * m[2]
                val y = sin(a) * m[2]
                pen.strokeWidth = m[2] * 0.075f
                c.drawLine(m[0], m[1], m[0] + x * 0.55f, m[1] + y * 0.55f, pen)
                pen.strokeWidth = m[2] * 0.042f
                c.drawLine(m[0], m[1], m[0] + x, m[1] + y, pen)
            }
            ink(fill, m[4], alpha)
            c.drawCircle(m[0], m[1], m[2] * 0.06f, fill)
        }
        (photo?.car ?: shape.car)?.let { q -> car(c, q, time, alpha) }
        if (air.on > 0.5f) (photo?.beam ?: shape.beam)?.let { q -> beam(c, q, time, alpha) }
    }

    /** One turn takes a minute and a half here. Real ones take their time, too. */
    private fun wheel(c: Canvas, w: FloatArray, time: Float, alpha: Float) {
        val (x, y, r) = w
        val n = w[3].toInt()
        ink(pen, w[4], alpha * 0.95f)
        pen.strokeWidth = 1.3f
        c.drawCircle(x, y, r, pen)
        pen.strokeWidth = 0.7f
        c.drawCircle(x, y, r * 0.88f, pen)
        pen.strokeWidth = 0.4f
        val spokes = FloatArray(n * 4)
        val turned = time / 90f
        for (i in 0 until n) {
            val a = (i.toFloat() / n + turned) * 2 * PI.toFloat()
            spokes[i * 4] = x
            spokes[i * 4 + 1] = y
            spokes[i * 4 + 2] = x + cos(a) * r
            spokes[i * 4 + 3] = y + sin(a) * r
        }
        c.drawLines(spokes, pen)
        ink(fill, w[5], alpha * 0.95f)
        val k = r * 0.055f
        for (i in 0 until n) {
            val u = spokes[i * 4 + 2]
            val v = spokes[i * 4 + 3]
            box.set(u - k, v, u + k, v + k * 1.8f)
            c.drawRoundRect(box, k * 0.55f, k * 0.55f, fill)
        }
        ink(fill, w[4], alpha)
        c.drawCircle(x, y, r * 0.05f, fill)
    }

    /** It goes up, waits, and comes back down. */
    private fun car(c: Canvas, q: FloatArray, time: Float, alpha: Float) {
        val round = (time / 64f + 0.21f) % 1f
        val way = (if (round < 0.5f) round * 2 else 2 - round * 2).let { ((it - 0.06f) / 0.88f).coerceIn(0f, 1f) }.let { it * it * (3 - 2 * it) }
        val u = 1 - way
        fun at(i: Int) = u * u * u * q[i] + 3 * u * u * way * q[i + 2] + 3 * u * way * way * q[i + 4] + way * way * way * q[i + 6]
        val x = at(0)
        val y = at(1)
        val k = q[8]
        val f = k / 7f
        ink(fill, q[9], alpha)
        path.rewind()
        path.moveTo(x - k, y + 5 * f)
        path.lineTo(x + k, y + 5 * f)
        path.cubicTo(x + k + 2 * f, y + 9 * f, x + k + f, y + 13 * f, x + k - 2 * f, y + 14 * f)
        path.lineTo(x - k + 2 * f, y + 14 * f)
        path.cubicTo(x - k - f, y + 13 * f, x - k - 2 * f, y + 9 * f, x - k, y + 5 * f)
        path.close()
        c.drawPath(path, fill)
        c.drawRect(x - 0.5f * f, y, x + 0.5f * f, y + 5 * f, fill)
        ink(fill, if (air.on > 0.4f) LIT else PANE, alpha * if (air.on > 0.4f) 0.95f else 0.5f)
        c.drawRect(x - k + 0.8f * f, y + 6.6f * f, x + k - 0.8f * f, y + 10f * f, fill)
    }

    /** Two beams that go around, so that the light comes by twice every time. When one of them looks this way, everything is bright for a moment. */
    private fun beam(c: Canvas, q: FloatArray, time: Float, alpha: Float) {
        val (x, y, far) = q
        val a = time / 11f * 2 * PI.toFloat()
        for (side in intArrayOf(1, -1)) {
            // How much of it goes sideways, and how much comes at us.
            val across = cos(a) * side
            val toward = sin(a) * side
            if (abs(across) < 0.02f) continue
            val l = far * across
            val end = 13f + 20f * max(0f, toward)
            path.rewind()
            path.moveTo(x, y - 1.2f)
            path.lineTo(x + l, y - end)
            path.lineTo(x + l, y + end * 0.8f)
            path.lineTo(x, y + 1.2f)
            path.close()
            val much = (0.20f + 0.22f * max(0f, toward)) * alpha
            fill.shader = LinearGradient(x, 0f, x + l, 0f, ((much * 255).toInt() shl 24) or GLARE, GLARE, Shader.TileMode.CLAMP)
            fill.alpha = 255
            c.drawPath(path, fill)
        }
        val bright = max(0f, abs(sin(a)) - 0.86f) / 0.14f
        if (bright > 0f) {
            fill.shader = android.graphics.RadialGradient(x, y, 34f, intArrayOf(((bright * bright * alpha * 215).toInt() shl 24) or GLARE, ((bright * bright * alpha * 60).toInt() shl 24) or GLARE, GLARE), floatArrayOf(0f, 0.3f, 1f), Shader.TileMode.CLAMP)
            fill.alpha = 255
            c.drawCircle(x, y, 34f, fill)
        }
    }

    private companion object {
        const val PANE = 0x22324D.toFloat()
        const val LIT = 0xFFE2A8.toFloat()
        const val GLARE = 0xFFF3CF
    }
}
