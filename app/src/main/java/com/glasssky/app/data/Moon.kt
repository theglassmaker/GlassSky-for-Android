package com.glasssky.app.data

import com.glasssky.app.sky.Course
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/** Where the moon is, and how much of it is lit. Good to a few minutes, by the short formulas of Montenbruck and Pfleger. */
object Moon {
    private fun part(x: Double) = x - floor(x)
    private const val ARC = 206264.8062

    /** Its longitude and latitude along the path of the sun, in radians. */
    private fun place(at: Long): Pair<Double, Double> {
        val t = (at / 86400.0 - 10957.5) / 36525
        val l0 = part(0.606433 + 1336.855225 * t)
        val l = 2 * PI * part(0.374897 + 1325.552410 * t)
        val ls = 2 * PI * part(0.993133 + 99.997361 * t)
        val d = 2 * PI * part(0.827361 + 1236.853086 * t)
        val f = 2 * PI * part(0.259086 + 1342.227825 * t)
        val dl = 22640 * sin(l) - 4586 * sin(l - 2 * d) + 2370 * sin(2 * d) + 769 * sin(2 * l) - 668 * sin(ls) - 412 * sin(2 * f) - 212 * sin(2 * l - 2 * d) -
            206 * sin(l + ls - 2 * d) + 192 * sin(l + 2 * d) - 165 * sin(ls - 2 * d) - 125 * sin(d) - 110 * sin(l + ls) + 148 * sin(l - ls) - 55 * sin(2 * f - 2 * d)
        val s = f + (dl + 412 * sin(2 * f) + 541 * sin(ls)) / ARC
        val h = f - 2 * d
        val n = -526 * sin(h) + 44 * sin(l + h) - 31 * sin(-l + h) - 23 * sin(ls + h) + 11 * sin(-ls + h) - 25 * sin(-2 * l + f) + 21 * sin(-l + f)
        return 2 * PI * part(l0 + dl / 1296000) to (18520 * sin(s) + n) / ARC
    }

    /** How far it's ahead of the sun, from 0 to 360 degrees: new at 0, half at 90, full at 180. */
    fun ahead(at: Long): Double = ((Math.toDegrees(place(at).first) - Sun.longitude(at)) % 360 + 360) % 360

    /** How much of what can be seen of it is lit. */
    fun lit(at: Long): Double {
        val (l, b) = place(at)
        return (1 - cos(b) * cos(l - Math.toRadians(Sun.longitude(at)))) / 2
    }

    private fun turned(at: Long): Pair<Double, Double> {
        val (l, b) = place(at)
        val e = Math.toRadians(23.439)
        return atan2(sin(l) * cos(e) - tan(b) * sin(e), cos(l)) to asin(sin(b) * cos(e) + cos(b) * sin(e) * sin(l))
    }

    fun height(at: Long, lat: Double, lon: Double): Double = turned(at).let { (ra, dec) -> Sun.height(at, lat, lon, ra, dec) }

    /** Where it is, how it leans, and where its light comes from. */
    fun course(at: Long, lat: Double, lon: Double): Course {
        val (ra, dec) = turned(at)
        val c = Sun.course(at, lat, lon, ra, dec)
        val h = Math.toRadians(Sun.turn(at, lon, ra))
        val a = Math.toRadians(lat)
        val lean = atan2(sin(h), tan(a) * cos(dec) - sin(dec) * cos(h))
        val (sa, sd) = Sun.turned(at)
        val limb = atan2(cos(sd) * sin(sa - ra), sin(sd) * cos(dec) - cos(sd) * sin(dec) * cos(sa - ra))
        return Course(c.along, c.height, Math.toDegrees(lean).toFloat(), ahead(at).toFloat(), Math.toDegrees(limb).toFloat())
    }

    /** When it comes up or goes down next. It's near enough to us for that to be a little later than it would be for a star. */
    fun edge(from: Long, lat: Double, lon: Double, up: Boolean): Long? {
        fun over(t: Long) = height(t, lat, lon) > 0.125
        var t = from
        while (t < from + 26 * 3600) {
            if (!over(t) == up && over(t + 600) == up) {
                var a = t
                var b = t + 600
                while (b - a > 20) ((a + b) / 2).let { if (over(it) == up) b = it else a = it }
                return b
            }
            t += 600
        }
        return null
    }

    /** When it's that far ahead of the sun next. */
    fun next(from: Long, degrees: Double): Long {
        var t = from + 3600
        repeat(12) {
            val d = ((degrees - ahead(t)) % 360 + 360) % 360
            // Once it's there, a little back is as good as nearly all the way around.
            val go = if (it > 0 && d > 300) d - 360 else d
            t += (go / 12.19 * 86400).toLong()
            if (abs(go) < 0.02) return t
        }
        return t
    }

    fun name(ahead: Double): String = when {
        ahead < 7 || ahead > 353 -> "New moon"
        ahead < 83 -> "Waxing crescent"
        ahead < 97 -> "First quarter"
        ahead < 173 -> "Waxing gibbous"
        ahead < 187 -> "Full moon"
        ahead < 263 -> "Waning gibbous"
        ahead < 277 -> "Last quarter"
        else -> "Waning crescent"
    }
}
