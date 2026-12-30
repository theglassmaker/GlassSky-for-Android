package com.glasssky.app.data

import com.glasssky.app.sky.Scene
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** How clean the air is: 0 is good and 3 very bad. */
class Dust(val ug: Float, val country: String) {
    /** Where one step ends and the next begins, as each country's own scale has it. It's the one from home, so that two places can be compared. */
    val steps: FloatArray = when (country) { "US" -> floatArrayOf(9f, 35.4f, 55.4f); else -> floatArrayOf(15f, 35f, 75f) }
    val level = steps.count { ug > it }

    /** Where on a bar with four parts, from 0 to 4. */
    val along: Float get() {
        val a = if (level == 0) 0f else steps[level - 1]
        val b = if (level == 3) steps[2] * 2.2f else steps[level]
        return level + ((ug - a) / (b - a)).coerceIn(0f, 0.98f)
    }
    val word: String get() = arrayOf("good", "fair", "bad", "very bad")[level]
}

/** Everything the window says about an hour. */
class Moment(
    val at: Long,
    val hour: Hour,
    val label: String,
    val glyph: Glyph,
    val scene: Scene,
    val temp: String,
    val line: String,
    val sub: String,
    val agree: String,
    val yes: Int,
    val of: Int,
    val rain: String,
    val bars: FloatArray,
    val wind: String,
    val dust: Dust?,
    /** How likely it is that something comes down in that hour, in percent. */
    val chance: Int = 0,
    /** Whether that's snow, or would be. */
    val snow: Boolean = false
)

/** A sentence, and the hours it's about. */
class Line(val text: String, val from: Long, val until: Long)

/**
 * Says what the numbers mean, the way somebody would who's looked out of the
 * window for you. Everything in here is worked out, not written by a model, so
 * it's there on every phone and in every alert.
 */
class Words(private val r: Report, private val u: Units, private val now: Long) {
    private fun local(at: Long) = r.local(at)

    /** "9", "noon" or "midnight". On the other side of those two it's "9 PM", because at 3 in the morning nobody would know which 3 is meant, and further away it's "tomorrow morning". */
    fun clock(at: Long, from: Long): String {
        val t = local(at)
        if (at - from > 12 * 3600 + 1800) return sometime(at)
        if (u.clock24) return "%d:00".format(t.hour)
        return when (t.hour) { 0 -> "midnight"; 12 -> "noon"; else -> "${t.hour % 12}" + if (abs(at - from) < 12 * 3600 && t.hour < 12 == local(from).hour < 12) "" else if (t.hour < 12) " AM" else " PM" }
    }

    /** "8 PM", for a stop on the bar. */
    fun label(at: Long): String = local(at).hour.let { h -> if (u.clock24) "%d:00".format(h) else "${if (h % 12 == 0) 12 else h % 12} ${if (h < 12) "AM" else "PM"}" }

    /** "7:46". */
    fun minute(at: Long): String = local(at).let { t -> "%d:%02d".format(if (u.clock24) t.hour else if (t.hour % 12 == 0) 12 else t.hour % 12, t.minute) }

    /** "7:46 PM", for a clock. */
    fun time(at: Long): String = minute(at) + if (u.clock24) "" else if (local(at).hour < 12) " AM" else " PM"

    private fun part(h: Int) = when (h) { in 5..11 -> "morning"; in 12..16 -> "afternoon"; in 17..20 -> "evening"; else -> "night" }

    /** How many days from today it is. The hours after midnight belong to the night that began the evening before. */
    fun days(at: Long): Long = local(at).let { t -> (if (t.hour < 5) t.toLocalDate().minusDays(1) else t.toLocalDate()).toEpochDay() } - local(now).toLocalDate().toEpochDay()

    /** "yesterday", "last night", "today", "Thursday": which day a moment belongs to, as whoever reads it now would say. */
    fun which(at: Long, short: Boolean = false): String {
        val t = local(at)
        val late = t.hour < 5
        // Somebody who's still up at 1 calls that tonight, whatever the date says.
        val n = days(at) + if (local(now).hour < 5 && late) 1 else 0
        val name = t.toLocalDate().minusDays(if (late) 1 else 0).dayOfWeek.getDisplayName(if (short) TextStyle.SHORT else TextStyle.FULL, Locale.US)
        return when (n) { -1L -> if (late) "last night" else "yesterday"; 0L -> if (late) "tonight" else "today"; else -> if (late) "$name night" else name }
    }

    /** "this evening", "tomorrow morning", "Thursday": as whoever reads it now would say, whatever hour the window shows. */
    fun sometime(at: Long): String {
        val t = local(at)
        val a = if (t.hour < 5) t.toLocalDate().minusDays(1) else t.toLocalDate()
        val p = part(t.hour)
        return when (days(at)) {
            in -2L..0L -> if (p == "night") "tonight" else "this $p"
            1L -> "tomorrow $p"
            in 2L..6L -> a.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
            else -> "next " + a.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
        }
    }

    /** "around 9" as long as that's clear, or else "tomorrow night". */
    fun near(at: Long, from: Long): String = clock(at, from).let { if (at - from > 12 * 3600 + 1800) it else "around $it" }

    /** "at 9", or "tomorrow morning". */
    fun at(at: Long, from: Long): String = clock(at, from).let { if (at - from > 12 * 3600 + 1800) it else "at $it" }

    /** "by morning", "by midnight", "by 9". */
    private fun by(at: Long, from: Long): String = local(at).hour.let { h -> if (h in 3..8 && local(from).hour !in 3..8) "by morning" else "by ${clock(at, from)}" }

    private fun what(s: Spell) = if (s.storm) "Storms" else if (s.snow) "Snow" else if (s.most < 0.5f) "Light rain" else "Rain"
    private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
    private fun ahead(i: Int, n: Int) = r.hours.subList(i, min(r.hours.size, i + n))
    private fun gray(i: Int, n: Int) = ahead(i, n).map { it.cloud }.average().toFloat()
    private fun much(s: Spell, mm: Float = s.much) = if (s.snow) u.lying(mm) else u.depth(mm)
    private fun Spell.many() = cap(much(this))

    /** Nothing certain, but more than a few say something will come down in the next hours. */
    private fun maybe(at: Long): Boolean = r.said.index(at).let { x -> Mix.stretch(r.said, r.skill, x, x + 9).first }

    // The big line. [h] is that hour, or right now: at ten to six the sun can be gone that was still up at half past five.
    private fun head(i: Int, at: Long, h: Hour): String {
        r.spell(at)?.let { s ->
            val left = ((s.until - at) / 3600).toInt()
            return when {
                !h.wet -> "A short break"
                left <= 1 && s.hours > 2 -> if (s.snow) "Almost done" else "Easing off"
                left >= 12 -> what(s) + if (local(at).hour < 17) " all day" else if (left < 18) " all night" else " into tomorrow"
                else -> "${what(s)} until ${clock(s.until, at)}"
            }
        }
        r.next(at, 11)?.let { s ->
            return if (s.from - at < 1800) "${what(s)} any minute" else if (s.from - at <= 3600) "${what(s)} in an hour" else "${what(s)} from ${clock(s.from, at)}"
        }
        if (h.fog) return (i until min(i + 14, r.hours.size)).firstOrNull { !r.hours[it].fog }?.let { "Fog until ${clock(r.hours[it].at, at)}" } ?: "Foggy"
        if (r.hours.getOrNull(i + 1)?.fog == true || r.hours.getOrNull(i + 2)?.fog == true) return "Fog coming in"
        if (maybe(at)) return if (h.temp < 1f) "Maybe some snow" else "Maybe a shower"
        if (h.gust >= 17f) return "A real storm wind"
        // So much of it that the sun's only a pale coin.
        if (h.sun > 7 && dust(r, h.at) >= 1f) return if (u.air == "Air") "Bad air" else "Dusty air"
        val now3 = gray(i, 3)
        if (h.night) return when {
            h.gust >= 13f -> "A windy night"
            h.temp <= -0.5f && (1..6).none { r.hours.getOrNull(i - it)?.let { x -> x.temp <= -0.5f } ?: true } -> if (u.heat == Heat.C) "Below zero" else "Below freezing"
            now3 < 0.34f -> if (local(at).hour in 17..23) "Clear tonight" else "Clear and quiet"
            now3 < 0.66f -> "Some clouds tonight".takeIf { local(at).hour in 17..23 } ?: "A few clouds"
            else -> "A cloudy night"
        }
        if (h.gust >= 14f) return "Really windy"
        r.day(at).let { d ->
            if (d.sunset != null && d.sunset - at in 0..5400 && now3 < GRAY) return "Sunset at ${minute(d.sunset)}"
            if (d.sunrise != null && d.sunrise - at in 0..3600 && now3 < GRAY) return "Sunrise at ${minute(d.sunrise)}"
            if (h.sun < -0.8 && !h.rising && now3 < GRAY) return "The sun just set"
        }
        if (h.feels >= 33f) return "Hot out"
        val lit = r.hours.subList(i, min(r.hours.size, i + 14)).takeWhile { it.sun > 0 }
        val rest = if (lit.isEmpty()) now3 else lit.map { it.cloud }.average().toFloat()
        val later = lit.drop(3).let { if (it.size < 2) null else it.map { x -> x.cloud }.average().toFloat() }
        return when {
            now3 < 0.34f -> if (rest < 0.36f) { if (local(at).hour < 13) "Sunny all day" else "Sunny" } else "Sun, then clouds"
            now3 < GRAY -> if (later != null && later < 0.3f) "Clearing up" else "Sun and clouds"
            later != null && later < 0.42f -> "Clouds, then sun"
            else -> if (local(at).hour < 13 && rest > 0.75f) "Gray all day" else "Cloudy"
        }
    }

    // What's next, and what to do about it.
    private fun tail(i: Int, at: Long): String {
        val h = r.hours[i]
        val s = r.spell(at)
        val n = r.next(at)
        // Up to the evening it's about how warm it gets, and from then on about how cold.
        val clock = local(at).hour
        val high = ahead(i, if (clock < 14) 21 - clock else 1).maxBy { it.temp }
        val low = ahead(i, if (clock >= 14) 33 - clock else 1).minBy { it.temp }
        val drop = h.temp - low.temp
        val rise = high.temp - h.temp
        val first = when {
            s != null && !h.wet -> (i until r.hours.size).first { r.hours[it].wet }.let { "More ${if (s.snow) "snow" else "rain"} from ${clock(r.hours[it].at, at)}, until ${clock(s.until, at)}." }
            s != null -> {
                val e = r.index(s.until)
                val then = r.next(s.until - 1, 7)
                val sky = gray(e, 5)
                val cold = r.hours.getOrNull(e + 6)?.let { h.temp - it.temp } ?: 0f
                when {
                    then != null && then.from > s.until -> "There’s a break, then more from ${clock(then.from, s.until)}."
                    sky < 0.45f -> if (cold >= 4f) "It clears up after that and gets cold fast." else "It clears up after that."
                    cold >= 4f -> "It gets colder once it’s through."
                    else -> "It stays gray after that."
                }
            }
            n != null && n.from - at <= 11 * 3600 -> (if (n.hours > 13) "It goes on for most of the ${if (local(n.from).hour in 5..14) "day" else "night"}" else "It lasts until ${clock(n.until, n.from)}") + ", ${if (n.snow && n.much < 0.95f) "" else "about "}${much(n)}."
            h.fog -> if (r.hours.getOrNull(i + 1)?.fog == true) "You can’t see far. Leave a little earlier if you’re driving." else "It’s about to lift."
            maybe(at) -> "Most of them say something comes down, but not when."
            drop >= 4f -> "Down to ${u.degrees(low.temp)} ${by(low.at, at)}."
            rise >= 2.5f -> "Warmest ${near(high.at, at)}, at ${u.degrees(high.temp)}."
            else -> r.next(at, 240)?.let { "Dry until ${sometime(it.from)}." } ?: "No rain in sight."
        }
        return "$first ${advice(i, at)}".trim()
    }

    /** One thing to do about it. */
    private fun advice(i: Int, at: Long): String {
        val h = r.hours[i]
        val next = ahead(i, 8)
        val s = r.spell(at) ?: r.next(at, 9)
        val cold = next.minOf { it.feels }
        val warm = next.maxOf { it.feels }
        val ice = s != null && !s.snow && r.hours.subList(r.index(s.until - 1), min(r.hours.size, r.index(s.until - 1) + 11)).any { it.temp < -0.5f }
        return when {
            s?.storm == true -> "Stay in for that if you can."
            dust(r, at) >= 1f -> "Windows shut, mask on, and no running outside."
            s?.snow == true -> if (s.much >= 3f) "Boots, and more time for everything." else "Shoes with some grip."
            ice -> "Whatever’s wet turns to ice."
            s != null && next.maxOf { it.gust } >= 13f -> "A hood beats an umbrella in this wind."
            s != null && s.most >= 2f -> "Take the big umbrella."
            s != null -> "A small umbrella will do."
            // Nobody gets dressed at three in the morning.
            local(at).hour < 5 -> ""
            dust(at)?.let { it.level >= 2 } == true -> "Wear a mask if you’re out for long."
            cold <= -12f -> "Hat, gloves and the longest coat you have."
            cold <= -4f -> "Gloves and a warm coat."
            warm >= 35f -> "Too hot for much around noon. Drink a lot."
            next.any { it.uv >= 6f } -> "Sunscreen, if you’re out for long."
            cold <= 4f -> "Wear a warm coat."
            warm >= 28f -> "Light clothes and some shade."
            next.maxOf { it.temp } - next.minOf { it.temp } >= 9f && h.temp > next.last().temp -> "Bring a layer for later."
            cold <= 11f -> "A jacket’s enough."
            else -> ""
        }
    }

    private fun agree(i: Int, at: Long): Triple<String, Int, Int> {
        val h = r.hours[i]
        val x = r.said.index(h.at)
        if (h.fog) {
            var yes = 0
            var of = 0
            for (m in r.said.models.indices) {
                val c = (x until min(x + 3, r.said.hours)).map { r.said.code[m][it] }.filter { !it.isNaN() }
                if (c.isEmpty()) continue
                of++
                if (c.any { it == 45f || it == 48f }) yes++
            }
            if (yes > 0) return Triple("$yes of $of forecasts say fog", yes, of)
        }
        // They're asked about what the big line says: this rain, the next rain, or none.
        val now = r.spell(at)
        val next = r.next(at, 11)
        val perhaps = now == null && next == null && maybe(at)
        val wet = now != null || next != null || perhaps
        val (a, b) = when {
            now != null -> x to x + 3
            next != null -> r.said.index(next.from).let { it to it + next.hours.coerceIn(2, 6) }
            perhaps -> x to x + 9
            else -> x to x + 6
        }
        // A few drops in six hours are still a dry day.
        val (rain, of) = Mix.votes(r.said, a, b, if (wet) 0.1f else 0.25f)
        val yes = if (wet) rain else of - rain
        val snow = now?.snow ?: next?.snow ?: (h.temp < 1f)
        val text = when {
            of == 0 -> ""
            yes == of -> if (of == 1) "One forecast" else "All $of forecasts agree"
            // It's what the weather station says, then, and that has the last word.
            yes == 0 -> if (now != null) "No forecast saw this coming" else if (wet) "Only a chance of ${if (snow) "snow" else "rain"}" else "Maybe a few drops"
            !perhaps && yes * 3 >= of * 2 -> "$yes of $of forecasts agree"
            wet -> "$yes of $of forecasts say ${if (snow) "snow" else "rain"}"
            else -> "$yes of $of forecasts say dry"
        }
        return Triple(text, yes, of)
    }

    private fun rain(i: Int, at: Long): String {
        r.spell(at)?.let { s ->
            if (s.until - at <= 3600) return "Almost done"
            val left = r.hours.subList(i, r.index(s.until - 1) + 1).sumOf { it.rain.toDouble() }.toFloat()
            return if (s.until - at > 12 * 3600) "${much(s, left)} more" else "${much(s, left)} by ${clock(s.until, at)}"
        }
        r.next(at, 12)?.let { return "${it.many()} from ${clock(it.from, at)}" }
        if (maybe(at)) return "Maybe a little"
        val n = r.next(at, 240) ?: return "None in sight"
        val t = local(n.from)
        val today = local(at).toLocalDate()
        return when {
            t.toLocalDate() == today -> "Later, ${much(n)}"
            t.hour < 5 && t.toLocalDate() == today.plusDays(1) -> (if (days(n.from) <= 0) "Tonight" else today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US) + " night") + ", ${much(n)}"
            t.toLocalDate().toEpochDay() - today.toEpochDay() > 6 -> "None this week"
            else -> "None until ${t.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)}"
        }
    }

    fun dust(at: Long): Dust? = r.air?.let { a -> a.at(at)?.let { Dust(a.pm25[it], u.grades) } }

    /** What the window says for an hour. [first] is for right now, where the station comes in. */
    fun moment(at: Long, first: Boolean): Moment {
        val i = r.index(at)
        val h = if (first) r.right(now) else r.hours[i]
        val t = if (first) now else h.at
        val (agree, yes, of) = agree(i, t)
        val bars = FloatArray(12) { k -> r.hours.getOrNull(i + k)?.let { x -> if (x.sure < 0.25f) 0f else kotlin.math.sqrt((x.rain * x.sure.coerceAtLeast(0.4f)) / 3f).coerceIn(0f, 1f) } ?: 0f }
        return Moment(
            t, h, if (first) "Now" else label(h.at), glyph(h), scene(r, i, h), u.degrees(h.temp), head(i, t, h), tail(i, t), agree, yes, of, rain(i, t), bars,
            "${u.speed(h.wind)} ${u.speed.sign}", dust(h.at), percent(h.sure), r.spell(t)?.snow ?: r.next(t, 12)?.snow ?: (h.wet && h.snow)
        )
    }

    // The pages.

    fun over(at: Long): String {
        val s = r.spell(at)
        val n = r.next(at, 30)
        return when {
            s != null && s.until - at <= 3600 -> "Almost gone"
            s != null && s.until - at >= 12 * 3600 -> "Here to stay"
            s != null -> "Gone by ${clock(s.until, at)}"
            n != null && n.from - at <= 12 * 3600 -> "From ${clock(n.from, at)} on"
            n != null -> cap(sometime(n.from))
            maybe(at) -> "Maybe a little"
            else -> {
                val night = r.hour(at).night
                when (days(at)) {
                    in -2L..0L -> if (night) "None tonight" else "None today"
                    1L -> if (night) "None tomorrow night" else "None tomorrow"
                    else -> "None on ${local(at).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}"
                }
            }
        }
    }

    /** The rain in one more short line: when it's at its heaviest, or when it comes and how much of it. */
    fun heavy(at: Long): String {
        val s = r.spell(at) ?: r.next(at, 12)
        if (s != null) {
            val then = r.next(s.until - 1, 12)
            if (s.until - at <= 3600) return if (then != null) "More from ${clock(then.from, at)}." else "Dry after that."
            val from = maxOf(r.index(at), r.index(s.from))
            val to = r.index(s.until - 1)
            val most = r.hours.subList(from, to + 1).maxBy { it.rain }
            return when {
                to - from < 2 -> "It doesn’t last long."
                most.at <= at -> "It won’t come down any harder than now."
                most.at - at > 12 * 3600 -> "Heaviest " + part(local(most.at).hour).let { if (it == "night") "at night." else "in the $it." }
                else -> "Heaviest around ${clock(most.at, at)}."
            }
        }
        if (maybe(at)) return "They don’t agree on when."
        val n = r.next(at, 240) ?: return "Nothing in the next ten days."
        return "${cap(sometime(n.from))} brings ${much(n)}."
    }

    fun from(h: Hour): String = if (h.wind < 0.8f) "Hardly any wind" else arrayOf("North", "Northeast", "East", "Southeast", "South", "Southwest", "West", "Northwest")[((h.dir + 22.5) / 45).toInt() % 8] + " wind"

    /** Where the wind comes from, in one word. */
    fun compass(h: Hour): String = if (h.wind < 0.8f) "Nowhere" else from(h).removeSuffix(" wind")

    /** The same with what gusts do to it, in one short line. */
    fun blows(h: Hour): String = if (h.wind < 0.8f) "Hardly any." else from(h).removeSuffix(" wind").let { d -> if (h.gust > h.wind * 1.35f && h.gust >= 4f) "$d, with gusts to ${u.speed(h.gust)}." else "From the ${d.lowercase()}." }

    fun gust(at: Long): String {
        val i = r.index(at)
        val h = r.hours[i]
        val force = when {
            h.wind < 1.6f -> "Smoke goes straight up."
            h.wind < 3.4f -> "Just enough to feel on your face."
            h.wind < 5.5f -> "It moves the leaves around."
            h.wind < 8f -> "Hair everywhere, and small branches move."
            h.wind < 11f -> "Whole trees sway, and umbrellas get hard to hold."
            h.wind < 17f -> "Walking into it is real work."
            else -> "Things fly around in this. Stay away from trees and signs."
        }
        val up = if (h.gust > h.wind * 1.35f && h.gust >= 5f) " Up to ${u.speed(h.gust)} when a gust comes through." else ""
        val later = r.hours.subList(min(i + 2, r.hours.size - 1), min(i + 12, r.hours.size)).maxByOrNull { it.wind }
        val calm = r.hours.subList(min(i + 2, r.hours.size - 1), min(i + 12, r.hours.size)).firstOrNull { it.wind < h.wind * 0.55f }
        val then = when {
            later != null && later.wind > max(4f, h.wind * 1.5f) -> " It picks up later, to ${u.speed(later.wind)} ${near(later.at, at)}."
            calm != null && h.wind >= 3.4f -> " It dies down ${near(calm.at, at)}."
            else -> ""
        }
        return force + up + then
    }

    fun breathe(at: Long): String {
        val d = dust(at) ?: return ""
        val later = (3..14).mapNotNull { k -> dust(at + k * 3600L)?.let { it to at + k * 3600L } }
        val turn = later.firstOrNull { it.first.level != d.level }
        val now = when (d.level) {
            0 -> if (r.hour(at).wet) "Fine to open the windows, if it weren’t for the ${if (r.hour(at).snow) "snow" else "rain"}." else "Open the windows."
            1 -> "Fine for a run. Sensitive lungs may want a mask."
            2 -> "Keep the windows shut, and wear a mask if you’re out for long."
            else -> "Windows shut, mask on, and no running outside."
        }
        val then = turn?.let { (x, t) -> if (x.level < d.level) " It gets better ${near(t, at)}." else " It gets worse ${near(t, at)}." }.orEmpty()
        return now + then
    }

    fun title(at: Long): String = when (local(at).hour) { in 5..10 -> "Today"; in 11..16 -> "Today and tonight"; in 17..23 -> "Tonight and tomorrow"; else -> "Tonight and today" }

    /** For the message in the morning: the day in a line, and what else there is to know about it. */
    fun morning(): Pair<String, String> {
        val nine = r.index(max(now, local(now).toLocalDate().atTime(9, 0).atZone(r.zone).toEpochSecond()))
        // Far up north it's still dark at nine.
        val i = (nine..nine + 4).firstOrNull { (r.hours.getOrNull(it)?.sun ?: 0.0) > 1 } ?: nine
        val h = r.hours[i]
        val s = r.next(now, 240)
        val rain = if (r.spell(now) != null || s != null && s.from - now < 16 * 3600) "" else if (s != null) "Dry until ${sometime(s.from)}. " else "No rain in sight. "
        return "${head(i, h.at, h)}, up to ${u.degrees(r.day(now).high)}" to "It’s ${u.degrees(r.temp(now))} now. $rain${advice(i, h.at)}".trim()
    }

    /** The next day and a half, in a few sentences. */
    fun story(from: Long): List<Line> {
        val out = ArrayList<Line>()
        val end = from + 32 * 3600
        val mine = r.spells.filter { it.until > from && it.from < end }.take(3)
        val i = r.index(from)
        var ice = false
        if (mine.isEmpty()) {
            val n = r.next(from, 240)
            out += Line(if (maybe(from)) "Maybe a shower, and maybe not. They don’t agree on when." else if (n == null) "No rain in sight, for ten days or so." else "No ${if (n.snow) "snow" else "rain"} until ${sometime(n.from)}.", from, from + 6 * 3600)
        }
        for ((k, s) in mine.withIndex()) {
            val w = if (s.storm) "A thunderstorm" else if (s.snow) "Snow" else "Rain"
            val stop = if (s.snow && s.hours > 3) "keeps falling until" else "stops"
            val text = when {
                s.from <= from && s.until >= end -> "$w all the way through tomorrow."
                s.from <= from && s.until - from >= 12 * 3600 && local(from).hour < 17 -> "$w all day, until ${sometime(s.until)}."
                s.from <= from -> if (stop == "stops") "$w stops ${near(s.until, from)}." else "$w $stop ${clock(s.until, from)}."
                k > 0 -> "Then ${if (s.snow) "snow" else "more"} from ${clock(s.from, from)} until ${clock(s.until, s.from)}."
                else -> "$w starts ${near(s.from, from)} and lasts until ${clock(s.until, s.from)}."
            }
            out += Line(text, max(from, s.from - 3 * 3600), s.until)
            if (!s.snow) ice = ice || r.hours.subList(r.index(s.until - 1), min(r.hours.size, r.index(s.until - 1) + 11)).any { it.temp < -0.5f }
        }
        // Of the coming night, not of what's left of the last one.
        val early = local(from).hour in 4..13
        fun night() {
            val night = (if (early) ahead(i, 26).dropWhile { local(it.at).hour < 14 } else ahead(i, 20)).filter { it.night }
            if (night.size < 3) return
            val low = night.minBy { it.temp }
            val clear = night.map { it.cloud }.average() < 0.45
            val t = when {
                !early && r.temp(from) - low.temp >= 5f -> "${if (clear) "It clears up and gets" else "It gets"} ${if (low.temp < 3f) "cold" else "cooler"} fast, down to ${u.degrees(low.temp)} ${by(low.at, from)}."
                mine.any { it.from <= night.first().at && it.until >= night.last().at } -> if (early) "Tonight it stays around ${u.degrees(low.temp)}." else "It stays around ${u.degrees(low.temp)} all night."
                clear -> if (early) "Tonight’s clear, ${u.degrees(low.temp)} at its coldest." else "A clear night, ${u.degrees(low.temp)} at its coldest."
                else -> if (early) "Clouds tonight, and no colder than ${u.degrees(low.temp)}." else "Clouds all night, and no colder than ${u.degrees(low.temp)}."
            }
            out += Line(t, night.first().at, night.last().at + 3600)
        }
        fun cold() {
            val fog = ahead(i, 26).filter { it.fog }
            if (ice && fog.isNotEmpty()) out += Line("By morning anything wet is ice, with fog on top.", fog.first().at, fog.last().at + 3600)
            else if (ice) out += Line("Whatever’s still wet by then turns to ice.", from + 3 * 3600, from + 15 * 3600)
            else if (fog.size > 1) out += Line("Fog from ${clock(fog.first().at, from)} until ${clock(fog.last().at + 3600, fog.first().at)}.", fog.first().at, fog.last().at + 3600)
        }

        // The day that comes, or what's left of this one.
        val t = local(from)
        fun day() {
            val day = if (t.hour < 14) r.day(from) else r.day(from + 24 * 3600)
            val a = max(from, day.date.atTime(8, 0).atZone(r.zone).toEpochSecond())
            val b = day.date.atTime(18, 0).atZone(r.zone).toEpochSecond()
            val lit = r.hours.filter { it.at in a until b }
            if (lit.size >= 3) {
                val sky = lit.map { it.cloud }.average()
                val half = lit.size / 2
                val begin = lit.take(half).map { it.cloud }.average()
                val rest = lit.drop(half).map { it.cloud }.average()
                val name = if (t.hour < 14) "Today" else "Tomorrow"
                val high = lit.maxBy { it.temp }
                out += Line(
                    when {
                        day.wet && mine.any { it.from < b && it.until > a } -> "$name gets up to ${u.degrees(high.temp)}."
                        begin < 0.4 && rest > 0.62 -> "$name starts out sunny and clouds over, up to ${u.degrees(high.temp)}."
                        begin > 0.62 && rest < 0.4 -> "$name starts out gray and clears up, up to ${u.degrees(high.temp)}."
                        sky < 0.34 -> "$name’s sunny, up to ${u.degrees(high.temp)} around ${clock(high.at, high.at - 1)}."
                        sky < 0.7 -> "$name’s a mix of sun and clouds, up to ${u.degrees(high.temp)}."
                        else -> "$name stays gray, up to ${u.degrees(high.temp)}."
                    }, a, b
                )
            }
        }
        // In the morning the day comes first, and in the evening the night.
        if (early) {
            day()
            night()
            cold()
        } else {
            night()
            cold()
            day()
        }
        advice(i, from).takeIf { it.isNotEmpty() }?.let { out += Line(it, from, from + 3 * 3600) }
        return out
    }

    /** All that a summary may be made of, in plain words. */
    fun facts(from: Long): String = buildString {
        val i = r.index(from)
        val t = local(from)
        append("Place: ${r.place.full}. Time now: ${t.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}, ${label(from)}.\n")
        val now = r.right(from)
        append("Right now: ${u.degrees(now.temp)}, feels like ${u.degrees(now.feels)}, ${look(now)}.\n")
        // How warm and how cold it gets, so that it doesn't have to make that out from single hours.
        val clock = t.hour
        val left = if (clock < 5) 0 else (21 - clock).coerceAtLeast(0)
        if (left > 2) ahead(i, left).let { l -> append("Rest of today: ${u.degrees(min(now.temp, l.minOf { it.temp }))} to ${u.degrees(max(now.temp, l.maxOf { it.temp }))}, warmest ${near(l.maxBy { it.temp }.at, from)}.\n") }
        val dusk = if (clock < 5) 0 else (18 - clock).coerceAtLeast(0)
        ahead(i + dusk, (if (clock < 5) 9 - clock else 33 - clock) - dusk).minByOrNull { it.temp }?.let { append("Tonight: coldest ${u.degrees(it.temp)}.\n") }
        val dawn = if (clock < 5) 5 - clock else 29 - clock
        ahead(i + dawn, 16).takeIf { it.size == 16 }?.let { l -> append("${if (clock < 5) "Today" else "Tomorrow"}: ${u.degrees(l.minOf { it.temp })} to ${u.degrees(l.maxOf { it.temp })}, warmest in the ${part(local(l.maxBy { it.temp }.at).hour)}.\n") }
        for (k in 3..30 step 3) {
            val h = r.hours.getOrNull(i + k) ?: break
            append("${sometime(h.at)} ${label(h.at)}: ${u.degrees(h.temp)}, ${look(h)}${if (h.gust > 11f) ", strong wind" else ""}.\n")
        }
        val mine = r.spells.filter { it.until > from && it.from < from + 32 * 3600 }
        if (mine.isEmpty()) append("No rain or snow until ${r.next(from, 230)?.let { sometime(it.from) } ?: "further than ten days out"}.\n")
        for (s in mine) append("${what(s)} ${if (s.from <= from) "now" else "from ${label(s.from)} ${sometime(s.from)}"} until ${label(s.until)} ${sometime(s.until)}, ${much(s)}.\n")
        dust(from)?.let { append("Air: ${it.word}.\n") }
        append("Good advice: ${advice(i, from)}")
    }

    private fun look(h: Hour) = when {
        h.wet && h.storm -> "thunderstorm"
        h.wet && h.snow -> "snow"
        h.wet -> if (h.rain < 0.5f) "light rain" else "rain"
        h.fog -> "fog"
        h.night -> if (h.cloud < 0.4f) "clear night" else "cloudy night"
        h.cloud < 0.34f -> "sunny"
        h.cloud < 0.7f -> "some clouds"
        else -> "cloudy"
    }

    fun sky(h: Hour): String = look(h)
    private companion object {
        /** From here on it's called cloudy, and the window shows it. */
        const val GRAY = 0.7f
    }

    fun percent(sure: Float): Int = ((sure * 20).roundToInt() * 5).coerceIn(0, 100)
}
