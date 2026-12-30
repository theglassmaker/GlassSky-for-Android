package com.glasssky.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/*
 * How nine forecasts become one.
 *
 * Every forecast has its habits: one is always a degree too cold in the
 * morning, another sees rain that never comes. So each is held against what
 * the nearest weather station really had, day after day, as it stood a day
 * ahead. What it usually gets wrong is taken off, and the ones that have been
 * right here count for more.
 */

/** What the forecasts say about a place, hour by hour. NaN is where one says nothing. */
class Said(
    /** The first hour, in seconds since 1970. */
    val from: Long,
    val hours: Int,
    val models: List<Model>,
    val temp: Array<FloatArray>,
    /** What came down in the hour before. */
    val rain: Array<FloatArray>,
    val cloud: Array<FloatArray>,
    val wind: Array<FloatArray>,
    val code: Array<FloatArray>
) {
    fun index(at: Long) = ((at - from) / 3600).toInt()
}

/** One day, checked: what each forecast had said the day before, and what came. */
class Check(
    /** Days since 1970, where the place is. */
    val day: Long,
    /** Whether it was a wet day. Null if that can't be told, or if it hardly was one. */
    val wet: Boolean?,
    /** Millimeters each had said for 6 AM to midnight. */
    val said: FloatArray,
    /** How many degrees each was too warm, in each three hours of the day. */
    val off: Array<FloatArray>
)

/** How everybody has been doing at a station. */
class Record(val station: Station, val models: List<Model>, val checks: List<Check>, val made: Long) {
    val skill: Skill by lazy { Skill.of(models, checks) }

    /** With newer days added, and the oldest dropped. */
    fun plus(newer: List<Check>, at: Long): Record {
        val all = (checks.associateBy { it.day } + newer.associateBy { it.day }).values.sortedBy { it.day }
        return Record(station, models, all.takeLast(KEEP), at)
    }

    fun json(): JSONObject = JSONObject().put("station", station.json()).put("models", JSONArray(models.map { it.id })).put("made", made).put("checks", JSONArray(checks.map { c ->
        JSONObject().put("d", c.day).put("w", c.wet?.let { if (it) 1 else 0 } ?: -1).put("s", whole(c.said)).put("o", JSONArray(c.off.map { whole(it) }))
    }))

    companion object {
        const val KEEP = 400

        fun of(o: JSONObject): Record? {
            val models = o.getJSONArray("models").let { a -> List(a.length()) { Model.of(a.getString(it)) ?: return null } }
            val list = o.getJSONArray("checks")
            return Record(Station.of(o.getJSONObject("station")), models, List(list.length()) { i ->
                val c = list.getJSONObject(i)
                val off = c.getJSONArray("o")
                Check(c.getLong("d"), when (c.getInt("w")) { 1 -> true; 0 -> false; else -> null }, floats(c.getJSONArray("s")), Array(off.length()) { floats(off.getJSONArray(it)) })
            }, o.getLong("made"))
        }

        private const val NONE = -99999
        /** Kept in hundredths, which are shorter to write down. */
        private fun whole(a: FloatArray) = JSONArray(a.map { if (it.isNaN()) NONE else Math.round(it * 100) })
        private fun floats(a: JSONArray) = FloatArray(a.length()) { i -> a.getInt(i).let { if (it == NONE) Float.NaN else it / 100f } }

        /** To hundredths, as it's kept, so that nothing is different after a night. */
        private fun round(v: Float) = Math.round(v * 100) / 100f

        /** Checks the days that forecasts from a day ahead and a station's readings both have all of. */
        fun check(said: Said, past: List<Stations.Past>, zone: ZoneId): List<Check> {
            // The reading nearest to each full hour, and how many of the reports in between were wet ones.
            val temp = FloatArray(said.hours) { Float.NaN }
            val gap = IntArray(said.hours) { Int.MAX_VALUE }
            class Day { var reports = 0; val hours = HashSet<Int>(); var wet = 0; var hard = 0 }
            val days = HashMap<Long, Day>()
            for (p in past) {
                val near = ((p.at - said.from + 1800) / 3600).toInt()
                if (near in 0 until said.hours && !p.temp.isNaN()) {
                    val d = abs(p.at - said.from - near * 3600L).toInt()
                    if (d < gap[near]) {
                        gap[near] = d
                        temp[near] = p.temp
                    }
                }
                val local = Instant.ofEpochSecond(p.at).atZone(zone)
                if (local.hour >= 6) days.getOrPut(local.toLocalDate().toEpochDay()) { Day() }.let {
                    it.reports++
                    it.hours += local.hour
                    if (p.wet > 0) it.wet++
                    if (p.wet > 1) it.hard++
                }
            }
            val sum = HashMap<Long, Array<FloatArray>>()
            val much = HashMap<Long, IntArray>()
            val n = said.models.size
            val rain = HashMap<Long, FloatArray>()
            val had = HashMap<Long, IntArray>()
            for (h in 0 until said.hours) {
                val t = Instant.ofEpochSecond(said.from + h * 3600L).atZone(zone)
                val day = t.toLocalDate().toEpochDay()
                if (!temp[h].isNaN()) for (m in 0 until n) {
                    val f = said.temp[m][h]
                    if (f.isNaN()) continue
                    sum.getOrPut(day) { Array(n) { FloatArray(8) } }[m][t.hour / 3] += f - temp[h]
                    much.getOrPut(day) { IntArray(n * 8) }[m * 8 + t.hour / 3]++
                }
                // Rain is for the hour before, so it belongs to where that began.
                val b = Instant.ofEpochSecond(said.from + (h - 1) * 3600L).atZone(zone)
                if (b.hour >= 6) for (m in 0 until n) {
                    val r = said.rain[m][h]
                    if (r.isNaN()) continue
                    val d = b.toLocalDate().toEpochDay()
                    rain.getOrPut(d) { FloatArray(n) }[m] += r
                    had.getOrPut(d) { IntArray(n) }[m]++
                }
            }
            return sum.keys.sorted().mapNotNull { day ->
                val seen = days[day] ?: return@mapNotNull null
                if (seen.hours.size < 12) return@mapNotNull null
                val counts = much.getValue(day)
                val wet = if (seen.hours.size < 15) null else if (seen.wet == 0) false else if (seen.wet == 1 && seen.hard == 0) null else true
                Check(
                    day, wet,
                    FloatArray(n) { m -> if ((had[day]?.get(m) ?: 0) >= 17) round(rain.getValue(day)[m]) else Float.NaN },
                    Array(n) { m -> FloatArray(8) { b -> counts[m * 8 + b].let { c -> if (c >= 2) round(sum.getValue(day)[m][b] / c) else Float.NaN } } }
                )
            }
        }
    }
}

/** What the record comes down to. */
class Skill(
    /** How many degrees too warm each usually is, in each three hours of the day. */
    val lean: Array<FloatArray>,
    /** How far off each still is after that. */
    val miss: FloatArray,
    /** How much each counts, for warmth and for rain. */
    val warmth: FloatArray,
    val rain: FloatArray,
    /** Days each was wrong about rain, out of how many. */
    val wrong: IntArray,
    val days: IntArray,
    /** The same for all of them together, as this app would have mixed them on the day. */
    val ourWrong: Int,
    val ourDays: Int,
    /** Whether they had it right together, for each of the days that were checked. Null for one that doesn't count. */
    val ours: List<Boolean?> = emptyList()
) {
    companion object {
        /**
         * From how many millimeters on a day counts as a wet one. Tried out on
         * two months in Seoul, Tokyo, New York, London and Paris: with 0.3 the
         * nine together were wrong on 17 days of 341, with 0.5 on 23, with 1 on 38.
         */
        const val WET = 0.3f
        private const val LEAN_DAYS = 30
        private const val RAIN_DAYS = 60

        fun none(n: Int) = Skill(Array(n) { FloatArray(8) }, FloatArray(n) { 1.5f }, FloatArray(n) { 1f }, FloatArray(n) { 1f }, IntArray(n), IntArray(n), 0, 0)

        /** For a vote about rain: how often it was right lately, sharpened. Somebody new starts out average. */
        private fun votes(checks: List<Check>, until: Int, n: Int): FloatArray {
            val right = FloatArray(n) { 6.6f }
            val of = FloatArray(n) { 8f }
            for (i in max(0, until - RAIN_DAYS) until until) {
                val c = checks[i]
                val wet = c.wet ?: continue
                for (m in 0 until n) if (!c.said[m].isNaN()) {
                    of[m]++
                    if ((c.said[m] >= WET) == wet) right[m]++
                }
            }
            return FloatArray(n) { (right[it] / of[it]).pow(6) }
        }

        fun of(models: List<Model>, checks: List<Check>): Skill {
            val n = models.size
            if (checks.isEmpty()) return none(n)
            val late = checks.takeLast(LEAN_DAYS)
            val lean = Array(n) { m ->
                FloatArray(8) { b ->
                    var s = 0f
                    var k = 0
                    for (c in late) c.off[m][b].let { if (!it.isNaN()) { s += it; k++ } }
                    // Two good days on top, so that a handful of odd ones can't bend it much.
                    s / (k + 2)
                }
            }
            val miss = FloatArray(n) { m ->
                var s = 0f
                var k = 0
                for (c in late) for (b in 0 until 8) c.off[m][b].let { if (!it.isNaN()) { s += abs(it - lean[m][b]); k++ } }
                if (k < 24) 1.5f else s / k
            }
            val wrong = IntArray(n)
            val days = IntArray(n)
            var ours = 0
            var all = 0
            val right = arrayOfNulls<Boolean>(checks.size)
            for ((i, c) in checks.withIndex()) {
                val wet = c.wet ?: continue
                for (m in 0 until n) if (!c.said[m].isNaN()) {
                    days[m]++
                    if ((c.said[m] >= WET) != wet) wrong[m]++
                }
                val w = votes(checks, i, n)
                var yes = 0f
                var of = 0f
                for (m in 0 until n) if (!c.said[m].isNaN()) {
                    of += w[m]
                    if (c.said[m] >= WET) yes += w[m]
                }
                if (of > 0f) {
                    all++
                    right[i] = (yes / of >= 0.5f) == wet
                    if (right[i] == false) ours++
                }
            }
            return Skill(lean, miss, FloatArray(n) { 1f / (miss[it] * miss[it] + 0.2f) }, votes(checks, checks.size, n), wrong, days, ours, all, right.toList())
        }
    }
}

/** An hour of the one forecast. */
class Mixed(
    val temp: Float,
    /** Millimeters in the hour that starts here. */
    val rain: Float,
    /** How sure it is that something comes down in it, from 0 to 1. */
    val sure: Float,
    /** How much of what comes down is snow, and how many say there's thunder in it. */
    val snow: Float,
    val storm: Float,
    val fog: Float,
    val cloud: Float,
    val wind: Float,
    /** How many of the forecasts reach this far. */
    val of: Int
)

object Mix {
    private const val TOUCH = 0.1f

    /** The hour that starts at [h], or null past where the forecasts end. */
    fun hour(said: Said, skill: Skill, h: Int, zone: ZoneId): Mixed? {
        if (h < 0 || h >= said.hours) return null
        val block = Instant.ofEpochSecond(said.from + h * 3600L).atZone(zone).hour / 3
        var t = 0f
        var tw = 0f
        var c = 0f
        var cw = 0f
        var v = 0f
        var vw = 0f
        var r = 0f
        var yes = 0f
        var rw = 0f
        var white = 0f
        var storm = 0f
        var falls = 0f
        var of = 0
        var thick = 0f
        var codes = 0f
        for (m in said.models.indices) {
            // One that's about to end lets go over its last hours, so that nothing jumps.
            val left = ends(said, m) - h
            if (left < 0) continue
            val fade = ((left + 1) / 9f).coerceAtMost(1f)
            said.temp[m][h].let { if (!it.isNaN()) { val w = skill.warmth[m] * fade; t += (it - skill.lean[m][block]) * w; tw += w; of++ } }
            said.cloud[m][h].let { if (!it.isNaN()) { c += it * fade; cw += fade } }
            said.wind[m][h].let { if (!it.isNaN()) { v += it * fade; vw += fade } }
            said.code[m][h].let { if (!it.isNaN()) { codes += fade; if (it == 45f || it == 48f) thick += fade } }
            val rain = if (h + 1 < said.hours) said.rain[m][h + 1] else Float.NaN
            if (!rain.isNaN()) {
                val w = skill.rain[m] * fade
                rw += w
                r += rain * w
                // One that has it an hour earlier or later is half right about this one.
                val near = max(said.rain[m][h].let { if (it.isNaN()) 0f else it }, if (h + 2 < said.hours) said.rain[m][h + 2].let { if (it.isNaN()) 0f else it } else 0f)
                val wet = if (rain >= TOUCH) 1f else if (near >= 0.3f) 0.5f else 0f
                yes += wet * w
                if (rain >= TOUCH) {
                    falls += w
                    val code = said.code[m][h + 1]
                    if (code in 71f..77f || code in 85f..86f) white += w
                    if (code >= 95f) storm += w
                }
            }
        }
        if (tw <= 0f) return null
        val temp = t / tw
        return Mixed(
            temp, if (rw > 0f) r / rw else 0f, if (rw > 0f) yes / rw else 0f,
            if (temp < -1.5f) 1f else if (falls > 0f) white / falls else if (temp < 0.8f) 1f else 0f, if (falls > 0f) storm / falls else 0f, if (codes > 0f) thick / codes else 0f,
            if (cw > 0f) c / cw / 100f else 0f, if (vw > 0f) v / vw else 0f, of
        )
    }

    /** How many say something comes down between two hours, and out of how many. */
    fun votes(said: Said, from: Int, until: Int, least: Float): Pair<Int, Int> {
        var yes = 0
        var of = 0
        for (m in said.models.indices) {
            var s = 0f
            var k = 0
            for (h in from until until) if (h + 1 in 0 until said.hours) said.rain[m][h + 1].let { if (!it.isNaN()) { s += it; k++ } }
            if (k < (until - from) * 0.8f) continue
            of++
            if (s >= least) yes++
        }
        return yes to of
    }

    /** Whether it's a wet stretch by the vote of those who know, how much, and how sure that is. */
    fun stretch(said: Said, skill: Skill, from: Int, until: Int, least: Float = Skill.WET): Triple<Boolean, Float, Float> {
        var yes = 0f
        var of = 0f
        var much = 0f
        for (m in said.models.indices) {
            var s = 0f
            var k = 0
            for (h in from until until) if (h + 1 in 0 until said.hours) said.rain[m][h + 1].let { if (!it.isNaN()) { s += it; k++ } }
            if (k < (until - from) * 0.8f) continue
            of += skill.rain[m]
            much += s * skill.rain[m]
            if (s >= least) yes += skill.rain[m]
        }
        return if (of <= 0f) Triple(false, 0f, 0f) else Triple(yes / of >= 0.5f, much / of, yes / of)
    }

    private val ends = java.util.WeakHashMap<Said, IntArray>()
    private fun ends(said: Said, m: Int): Int = synchronized(ends) {
        ends.getOrPut(said) { IntArray(said.models.size) { k -> said.temp[k].indexOfLast { !it.isNaN() } } }[m]
    }
}
