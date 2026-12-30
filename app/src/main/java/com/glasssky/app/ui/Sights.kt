package com.glasssky.app.ui

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.tells
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/** A tap on what stands out there. Whether it was that. */
fun sightAt(at: Offset, state: SkyState, haptics: Haptics, density: Float): Boolean {
    val g = state.pane.engine.ground ?: return false
    val s = state.hours?.report?.sight?.takeIf { state.prefs.sights.value } ?: return false
    val x = at.x / density - g.x - s.mid * g.size
    val y = g.y - at.y / density
    if (abs(x) > 64f * g.size || y < -14f || y > s.tall * g.size + 10f) return false
    haptics.play(Feel.TAP)
    state.told = !state.told
    return true
}

/** How long it stays, in milliseconds. */
private const val STAYS = 7000L

/** What that is out there, on a small piece of glass at its foot. It goes away by itself, or when it's touched. */
@Composable
fun Told(state: SkyState, look: Look, behind: Behind, left: () -> Float) {
    val way = state.saying
    val s = state.hours?.report?.sight
    // Somewhere else, on another page, or after a while there's nothing to say about it any more.
    LaunchedEffect(s, state.page) { state.told = false }
    LaunchedEffect(state.told) {
        if (state.told) { way.animateTo(1f, spring(0.60f, 360f)); delay(STAYS); state.told = false } else way.animateTo(0f, spring(1f, 700f))
    }
    val g = state.pane.engine.ground
    val m = state.moment
    val r = state.hours?.report
    val u = state.hours?.units
    if (s == null || g == null || m == null || r == null || u == null || !state.told && way.value < 0.01f) return
    val says = tells(r, m.hour, u, state.pane.engine.lit)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val room = maxWidth.value - 32f
        Box(Modifier.layout { it, limits ->
            val p = it.measure(Constraints(maxWidth = minOf(292f, room).dp.roundToPx(), maxHeight = limits.maxHeight))
            layout(limits.maxWidth, limits.maxHeight) {
                val x = ((g.x + s.mid * g.size).dp.toPx() - p.width / 2f).coerceIn(16.dp.toPx(), (limits.maxWidth - p.width - 16.dp.toPx()).coerceAtLeast(16.dp.toPx()))
                val y = (g.y - 34f).dp.toPx() - p.height
                state.said = y
                p.place(x.roundToInt(), y.roundToInt())
            }
        }.graphicsLayer {
            val v = way.value
            fade((v * 1.7f).coerceIn(0f, 1f) * left())
            val k = 0.72f + 0.28f * v
            scaleX = k
            scaleY = k
            transformOrigin = TransformOrigin(0.5f, 1f)
        }.press("${s.name}. ${says.orEmpty()}", 0.97f) { state.told = false }) {
            Box(Modifier.matchParentSize().glass(behind, { look.floats() }, 24.dp))
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 11.dp, bottom = 13.dp).widthIn(min = 60.dp)) {
                Say(s.name, words(16, 22, FontWeight.SemiBold), look.on, lines = 2)
                if (says != null) Say(knit(says), words(14, 19), look.on)
            }
        }
    }
}

/** Whatever is written where that comes up makes way for it. */
@Composable
fun Modifier.yields(state: SkyState, spots: Spots): Modifier {
    val low = remember { mutableFloatStateOf(0f) }
    return onGloballyPositioned { low.floatValue = y(it, spots) + it.size.height }.graphicsLayer {
        val v = state.saying.value
        fade(if (v > 0f && low.floatValue > state.said) 1f - v * 1.7f else 1f)
    }
}
