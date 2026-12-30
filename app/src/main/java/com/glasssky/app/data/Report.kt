package com.glasssky.app.data

import com.glasssky.app.sky.Course
import com.glasssky.app.sky.Lamp
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Sight
import com.glasssky.app.sky.Signal
import com.glasssky.app.sky.Sky
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/** What an hour or a day looks like, as a small picture. */
enum class Glyph { SUN, PARTLY, CLOUD, FOG, RAIN, STORM, SNOW, MOON, CLOUDY_NIGHT, DAWN }

/** An hour of the one forecast, with all there is to say about it. */
class Hour(
    val at: Long,
    val temp: Float,
    val feels: Float,
    /** Millimeters that come down in it. */
    val rain: Float,
    /** How sure that is, 0 to 1. */
    val sure: Float,
    val snow: Boolean,
    val storm: Boolean,
    val fog: Boolean,
    val cloud: Float,
    val wind: Float,
    val gust: Float,
    /** Where the wind comes from, in degrees. */
    val dir: Int,
    val humid: Int,
    val uv: Float,
    /** How high the sun is, and whether it's going up. */
    val sun: Double,
    val rising: Boolean,
    /** What it would have to cool down to for dew, the pressure at sea level, and how many meters can be seen. None of these if nobody says. */
    val dew: Float = Float.NaN,
    val pressure: Float = Float.NaN,
    val sight: Float = Float.NaN,
    /** Clouds near the ground, in the middle and high up, from 0 to 1. */
    val low: Float = Float.NaN,
    val middle: Float = Float.NaN,
    val high: Float = Float.NaN,
    /** Snow on the ground, in meters. */
    val lying: Float = Float.NaN
) {
    val wet: Boolean get() = sure >= 0.5f && rain >= 0.05f
    val night: Boolean get() = sun < -6.0
    fun with(at: Long, temp: Float, feels: Float, sun: Double, rising: Boolean) = Hour(at, temp, feels, rain, sure, snow, storm, fog, cloud, wind, gust, dir, humid, uv, sun, rising, dew, pressure, sight, low, middle, high, lying)
}

class Day(
    val date: LocalDate,
    val high: Float,
    val highAt: Long,
    val low: Float,
    val lowAt: Long,
    val glyph: Glyph,
    val wet: Boolean,
    val snow: Boolean,
    val rain: Float,
    val sure: Float,
    /** How many say it's a wet day, and out of how many. */
    val yes: Int,
    val of: Int,
    val gust: Float,
    val uv: Float,
    val sunrise: Long?,
    val sunset: Long?
)

/** A stretch of hours that something comes down in. */
class Spell(val from: Long, val until: Long, val much: Float, val most: Float, val snow: Boolean, val storm: Boolean) {
    val hours: Int get() = ((until - from) / 3600).toInt()
}

/** Everything known about a place's weather, worked out. */
class Report(
    val place: Place,
    val zone: ZoneId,
    /** When the forecasts were asked. */
    val made: Long,
    /** One after the other, without a gap. */
    val hours: List<Hour>,
    val days: List<Day>,
    val spells: List<Spell>,
    val said: Said,
    val skill: Skill,
    val record: Record?,
    /** The nearest weather station, if there's one that's near at all. */
    val station: Station?,
    /** What it read last. */
    val reading: Reading?,
    val air: Air?
) {
    private val from = hours.first().at

    /** What stands in that city. */
    val sight: Sight? = Sight.near(place.lat, place.lon)

    /** The same for a spot that's so near that it has the same weather, or that goes by another name now. */
    fun at(place: Place) = Report(place, zone, made, hours, days, spells, said, skill, record, station, reading, air)

    fun index(at: Long): Int = ((at - from) / 3600).toInt().coerceIn(0, hours.size - 1)
    fun hour(at: Long): Hour = hours[index(at)]

    /** How warm it is at a moment, between two hours. */
    fun temp(at: Long): Float {
        val i = index(at)
        val a = hours[i]
        val b = hours.getOrNull(i + 1) ?: return a.temp
        return a.temp + (b.temp - a.temp) * ((at - a.at) / 3600f).coerceIn(0f, 1f)
    }

    /** Right this minute, rather than the hour that it's in. */
    fun right(now: Long): Hour = hour(now).let { h ->
        val t = temp(now)
        h.with(now, t, h.feels + t - h.temp, Sun.height(now, place.lat, place.lon), Sun.rising(now, place.lat, place.lon))
    }

    fun local(at: Long): ZonedDateTime = Instant.ofEpochSecond(at).atZone(zone)
    fun day(at: Long): Day = local(at).toLocalDate().let { d -> days.firstOrNull { it.date == d } ?: days.minBy { abs(it.date.toEpochDay() - d.toEpochDay()) } }

    /** The spell something's in, or the next one to come within [within] hours. */
    fun spell(at: Long): Spell? = spells.firstOrNull { at >= it.from && at < it.until }
    fun next(at: Long, within: Int = 48): Spell? = spells.firstOrNull { it.from > at && it.from - at <= within * 3600L }

    companion object {
        /**
         * Puts it all together. [answer] is the forecasts' for the place, and for the station after it if
         * there is one: how far off they are there right now says how far off they are here.
         */
        fun make(place: Place, answer: String, models: List<Model>, record: Record?, extra: Extra?, air: Air?, readings: List<Reading>, station: Station?, made: Long, now: Long): Report {
            val spots = OpenMeteo.spots(answer)
            val zone = ZoneId.of(spots[0].optString("timezone").ifEmpty { extra?.zone ?: "UTC" })
            val said = OpenMeteo.said(spots[0], models)
            val skill = record?.takeIf { it.models == models }?.skill ?: Skill.none(models.size)
            val latest = readings.filter { station != null && it.station.id == station.id && now - it.at < 5400 }.maxByOrNull { it.at }

            // What the station says is different from what was said for it, and how much of that holds here.
            var off = 0f
            if (latest != null && spots.size > 1) {
                val there = OpenMeteo.said(spots[1], models)
                val i = there.index(latest.at)
                val a = Mix.hour(there, skill, i, zone)
                val b = Mix.hour(there, skill, i + 1, zone)
                if (a != null && b != null) {
                    val t = a.temp + (b.temp - a.temp) * ((latest.at - there.from) % 3600) / 3600f
                    val d = latest.temp - t
                    // Most of them only read whole degrees.
                    off = sign(d) * max(0f, abs(d) - 0.4f) * exp(-(latest.station.km / 45.0).let { it * it }).toFloat()
                }
            }

            val close = latest != null && latest.station.km < 16 && now - latest.at < 3000
            val first = said.index(now)
            val hours = ArrayList<Hour>(said.hours)
            for (h in 0 until said.hours - 1) {
                val x = Mix.hour(said, skill, h, zone) ?: if (hours.isEmpty()) continue else break
                val at = said.from + h * 3600L
                val e = extra?.let { ((at - it.from) / 3600).toInt().takeIf { i -> i in 0 until it.hours } }
                val temp = x.temp + if (at < now - 3600) 0f else off * exp(-max(0L, at - now) / 18000f)
                var sure = x.sure
                var rain = x.rain
                var snow = x.snow > 0.5f
                var storm = x.storm >= 0.34f && x.rain >= 0.2f
                var fog = x.fog >= 0.45f && sure < 0.5f
                var cloud = x.cloud
                var wind = x.wind
                var dir = e?.let { extra.dir[it] }?.takeIf { !it.isNaN() }?.toInt() ?: 0
                if (h == first && latest != null) {
                    val seen = latest.seen
                    if (close) {
                        if (seen.wet > 0) {
                            sure = max(sure, 0.95f)
                            rain = max(rain, floatArrayOf(0f, 0.4f, 1.6f, 5f)[seen.wet])
                            snow = seen.snow
                        } else if (rain < 1.5f) {
                            sure = min(sure, 0.3f)
                            rain = 0f
                        }
                        storm = seen.storm && seen.wet > 0
                        fog = seen.fog
                    }
                    val seenCloud = when (latest.cover) { "CLR", "SKC", "CAVOK", "NSC" -> min(cloud, 0.35f); "FEW" -> 0.22f; "SCT" -> 0.45f; "BKN" -> 0.8f; "OVC", "OVX" -> 1f; else -> cloud }
                    val near = exp(-(latest.station.km / 30.0).let { it * it }).toFloat()
                    cloud += (seenCloud - cloud) * near
                    if (!latest.wind.isNaN()) wind += (latest.wind - wind) * near * 0.7f
                    if (latest.dir >= 0 && latest.wind > 1f && near > 0.5f) dir = latest.dir
                }
                val gust = e?.let { i -> extra.gust[i].let { g -> if (g.isNaN()) null else g * (wind / max(0.8f, extra.wind[i])).coerceIn(0.5f, 1.6f) } } ?: (wind * 1.5f)
                val sun = Sun.height(at + 1800, place.lat, place.lon)
                fun of(a: FloatArray?): Float = if (a == null || e == null) Float.NaN else a[e]
                var dew = of(extra?.dew)
                var pressure = of(extra?.pressure)
                var sight = of(extra?.sight)
                if (h == first && close && latest != null) {
                    // This minute somebody's really measured it.
                    if (!latest.dew.isNaN()) dew = latest.dew
                    if (!latest.pressure.isNaN()) pressure = latest.pressure
                    if (!latest.sight.isNaN()) sight = latest.sight
                }
                val layers = split(cloud.coerceIn(0f, 1f), e?.let { i -> listOf(i, i + 1, i - 1, i + 2, i - 2, i + 3, i - 3) }.orEmpty()) { i -> extra?.takeIf { i in it.low.indices }?.let { floatArrayOf(it.low[i] / 100f, it.middle[i] / 100f, it.high[i] / 100f) } }
                hours += Hour(
                    at, temp, temp + (e?.let { i -> (extra.feels[i] - extra.temp[i]).let { d -> if (d.isNaN()) 0f else d } } ?: 0f), rain, sure, snow, storm, fog, cloud.coerceIn(0f, 1f), wind, max(gust, wind), dir,
                    e?.let { i -> extra.humid[i].let { if (it.isNaN()) 0 else it.toInt() } } ?: 0, e?.let { i -> extra.uv[i].let { if (it.isNaN()) 0f else it } } ?: 0f, sun, Sun.rising(at + 1800, place.lat, place.lon),
                    dew, pressure, sight, layers[0], layers[1], layers[2], of(extra?.lying)
                )
            }

            val start = hours.first().at
            fun slot(t: Long) = ((t - start) / 3600).toInt()
            val today = Instant.ofEpochSecond(now).atZone(zone).toLocalDate()
            val days = ArrayList<Day>()
            for (d in 0L until 10L) {
                val date = today.plusDays(d)
                val a = date.atStartOfDay(zone).toEpochSecond()
                val b = date.plusDays(1).atStartOfDay(zone).toEpochSecond()
                val mine = (slot(a) until slot(b)).mapNotNull { hours.getOrNull(it) }
                if (mine.size < 18) break
                val six = said.index(date.atTime(6, 0).atZone(zone).toEpochSecond())
                val end = said.index(b)
                val (wet, much, sure) = Mix.stretch(said, skill, six, end)
                val (yes, of) = Mix.votes(said, six, end, Skill.WET)
                val high = mine.maxBy { it.temp }
                val low = mine.minBy { it.temp }
                val lit = mine.filter { it.sun > 0 }.ifEmpty { mine }
                val falls = mine.filter { it.sure > 0.3f && it.rain > 0f }
                val snow = if (falls.isEmpty()) mine.map { it.temp }.average() < 0.5 else falls.count { it.snow } * 2 > falls.size
                val gray = lit.map { it.cloud }.average()
                days += Day(
                    date, high.temp, high.at, low.temp, low.at,
                    when {
                        wet && mine.any { it.storm } -> Glyph.STORM
                        wet && snow -> Glyph.SNOW
                        wet -> Glyph.RAIN
                        lit.count { it.fog } >= 5 -> Glyph.FOG
                        gray < 0.34 -> Glyph.SUN
                        gray < 0.70 -> Glyph.PARTLY
                        else -> Glyph.CLOUD
                    },
                    wet, snow, much, sure, yes, of, mine.maxOf { it.gust }, mine.maxOf { it.uv },
                    Sun.edge(a, b, place.lat, place.lon, true), Sun.edge(a, b, place.lat, place.lon, false)
                )
            }
            return Report(place, zone, made, hours, days, spells(hours), said, skill, record, station, latest, air)
        }

        /**
         * How the clouds are spread over the three heights. Only one forecast says that, and it may see
         * fewer or more of them than all nine together. So only its shares count, and they're fitted to
         * as much of the sky as there's really covered: a gap has to go through all three. When it sees
         * none at all in that hour it's the way it was a little before or after, the nearest of [at].
         */
        private fun split(all: Float, at: List<Int>, of: (Int) -> FloatArray?): FloatArray {
            if (all < 0.03f && at.firstOrNull()?.let(of) != null) return FloatArray(3)
            for (i in at) {
                val l = of(i)?.takeIf { v -> v.none { it.isNaN() } } ?: continue
                val open = l.fold(1f) { k, v -> k * (1f - v.coerceIn(0f, 0.985f)) }
                if (open > 0.94f) continue
                val e = kotlin.math.ln((1f - all).coerceAtLeast(0.02f)) / kotlin.math.ln(open)
                return FloatArray(3) { k -> 1f - Math.pow(1.0 - l[k].coerceIn(0f, 0.985f), e.toDouble()).toFloat() }
            }
            return FloatArray(3) { Float.NaN }
        }

        /** An hour's break in the middle of the rain isn't the end of it. */
        private fun spells(hours: List<Hour>): List<Spell> {
            val out = ArrayList<Spell>()
            var i = 0
            while (i < hours.size) {
                if (!hours[i].wet) { i++; continue }
                var j = i
                var last = i
                while (j < hours.size && j - last <= 2) {
                    if (hours[j].wet) last = j
                    j++
                }
                val part = hours.subList(i, last + 1)
                val much = part.sumOf { it.rain.toDouble() }.toFloat()
                if (much >= 0.15f) out += Spell(hours[i].at, hours[last].at + 3600, much, part.maxOf { it.rain }, part.count { it.snow } * 2 > part.size, part.any { it.storm })
                i = last + 1
            }
            return out
        }
    }
}

fun glyph(h: Hour): Glyph = when {
    h.wet && h.storm -> Glyph.STORM
    h.wet && h.snow -> Glyph.SNOW
    h.wet -> Glyph.RAIN
    h.fog -> Glyph.FOG
    h.night -> if (h.cloud > 0.62f) Glyph.CLOUDY_NIGHT else Glyph.MOON
    h.cloud >= 0.7f && (h.sun >= 7 || h.cloud >= 0.8f) -> Glyph.CLOUD
    h.sun < 7 -> Glyph.DAWN
    h.cloud > 0.36f -> Glyph.PARTLY
    else -> Glyph.SUN
}

private const val BLUE = 0xFF4AA8FF.toInt()
private const val GREEN = 0xFF3FD98A.toInt()
private const val YELLOW = 0xFFFFD23F.toInt()
private const val RED = 0xFFFF4F45.toInt()
private const val WHITE = 0xFFF4F8FF.toInt()

/** Taipei 101 has another color every night, from Monday to Sunday. */
private val Weekdays = intArrayOf(RED, 0xFFFF9340.toInt(), YELLOW, GREEN, BLUE, 0xFF6D74F2.toInt(), 0xFFB46CF0.toInt())

/** What's on its way for a light that tells the weather: the worst of the next [ahead] hours. */
private enum class Ahead { CLEAR, CLOUDS, RAIN, SNOW }

private fun ahead(r: Report, at: Long, ahead: Int): Ahead {
    val soon = r.hours.filter { it.at >= at && it.at < at + ahead * 3600 }
    return when {
        soon.any { it.wet && it.snow } -> Ahead.SNOW
        soon.any { it.wet } -> Ahead.RAIN
        soon.isNotEmpty() && soon.sumOf { it.cloud.toDouble() } / soon.size > 0.6 -> Ahead.CLOUDS
        else -> Ahead.CLEAR
    }
}

/**
 * What the light on a landmark says in an hour. All of these are real: the
 * tower in Seoul shows how much fine dust there is, the one in Taipei what day
 * it is, and the ones in Boston and Toronto what weather is coming.
 */
fun signal(r: Report, h: Hour): Signal? = when (r.sight?.lamp) {
    null -> null
    Lamp.DUST -> r.air?.let { a -> a.at(h.at)?.let { a.pm25[it] } }?.takeIf { !it.isNaN() }?.let { Signal(if (it <= 15) BLUE else if (it <= 35) GREEN else if (it <= 75) YELLOW else RED) }
    Lamp.WEEKDAY -> Signal(Weekdays[r.local(h.at).dayOfWeek.value - 1])
    Lamp.BOSTON -> when (ahead(r, h.at, 12)) { Ahead.CLEAR -> Signal(BLUE); Ahead.CLOUDS -> Signal(BLUE, true); Ahead.RAIN -> Signal(RED); Ahead.SNOW -> Signal(RED, true) }
    Lamp.TORONTO -> {
        val then = r.hour(h.at + 4 * 3600).temp - h.temp
        val runs = if (then > 1f) 1 else if (then < -1f) -1 else 0
        when (ahead(r, h.at, 5)) { Ahead.CLEAR -> Signal(GREEN, false, runs); Ahead.CLOUDS -> Signal(RED, false, runs); Ahead.RAIN -> Signal(RED, true, runs); Ahead.SNOW -> Signal(WHITE, true, runs) }
    }
}

/** What a landmark has to say for itself: about its light once that's on, or else something that's worth knowing about it. */
fun tells(r: Report, h: Hour, u: Units, on: Boolean): String? {
    val s = r.sight ?: return null
    val now = signal(r, h)
    val light = if (now == null) null else when (s.lamp) {
        null -> null
        Lamp.DUST -> when (now.color) {
            BLUE -> "Blue means the air is clean."
            GREEN -> "Green means the air is okay."
            YELLOW -> "Yellow means a lot of fine dust."
            else -> "Red means far too much fine dust."
        }
        Lamp.WEEKDAY -> r.local(h.at).dayOfWeek.let { d -> "${arrayOf("Red", "Orange", "Yellow", "Green", "Blue", "Indigo", "Violet")[d.value - 1]} means it’s ${d.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.US)}." }
        Lamp.BOSTON -> when (ahead(r, h.at, 12)) {
            Ahead.CLEAR -> "Steady blue means it stays clear."
            Ahead.CLOUDS -> "Flashing blue means clouds are coming."
            Ahead.RAIN -> "Steady red means rain is coming."
            Ahead.SNOW -> "Flashing red means snow is coming."
        }
        Lamp.TORONTO -> when (ahead(r, h.at, 5)) {
            Ahead.CLEAR -> "A green light means it stays clear."
            Ahead.CLOUDS -> "A red light means clouds."
            Ahead.RAIN -> "A flashing red light means rain is coming."
            Ahead.SNOW -> "A flashing white light means snow is coming."
        } + when (now.runs) { 1 -> " The small ones go up when it gets warmer."; -1 -> " The small ones go down when it gets colder."; else -> "" }
    }
    if (on && light != null) return light
    val says = s.says?.let { t -> Regex("\\{([^|}]*)\\|([^}]*)\\}").replace(t) { if (u.depth == Depth.INCH) it.groupValues[2] else it.groupValues[1] } }
    return says ?: when (s.lamp) {
        Lamp.DUST -> "At night its color shows how much fine dust is in the air."
        Lamp.WEEKDAY -> "At night it has another color for every day of the week."
        Lamp.BOSTON -> "At night the light on top shows what weather is on its way."
        Lamp.TORONTO -> "At night the light next to it shows what weather is on its way."
        null -> null
    }
}

/** How much of the dust in the air can be seen: from 0, where Korea calls it bad, to 1, where it's very bad. The coarse kind from the deserts counts too. */
fun dust(report: Report, at: Long): Float {
    val a = report.air ?: return 0f
    val i = a.at(at) ?: return 0f
    fun part(v: Float, from: Float, to: Float) = if (v.isNaN()) 0f else ((v - from) / (to - from)).coerceIn(0f, 1f)
    return max(part(a.pm25[i], 35f, 75f), part(a.pm10[i], 80f, 150f))
}

/** What's outside the window in an hour, and what that does to the glass. */
fun scene(report: Report, i: Int, h: Hour = report.hours[i]): Scene {
    val p = report.place
    // The window looks to where the sun goes by: south up here, and north down there. Then the east is on the left, or on the right.
    val south = if (p.lat >= 0) 1f else -1f
    fun seen(c: Course) = if (p.lat >= 0) c else Course(1 - c.along, c.height, c.turn, c.ahead, c.limb)
    return weather(report, i, h).copy(
        sun = seen(Sun.course(h.at, p.lat, p.lon)), moon = seen(Moon.course(h.at, p.lat, p.lon)),
        wind = h.wind * kotlin.math.sin(Math.toRadians(h.dir.toDouble())).toFloat() * south, haze = if (h.fog) 1f else dust(report, h.at) * 0.42f,
        sight = report.sight, lamp = signal(report, h), clock = report.local(h.at).let { it.hour + it.minute / 60f + it.second / 3600f }, blow = h.wind
    )
}

private fun weather(report: Report, i: Int, h: Hour): Scene {
    val before = (1..3).firstOrNull { report.hours.getOrNull(i - it)?.let { x -> x.wet && !x.snow } == true }
    // Warm rooms and cold panes: glass steams up when it's cold out, and wet.
    val cold = ((9f - h.temp) / 11f).coerceIn(0f, 1f)
    val damp = ((h.humid - 62) / 34f).coerceIn(0f, 1f)
    val after = when (before) { 1 -> 0.34f; 2 -> 0.18f; 3 -> 0.08f; else -> 0f }
    val gray = h.cloud
    return when {
        h.wet && h.snow -> Scene(Sky.SNOW, cover = 1f, fog = 0.16f + 0.26f * cold, wet = 0.10f, snow = (0.35f + h.rain * 0.5f).coerceAtMost(1f))
        h.wet -> Scene(
            if (h.storm) Sky.STORM else Sky.RAIN, cover = 1f, fog = 0.62f + 0.34f * max(cold, damp * 0.8f),
            wet = (0.42f + h.rain * 0.3f).coerceAtMost(1f), pour = (0.12f + h.rain / 2.6f).coerceAtMost(1f)
        )
        // Right after the sun has gone it's salmon down there and purple above, until it's really dark.
        !h.rising && h.sun < -0.8 && h.sun > -8 && gray < 0.8f -> Scene(Sky.GLOW, cover = gray, fog = if (h.fog) 1f else 0.55f * cold * damp + after * 0.6f, wet = max(after, if (h.fog) 0.05f else 0f))
        h.night -> Scene(Sky.NIGHT, cover = gray, fog = if (h.fog) 0.92f else 0.5f * cold * damp + after * 0.6f, wet = after)
        h.sun < 7 && gray < 0.8f -> Scene(if (h.rising) Sky.DAWN else Sky.DUSK, cover = gray, fog = if (h.fog) 1f else 0.62f * cold * damp + after * 0.6f, wet = max(after, if (h.fog) 0.05f else 0f))
        // So much dust that the sky has its color. Whatever clouds there are can't be seen any more.
        !h.fog && dust(report, h.at) >= 1f -> Scene(Sky.DUST, cover = 0f, fog = 0.2f * cold * damp + after * 0.4f, wet = after)
        gray >= 0.7f || h.fog -> Scene(Sky.CLOUDY, cover = 1f, fog = if (h.fog) 1f else 0.3f * cold * damp + after * 0.6f, wet = after)
        else -> Scene(Sky.CLEAR, cover = gray, fog = if (h.fog) 0.96f else 0.26f * cold * damp + after * 0.5f, wet = after)
    }
}
