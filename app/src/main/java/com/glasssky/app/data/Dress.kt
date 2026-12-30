package com.glasssky.app.data

import kotlin.math.min

/** Something to put on, or to take along. */
enum class Wear(val title: String) {
    BEANIE("Woolly hat"), SCARF("Scarf"), MITTENS("Gloves"), COAT("Winter coat"), JACKET("Light jacket"), HOODIE("Hoodie"), SWEATER("Sweater"), TSHIRT("T-shirt"),
    SHORTS("Shorts"), RAINCOAT("Rain jacket"), SUNGLASSES("Sunglasses"), CAP("Cap"), UMBRELLA("Umbrella"), BOOTS("Boots"), MASK("Mask");

    private val low = if (title == "T-shirt") title else title.replaceFirstChar { it.lowercase() }

    /** In the middle of a sentence. */
    val one: String get() = if (title.endsWith("s")) low else if (title.first() in "AEIOU") "an $low" else "a $low"
    val the: String get() = "the $low"
}

/** What goes on top of what everybody wears anyway. */
val Extras = setOf(Wear.BEANIE, Wear.SCARF, Wear.MITTENS, Wear.SUNGLASSES, Wear.CAP, Wear.UMBRELLA, Wear.BOOTS, Wear.MASK)

/** One of them, and from when on it's needed if that isn't right away. */
class Put(val what: Wear, val from: Long? = null)

/**
 * What to wear for the next hours. It goes by how warm it feels, not by how
 * warm it is, and by the coldest of the hours that somebody's likely to be out
 * in. It has to say the same as the advice in [Words].
 */
object Dress {
    /** The most important ones first, [most] of them. */
    fun of(r: Report, at: Long, most: Int = 4): List<Put> {
        val i = r.index(at)
        val next = r.hours.subList(i, min(r.hours.size, i + 8))
        val now = next.first()
        val cold = next.minOf { it.feels }
        val warm = next.maxOf { it.feels }
        val wet = r.spell(at) ?: r.next(at, 8)
        val rain = wet != null && !wet.snow
        val wind = next.maxOf { it.gust }
        /** When it's needed, or null for right away. */
        fun once(it: (Hour) -> Boolean): Long? = next.firstOrNull(it)?.at?.takeIf { t -> t - at > 3600 }
        val soon = wet?.from?.takeIf { it - at > 3600 }
        return buildList {
            when {
                cold <= 4f -> add(Put(Wear.COAT))
                cold <= 11f && rain -> { add(Put(Wear.RAINCOAT)); add(Put(Wear.SWEATER)) }
                cold <= 11f -> { add(Put(Wear.JACKET)); add(Put(if (warm >= 20f) Wear.TSHIRT else Wear.SWEATER)) }
                // It's warm now, and that won't last. Or the other way round.
                warm >= 21f && cold <= 17f -> { add(Put(Wear.TSHIRT)); add(Put(if (rain) Wear.RAINCOAT else if (cold <= 14f) Wear.JACKET else Wear.HOODIE, once { it.feels <= 17f })) }
                cold <= 14f -> { add(Put(if (rain) Wear.RAINCOAT else Wear.JACKET)) }
                cold <= 17f -> add(Put(Wear.HOODIE))
                warm < 21f -> add(Put(Wear.SWEATER))
                else -> { add(Put(Wear.TSHIRT)); if (warm >= 27f) add(Put(Wear.SHORTS)) }
            }
            // An umbrella only turns inside out in a storm.
            if (rain && wet!!.much >= 0.3f) if (wind < 13f) add(Put(Wear.UMBRELLA, soon)) else if (none { it.what == Wear.RAINCOAT } && cold > 4f) add(Put(Wear.RAINCOAT, soon))
            r.air?.let { a ->
                val bad = next.firstOrNull { h -> a.at(h.at)?.let { a.pm25[it] > 35f || a.pm10[it] > 80f } == true }
                if (bad != null) add(Put(Wear.MASK, bad.at.takeIf { it - at > 3600 }))
            }
            if (wet != null && (wet.snow && wet.much >= 3f || rain && wet.much >= 12f) || now.temp < 3f && now.lying >= 0.04f) add(Put(Wear.BOOTS))
            if (cold <= -4f) add(Put(Wear.MITTENS, once { it.feels <= 0f }))
            if (cold <= 1f) add(Put(Wear.SCARF))
            if (cold <= -8f) add(Put(Wear.BEANIE))
            val sun = next.filter { it.uv >= 3f && it.cloud < 0.6f && !it.wet }
            if (sun.size >= 2) add(Put(Wear.SUNGLASSES))
            if (sun.any { it.uv >= 6f }) add(Put(Wear.CAP))
        }.take(most)
    }
}
