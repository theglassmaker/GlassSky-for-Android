package com.glasssky.app.data

import kotlin.math.abs
import kotlin.math.roundToInt

enum class Heat { C, F }
enum class Speed(val sign: String, val times: Float) { MS("m/s", 1f), KMH("km/h", 3.6f), MPH("mph", 2.23694f) }
enum class Depth { MM, INCH }

/** How somebody counts. [home] is the country that's from, which has its own scale for the air as well. */
data class Units(val heat: Heat, val speed: Speed, val depth: Depth, val clock24: Boolean, val home: String = "", /** Whose grades there are for the dust in the air. */ val grades: String = home) {
    /** What's in the air has another name where it comes over from the desert every spring. */
    val air: String get() = if (home in setOf("KR", "JP", "TW", "CN")) "Fine dust" else "Air"

    fun whole(c: Float): Int = (if (heat == Heat.C) c else c * 9 / 5 + 32).roundToInt()

    /** With a real minus, and never a minus zero. */
    fun degrees(c: Float): String = whole(c).let { if (it < 0) "−${-it}°" else "$it°" }

    /** How many of their degrees apart two temperatures are. */
    fun apart(a: Float, b: Float): Int = abs(whole(a) - whole(b))

    fun speed(ms: Float): String = (ms * speed.times).roundToInt().toString()

    /** "2 mm", "0.4 mm", "0.08 in". */
    fun depth(mm: Float): String = when (depth) {
        Depth.MM -> if (mm < 0.95f) "%.1f mm".format(java.util.Locale.ROOT, mm.coerceAtLeast(0.1f)) else "${mm.roundToInt()} mm"
        Depth.INCH -> (mm / 25.4f).let { if (it < 0.095f) "%.2f in".format(java.util.Locale.ROOT, it.coerceAtLeast(0.01f)) else "%.1f in".format(java.util.Locale.ROOT, it) }
    }

    /** Snow lies about ten times as high as the water in it. */
    fun lying(mm: Float): String = when (depth) {
        Depth.MM -> if (mm < 0.95f) "under 1 cm" else "${mm.roundToInt()} cm"
        Depth.INCH -> (mm / 2.54f).let { if (it < 0.95f) "under an inch" else "${it.roundToInt()} in" }
    }

    companion object {
        /** What's usual in a country. */
        fun of(country: String, clock24: Boolean) = Units(
            if (country in setOf("US", "PR", "GU", "VI", "AS", "MP", "BS", "BZ", "KY", "PW", "FM", "MH", "LR")) Heat.F else Heat.C,
            when (country) {
                "US", "PR", "GU", "VI", "GB" -> Speed.MPH
                "KR", "JP", "TW", "CN", "SE", "NO", "FI", "DK", "RU", "MN" -> Speed.MS
                else -> Speed.KMH
            },
            if (country in setOf("US", "PR", "GU", "VI")) Depth.INCH else Depth.MM, clock24, country
        )
    }
}
