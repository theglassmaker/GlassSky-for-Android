package com.glasssky.app.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Everything else there is to know about an hour, with what it means next to the number. */
class Details(private val r: Report, private val u: Units, private val w: Words) {
    companion object {
        /** How many hours somebody would still call soon when it's about snow. */
        const val SOON = 120

        /** Less snow than this, in meters, isn't worth talking about. */
        private const val LEAST = 0.008f

        /** After how many minutes bare skin burns. The fairest takes about 200 joules on a square meter, and the darkest 1000. */
        fun burns(uv: Float, much: Float = 200f): Float = much / (uv.coerceAtLeast(0.1f) * 1.5f)
    }

    /** What can be followed through the day. */
    enum class Kind(val title: String) { DAMP("Humidity"), UV("UV"), CLOUDS("Clouds"), PRESSURE("Pressure"), SIGHT("Visibility") }

    private val miles get() = u.speed == Speed.MPH
    private val inches get() = u.depth == Depth.INCH

    /** The number itself, or NaN if nobody says. */
    fun number(k: Kind, h: Hour): Float = when (k) {
        Kind.DAMP -> if (h.humid > 0) h.humid.toFloat() else Float.NaN
        Kind.UV -> h.uv
        Kind.CLOUDS -> h.cloud * 100
        Kind.PRESSURE -> if (inches) h.pressure * 2.95300f else h.pressure
        Kind.SIGHT -> if (h.sight.isNaN()) Float.NaN else (h.sight.coerceAtMost(30_000f) / (if (miles) 1609.344f else 1000f)).let { if (it < 10) it else it.roundToInt().toFloat() }
    }

    /** The same without anything behind the point, for a number that rolls: it has to come to rest on one. */
    fun whole(k: Kind, h: Hour): Float = number(k, h).let { if (it.isNaN()) it else it.roundToInt().toFloat() }

    /** How many of its digits are behind a point: the pressure in inches has two of them. */
    fun point(k: Kind) = if (k == Kind.PRESSURE && inches) 2 else 0
    fun sign(k: Kind): String = when (k) { Kind.DAMP, Kind.CLOUDS -> "%"; Kind.UV -> ""; Kind.PRESSURE -> if (inches) "in" else "hPa"; Kind.SIGHT -> if (miles) "mi" else "km" }

    fun text(k: Kind, h: Hour): String = number(k, h).let { v ->
        if (v.isNaN()) "" else when (k) {
            Kind.PRESSURE -> if (inches) "%.2f in".format(Locale.US, v / 100) else "${v.roundToInt()} hPa"
            else -> "${v.roundToInt()}" + sign(k).let { if (it.isEmpty() || it == "%") it else " $it" }
        }
    }

    fun has(k: Kind, at: Long) = !number(k, r.hour(at)).isNaN()

    /** What it's like, in a few words: big on its page. */
    fun head(k: Kind, at: Long): String {
        val h = r.hour(at)
        return when (k) {
            Kind.DAMP -> if (h.dew.isNaN()) text(k, h) else damp(h).first
            Kind.UV -> if (h.sun < 0) "No sun, no UV" else when { h.uv < 2.5f -> "Low"; h.uv < 5.5f -> "Fair"; h.uv < 7.5f -> "High"; h.uv < 10.5f -> "Very high"; else -> "Extreme" }
            Kind.CLOUDS -> when { h.cloud < 0.08f -> "Not a cloud"; h.cloud < 0.34f -> "A few"; h.cloud < 0.7f -> "About half"; h.cloud < 0.93f -> "Mostly clouds"; else -> "All gray" }
            Kind.PRESSURE -> trend(at).let { t -> when { t >= 3.5f -> "Rising fast"; t >= 1.2f -> "Rising"; t <= -3.5f -> "Falling fast"; t <= -1.2f -> "Falling"; else -> "Steady" } }
            Kind.SIGHT -> when { h.sight >= 24_000 -> "Clear to the horizon"; h.sight >= 10_000 -> "You can see far"; h.sight >= 5_000 -> "A little hazy"; h.sight >= 1_500 -> "Hazy"; else -> "Fog" }
        }
    }

    /**
     * The same air once it's in a room. It's as warm as [temp] there, and how much of the water that it
     * could hold it really has is [inside], and [outside] where it comes from. Out there it can hold
     * [holds] times as much of it as in the room.
     */
    class Room(val temp: Float, val outside: Float, val inside: Float, val holds: Float)

    /** Heated up to 21°, or cooled down to 25°. In between nobody does either. */
    fun room(temp: Float, humid: Float): Room {
        val t = if (temp < 21f) 21f else if (temp > 25f) 25f else temp
        val k = most(temp) / most(t)
        return Room(t, humid / 100f, humid / 100f * k, k)
    }

    /** The most water that a cubic meter of air can hold, in grams. */
    private fun most(t: Float) = 1324.5f * kotlin.math.exp(17.62f * t / (243.12f + t)) / (273.15f + t)

    /** In the warmth it's about how much water there is in the air, and in the cold about what's left of it once it's warm. */
    private fun damp(h: Hour): Pair<String, String> {
        val inside = room(h.temp, h.humid.toFloat()).inside
        return when {
            h.dew >= 21 -> "Sticky" to "Sticky, even in the shade."
            h.dew >= 16 -> "A little sticky" to "A little sticky."
            h.humid >= 90 -> "As damp as it gets" to if (h.temp < 10) "Damp, so it feels raw." else "Nothing dries out there."
            h.humid >= 75 -> "Damp" to if (h.temp < 10) "Damp, so it feels raw." else "A little damp."
            inside < 0.25f -> "Dry air" to "Dry air. Your lips will notice."
            inside < 0.40f -> "On the dry side" to "On the dry side."
            else -> "Comfortable" to "Feels just right."
        }
    }

    /** What the page with the two glasses says about them. */
    fun dampMore(h: Hour): String {
        val q = room(h.temp, h.humid.toFloat())
        val t = u.degrees(q.temp)
        return when {
            h.temp < 17f -> "Cold air can’t hold much water. Warmed up to $t inside, it’s only ${percent(q.inside)} full. " + if (q.inside < 0.25f) "That dries out skin and lips." else if (q.inside < 0.40f) "That’s a little dry." else "That’s just right."
            h.temp > 26f -> "Warm air holds a lot of water. Cooled down to $t inside, " + if (q.inside >= 1f) "it can’t hold all of that any more, so the AC drips." else "it’s ${percent(q.inside)} full." + if (h.dew >= 16) " Sweat hardly dries in that." else if (q.inside in 0.4f..0.6f) " That’s just right." else if (q.inside < 0.4f) " That’s dry." else ""
            h.dew >= 16 -> "Sweat doesn’t dry in air like this, so it feels warmer than it is."
            h.humid >= 75 -> "Laundry takes all day out there."
            q.inside < 0.40f -> "There’s room for a lot more water in this air, so laundry dries fast."
            else -> "Not too dry and not too damp. Laundry dries well, too."
        }
    }

    /** How the pressure changes in three hours. */
    private fun trend(at: Long): Float {
        val i = r.index(at)
        val a = r.hours.getOrNull(i - 1)?.pressure ?: Float.NaN
        val b = r.hours.getOrNull(i + 2)?.pressure ?: Float.NaN
        return if (a.isNaN() || b.isNaN()) 0f else b - a
    }

    /** One sentence, for a tile. */
    fun note(k: Kind, at: Long): String {
        val h = r.hour(at)
        return when (k) {
            Kind.DAMP -> if (h.dew.isNaN()) "" else damp(h).second
            Kind.UV -> top(k, at).let { (t, v) -> if (v < 0.5f) "Nothing to burn you today." else if (h.sun < 0) "Up to ${v.roundToInt()} ${w.near(t, at)}." else when { h.uv < 2.5f -> if (v < 2.5f) "You won’t need sunscreen." else if (t < at) "Done for today." else "Up to ${v.roundToInt()} ${w.near(t, at)}."; h.uv < 5.5f -> "Sunscreen, if you’re out for long."; h.uv < 7.5f -> "Hat and sunscreen."; else -> "Stay in the shade." } }
            Kind.CLOUDS -> layers(h)?.let { (low, middle, high) -> when {
                h.cloud < 0.08f -> "Not one to see."
                low > 0.7f && middle > 0.7f && high > 0.7f -> "All the way up."
                low >= middle && low >= high -> "Mostly low ones."
                high > low && high > middle -> "High and thin."
                else -> "Halfway up."
            } } ?: head(k, at) + "."
            Kind.PRESSURE -> trend(at).let { t -> when { t >= 3.5f -> "Rising fast. It clears up."; t >= 1.2f -> "Rising. It gets calmer."; t <= -3.5f -> "Falling fast. It gets rough."; t <= -1.2f -> "Falling. It’s about to turn."; else -> "Steady, so not much changes." } }
            Kind.SIGHT -> when { h.sight >= 24_000 -> "Clear to the horizon."; h.sight >= 10_000 -> "You can see far."; h.sight >= 5_000 -> "A little hazy."; h.sight >= 1_500 -> "Hazy."; else -> "Slow down if you’re driving." }
        }
    }

    /** What its page says under the big words. */
    fun more(k: Kind, at: Long): String {
        val h = r.hour(at)
        return when (k) {
            Kind.DAMP -> if (h.dew.isNaN()) "" else dampMore(h)
            Kind.UV -> top(k, at).let { (t, v) -> if (v < 0.5f) "The sun’s too low to do anything." else (if (t < at - 1800) "The most was ${v.roundToInt()}, ${w.near(t, at)}. " else "The most is ${v.roundToInt()}, ${w.near(t, at)}. ") + when { v < 2.5f -> "That’s nothing to worry about."; else -> "Fair skin burns in about ${(burns(v) / 5).roundToInt().coerceAtLeast(1) * 5} minutes at that." } }
            Kind.CLOUDS -> layers(h)?.let { (low, middle, high) -> if (h.cloud < 0.03f) "Nothing but sky, all the way up." else "Low ones cover ${percent(low)}, the ones in the middle ${percent(middle)}, and high ones ${percent(high)}." } ?: "They cover ${percent(h.cloud)} of the sky."
            Kind.PRESSURE -> trend(at).let { t -> "At sea level. " + when { t >= 1.2f -> "When it rises, clouds break up and the wind dies down."; t <= -1.2f -> "When it falls, clouds and wind are on their way."; else -> "While it stays the same, so does the weather." } }
            Kind.SIGHT -> "That’s how far away you can still make out a hill or a building. " + if (h.fog) "In fog it’s hardly the end of the street." else if (h.humid > 88) "The damp air takes some of it." else ""
        }.trim()
    }

    private fun percent(v: Float) = "${(v * 100).roundToInt()}%"

    /** Clouds near the ground, in the middle and high up. */
    fun layers(h: Hour): Triple<Float, Float, Float>? = if (h.low.isNaN() || h.middle.isNaN() || h.high.isNaN()) null else Triple(h.low, h.middle, h.high)

    /** When it's the highest within a day from then, and how high. */
    private fun top(k: Kind, at: Long): Pair<Long, Float> {
        val i = r.index(at)
        // By day it's about this day, and at night about the next.
        val until = if (r.hours[i].sun > 0) (i until min(r.hours.size, i + 14)).takeWhile { r.hours[it].sun > 0 }.lastOrNull() ?: i else min(r.hours.size - 1, i + 22)
        val from = if (r.hours[i].sun > 0) (i downTo max(0, i - 14)).takeWhile { r.hours[it].sun > 0 }.lastOrNull() ?: i else i
        val best = (from..until).maxBy { number(k, r.hours[it]).let { v -> if (v.isNaN()) -1f else v } }
        return r.hours[best].at to number(k, r.hours[best])
    }

    /** What's lowest and highest between two times. */
    fun span(k: Kind, from: Long, until: Long): Pair<Hour, Hour>? {
        val all = r.hours.subList(r.index(from), min(r.hours.size, r.index(until) + 1)).filter { !number(k, it).isNaN() }
        return if (all.isEmpty()) null else all.minBy { number(k, it) } to all.maxBy { number(k, it) }
    }

    // How warm it feels, and how warm it was.

    fun feels(h: Hour): String {
        val d = u.apart(h.feels, h.temp)
        return when {
            d == 0 -> "Just what it says."
            h.feels < h.temp && h.wind >= 3.4f -> "The wind takes $d° off."
            h.feels < h.temp -> "$d° colder than it is."
            h.humid >= 60 && h.temp >= 22 -> "The damp air adds $d°."
            h.sun > 8 -> "The sun adds $d°."
            else -> "$d° warmer than it is."
        }
    }

    /** What to put on for the next hours. */
    fun wear(at: Long, most: Int = 4): List<Put> = Dress.of(r, at, most)

    /** When it's needed, if that isn't right away. */
    fun once(p: Put, at: Long): String? = p.from?.let { "from ${w.clock(it, at)}" }

    /** What makes it feel warmer or colder than it is, in the degrees that are shown. Together they're exactly the difference. */
    class Pull(val wind: Int, val air: Int, val sun: Int)

    /**
     * That's Robert Steadman's formula, which the forecasts go by too: wind
     * takes warmth away, the sun adds some, and water in the air adds some as
     * well, or takes it if there's little. At 12 hectopascals of it that's even.
     */
    fun pull(h: Hour): Pull {
        val k = if (u.heat == Heat.C) 1f else 1.8f
        val all = (u.whole(h.feels) - u.whole(h.temp)).toFloat()
        val water = h.humid / 100f * 6.105f * kotlin.math.exp(17.27f * h.temp / (237.7f + h.temp))
        var wind = -0.7f * 0.75f * h.wind * k
        var air = (0.348f * water - 4.25f) * k
        var sun = if (h.sun > 0) max(0f, all - wind - air) else 0f
        // What the forecast's own numbers make of it isn't quite that, so the two share what's left.
        val left = all - wind - air - sun
        val both = -wind + kotlin.math.abs(air)
        if (both > 0.01f) { val q = left * -wind / both; wind += q; air += left - q } else air += left
        if (wind > 0f) { air += wind; wind = 0f }
        // Whole numbers that still add up: the ones that lose the most by it get it back.
        val parts = floatArrayOf(wind, air, sun)
        val whole = IntArray(3) { kotlin.math.floor(parts[it]).toInt() }
        var more = all.roundToInt() - whole.sum()
        for (i in listOf(0, 1, 2).sortedByDescending { parts[it] - whole[it] }) if (more > 0) { whole[i]++; more-- }
        return Pull(whole[0], whole[1], whole[2])
    }

    /** Why it feels like that, and when it's at its worst. */
    fun feelsMore(at: Long): String {
        val h = r.hour(at)
        val i = r.index(at)
        val next = r.hours.subList(min(i + 1, r.hours.size - 1), min(r.hours.size, i + 16))
        val worst = if (h.temp < 20f) next.minBy { it.feels }.takeIf { u.whole(it.feels) <= u.whole(h.feels) - 2 }?.let { "It feels coldest ${w.near(it.at, at)}, like ${u.degrees(it.feels)}." }
            else next.maxBy { it.feels }.takeIf { u.whole(it.feels) >= u.whole(h.feels) + 2 }?.let { "It feels hottest ${w.near(it.at, at)}, like ${u.degrees(it.feels)}." }
        return listOfNotNull(feels(h), worst).joinToString(" ")
    }

    private fun before(at: Long): Hour? = r.index(at).let { i -> r.hours.getOrNull(i - 24) }

    /** Against the same minute of the day before: "3° colder", and what it was. */
    fun past(at: Long): Pair<String, String>? {
        val (b, a) = pastOf(at) ?: return null
        val d = u.apart(a, b)
        val then = at - 86400
        val day = w.which(then)
        val clock = if (r.local(at).minute != 0) "at this time" else "at ${w.label(then)}"
        val on = if (day.endsWith("night")) "$day $clock" else "$clock ${if (day == "today" || day == "yesterday") day else "on $day"}"
        return (if (d == 0) "The same" else "$d° ${if (a < b) "colder" else "warmer"}") to "${on.replaceFirstChar { it.uppercase() }}:\u00A0${u.degrees(b)}."
    }

    /** What a comparison with the day before is called, as whoever reads it now would say. */
    fun than(at: Long): String = "Than ${w.which(at - 86400)}"

    /** What a day was like, from midnight to midnight: how warm it got and how cold, what came down, how hard it blew, and how much fine dust there was. */
    class Whole(val high: Float, val low: Float, val rain: Float, val gust: Float, val dust: Float)

    private fun whole(day: java.time.LocalDate): Whole? {
        val a = day.atStartOfDay(r.zone).toEpochSecond()
        val b = day.plusDays(1).atStartOfDay(r.zone).toEpochSecond()
        if (a < r.hours.first().at || b - 3600 > r.hours.last().at) return null
        val all = r.hours.subList(r.index(a), r.index(b - 1) + 1)
        val dust = all.mapNotNull { h -> r.air?.let { x -> x.at(h.at)?.let { x.pm25[it] } }?.takeIf { !it.isNaN() } }
        return Whole(all.maxOf { it.temp }, all.minOf { it.temp }, all.filter { it.sure >= 0.3f }.sumOf { it.rain.toDouble() }.toFloat(), all.maxOf { it.gust }, if (dust.size < 12) Float.NaN else dust.average().toFloat())
    }

    /** The day that an hour belongs to, and the one before it. The hours after midnight are still a part of the evening, unless that was before anybody asked. */
    fun two(at: Long, now: Long): Pair<Whole, Whole>? {
        val t = r.local(at)
        val day = t.toLocalDate().let { if (t.hour < 5 && it != r.local(now).toLocalDate()) it.minusDays(1) else it }
        return (whole(day) ?: return null) to (whole(day.minusDays(1)) ?: return null)
    }

    /** What has to be different about the clothes, compared with the same hour the day before. */
    fun like(at: Long): String? {
        if (before(at) == null) return null
        val a = Dress.of(r, at, 20).map { it.what }
        val b = Dress.of(r, at - 86400, 20).map { it.what }
        val then = w.which(at - 86400)
        val on = if (then in setOf("today", "yesterday", "tonight", "last night")) then else "on $then"
        val x = a.first()
        val y = b.first()
        if (x != y) return "${on.replaceFirstChar { it.uppercase() }} ${if (x.ordinal > y.ordinal) "you needed ${y.one}. Now ${x.one} will do." else "${y.one} was enough. Now it’s ${x.one}."}"
        val more = (a - b.toSet()).filter { it in Extras }.map { it.one }
        val less = (b - a.toSet()).filter { it in Extras }.map { it.the }
        fun list(all: List<String>) = if (all.size < 2) all.joinToString() else all.dropLast(1).joinToString() + " and " + all.last()
        return "Dress like $on" + (if (more.isEmpty()) "" else ", plus ${list(more)}") + (if (less.isEmpty()) "" else "${if (more.isEmpty()) ", " else ", and "}without ${list(less)}") + "."
    }

    /** How warm it was the day before, and how warm it is. */
    fun pastOf(at: Long): Pair<Float, Float>? = if (before(at) == null) null else r.temp(at - 86400) to r.temp(at)

    // The sun and the moon.

    private fun long(s: Long): String = "${s / 3600} h ${(s % 3600) / 60} min"

    fun sun(at: Long): Pair<String, String> {
        val d = r.day(at)
        val rise = d.sunrise
        val set = d.sunset
        if (rise == null || set == null) return (if (r.hour(d.date.atTime(12, 0).atZone(r.zone).toEpochSecond()).sun > 0) "Up all day" else "Down all day") to "It’s like that this far north or south."
        val next = r.days.getOrNull(r.days.indexOf(d) + 1)?.sunrise
        val head = if (at < rise) "Rises at ${w.minute(rise)}" else if (at < set) "Sets at ${w.minute(set)}" else if (next != null) "Rises at ${w.minute(next)}" else "It’s down"
        return head to "${long(set - rise)} of light, ${change(d)}."
    }

    /** How much longer this day is than the one before. */
    fun change(d: Day): String {
        val a = d.date.atStartOfDay(r.zone).toEpochSecond()
        val p = r.place
        val up = Sun.edge(a - 86400, a, p.lat, p.lon, true)
        val down = Sun.edge(a - 86400, a, p.lat, p.lon, false)
        if (up == null || down == null || d.sunrise == null || d.sunset == null) return "and it’s changing fast"
        val m = ((d.sunset - d.sunrise) - (down - up)) / 60f
        val n = abs(m).roundToInt()
        val day = if (w.days(d.date.atTime(12, 0).atZone(r.zone).toEpochSecond()) == 0L) "yesterday" else "the day before"
        return if (n == 0) "same as $day" else "$n min ${if (m > 0) "more" else "less"} than $day"
    }

    /** First and last light, and when it's the highest. */
    fun light(d: Day): Triple<Long?, Long?, Long?> {
        val a = d.date.atStartOfDay(r.zone).toEpochSecond()
        val b = d.date.plusDays(1).atStartOfDay(r.zone).toEpochSecond()
        val p = r.place
        fun cross(up: Boolean): Long? = (a until b step 300).firstOrNull { t -> val x = Sun.height(t, p.lat, p.lon) + 6; val y = Sun.height(t + 300, p.lat, p.lon) + 6; if (up) x < 0 && y >= 0 else x >= 0 && y < 0 }
        return Triple(cross(true), (a until b step 60).maxByOrNull { Sun.height(it, p.lat, p.lon) }, cross(false))
    }

    fun long(d: Day): String = if (d.sunrise != null && d.sunset != null) long(d.sunset - d.sunrise) else ""

    fun moon(at: Long): Pair<String, String> {
        val p = r.place
        val up = Moon.height(at, p.lat, p.lon) > 0.125
        val turn = Moon.edge(at, p.lat, p.lon, !up)
        val full = Moon.next(at, 180.0)
        val days = ((full - at) / 86400f).roundToInt()
        val ahead = Moon.ahead(at)
        val then = when { ahead in 173.0..187.0 -> ""; days <= 1 -> " Full tomorrow."; else -> " Full in $days days." }
        return Moon.name(ahead) to (turn?.let { "${if (up) "Sets" else "Rises"} at ${w.time(it)}." } ?: if (up) "Up all night." else "It doesn’t come up.") + then
    }

    // What's in the air.

    /** Whatever there's the most of, by how much that bothers people. Only while there's something in the air at all. */
    fun pollen(at: Long): List<Triple<String, Float, Int>> {
        val a = r.air ?: return emptyList()
        val i = a.at(at) ?: return emptyList()
        return a.pollen.mapNotNull { (name, all) ->
            val v = all.getOrNull(i) ?: Float.NaN
            if (v.isNaN()) null else Triple(name, v, (if (name in setOf("Alder", "Birch", "Olive")) floatArrayOf(10f, 100f, 1000f) else floatArrayOf(5f, 25f, 100f)).count { v > it })
        }.sortedWith(compareByDescending<Triple<String, Float, Int>> { it.third }.thenByDescending { it.second })
    }

    fun pollenWord(level: Int) = arrayOf("Low", "Fair", "High", "Very high")[level]

    // What lies on the ground.

    /** How high the snow lies, or null without any. */
    fun lying(h: Hour): String? = if (h.lying.isNaN() || h.lying < LEAST) null else if (inches) "${max(1, (h.lying * 39.37f).roundToInt())} in" else "${max(1, (h.lying * 100).roundToInt())} cm"

    /** The same as a number. */
    fun lies(h: Hour): Float = if (h.lying.isNaN() || h.lying < LEAST) 0f else max(1f, h.lying * if (inches) 39.37f else 100f)
    val lieSign: String get() = if (inches) "in" else "cm"

    /** What becomes of it, short, and in a sentence. */
    fun snow(at: Long): Pair<String, String> {
        val i = r.index(at)
        val next = r.hours.subList(i, r.hours.size).filter { !it.lying.isNaN() }
        if (next.isEmpty()) return "Nobody knows" to ""
        val now = lies(next.first())
        val most = next.take(SOON).maxBy { lies(it) }
        val more = (lies(most) - now).roundToInt()
        fun on(t: Long) = w.sometime(t).let { if (it[0].isUpperCase()) "on $it" else it }
        fun by(t: Long) = "by ${w.sometime(t).removePrefix("this ").let { if (it == "tonight") "midnight" else it }}"
        val gone = next.firstOrNull { lies(it) == 0f }
        // The last of it after the most of it, or as soon as it's gone for the first time if that comes before.
        val last = next.drop(next.indexOf(most)).firstOrNull { lies(it) == 0f }
        val high = "${lies(most).roundToInt()} $lieSign"
        return when {
            now == 0f -> if (more < 1) "All gone" to "And nothing new comes down for days." else "Not for long" to "There will be $high again ${by(most.at)}."
            gone != null && more >= 1 && gone.at < most.at -> "Gone ${by(gone.at)}" to "But there’s new snow on the way, $high ${by(most.at)}."
            more >= 1 -> "$more $lieSign more to come" to "It’s at its highest ${on(most.at)}. After that ${if (last != null) "it’s all gone ${by(last.at)}" else "it stays for as long as anybody can see"}."
            gone != null -> "Gone ${by(gone.at)}" to "There’s nothing new coming down until then."
            else -> "Here to stay" to "It lies there for as long as anybody can see."
        }
    }

    /** What comes down in the next day, and what did in the last one. */
    fun falls(at: Long): Pair<String, String> {
        val i = r.index(at)
        fun sum(a: Int, b: Int) = r.hours.subList(a.coerceIn(0, r.hours.size), b.coerceIn(0, r.hours.size)).filter { it.sure >= 0.3f }.sumOf { it.rain.toDouble() }.toFloat()
        fun say(v: Float) = if (v < 0.1f) "Nothing" else u.depth(v)
        return say(sum(i - 24, i)) to say(sum(i, i + 24))
    }
}
