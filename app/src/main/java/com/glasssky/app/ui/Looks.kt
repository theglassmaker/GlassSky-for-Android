package com.glasssky.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasssky.app.data.Theme
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Sky
import com.glasssky.app.widget.Painter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Small windows, for the list of places and for picking a look: painted once, by what paints the widgets too. */
object Stills {
    private val one = Mutex()
    private val kept = object : LruCache<String, ImageBitmap>(24 * 1024) { override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height / 256 }

    fun kept(key: String): ImageBitmap? = kept.get(key)
    suspend fun paint(context: Context, key: String, theme: Theme, flat: Boolean, how: suspend Painter.() -> Bitmap): ImageBitmap = kept.get(key) ?: one.withLock {
        kept.get(key) ?: withContext(Dispatchers.Default) { Painter(context.applicationContext, theme, flat).how().also { it.prepareToDraw() }.asImageBitmap() }.also { kept.put(key, it) }
    }
}

/** What there is to paint, and by which name it's kept. */
class Still(val key: String, val theme: Theme, val flat: Boolean, val how: suspend Painter.() -> Bitmap)

/** How sharp they are. More than that nobody sees at this size. */
val fine: Float @Composable get() = LocalDensity.current.density.coerceAtMost(2.5f)

/**
 * Paints the ones that are about to be needed while nobody's waiting for
 * them, one at a time and with a pause in between: every one of them keeps the
 * phone busy for as long as a few frames take.
 */
@Composable
fun Ahead(all: List<Still>) {
    val context = LocalContext.current
    LaunchedEffect(all.map { it.key }) {
        delay(1800)
        for (s in all) if (Stills.kept(s.key) == null) {
            Stills.paint(context, s.key, s.theme, s.flat, s.how)
            delay(160)
        }
    }
}

/** One of them, once it's there. Until then it's whatever was there before. */
@Composable
fun rememberStill(key: String, theme: Theme, flat: Boolean, how: suspend Painter.() -> Bitmap): ImageBitmap? {
    val context = LocalContext.current
    var up by remember { mutableStateOf(Stills.kept(key)) }
    LaunchedEffect(key) {
        // Not while the page that it's on is still opening.
        if (up == null && Stills.kept(key) == null) delay(140)
        up = Stills.paint(context, key, theme, flat, how)
    }
    return up
}

/** One of them, filling whatever it's in. It comes in softly unless it's been there before. */
@Composable
fun Painted(s: Still, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.FillBounds) {
    val pic = rememberStill(s.key, s.theme, s.flat, s.how)
    val come = remember { Animatable(if (pic != null) 1f else 0f) }
    LaunchedEffect(pic != null) { if (pic != null) come.animateTo(1f, tween(260)) }
    if (pic != null) Image(pic, null, modifier.fillMaxSize().graphicsLayer { fade(come.value) }, contentScale = scale)
}

/** Sample windows in the three themes. */
fun themed(t: Theme, drawn: Boolean, temp: String, w: Float, h: Float, d: Float) = Still("theme ${t.name} $drawn $temp ${w.toInt()} ${h.toInt()}", t, drawn) { sample(w, h, d, temp) }

/** What it's like out there right now, the way it looks and drawn. */
fun kind(scene: Scene, drawn: Boolean, w: Float, h: Float, d: Float) = Still("kind ${scene.key()} $drawn ${w.toInt()} ${h.toInt()}", Theme.ORIGINAL, drawn) { view(w, h, d, scene) }

/** The window at a place, with what stands there on its right. It's never so fogged up that nobody can see that. */
fun card(scene: Scene, theme: Theme, drawn: Boolean, w: Float, h: Float, d: Float, sights: Boolean) = Still("place ${scene.key()} ${if (sights) scene.sight?.id else null} ${scene.lamp?.color} $theme $drawn ${w.toInt()} ${h.toInt()}", theme, drawn) {
    view(w, h, d, scene.copy(fog = scene.fog * 0.45f, wet = scene.wet * 0.4f, pour = scene.pour * 0.6f), com.glasssky.app.sky.Ground(w * 0.70f, h + 6f, (h - 6f) / 207f))
}

/** How warm the sample windows say it is. */
fun SkyState.sampled() = prefs.units.value.degrees(12f)

/** What's out there right now, without anything on the glass that would hide it. */
fun SkyState.bare() = (hours?.moments?.firstOrNull()?.scene ?: Scene(Sky.CLEAR)).copy(fog = 0f, wet = 0f)

/** The part of a scene that can be seen in a small window, for telling whether two of them look the same. */
fun Scene.key() = "$sky ${(cover * 8).toInt()} ${(fog * 4).toInt()} ${(wet * 4).toInt()} ${(pour * 4).toInt()} ${(snow * 4).toInt()} ${(sun.along * 12).toInt()} ${(moon.along * 12).toInt()} ${(moon.ahead / 12).toInt()}"

/** Which of the three it is, and whether its weather looks real or drawn: each as a little window that shows it. [each] is what goes around one, for a remote, and [about] around what's said about the one that's on. */
@Composable
fun Looks(state: SkyState, look: Look, tall: Dp = 176.dp, inset: Dp = 16.dp, about: @Composable (@Composable () -> Unit) -> Unit = { it() }, each: @Composable (key: String, on: () -> Unit, content: @Composable () -> Unit) -> Unit = { _, _, c -> c() }) {
    val theme by state.prefs.theme.collectAsState()
    val drawn by state.prefs.drawn.collectAsState()
    val temp = state.sampled()
    Row(Modifier.fillMaxWidth().padding(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        for (t in Theme.entries) Box(Modifier.weight(1f)) {
            each("theme-${t.name}", { state.prefs.set(t) }) { Sample(t.title, t == theme, look, tall, { w, h, d -> themed(t, drawn, temp, w, h, d) }) { state.prefs.set(t) } }
        }
    }
    about { Tell(if (state.tv) theme.far else theme.about, words(15, 21), look.ink, Modifier.padding(start = inset + 8.dp, end = inset + 14.dp, top = 12.dp)) }
}

/**
 * In Original every card can have a color of its own, or all of them the same.
 * That's a question only that theme has, so it unfolds under it.
 */
@Composable
fun Cards(state: SkyState, look: Look, tall: Dp = 118.dp, inset: Dp = 16.dp, each: @Composable (key: String, on: () -> Unit, content: @Composable () -> Unit) -> Unit = { _, _, c -> c() }) {
    val theme by state.prefs.theme.collectAsState()
    val drawn by state.prefs.drawn.collectAsState()
    val colors by state.prefs.colors.collectAsState()
    val open by animateFloatAsState(if (theme == Theme.ORIGINAL) 1f else 0f, spring(0.86f, 320f), label = "cards")
    if (open < 0.004f && theme != Theme.ORIGINAL) return
    val scene = state.bare()
    val own = remember(scene.sky) { lookOf(scene.sky, Theme.ORIGINAL) }
    Row(
        Modifier.fillMaxWidth().layout { it, limits ->
            val p = it.measure(limits)
            layout(p.width, (p.height * open.coerceIn(0f, 1f)).roundToInt()) { p.placeWithLayer(0, 0) { fade(open.coerceIn(0f, 1f).let { x -> x * x }) } }
        }.padding(start = inset, end = inset, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        for (c in listOf(true, false)) Box(Modifier.weight(1f)) {
            each("cards-$c", { state.prefs.setColors(c) }) { Sample(if (c) "Colorful cards" else "Plain cards", c == colors, look, tall, { w, h, k -> kind(scene, drawn, w, h, k) }, { few(own.copy(many = if (c) 1f else 0f)) }) { state.prefs.setColors(c) } }
        }
    }
}

/** Four small cards, with what's on them only hinted at. */
private fun DrawScope.few(look: Look) {
    val gap = 5.dp.toPx()
    val edge = 12.dp.toPx()
    val w = (size.width - 2 * edge - gap) / 2
    val h = (size.height - 2 * edge - gap) / 2
    for ((i, b) in listOf(Block.RAIN, Block.WIND, Block.SUN, Block.FEELS).withIndex()) {
        val at = Offset(edge + (i % 2) * (w + gap), edge + (i / 2) * (h + gap))
        drawRoundRect(look.tile(b), at, Size(w, h), CornerRadius(13.dp.toPx()))
        val strong = look.bar(b)
        val d = (h * 0.46f).coerceAtMost(w * 0.30f)
        drawCircle(strong, d / 2, at + Offset(9.dp.toPx() + d / 2, h / 2))
        val x = at.x + 9.dp.toPx() + d + 7.dp.toPx()
        val room = at.x + w - 10.dp.toPx() - x
        val t = 5.dp.toPx()
        for (n in 0..1) drawRoundRect(look.ink, Offset(x, at.y + h / 2 + (if (n == 0) -t - 1.5.dp.toPx() else 1.5.dp.toPx())), Size(room * (if (n == 0) 0.86f else if (i % 2 == 0) 0.52f else 0.64f), t), CornerRadius(t / 2), alpha = if (n == 0) 0.82f else 0.34f)
    }
}

@Composable
fun Kinds(state: SkyState, look: Look, tall: Dp = 118.dp, inset: Dp = 16.dp, each: @Composable (key: String, on: () -> Unit, content: @Composable () -> Unit) -> Unit = { _, _, c -> c() }) {
    val theme by state.prefs.theme.collectAsState()
    val drawn by state.prefs.drawn.collectAsState()
    val scene = state.bare()
    Row(Modifier.fillMaxWidth().padding(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        for (d in listOf(false, true)) Box(Modifier.weight(1f)) {
            each("kind-$d", { state.prefs.setDrawn(d) }) { Sample(if (d) "Material" else "Realistic", d == drawn, look, tall, { w, h, k -> kind(scene, d, w, h, k) }) { state.prefs.setDrawn(d) } }
        }
    }
}

/** A little window with a name. The one that's picked has a cookie on it. */
@Composable
private fun Sample(name: String, on: Boolean, look: Look, tall: Dp, still: (Float, Float, Float) -> Still, over: (DrawScope.() -> Unit)? = null, pick: () -> Unit) {
    val way by animateFloatAsState(if (on) 1f else 0f, spring(0.52f, 420f), label = "picked")
    val sharp = fine
    val path = remember { Path() }
    Column(Modifier.press("$name${if (on) ", picked" else ""}", 0.95f) { pick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(tall)) {
            val s = still(maxWidth.value, maxHeight.value, sharp)
            Box(Modifier.fillMaxSize().drawWithContent {
                // The one that's picked is rounder.
                val r = (22f + 12f * way).dp.toPx()
                clipPath(path.box(size, r, r, r, r)) {
                    drawRect(look.card)
                    this@drawWithContent.drawContent()
                    over?.invoke(this)
                }
            }) { Painted(s) }
            Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(34.dp).graphicsLayer { scaleX = way; scaleY = way; alpha = way.coerceIn(0f, 1f) }.cookie({ look.hot }, { -90f + 60f * way }), contentAlignment = Alignment.Center) { Sign(Glyphs.check, look.onHot, 17.dp) }
        }
        Say(name, words(14, 20, FontWeight.SemiBold), look.ink, Modifier.padding(top = 9.dp).fillMaxWidth(), lines = 1, align = TextAlign.Center)
    }
}
