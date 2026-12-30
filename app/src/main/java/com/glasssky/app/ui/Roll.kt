package com.glasssky.app.ui

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.glasssky.app.data.Moment
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign

/** Numbers in here are there already, and don't run in: they've only come along from somewhere else. */
val LocalStill = androidx.compose.runtime.staticCompositionLocalOf { false }

/** How wide each digit is in one size of one typeface, and how high they stand. */
private class Wheel(face: Typeface, val px: Float, space: Float, signFace: Typeface, signPx: Float) {
    val pen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = face; textSize = px }
    val small = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = signFace; textSize = signPx }
    val gap = space * px
    val wide = FloatArray(10) { pen.measureText("$it") + gap }
    val minus = pen.measureText("−") + gap
    val dot = pen.measureText(".") + gap
    val high: Float = Rect().let { pen.getTextBounds("0", 0, 1, it); it.height().toFloat() - it.bottom * 1.6f }
    private var tint = 0
    private var edges: Shader? = null

    /** The color of digits that are on their way, which ends softly a little past the ones that stand still at [y]. So they never get in the way of what's written below. */
    fun edges(argb: Int, y: Float): Shader {
        val c = argb or 0xFF000000.toInt()
        edges?.let { if (tint == c) return it }
        val none = c and 0xFFFFFF
        return LinearGradient(0f, y - high * 1.28f, 0f, y + high * 0.28f, intArrayOf(none, c, c, none), floatArrayOf(0f, 0.154f, 0.846f, 1f), Shader.TileMode.CLAMP).also { edges = it; tint = c }
    }
}

/** The columns of a number that's on its way to another one, the last digit first. */
private class Columns {
    val from = IntArray(8)
    val to = IntArray(8)
    val way = FloatArray(8)
    /** How much of a column there is: a new one opens up while it rolls in. */
    val much = FloatArray(8)
    var n = 0
    var minus = 0f

    fun set(v: Float, least: Int) {
        val a = abs(v)
        var m = floor(a + 0.0001f).toInt()
        var f = (a - m).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        minus = if (v < 0) a.coerceIn(0f, 1f) else 0f
        n = 0
        while (n < 8) {
            val d = m % 10
            from[n] = d
            to[n] = (d + 1) % 10
            way[n] = f
            much[n] = if (n < least || m > 0) 1f else f
            n++
            f = if (d == 9) f else 0f
            m /= 10
            if (m == 0 && f == 0f && n >= least) break
        }
    }

    val rolls: Boolean get() { for (i in 0 until n) if (way[i] > 0f) return true; return false }

    fun wide(w: Wheel, point: Int): Float {
        var x = minus * w.minus + if (point > 0) w.dot else 0f
        for (i in 0 until n) x += much[i] * (w.wide[from[i]] + (w.wide[to[i]] - w.wide[from[i]]) * way[i])
        return x
    }
}

/**
 * A number that rolls over to the next one, digit by digit. It always goes all
 * the way: however slowly a finger goes from one hour to the next, there's
 * never half of one digit and half of another standing there. When it's
 * another number altogether it runs there, and the first time it runs in.
 *
 * It's as high as its digits and [room] times that above and below them.
 */
@Composable
fun Rolling(value: () -> Float, key: Any?, style: TextStyle, color: Color, modifier: Modifier = Modifier, sign: String = "", signStyle: TextStyle? = null, point: Int = 0, room: Float = 0.12f, comes: Boolean = true) {
    val d = LocalDensity.current
    val fonts = LocalFontFamilyResolver.current
    fun face(s: TextStyle) = fonts.resolve(s.fontFamily, s.fontWeight ?: FontWeight.Normal, FontStyle.Normal).value as Typeface
    val a = face(style)
    val b = face(signStyle ?: style)
    val px = with(d) { style.fontSize.toPx() }
    val signPx = with(d) { (signStyle ?: style).fontSize.toPx() }
    val space = style.letterSpacing.let { if (it.isSpecified && it.isEm) it.value else 0f }
    val wheel = remember(a, b, px, signPx, space) { Wheel(a, px, space, b, signPx) }
    val columns = remember { Columns() }
    val runs = comes && !LocalStill.current
    val from by rememberUpdatedState(value)
    val at = remember { Animatable(value().let { if (it.isNaN()) 0f else it.roundToInt().toFloat().let { v -> if (runs) v - (3f + abs(v) * 0.06f).coerceAtMost(9f) else v } }, 0.003f) }
    // Whether there's anything to say at all.
    var none by remember { mutableStateOf(value().isNaN()) }
    LaunchedEffect(key) {
        snapshotFlow { from().let { if (it.isNaN()) null else it.roundToInt().toFloat() } }.collectLatest { to ->
            none = to == null
            if (to == null) return@collectLatest
            // From far away it only runs the last part of it.
            if (abs(to - at.value) > 40f) at.snapTo(to - 40f * sign(to - at.value))
            at.animateTo(to, spring(0.94f, 210f))
        }
    }
    fun now(): Float = if (none) Float.NaN else at.value
    val signWide = if (sign.isEmpty()) 0f else wheel.small.measureText(sign) + if (signStyle != null) px * 0.10f else 0f
    val least = if (point > 0) point + 1 else 1
    Spacer(modifier.layout { it, _ ->
        val v = now()
        columns.set(if (v.isNaN()) 0f else v, least)
        val w = (columns.wide(wheel, point) + signWide).roundToInt().coerceAtLeast(0)
        val h = (wheel.high * (1 + 2 * room)).roundToInt()
        val p = it.measure(Constraints.fixed(w, h))
        layout(w, h) { p.place(0, 0) }
    }.drawBehind {
        val v = now()
        if (v.isNaN()) return@drawBehind
        columns.set(v, least)
        val argb = color.toArgb()
        val solid = argb ushr 24
        drawIntoCanvas {
            val c = it.nativeCanvas
            val y = wheel.high * (1 + room)
            val pitch = wheel.high * 0.62f
            var x = 0f
            wheel.pen.color = argb
            wheel.pen.shader = if (columns.rolls) wheel.edges(argb, y) else null
            if (columns.minus > 0f) {
                wheel.pen.alpha = (solid * columns.minus).toInt()
                c.drawText("−", x - (1 - columns.minus) * wheel.minus * 0.4f, y, wheel.pen)
                x += columns.minus * wheel.minus
            }
            for (i in columns.n - 1 downTo 0) {
                val f = columns.way[i]
                val w = wheel.wide[columns.from[i]] + (wheel.wide[columns.to[i]] - wheel.wide[columns.from[i]]) * f
                val much = columns.much[i]
                fun digit(d: Int, at: Float, seen: Float) {
                    if (seen <= 0.004f) return
                    wheel.pen.alpha = (solid * seen).toInt().coerceIn(0, 255)
                    c.drawText(D, d, 1, x + (w - wheel.wide[d]) / 2, y + at * pitch, wheel.pen)
                }
                if (much > 0.01f) {
                    if (much >= 1f || f <= 0f) digit(columns.from[i], -f, (1 - f) * (1 - f * 0.35f))
                    digit(columns.to[i], 1 - f, f * (0.65f + 0.35f * f))
                }
                x += w * much
                if (point > 0 && i == point) {
                    wheel.pen.alpha = solid
                    c.drawText(".", x, y, wheel.pen)
                    x += wheel.dot
                }
            }
            if (sign.isNotEmpty()) {
                wheel.small.color = argb
                c.drawText(sign, x + if (signStyle != null) px * 0.10f else 0f, y, wheel.small)
            }
        }
    })
}

private val D = "0123456789".toCharArray()

/** How high a [Rolling] number is in this type. */
@Composable
fun highOf(style: TextStyle, room: Float = 0.12f): androidx.compose.ui.unit.Dp {
    val d = LocalDensity.current
    val face = LocalFontFamilyResolver.current.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal, FontStyle.Normal).value as Typeface
    val px = with(d) { style.fontSize.toPx() }
    return remember(face, px, d.density) { with(d) { (Wheel(face, px, 0f, face, px).high * (1 + 2 * room)).toDp() } }
}

/** Something that changes with the hours, for wherever the bar is between two of them. */
fun SkyState.flow(of: (Moment) -> Float): Float {
    val m = hours?.moments ?: return Float.NaN
    val p = along.value.coerceIn(0f, (m.size - 1).toFloat())
    val i = floor(p).toInt().coerceIn(0, (m.size - 2).coerceAtLeast(0))
    val a = of(m[i])
    val b = of(m.getOrElse(i + 1) { m[i] })
    return if (a.isNaN()) b else if (b.isNaN()) a else a + (b - a) * (p - i)
}
