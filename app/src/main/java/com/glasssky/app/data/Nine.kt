package com.glasssky.app.data

import java.time.Instant
import kotlin.math.max
import kotlin.math.min

/**
 * What each of the forecasts says for the hours on the bar, next to each
 * other: the rain, and the warmth with everybody's habits taken off, because
 * that's how they go into the one that's shown.
 */
class Nine(private val r: Report, private val from: Long, val hours: Int) {
    val models: List<Model> = r.said.models

    /** Which row is whose: the ones that have been right the most here come first. */
    val order: List<Int> = models.indices.let { all -> r.record?.takeIf { it.skill.ourDays >= 5 && it.models == models }?.skill?.let { s -> all.sortedWith(compareBy({ s.wrong[it] }, { s.miss[it] })) } ?: all.toList() }

    /** Millimeters in the hour that begins then, or NaN where one doesn't go that far. */
    val rain: Array<FloatArray> = Array(models.size) { m -> FloatArray(hours) { i -> r.said.rain[m].getOrElse(r.said.index(from + i * 3600L) + 1) { Float.NaN } } }

    /** How much of the sky is covered, from 0 to 1. */
    val cloud: Array<FloatArray> = Array(models.size) { m -> FloatArray(hours) { i -> r.said.cloud[m].getOrElse(r.said.index(from + i * 3600L)) { Float.NaN } / 100f } }
    val temp: Array<FloatArray> = Array(models.size) { m ->
        FloatArray(hours) { i ->
            val at = from + i * 3600L
            r.said.temp[m].getOrElse(r.said.index(at)) { Float.NaN } - r.skill.lean[m][Instant.ofEpochSecond(at).atZone(r.zone).hour / 3]
        }
    }

    /** The coldest and the warmest that any of them says. */
    val low = FloatArray(hours) { i -> models.indices.map { temp[it][i] }.filter { !it.isNaN() }.minOrNull() ?: Float.NaN }
    val high = FloatArray(hours) { i -> models.indices.map { temp[it][i] }.filter { !it.isNaN() }.maxOrNull() ?: Float.NaN }

    private fun wet(i: Int) = r.hours[r.index(from + i * 3600L)].wet
    private fun near(i: Int, all: (Int) -> Boolean) = (max(0, i - 1)..min(hours - 1, i + 1)).any(all)

    /** The first hour in which one sees rain where the others don't, an hour earlier or later is still the same rain. */
    private fun extra(m: Int): Int? = (0 until hours).firstOrNull { i -> rain[m][i].let { !it.isNaN() && it >= 0.2f } && !near(i) { wet(it) } }

    /** Whether one doesn't see any of a rain that the others do. */
    private fun without(m: Int): Boolean {
        val it = (0 until hours).filter { wet(it) }
        if (it.isEmpty() || it.all { i -> rain[m][i].isNaN() }) return false
        return it.none { i -> near(i) { rain[m][it] >= 0.1f } }
    }

    /** Whether one sees it differently in that hour. */
    fun odd(m: Int, i: Int): Boolean = rain[m][i].let { v -> !v.isNaN() && if (wet(i)) !near(i) { rain[m][it] >= 0.1f } else v >= 0.2f && !near(i) { wet(it) } }

    /** Who sees it differently, and when. Or that nobody does. [today] is whether these hours start right now. */
    fun differs(w: Words, now: Long, today: Boolean = true): String {
        // Not all of them look that far ahead.
        val all = order.filter { m -> rain[m].any { !it.isNaN() } }
        val off = all.filter { without(it) }
        val dry = off.filter { m -> rain[m].none { it >= 0.1f } }
        // These do see some, only not when it's supposed to come.
        val other = off - dry.toSet()
        val seen = all - off.toSet()
        val alone = all.mapNotNull { m -> extra(m)?.let { m to it } }.filter { it.first !in off }
        val any = (0 until hours).any { wet(it) }
        val snow = (0 until hours).firstOrNull { wet(it) }?.let { r.hours[r.index(from + it * 3600L)].snow } ?: (r.hours[r.index(from)].temp < 0.5f)
        val what = if (snow) "snow" else "rain"
        // It's here already, or it isn't yet.
        val now0 = today && wet(0)
        val it = if (now0) "this $what" else if (today) "the $what coming" else "some $what"
        fun others(n: Int) = (all.size - n).let { if (it == 1) "The last one" else "The other ${number(it)}" }
        fun big(s: String) = s.replaceFirstChar { c -> c.uppercase() }
        return when {
            // The weather station knows better.
            any && dry.size == all.size -> "None of them expected $it." + if (now0) r.reading?.let { " The weather station at ${it.station.name} reports it." }.orEmpty() else ""
            dry.size > 4 && seen.isNotEmpty() -> "Only ${names(seen)} ${if (seen.size == 1) "sees" else "see"} $it."
            off.isNotEmpty() -> listOfNotNull(
                if (dry.isEmpty()) null else "${big(names(dry))} ${if (now0) (if (dry.size == 1) "doesn’t see" else "don’t see") + " this $what" else (if (dry.size == 1) "says" else "say") + " it stays dry"}.",
                if (other.isEmpty()) null else "${if (other.size > 3) "${big(number(other.size))} of them" else big(names(other))} ${if (other.size == 1) "sees" else "see"} it at another time.",
                if (seen.isEmpty()) null else "${others(off.size)} ${if (seen.size == 1) "sees" else "see"} $it."
            ).joinToString(" ")
            alone.isNotEmpty() && alone.size <= 4 -> {
                val at = alone.minOf { it.second }.let { from + it * 3600L }
                "${if (alone.size == 1) "Only ${names(alone.map { it.first })} sees" else "${big(names(alone.map { it.first }))} see"} ${if (any) "more " else ""}$what, ${w.near(at, now)}. ${others(alone.size)} ${if (all.size - alone.size == 1) "doesn’t" else "don’t"}."
            }
            any -> "All of them see $it."
            alone.isNotEmpty() -> "${big(number(alone.size))} of them see some $what, but not at the same time."
            else -> "All of them say it stays dry."
        }
    }

    private fun names(of: List<Int>): String = of.map { models[it].one }.let { if (it.size < 2) it.joinToString() else it.dropLast(1).joinToString() + " and " + it.last() }
    private fun number(n: Int) = arrayOf("none", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine").getOrElse(n) { "$n" }
}
