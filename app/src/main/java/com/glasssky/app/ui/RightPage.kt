package com.glasssky.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Heat
import com.glasssky.app.data.Skill
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/*
 * How good the forecasts have been here: every day of the last two months,
 * held against what the nearest weather station really had.
 */

/** A day that was checked: whether it rained, whether all of them together had it right, and how many did by themselves. */
class Held(val day: LocalDate, val wet: Boolean?, val right: Boolean?, val yes: Int, val of: Int)

/** The last [n] days, the oldest first. One that nobody could tell anything about is there as well. */
fun held(h: Hours, n: Int): List<Held> {
    val c = h.report.record ?: return emptyList()
    val last = c.checks.lastOrNull()?.day ?: return emptyList()
    val at = c.checks.withIndex().associate { (i, x) -> x.day to i }
    return (0 until n).map { k ->
        val day = last - n + 1 + k
        val i = at[day]
        val x = i?.let { c.checks[it] }
        val said = x?.said?.filter { !it.isNaN() }.orEmpty()
        Held(LocalDate.ofEpochDay(day), x?.wet, i?.let { c.skill.ours.getOrNull(it) }, x?.wet?.let { w -> said.count { (it >= Skill.WET) == w } } ?: 0, said.size)
    }
}

/** What all of them together have to show for themselves. */
fun kept(s: Skill) = "Right on ${s.ourDays - s.ourWrong} of ${s.ourDays} days"

/** The forecasts as they've done here, if they've been checked for long enough to say. */
fun Hours.skill(): Skill? = report.record?.takeIf { it.skill.ourDays >= 5 }?.skill

private fun DrawScope.dry(at: Offset, look: Look) = drawCircle(look.ink, 2.6.dp.toPx(), at, alpha = 0.40f)
private fun DrawScope.wet(at: Offset, look: Look) = Size(9.dp.toPx(), 20.dp.toPx()).let { drawRoundRect(look.hot, Offset(at.x - it.width / 2, at.y - it.height / 2), it, CornerRadius(it.width / 2), alpha = 0.50f) }
private fun DrawScope.wrong(at: Offset, path: Path, look: Look) = drawPath(round(Rect(at, 10.dp.toPx()), -90f, path, look), look.hot)

/**
 * All of the days: a dot for a dry one, a bar for a wet one, and the shape
 * that everything strong has here for one that they got wrong. Whoever touches
 * one is told about it.
 */
@Composable
fun Calendar(h: Hours, look: Look, modifier: Modifier = Modifier, rows: Int = 4, tall: Dp = 29.dp, touch: Boolean = true) {
    val all = remember(h) { held(h, 60) }
    val columns = 60 / rows
    var on by remember { mutableIntStateOf(-1) }
    var held by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val path = remember { Path() }
    LaunchedEffect(on, held) { if (on >= 0 && !held) { delay(3500); on = -1 } }
    Column(modifier.fill({ look.card }, Corners(26.dp)).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 13.dp)) {
        Canvas(Modifier.fillMaxWidth().height(tall * rows).semantics { contentDescription = "The last ${all.size} days, ${all.count { it.right == false }} of them wrong" }.let { m ->
            if (!touch) m else m.pointerInput(all) {
                fun find(p: Offset) {
                    val i = (p.y / size.height * rows).toInt().coerceIn(0, rows - 1) * columns + (p.x / size.width * columns).toInt().coerceIn(0, columns - 1)
                    if (i != on && i < all.size && all[i].wet != null) { on = i; haptics.play(Feel.TICK) }
                }
                detectTapGestures { find(it) }
            }.pointerInput(all) {
                detectHorizontalDragGestures(onDragStart = { held = true }, onDragEnd = { held = false }, onDragCancel = { held = false }) { e, _ ->
                    e.consume()
                    val i = (e.position.y / size.height * rows).toInt().coerceIn(0, rows - 1) * columns + (e.position.x / size.width * columns).toInt().coerceIn(0, columns - 1)
                    if (i != on && i < all.size && all[i].wet != null) { on = i; haptics.play(Feel.TICK) }
                }
            }
        }) {
            val w = size.width / columns
            val t = size.height / rows
            all.forEachIndexed { i, d ->
                val c = Offset((i % columns + 0.5f) * w, (i / columns + 0.5f) * t)
                if (i == on) drawRoundRect(look.step, Offset(c.x - w / 2, c.y - t / 2 + 1.dp.toPx()), Size(w, t - 2.dp.toPx()), CornerRadius(9.dp.toPx()))
                when {
                    d.wet == null -> drawCircle(look.ink, 1.3.dp.toPx(), c, alpha = 0.20f)
                    d.right == false -> wrong(c, path, look)
                    d.wet -> wet(c, look)
                    else -> dry(c, look)
                }
            }
        }
        val d = all.getOrNull(on)
        Box(Modifier.padding(start = 6.dp, end = 6.dp, top = 9.dp).fillMaxWidth().height(22.dp), contentAlignment = Alignment.CenterStart) {
            if (d != null) Tell(
                "${d.day.month.getDisplayName(TextStyle.FULL, Locale.US)} ${d.day.dayOfMonth}: ${if (d.wet == true) "wet" else "dry"}, and ${if (d.yes == d.of) "all of them" else if (d.yes == 0) "none of them" else "${d.yes} of ${d.of}"} had it right",
                words(15, 20, FontWeight.SemiBold), look.ink, lines = 1
            ) else Row(horizontalArrangement = Arrangement.spacedBy(if (slim()) 11.dp else 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Key2("Dry", look) { dry(it, look) }
                Key2("Wet", look) { wet(it, look) }
                Key2("They were wrong", look) { wrong(it, path, look) }
            }
        }
    }
}

/** What one of the signs means. */
@Composable
private fun Key2(text: String, look: Look, draw: DrawScope.(Offset) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (slim()) 5.dp else 8.dp)) {
    Canvas(Modifier.size(20.dp)) { draw(center) }
    Say(text, words(15, 20), look.ink, lines = 1)
}

/** What that number stands for. */
fun together(h: Hours) = "That’s how often all of them together knew a day ahead whether it would rain in ${h.report.place.name}."

/** Who's the closest when it comes to how warm it gets, and what they're held against. */
fun closest(h: Hours): String {
    val record = h.report.record ?: return ""
    val s = record.skill
    val best = record.models.indices.minBy { s.miss[it] }
    val off = "%.1f".format(Locale.US, if (h.units.heat == Heat.F) s.miss[best] * 1.8f else s.miss[best])
    return "${record.models[best].one.replaceFirstChar { it.uppercase() }} is the closest when it comes to how warm it gets, off by $off° a day ahead."
}

fun against(h: Hours): String {
    val r = h.report
    val st = r.station ?: r.record?.station ?: return ""
    return "Checked against the weather station at ${st.name}, ${st.km.roundToInt().coerceAtLeast(1)} km from here." + (r.reading?.let { " Right now it reads ${h.units.degrees(it.temp)}." } ?: "")
}

/** Each of them by itself, the best one first. */
@Composable
fun Standings(h: Hours, look: Look, modifier: Modifier = Modifier, tall: Dp = 42.dp, first: Dp = 62.dp) {
    val record = h.report.record ?: return
    val s = record.skill
    val all = record.models.indices.sortedWith(compareBy({ s.wrong[it] }, { s.miss[it] }))
    val most = maxOf(all.maxOf { s.wrong[it] }, s.ourWrong, 1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Standing("All ${all.size} together", s.ourWrong, most, 0, all.size + 1, look, true, first)
        all.forEachIndexed { i, m -> Standing(record.models[m].who, s.wrong[m], most, i + 1, all.size + 1, look, false, tall) }
    }
}

@Composable
fun RightPage(state: SkyState, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val s = h.skill()
    Sheet(look, RIGHT, s?.let { kept(it) } ?: "Nobody knows yet", top, low, named = true, from = true) {
        Say(if (s == null) stood(h) else together(h), words(17, 24), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp).goes(late = 1))
        if (s == null) return@Sheet
        Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp), late = 1) { Calendar(h, look) }
        Chapter("Days each one got wrong", look, 2)
        Goes(Modifier.padding(horizontal = 16.dp), late = 2) { Standings(h, look) }
        Say("Whoever’s been right counts for more. ${closest(h)}", words(16, 23), look.ink, Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp).goes(late = 3))
        Say(against(h), words(16, 23), look.ink, Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp).goes(late = 3))
    }
}

/** What the page is called, on its tile and at its top. */
const val RIGHT = "Who’s been right"
