package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Day
import kotlinx.coroutines.delay
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** How high the row of days is: with how likely it rains there's one line more. */
fun daysHigh(h: Hours?, letters: Float = 1f): Float = (if (h != null && h.report.days.any { h.words.percent(it.sure) >= 20 }) 162f else 146f) + (letters.coerceAtLeast(1f) - 1f) * 86f

/**
 * The next ten days in a row: how warm and how cold it gets in each, as bars
 * that hang at their own height, and a cookie on the day that the window
 * shows. A tap puts another day on the window, and the cookie rolls there.
 */
@Composable
fun Days(state: SkyState, look: Look, corners: Corners, modifier: Modifier = Modifier, steer: Steer? = null, seen: ((androidx.compose.ui.geometry.Rect) -> Unit)? = null, all: Boolean = false) {
    val h = state.hours ?: return
    val days = h.report.days
    val at = days.indexOfFirst { it.date == (state.day ?: days.first().date) }.coerceAtLeast(0)
    val way by animateFloatAsState(at.toFloat(), spring(0.66f, 240f), label = "day")
    val least = days.minOf { it.low }
    val most = days.maxOf { it.high }
    val wet = days.any { h.words.percent(it.sure) >= 20 }
    val far = rememberScrollState()
    val path = remember { Path() }
    val fs = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val high = daysHigh(h, fs).dp
    BoxWithConstraints(modifier.fillMaxWidth().height(high).pane({ look.tile(Block.DAYS) }, corners, look).drawWithContent {
        // What scrolls stays in its tile.
        clipPath(path.box(size, corners.topLeft.toPx(), corners.topRight.toPx(), corners.bottomRight.toPx(), corners.bottomLeft.toPx())) { this@drawWithContent.drawContent() }
    }.let { if (all) it else it.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithContent {
        // The one that's cut off fades out, on whichever side there's more.
        drawContent()
        val w = 30.dp.toPx()
        val l = (far.value / w).coerceIn(0f, 1f)
        val r = ((far.maxValue - far.value) / w).coerceIn(0f, 1f)
        if (l > 0f) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(0f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 1f - l), 1f to androidx.compose.ui.graphics.Color.Black, endX = w), size = Size(w, size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        if (r > 0f) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(0f to androidx.compose.ui.graphics.Color.Black, 1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 1f - r), startX = size.width - w, endX = size.width), Offset(size.width - w, 0f), Size(w, size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    } }.pointerInput(state) {
        // A finger that goes sideways here moves the days, and isn't wiping the window.
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            state.pane.busy = true
            waitForUpOrCancellation()
            state.pane.busy = false
        }
    }) {
        // All that fit, and half of the next one: that says there are more.
        val each: Dp = if (all) (maxWidth - 12.dp) / days.size else ((maxWidth - 6.dp) / 6.5f).coerceIn(50.dp, 62.dp)
        val px = with(LocalDensity.current) { each.toPx() }
        val see = constraints.maxWidth
        LaunchedEffect(at) {
            if (all) return@LaunchedEffect
            val x = at * px + px * 0.1f
            val to = if (x < far.value + px) x - px else if (x + 2 * px > far.value + see) x + 2 * px - see else return@LaunchedEffect
            far.animateScrollTo(to.roundToInt().coerceAtLeast(0), spring(0.9f, 200f))
        }
        Box((if (all) Modifier else Modifier.horizontalScroll(far)).padding(horizontal = 6.dp).height(high)) {
            Box(Modifier.offset(x = (each - 44.dp) / 2, y = (15 + 16 * fs).dp).size(44.dp).graphicsLayer { translationX = way * px }.cookie({ look.bubble }, { -90f + way * 154.3f }))
            Row {
                for ((i, d) in days.withIndex()) {
                    val grow = remember(h.report.place.id) { Animatable(0f) }
                    LaunchedEffect(h.report.place.id) { delay(40L * i); grow.animateTo(1f, spring(0.58f, 150f)) }
                    Column(
                        Modifier.width(each).fillMaxHeight().let { if (steer == null) it else it.steer(steer, "day$i", 0.06f, seen = seen) { state.show(d.date) } }
                            .press(says(h, d, i), 0.92f, Feel.STOP) { state.show(d.date) }.padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val lit = steer?.glow("day$i")?.value ?: 0f
                        Say(if (i == 0) "Today" else d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US), words(13, 16, FontWeight.SemiBold), lerp(look.ink, look.hot, lit * 0.0f), lines = 1, align = TextAlign.Center)
                        Box(Modifier.padding(top = 3.dp).size(44.dp).drawBehind { if (lit > 0.01f) drawCircle(look.bubble, size.width / 2 * lit.coerceAtMost(1f), alpha = 0.5f * lit.coerceIn(0f, 1f)) }, contentAlignment = Alignment.Center) { Sign(Glyphs.of(d.glyph), lerp(look.ink, look.onBubble, (1f - abs(way - i)).coerceIn(0f, 1f)), 24.dp) }
                        if (wet) Say(h.words.percent(d.sure).let { if (it >= 20) "$it%" else "" }, words(12, 14, FontWeight.SemiBold), look.bar, Modifier.height((15 * fs).dp), lines = 1)
                        Span(d, h, least, most, look) { grow.value }
                    }
                }
            }
        }
    }
}

private fun says(h: Hours, d: Day, i: Int) = "${if (i == 0) "Today" else d.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}, ${h.units.degrees(d.low)} to ${h.units.degrees(d.high)}, ${h.words.percent(d.sure)} percent chance of ${if (d.snow) "snow" else "rain"}"

/** How warm and how cold a day gets: a bar, with the numbers right above and below it. */
@Composable
private fun Span(d: Day, h: Hours, least: Float, most: Float, look: Look, grow: () -> Float) {
    val room = 30f
    val fs = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val line = 18f * fs
    val all = (most - least).coerceAtLeast(6f)
    val top = (most - d.high) / all * room
    val low = (most - d.low) / all * room
    Box(Modifier.fillMaxWidth().height((70 + 36 * (fs - 1)).dp)) {
        val s = words(14, 17, FontWeight.SemiBold)
        Say(h.units.degrees(d.high), s, look.ink, Modifier.fillMaxWidth().offset(x = 1.5.dp).graphicsLayer { translationY = top.dp.toPx() * grow(); fade(grow()) }, lines = 1, align = TextAlign.Center)
        Box(Modifier.fillMaxWidth().height((70 + 36 * (fs - 1)).dp).drawBehind {
            val w = 8.dp.toPx()
            val a = line.dp.toPx() + top.dp.toPx() * grow()
            val b = (line.dp.toPx() + (low.dp.toPx() + 3.dp.toPx()) * grow()).coerceAtLeast(a + w)
            drawRoundRect(look.bar, Offset((size.width - w) / 2, a), Size(w, b - a), CornerRadius(w / 2))
        })
        Say(h.units.degrees(d.low), s, look.ink.copy(alpha = look.ink.alpha * 0.78f), Modifier.fillMaxWidth().offset(x = 1.5.dp).graphicsLayer { translationY = maxOf((line + 3).dp.toPx() + low.dp.toPx() * grow(), (line + 10).dp.toPx() + top.dp.toPx() * grow()); fade(grow()) }, lines = 1, align = TextAlign.Center)
    }
}
