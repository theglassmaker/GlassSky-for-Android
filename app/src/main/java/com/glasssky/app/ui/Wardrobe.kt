package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Wear
import kotlin.math.min
import kotlin.math.roundToInt

/** On the tile there's only the one thing that matters most. */
@Composable
fun Hanger(h: Hours, m: Moment, look: Look) {
    val put = remember(h, m.at) { h.details.wear(m.at, 1) }.firstOrNull() ?: return
    val pop = rememberPop(put.what)
    Box(Modifier.size(48.dp).cookie({ look.bar }, { -90f }).semantics { contentDescription = put.what.title }, contentAlignment = Alignment.Center) {
        Sign(Clothes.of(put.what), solid(look), 28.dp, Modifier.graphicsLayer { scaleX = pop(); scaleY = pop() })
    }
}

/** It jumps a little when it's something else. */
@Composable
private fun rememberPop(what: Any): () -> Float {
    val way = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(what) {
        if (first[0]) first[0] = false else {
            way.snapTo(0.55f)
            way.animateTo(1f, spring(0.42f, 420f))
        }
    }
    return { way.value }
}

/**
 * What to wear for the next hours. The most important thing is large, on the
 * cookie that was on the tile, and the rest is next to it with when it's
 * needed. All of it goes with the hour on the bar.
 */
@Composable
fun Wardrobe(h: Hours, m: Moment, look: Look, modifier: Modifier, most: Dp = 212.dp) = BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
    val all = remember(h, m.at) { h.details.wear(m.at) }
    val first = all.firstOrNull() ?: return@BoxWithConstraints
    val size = min(min(maxWidth.value * 0.47f, maxHeight.value), most.value).coerceAtLeast(96f)
    val path = remember { Path() }
    val pop = rememberPop(first.what)
    // Smaller letters and cookies where there's little room.
    val z = (size / 172f).coerceIn(0.74f, 1.16f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((20 * z).dp)) {
        Turns(Modifier.size(size.dp).semantics { contentDescription = first.what.title }) { at, p ->
            drawPath(round(at, -90f, path, look), lerp(look.bar, look.hot, soft(0f, 0.8f, p)))
            val w = at.width * mix(28f / 48f, 0.60f, p) * pop()
            val c = at.center
            drawContext.canvas.save()
            drawContext.transform.translate(c.x - w / 2, c.y - w / 2)
            drawContext.transform.scale(w / 24f, w / 24f, Offset.Zero)
            drawPath(Clothes.of(first.what), lerp(solid(look), look.onHot, soft(0.1f, 0.8f, p)))
            drawContext.canvas.restore()
        }
        Column(verticalArrangement = Arrangement.spacedBy((11 * z).dp)) {
            Goes(late = 1) {
                Column(Modifier.padding(start = 4.dp, bottom = 2.dp)) {
                    Say(first.what.title, words((21 * z).roundToInt(), (26 * z).roundToInt(), FontWeight.SemiBold), look.ink, lines = 1)
                    h.details.once(first, m.at)?.let { Say(it, words((15 * z).roundToInt(), (19 * z).roundToInt()), look.ink, lines = 1) }
                }
            }
            all.drop(1).forEachIndexed { i, put -> key(put.what) {
                val comes = remember { Animatable(0.6f) }
                LaunchedEffect(Unit) { comes.animateTo(1f, spring(0.5f, 380f)) }
                Goes(late = 2 + i) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((11 * z).dp)) {
                        Box(Modifier.size((46 * z).dp).graphicsLayer { scaleX = comes.value; scaleY = comes.value }.cookie({ look.step }, { -90f + i * 17f }, flat = true), contentAlignment = Alignment.Center) { Sign(Clothes.of(put.what), look.ink, (27 * z).dp) }
                        Column {
                            Say(put.what.title, words((17 * z).roundToInt(), (21 * z).roundToInt()), look.ink, lines = 1)
                            h.details.once(put, m.at)?.let { Say(it, words((14 * z).roundToInt(), (17 * z).roundToInt()), look.ink.copy(alpha = look.ink.alpha * 0.80f), lines = 1) }
                        }
                    }
                }
            } }
        }
    }
}
