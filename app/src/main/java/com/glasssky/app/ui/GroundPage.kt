package com.glasssky.app.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Moment
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The snow that lies on the ground: a stick with a mark for every centimeter
 * or half an inch stands in it, and it gets higher and lower with the hours.
 */

/** What the stick goes up to: a little more than the most there'll be. */
private fun scaleOf(h: Hours): Pair<Int, Int> {
    val most = h.report.hours.maxOf { h.details.lies(it) }
    // A number at every so many, and how many there are in all.
    val step = if (h.details.lieSign == "in") (if (most > 20) 10 else if (most > 8) 5 else 2) else (if (most > 80) 25 else if (most > 30) 10 else 5)
    return step to max(if (step == 2) 2 else 1, kotlin.math.ceil((most * 1.12f + 0.2f * step) / step).toInt()) * step
}

/**
 * The stick and what's around it. On the tile that's all of [at], and on the
 * page [top] and [ground] say where the stick begins and where it goes into
 * the ground. [p] is how much of a page this is already, and [much] how high
 * the snow is, in parts of the stick.
 */
private fun DrawScope.stake(at: Rect, p: Float, top: Float, ground: Float, much: Float, scale: Int, step: Int, stick: Color, marks: Color, snow: Color, back: Color, path: Path, pen: Paint?) {
    val u = density
    val a = at.top + mix(0f, top, p)
    val g = at.bottom - mix(0f, size.height - ground, p)
    val w = mix(13f, 40f, p) * u
    val x = at.left + at.width * mix(0.5f, 0.74f, p) - w / 2
    drawRoundRect(stick, Offset(x, a), Size(w, at.bottom - a), CornerRadius(w / 2 * mix(0.75f, 0.42f, p)))
    fun y(part: Float) = g - (g - a - mix(3f, 18f, p) * u) * part
    val n = if (p < 0.5f) 4 else scale
    for (i in 1..n) {
        val large = p >= 0.5f && i % step == 0
        val long = w * (if (large) 0.34f else mix(0.42f, 0.20f, p))
        val t = mix(2f, if (large) 3f else 2f, p) * u
        // On a stick with many of them only every other one has room.
        if (!large && p >= 0.5f && (y(0f) - y(1f)) / scale < 5 * u) continue
        drawRoundRect(marks, Offset(x + w - long - w * 0.10f, y(i / n.toFloat()) - t / 2), Size(long, t), CornerRadius(t / 2), alpha = if (large) 1f else 0.62f)
        if (large && pen != null) {
            pen.alpha = (255 * soft(0.6f, 1f, p)).toInt()
            drawContext.canvas.nativeCanvas.drawText("$i", x + w * 0.30f, y(i / n.toFloat()) + pen.textSize * 0.35f, pen)
        }
    }
    if (much <= 0.004f) return
    val level = y(much).coerceAtMost(g - mix(4f, 3f, p) * u)
    for (k in 1 downTo 0) {
        path.rewind()
        path.moveTo(at.left - 4, at.bottom + 4)
        var q = at.left - 4
        while (q <= at.right + 12) {
            val s = (q - at.left) / at.width
            // Wind has been over it, and it lies a little higher against the stick.
            path.lineTo(q, level - p * u * (k * 9f + (5.5f - k) * sin(s * 6.1f + 0.5f + k * 2.2f) + 2.6f * sin(s * 14f + k) + 5f * kotlin.math.exp(-((q - x - w / 2) / (w * 1.1f)).let { it * it })))
            q += 8f
        }
        path.lineTo(at.right + 12, at.bottom + 4)
        path.close()
        if (k == 0) drawPath(path, snow) else if (p > 0f) drawPath(path, back, alpha = p)
    }
}

/** The one on the tile. */
@Composable
fun Stick(state: SkyState, h: Hours, look: Look) {
    val scale = remember(h) { scaleOf(h) }
    val path = remember { Path() }
    val box = remember { Path() }
    val under = solid(look)
    Box(Modifier.size(50.dp, 48.dp).drawBehind {
        clipPath(box.box(size, 12.dp.toPx(), 12.dp.toPx(), 12.dp.toPx(), 12.dp.toPx())) {
            drawRect(look.bar, alpha = 0.16f)
            stake(Rect(Offset.Zero, size), 0f, 0f, size.height, state.flow { h.details.lies(it.hour) } / scale.second, scale.second, scale.first, look.bar, under, lerp(under, look.bar, 0.42f), under, path, null)
        }
    })
}

/** The page's own ground: snow from one side to the other, the stick in it, and the number standing on it. */
@Composable
fun Snowed(state: SkyState, h: Hours, look: Look, foot: Dp, start: Dp, top: () -> Float) {
    val (step, scale) = remember(h) { scaleOf(h) }
    val path = remember { Path() }
    val clock = rememberSeconds()
    val d = LocalDensity.current
    val u = d.density
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, spring(0.7f, 70f)) }
    val face = LocalFontFamilyResolver.current.resolve(words(13, 16).fontFamily, FontWeight.SemiBold, FontStyle.Normal).value as Typeface
    val pen = remember(face, look) { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = with(d) { 13f * u * fontScale.coerceAtMost(1.15f) }; color = look.onHot.toArgb(); textAlign = Paint.Align.CENTER } }
    val own = look.page.copy(alpha = 1f)
    val snow = if (look.light) lerp(own, Color.White, 0.88f) else lerp(own, look.bar, 0.52f)
    val back = if (look.light) lerp(own, Color.White, 0.52f) else lerp(own, look.bar, 0.30f)
    fun much() = state.flow { h.details.lies(it.hour) }.let { if (it.isNaN()) 0f else it } / scale * rise.value
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val ground = (maxHeight - foot).value * u - 24 * u
        fun level() = ground - (ground - top() - 18 * u) * much()
        Turns(Modifier.fillMaxSize(), Part.SIGN) { at, p -> stake(at, p, top(), ground, much(), scale, step, lerp(look.bar, look.hot, soft(0f, 0.7f, p)), lerp(solid(look), look.onHot, soft(0f, 0.7f, p)), snow, back, path, pen) }
        // It's coming down in that hour as well.
        Canvas(Modifier.fillMaxSize().goes(late = 3)) {
            val t = clock.floatValue
            val falls = state.flow { if (it.hour.wet && it.hour.snow) 1f else 0f }
            if (falls < 0.02f) return@Canvas
            val from = top() - 30 * u
            for (i in 0 until 34) {
                val q = chance(i * 17 + 3)
                val way = (chance(i * 7 + 1) + t * (0.055f + 0.05f * q)) % 1f
                val y = from + (level() - from) * way
                val x = size.width * chance(i * 31 + 9) + 14 * u * sin(t * (0.5f + q) + i)
                drawCircle(if (look.light) Color.White else look.bar, (1.8f + 2.2f * q) * u, Offset(x, y), alpha = falls * (0.55f + 0.4f * q) * min(1f, min(way * 8f, (1f - way) * 12f)))
            }
        }
        val type = round(82f, 86f, (-0.04f).em)
        val tall = highOf(type)
        Rolling({ state.flow { h.details.lies(it.hour).let { v -> if (v < 0.5f) 0f else v } } }, h, type, look.ink, Modifier.offset { IntOffset(start.roundToPx(), (level() - 22 * u - tall.toPx()).roundToInt()) }.goes(late = 1), sign = h.details.lieSign, signStyle = words(28, 32, FontWeight.SemiBold))
    }
}

/** What there is to know about it besides how high it is right now. */
fun snowFacts(h: Hours, m: Moment): List<Fact> {
    val r = h.report
    val d = h.details
    val i = r.index(m.at)
    fun much(v: Float) = "${if (v < 0.5f) 0 else v.roundToInt()} ${d.lieSign}"
    val now = d.lies(m.hour)
    val then = r.hours.getOrNull(i + 24)?.let { d.lies(it) - now }?.roundToInt() ?: 0
    val most = r.hours.drop(i).take(com.glasssky.app.data.Details.SOON).maxBy { d.lies(it) }
    return listOf(
        Fact("A day ago", much(d.lies(r.hours[max(0, i - 24)]))),
        Fact("In 24 hours", if (then > 0) "+$then ${d.lieSign}" else if (then < 0) "−${-then} ${d.lieSign}" else "Same"),
        Fact("Highest", much(d.lies(most)), h.words.which(most.at, true).let { if (it == "today" || it == "tonight" || it == "last night") null else it.removeSuffix(" night") })
    )
}

@Composable
fun GroundPage(state: SkyState, m: Moment, look: Look, top: Dp, low: Dp) {
    val h = state.hours ?: return
    val facts = remember { Foot() }
    val u = LocalDensity.current.density
    val (big, more) = h.details.snow(m.at)
    Box(Modifier.fillMaxSize()) {
        Snowed(state, h, look, barLow(low) + BAR.dp, 24.dp) { facts.at + 26 * u }
        Column(Modifier.fillMaxSize().padding(top = top)) {
            Heading(look, GROUND, big, true)
            Goes(Modifier.padding(start = 24.dp, end = 30.dp, top = 8.dp).heightIn(min = 48.dp), late = 1) { Tell(more, words(17, 24), look.ink) }
            Goes(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), late = 2) { Trio(snowFacts(h, m), look) }
            Spacer(Modifier.height(1.dp).measures(facts, top))
        }
    }
}

/** What the page is called, on its tile and at its top. */
const val GROUND = "On the ground"
