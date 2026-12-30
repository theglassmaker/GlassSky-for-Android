package com.glasssky.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Nine
import kotlin.math.floor
import kotlin.math.roundToInt

/*
 * What the nine say, next to each other. Everything goes with the hour on the
 * bar: a light band runs through all of the rows where that is.
 */

/** As many hours as there are on the bar, from the first to the last. */
@Composable
fun rememberNine(h: Hours): Nine = remember(h) { Nine(h.report, h.moments.first().at / 3600 * 3600, SPAN + 1) }

/** What the signs in the rows stand for. */
const val SIGNS = "The bigger a dot, the more clouds. Bars are rain."
const val FIRST = "The ones at the top have been right here the most, so they count the most."

/** Who all of them are, and why they'd know anything about this place. */
fun whose(h: Hours): String = "Weather services all over the world each make their own forecast for ${h.report.place.name}."

internal fun number(n: Int): String = arrayOf("No", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine").getOrElse(n) { "$n" }

/**
 * What every one of them says: a dot for a dry hour, as big as there are
 * clouds in it, and a pill for a wet one that's as tall as there's rain.
 * Whoever sees this hour differently has a cookie at the front.
 */
@Composable
fun Strips(state: SkyState, h: Hours, nine: Nine, look: Look, modifier: Modifier = Modifier, tall: Dp = 41.dp, names: Dp = 146.dp, size: Int = 16) {
    val now = state.near
    Column(modifier.fill({ look.card }, Corners(26.dp)).padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
        Box {
            // Where the bar is, through all of them.
            Canvas(Modifier.matchParentSize()) {
                val x = names.toPx()
                val step = (this.size.width - x) / nine.hours
                val w = maxOf(step * 1.55f, 15.dp.toPx())
                drawRoundRect(look.step, Offset(x + step * (state.along.value + 0.5f) - w / 2, 0f), Size(w, this.size.height), CornerRadius(w / 2))
            }
            Column {
                for (m in nine.order) {
                    val odd = nine.odd(m, now)
                    val way by animateFloatAsState(if (odd) 1f else 0f, spring(0.6f, 320f), label = "odd")
                    Row(Modifier.fillMaxWidth().height(tall).semantics(mergeDescendants = true) { contentDescription = nine.models[m].let { "${it.who}, ${it.house}" } + if (odd) ", sees it differently" else "" }, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(names)) {
                            if (way > 0.01f) Canvas(Modifier.align(Alignment.CenterStart).width(11.dp).height(11.dp)) { drawPath(cookie(this.size, -90f).also { it.translate(Offset.Zero) }, look.hot, alpha = way.coerceIn(0f, 1f)) }
                            val name = nine.models[m]
                            Column(Modifier.padding(start = (16f * way).coerceAtLeast(0f).dp)) {
                                val weight = if (odd) FontWeight.SemiBold else FontWeight.Medium
                                if (tall >= 35.dp) {
                                    Say(name.land, words(size, size + 3, weight), look.ink, lines = 1)
                                    Say(name.house, words(if (name.house.length > 19) 12 else 13, 15), look.ink.copy(alpha = look.ink.alpha * 0.8f), lines = 1)
                                } else Say(if (name.house == name.land) name.land else "${name.house}, ${name.land}".takeIf { it.length < 17 } ?: name.house.takeIf { it.length < 17 } ?: name.land, words(size, size + 5, weight), look.ink, lines = 1)
                            }
                        }
                        Canvas(Modifier.weight(1f).fillMaxSize()) {
                            val step = this.size.width / nine.hours
                            val w = (step * 0.56f).coerceAtMost(9.dp.toPx())
                            val most = this.size.height - 9.dp.toPx()
                            for (i in 0 until nine.hours) {
                                val v = nine.rain[m][i]
                                if (v.isNaN()) continue
                                val x = step * (i + 0.5f)
                                if (v < 0.1f) nine.cloud[m][i].let { c -> if (c.isNaN()) 0.2f else c }.let { c -> drawCircle(look.ink, w * (0.17f + 0.38f * c), Offset(x, this.size.height / 2), alpha = 0.34f + 0.16f * c) }
                                else {
                                    // Twice as tall for four times as much.
                                    val t = w + (most - w) * kotlin.math.sqrt((v / 4f).coerceIn(0f, 1f))
                                    drawRoundRect(look.hot, Offset(x - w / 2, (this.size.height - t) / 2), Size(w, t), CornerRadius(w / 2))
                                }
                            }
                        }
                    }
                }
            }
        }
        Clock(h, nine.hours, look, Modifier.padding(start = names, top = 6.dp))
    }
}

/** A few of the hours, each under where it is. */
@Composable
private fun Clock(h: Hours, n: Int, look: Look, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    for (i in listOf(0, n / 4, n / 2, n * 3 / 4)) Say(h.moments.getOrNull(i)?.label.orEmpty(), words(12, 15, FontWeight.SemiBold), look.ink, lines = 1)
}

/** How warm they say it gets: as wide as they're apart, and what comes out of all of them in the middle. */
@Composable
fun Ribbon(state: SkyState, h: Hours, nine: Nine, look: Look, modifier: Modifier = Modifier, tall: Dp = 118.dp) {
    val u = h.units
    val ours = remember(h, nine) { FloatArray(nine.hours) { h.moments.getOrNull(it)?.hour?.temp ?: Float.NaN } }
    val low = remember(nine) { minOf(nine.low.filter { !it.isNaN() }.minOrNull() ?: 0f, ours.filter { !it.isNaN() }.minOrNull() ?: 0f) }
    val high = remember(nine) { maxOf(nine.high.filter { !it.isNaN() }.maxOrNull() ?: 1f, ours.filter { !it.isNaN() }.maxOrNull() ?: 1f) }
    val a = remember { Path() }
    Column(modifier.fill({ look.card }, Corners(26.dp)).padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 12.dp)) {
        val i = state.near.coerceIn(0, nine.hours - 1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Say(if (state.near == 0) "Right now" else h.moments.getOrNull(i)?.label.orEmpty(), words(15, 20), look.ink, lines = 1)
            val from = u.degrees(nine.low[i])
            val to = u.degrees(nine.high[i])
            Tell(if (nine.low[i].isNaN()) "" else if (from == to) "All of them: $to" else "$from to $to", words(15, 20, FontWeight.SemiBold), look.ink, lines = 1)
        }
        Canvas(Modifier.padding(top = 8.dp).fillMaxWidth().height(tall).semantics { contentDescription = "From ${u.degrees(low)} to ${u.degrees(high)}" }) {
            val edge = 9.dp.toPx()
            val step = (size.width - 2 * edge) / (nine.hours - 1)
            fun x(k: Float) = edge + step * k
            fun y(t: Float) = edge + (size.height - 2 * edge) * (1f - (t - low) / (high - low).coerceAtLeast(4f))
            fun at(of: FloatArray, k: Float): Float {
                val n = floor(k).toInt().coerceIn(0, of.size - 1)
                val p = of[n]
                val q = of[(n + 1).coerceAtMost(of.size - 1)]
                return if (q.isNaN()) p else p + (q - p) * (k - n).coerceIn(0f, 1f)
            }
            fun line(of: FloatArray, back: Boolean, first: Boolean) {
                val all = if (back) (of.size - 1) downTo 0 else 0 until of.size
                var last: Offset? = null
                for (k in all) {
                    if (of[k].isNaN()) continue
                    val p = Offset(x(k.toFloat()), y(of[k]))
                    val l = last
                    if (l == null) { if (first) a.moveTo(p.x, p.y) else a.lineTo(p.x, p.y) } else a.cubicTo((l.x + p.x) / 2, l.y, (l.x + p.x) / 2, p.y, p.x, p.y)
                    last = p
                }
            }
            a.rewind()
            line(nine.high, false, true)
            line(nine.low, true, false)
            a.close()
            // Where they all agree there's still something to see. It's in one piece, or it would be lighter where it overlaps.
            val body = look.step.copy(alpha = 1f)
            drawContext.canvas.saveLayer(Rect(-20f, -20f, size.width + 20f, size.height + 20f), androidx.compose.ui.graphics.Paint().apply { alpha = look.step.alpha })
            drawPath(a, body)
            drawPath(a, body, style = Stroke(7.dp.toPx(), join = StrokeJoin.Round))
            drawContext.canvas.restore()
            a.rewind()
            line(ours, false, true)
            drawPath(a, look.hot, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            val k = state.along.value.coerceIn(0f, nine.hours - 1f)
            val r = 10.dp.toPx()
            drawPath(cookie(Size(r * 2, r * 2), -90f + state.along.value / 3f * 51.43f).also { it.translate(Offset(x(k) - r, y(at(ours, k)) - r)) }, look.hot)
        }
        Clock(h, nine.hours, look, Modifier.padding(top = 6.dp))
    }
}
