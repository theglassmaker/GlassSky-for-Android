package com.glasssky.app.sky

import android.graphics.Bitmap
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * How far something has come on its way over the sky: [along] is 0 where it
 * comes up and 1 where it goes down, and [height] is how high it is in degrees.
 */
class Course(
    val along: Float,
    val height: Float,
    /** How far it leans over to the right from here, in degrees. Only the moon has anything on it to see that by. */
    val turn: Float = 0f,
    /** The moon: how far it's ahead of the sun, from 0 to 360, and on which side of it the light is, from its north over its left. */
    val ahead: Float = 0f,
    val limb: Float = 0f
) {
    companion object {
        val NONE = Course(0.5f, -90f)
    }
}

/** Puts light on the moon from where the sun is, with the ground on it as it is: long shadows where day and night meet. */
object Moonlight {
    /** [map] has how bright the ground is in red, and how high it is in green. */
    fun paint(map: Bitmap, ahead: Float, limb: Float): Bitmap {
        val m = map.width
        val px = IntArray(m * m)
        map.getPixels(px, 0, m, 0, 0, m, m)
        fun high(x: Int, y: Int) = (px[y.coerceIn(0, m - 1) * m + x.coerceIn(0, m - 1)] ushr 8) and 255
        // A little smoother than it's saved, or its steps would show.
        val h = FloatArray(m * m) { i -> val x = i % m; val y = i / m; (4 * high(x, y) + 2 * (high(x - 1, y) + high(x + 1, y) + high(x, y - 1) + high(x, y + 1))) / 12f / 255f }
        val i = Math.toRadians(180.0 - ahead).let { if (it < 0) -it else it }
        val c = Math.toRadians(limb.toDouble())
        val lx = (-sin(i) * sin(c)).toFloat()
        val ly = (sin(i) * cos(c)).toFloat()
        val lz = cos(i).toFloat()
        val steep = m / 2f * 0.045f
        val out = IntArray(m * m)
        for (y in 0 until m) for (x in 0 until m) {
            val u = (x + 0.5f) / m * 2 - 1
            val v = 1 - (y + 0.5f) / m * 2
            val rr = u * u + v * v
            val edge = ((1 - sqrt(rr)) * m / 2 + 0.5f).coerceIn(0f, 1f)
            if (edge <= 0f) continue
            val z = sqrt(max(0f, 1 - rr))
            val k = y * m + x
            val gx = (h[y * m + min(m - 1, x + 1)] - h[y * m + max(0, x - 1)]) / 2 * steep
            val gy = -(h[min(m - 1, y + 1) * m + x] - h[max(0, y - 1) * m + x]) / 2 * steep
            val nx = u - gx
            val ny = v - gy
            val n = 1 / sqrt(nx * nx + ny * ny + z * z)
            val sun = max(0f, (nx * lx + ny * ly + z * lz) * n)
            // Mountains catch the light a little before their valleys do, but not far into the night.
            val day = ((u * lx + v * ly + z * lz + 0.10f) / 0.12f).coerceIn(0f, 1f)
            val b = min(1.25f, 2 * sun / (sun + z.coerceIn(0.02f, 1f))).pow(0.8f) * day
            val a = (b * 1.5f).coerceIn(0f, 1f) * edge
            if (a <= 0.004f) continue
            val g = ((px[k] ushr 16) and 255) * b
            out[k] = ((a * 255).toInt() shl 24) or ((g * 1f).toInt().coerceAtMost(255) shl 16) or ((g * 0.955f).toInt().coerceAtMost(255) shl 8) or (g * 0.86f).toInt().coerceAtMost(255)
        }
        return Bitmap.createBitmap(out, m, m, Bitmap.Config.ARGB_8888)
    }
}
