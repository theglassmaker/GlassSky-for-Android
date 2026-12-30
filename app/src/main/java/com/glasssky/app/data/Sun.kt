package com.glasssky.app.data

import com.glasssky.app.sky.Course
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Where the sun is. Good to a fraction of a degree, which is all a picture of the sky needs. */
object Sun {
    /** Where it is on its path, in degrees. */
    fun longitude(at: Long): Double {
        val d = at / 86400.0 - 10957.5
        val g = Math.toRadians(357.529 + 0.98560028 * d)
        return 280.459 + 0.98564736 * d + 1.915 * sin(g) + 0.020 * sin(2 * g)
    }

    /** Which way it is among the stars, and how far north of the middle. In radians. */
    fun turned(at: Long): Pair<Double, Double> {
        val l = Math.toRadians(longitude(at))
        val e = Math.toRadians(23.439 - 0.00000036 * (at / 86400.0 - 10957.5))
        return atan2(cos(e) * sin(l), cos(l)) to asin(sin(e) * sin(l))
    }

    /** How far the sky has turned past something at [ra], from -180 to 180 degrees. */
    fun turn(at: Long, lon: Double, ra: Double): Double = (((18.697374558 + 24.06570982441908 * (at / 86400.0 - 10957.5)) * 15 + lon - Math.toDegrees(ra)) % 360 + 540) % 360 - 180

    /** How high it stands, in degrees. Below 0 it's down, and below -6 it's really dark. */
    fun height(at: Long, lat: Double, lon: Double): Double = turned(at).let { (ra, dec) -> height(at, lat, lon, ra, dec) }
    fun height(at: Long, lat: Double, lon: Double, ra: Double, dec: Double): Double {
        val a = Math.toRadians(lat)
        return Math.toDegrees(asin(sin(a) * sin(dec) + cos(a) * cos(dec) * cos(Math.toRadians(turn(at, lon, ra)))))
    }

    fun course(at: Long, lat: Double, lon: Double): Course = turned(at).let { (ra, dec) -> course(at, lat, lon, ra, dec) }
    fun course(at: Long, lat: Double, lon: Double, ra: Double, dec: Double): Course {
        // Half of the time that it's up. Near the poles that can be all of the day, or nothing.
        val half = Math.toDegrees(acos((-tan(Math.toRadians(lat)) * tan(dec)).coerceIn(-0.98, 0.98)))
        return Course((0.5 + turn(at, lon, ra) / (2 * half)).toFloat(), height(at, lat, lon, ra, dec).toFloat())
    }

    /** Whether it's on its way up. */
    fun rising(at: Long, lat: Double, lon: Double) = height(at + 600, lat, lon) > height(at - 600, lat, lon)

    /** When it comes up ([up]) or goes down between two times, or null if it does neither. */
    fun edge(from: Long, to: Long, lat: Double, lon: Double, up: Boolean): Long? {
        var t = from
        var was = height(t, lat, lon) + 0.833
        while (t < to) {
            val n = t + 600
            val h = height(n, lat, lon) + 0.833
            if (up && was < 0 && h >= 0 || !up && was >= 0 && h < 0) {
                var a = t
                var b = n
                while (b - a > 20) {
                    val m = (a + b) / 2
                    if ((height(m, lat, lon) + 0.833 >= 0) == up) b = m else a = m
                }
                return b
            }
            was = h
            t = n
        }
        return null
    }
}
