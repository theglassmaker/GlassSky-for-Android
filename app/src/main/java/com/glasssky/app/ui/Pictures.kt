package com.glasssky.app.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Details.Kind
import com.glasssky.app.data.Hour
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Speed
import com.glasssky.app.data.Theme
import com.glasssky.app.data.Towns
import com.glasssky.app.data.far
import com.glasssky.app.sky.Shape
import com.glasssky.app.sky.Sight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * What there is to see on a page. Each has a picture of its own that says the
 * same as the number does: the wind goes around its compass, damp air fills
 * the page with water, and the farther you can see, the more hills there are.
 * Most of them are what's in the corner of the tile, only bigger.
 */

/** Seconds, for what moves by itself. It only goes on while somebody looks. */
@Composable
fun rememberSeconds(): FloatState {
    val t = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var was = 0L
        while (true) withFrameNanos { n ->
            if (was != 0L) t.floatValue += ((n - was) / 1e9f).coerceIn(0f, 0.05f)
            was = n
        }
    }
    return t
}

/** Turns to where it should point, and always the short way. */
@Composable
fun rememberTurn(to: Float): State<Float> {
    val held = remember { floatArrayOf(to) }
    val goal = remember(to) { (held[0] + ((to - held[0]) % 360f + 540f) % 360f - 180f).also { held[0] = it } }
    return animateFloatAsState(goal, spring(0.55f, 120f), label = "turn")
}

/** Always the same for the same number, and between 0 and 1. */
internal fun chance(i: Int): Float {
    var x = i * 0x27d4eb2d
    x = x xor (x ushr 15)
    x *= 0x2c1b3c6d
    x = x xor (x ushr 12)
    return (x and 0xffff) / 65536f
}

/** What's written on something in a tile's strong color. */
internal fun solid(look: Look) = if (look.theme == Theme.SEA) lerp(look.tile.copy(alpha = 1f), look.page, 0.4f) else look.tile.copy(alpha = 1f)

/** A cookie where [at] is, or a pebble in Sea Glass. */
internal fun DrawScope.round(at: Rect, turn: Float, path: Path, look: Look): Path =
    (if (look.theme == Theme.SEA) with(Sea) { outline(at.size, Tumble.Pebble, path, seed = 2f, turn = turn / 154f) } else cookie(at.size, turn, path)).also { it.translate(at.topLeft) }

// Wind.

/** How far a gust has got, from 0 to 1. They come fast, die down slowly, and never quite when you'd expect one. */
private fun blast(t: Float): Float {
    fun one(t: Float, every: Float, long: Float): Float { val x = (t % every) / long; return if (x > 1f) 0f else if (x < 0.2f) x / 0.2f else ((1 - x) / 0.8f).let { it * it } }
    return max(one(t + 2.2f, 6.3f, 2.8f), 0.7f * one(t + 5f, 9.7f, 2.4f))
}

private class Blow { var way = 0f; var last = -1f }

/**
 * The air on its way over the page: as fast as it is out there, in the
 * direction that it goes, and around whatever's in [hole]. It keeps [from]
 * under the words [until] where the facts begin, so that both can be read.
 */
@Composable
private fun Streams(state: SkyState, look: Look, turn: State<Float>, clock: FloatState, hole: () -> Rect, from: () -> Float, until: () -> Float, modifier: Modifier) {
    val blow = remember { Blow() }
    val path = remember { Path() }
    val d = LocalDensity.current.density
    val pens = remember(d) { List(3) { Stroke((2.4f + it * 1.2f) * d, cap = StrokeCap.Round, join = StrokeJoin.Round) } }
    Canvas(modifier) {
        val t = clock.floatValue
        val wind = state.flow { it.hour.wind }.let { if (it.isNaN()) 0f else it }
        val most = state.flow { it.hour.gust }.let { if (it.isNaN()) wind else max(it, wind) }
        val g = blast(t)
        val v = wind + (most - wind) * g
        if (blow.last >= 0f) blow.way += (t - blow.last).coerceIn(0f, 0.05f) * (9f + v * 25f) * d
        blow.last = t
        val h = hole()
        val a = h.minDimension / 2 + 8 * d
        val to = Math.toRadians(turn.value.toDouble())
        val ex = sin(to).toFloat()
        val ey = -cos(to).toFloat()
        val reach = hypot(size.width, size.height) * 0.62f
        val gap = 25 * d
        val n = (reach / gap).toInt()
        val long = (20f + v * 9f).coerceAtMost(170f) * d
        val all = 2 * reach + long
        val steps = (long / (9 * d)).toInt().coerceIn(3, 16)
        for (i in -n - 1..n) {
            val r = chance(i * 31 + 7)
            val y0 = (i + 0.5f + (r - 0.5f) * 0.5f) * gap
            for (k in 0..1) {
                val q = chance(i * 57 + k * 113 + 3)
                val head = (blow.way * (0.72f + 0.56f * r) + (k + q * 0.8f) / 2f * all) % all - reach
                path.rewind()
                var y = 0f
                for (j in 0..steps) {
                    val s = head - long + long * j / steps
                    // What air does when something round is in its way.
                    y = y0 * (1 + a * a / (s * s + y0 * y0))
                    if (abs(s) < 4 * a && abs(y0) < 4 * a) {
                        y = max(abs(y0), sqrt(max(0f, a * a - s * s)) + 2 * d)
                        val u = abs(y0)
                        repeat(5) {
                            val w = s * s + y * y
                            y = max(y - (y * (1 - a * a / w) - u) / (1 - a * a * (s * s - y * y) / (w * w)).coerceAtLeast(0.2f), sqrt(max(0f, a * a - s * s)))
                        }
                        if (y0 < 0) y = -y
                    }
                    val px = h.center.x + ex * s - ey * y
                    val py = h.center.y + ey * s + ex * y
                    if (j == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                val hy = h.center.y + ey * (head - long / 2) + ex * y
                val seen = min(soft(from() - 30 * d, from() + 26 * d, hy), 1f - soft(until() - 44 * d, until() + 10 * d, hy))
                if (seen > 0.01f) drawPath(path, look.bar, (0.24f + 0.24f * q + 0.12f * g) * seen, pens[(r * 2.99f).toInt()])
            }
        }
    }
}

/** An arrow that points up, [s] wide, with its middle at 0. */
private fun arrow(path: Path, s: Float) = path.apply {
    rewind()
    moveTo(0f, -s * 0.46f)
    lineTo(s * 0.40f, s * 0.42f)
    lineTo(0f, s * 0.20f)
    lineTo(-s * 0.40f, s * 0.42f)
    close()
}

/** The page that a picture is on: where the picture is on it, how far down there's something to read, and where the facts begin. */
@Stable
class Scenery {
    internal var page: LayoutCoordinates? = null
    var picture by mutableStateOf(Rect.Zero)
    var words by mutableFloatStateOf(0f)
    var facts by mutableFloatStateOf(0f)
    fun place(of: LayoutCoordinates): Rect = page?.takeIf { it.isAttached && of.isAttached }?.localBoundingBoxOf(of, false) ?: Rect.Zero
}

/** The wind around its compass, all over the page. */
@Composable
fun WindBack(state: SkyState, m: Moment, look: Look, on: Scenery) = Streams(state, look, rememberTurn(m.hour.dir + 180f), rememberSeconds(), { on.picture }, { on.words }, { if (on.facts > on.picture.top) on.facts else Float.MAX_VALUE }, Modifier.fillMaxSize().goes())

/** The arrow goes where the wind does, and trembles when there's a gust. */
@Composable
fun WindPicture(state: SkyState, h: Hours, m: Moment, look: Look, on: Scenery, modifier: Modifier, most: Dp = 280.dp) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val size = min(min(maxWidth.value - 76f, maxHeight.value - 52f), most.value).coerceAtLeast(96f)
    val turn = rememberTurn(m.hour.dir + 180f)
    val clock = rememberSeconds()
    val path = remember { Path() }
    val u = h.units
    Box(Modifier.size((size + 50).dp)) {
        for ((i, t) in listOf("N", "E", "S", "W").withIndex()) Say(t, words(14, 18, FontWeight.SemiBold), look.ink.copy(alpha = look.ink.alpha * 0.72f), Modifier.align(listOf(Alignment.TopCenter, Alignment.CenterEnd, Alignment.BottomCenter, Alignment.CenterStart)[i]).goes(late = 1), lines = 1)
    }
    Box(Modifier.size(size.dp).onGloballyPositioned { on.picture = on.place(it) }, contentAlignment = Alignment.Center) {
        Turns(Modifier.fillMaxSize()) { at, p ->
            val g = blast(clock.floatValue)
            val more = state.flow { it.hour.gust - it.hour.wind }.let { if (it.isNaN()) 0f else it.coerceIn(0f, 12f) }
            val way = turn.value + g * more * 0.55f * sin(clock.floatValue * 17f) * p
            drawPath(round(at, way - 90f, path, look), lerp(look.bar, look.step, soft(0f, 0.7f, p)))
            val s = at.width * mix(25f / 48f, 0.15f, p)
            rotate(way, at.center) {
                translate(at.center.x, at.center.y - at.width * mix(0f, 0.385f, p)) {
                    val color = lerp(solid(look), look.bar, soft(0.1f, 0.7f, p))
                    arrow(path, s)
                    drawPath(path, color)
                    drawPath(path, color, style = Stroke(s * 0.10f, join = StrokeJoin.Round))
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Rolling({ state.flow { (it.hour.wind * u.speed.times).roundToInt().toFloat() } }, h, round(size * 0.36f, size * 0.36f, (-0.03f).em), look.ink, Modifier.goes(Part.NUMBER))
            Say(u.speed.sign, words((size * 0.085f).roundToInt().coerceAtLeast(14), (size * 0.11f).roundToInt().coerceAtLeast(18), FontWeight.SemiBold), look.ink, Modifier.goes(late = 1))
        }
    }
}

// Humidity.

/** How a phone is held: how much further down the water is on its right side, for each step to that side. */
@Composable
private fun rememberLean(): FloatArray {
    val context = LocalContext.current
    val view = LocalView.current
    val lean = remember { floatArrayOf(0f) }
    DisposableEffect(context) {
        val all = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val one = all?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: all?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val ear = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val (x, y) = when (view.display?.rotation) { Surface.ROTATION_90 -> -e.values[1] to e.values[0]; Surface.ROTATION_270 -> e.values[1] to -e.values[0]; Surface.ROTATION_180 -> -e.values[0] to -e.values[1]; else -> e.values[0] to e.values[1] }
                // Lying flat it has no side that's down.
                lean[0] = (x / max(abs(y), 4.5f)).coerceIn(-0.34f, 0.34f)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        if (one != null) all?.registerListener(ear, one, SensorManager.SENSOR_DELAY_GAME)
        onDispose { all?.unregisterListener(ear) }
    }
    return lean
}

private class Slosh { var at = 0f; var speed = 0f; var last = -1f }

/** A glass, a little narrower at its foot. [foot] is how round it is down there, and [thin] how much narrower on each side. */
private fun Path.glass(r: Rect, rim: Float, foot: Float, thin: Float): Path = apply {
    rewind()
    val c = min(foot, min(r.height, r.width) * 0.46f)
    val t = min(rim, r.height * 0.3f)
    // Where the sides are, a bit above the corners.
    val x = thin * (1f - c / r.height.coerceAtLeast(1f))
    moveTo(r.left + t, r.top)
    lineTo(r.right - t, r.top)
    quadraticTo(r.right, r.top, r.right - thin * t / r.height, r.top + t)
    lineTo(r.right - x, r.bottom - c)
    quadraticTo(r.right - thin, r.bottom, r.right - thin - c, r.bottom)
    lineTo(r.left + thin + c, r.bottom)
    quadraticTo(r.left + thin, r.bottom, r.left + x, r.bottom - c)
    lineTo(r.left + thin * t / r.height, r.top + t)
    quadraticTo(r.left, r.top, r.left + t, r.top)
    close()
}

/** Water in a glass: two waves that never quite lie still, and lean when the phone does. */
private fun DrawScope.water(path: Path, r: Rect, y: Float, sec: Float, lean: Float, color: Color, much: Float, seed: Float = 0f) {
    val u = density
    for (n in 0..1) {
        path.rewind()
        path.moveTo(r.left - 2, r.bottom + 2)
        var x = r.left - 2
        while (x <= r.right + 6) {
            val s = (x - r.left) / (150 * u)
            path.lineTo(x, y + n * 4 * u + (2.6f + n) * u * sin(s * 5.2f + sec * (0.9f + n * 0.35f) + n * 2.1f + seed) + (x - r.center.x) * lean)
            x += 6f
        }
        path.lineTo(r.right + 6, r.bottom + 2)
        path.close()
        drawPath(path, color, alpha = (if (n == 0) 0.44f else 0.40f) * much)
    }
}

/**
 * Two glasses with the same water in them. The one on the left is the air out
 * there, as tall as there's room for water in it, and the other one is the same
 * air in a warm room, or in a cool one. Between the two it's dotted, all along
 * the water.
 */
@Composable
fun DampPicture(state: SkyState, h: Hours, look: Look, modifier: Modifier) = BoxWithConstraints(modifier) {
    val clock = rememberSeconds()
    val lean = rememberLean()
    val slosh = remember { Slosh() }
    val u = h.units
    val d = h.details
    val W = maxWidth.value
    val under = 30f
    val over = 14f
    val tall = (maxHeight.value - under - over).coerceAtLeast(60f)
    val wide = min((W - 48f - 44f) / 2, 178f)
    val apart = min(W - 48f - 2 * wide, 84f)
    val left = (W - 2 * wide - apart) / 2
    val right = left + wide + apart
    val density = LocalDensity.current.density
    fun room() = d.room(state.flow { it.hour.temp }, state.flow { it.hour.humid.toFloat() }.let { if (it.isNaN()) 0f else it })
    // The one that can hold more is as tall as there's room for.
    fun highs(): Pair<Float, Float> = room().holds.let { k -> (if (k < 1f) max(tall * k, 30f) else tall) to (if (k > 1f) max(tall / k, 30f) else tall) }
    val path = remember { Path() }
    val body = remember { Path() }
    // On a humid day the numbers are in the water, so at night that's darker than what's strong there: they're white.
    val wet = if (look.light) look.bar else lerp(look.bar, look.page, 0.48f)
    fun DrawScope.fill(r: Rect, much: Float, p: Float, seed: Float) {
        // Only the tile it comes from has corners like that.
        body.glass(r, mix(17f, 7f, p) * density, mix(17f, 26f, p) * density, mix(0f, 9f, p) * density)
        drawPath(body, look.card, alpha = p)
        clipPath(body) { water(path, r, r.bottom - r.height * mix(0.86f, 0.965f, p) * much.coerceIn(0f, 1f), clock.floatValue, slosh.at, lerp(look.bar, wet, p), mix(0.32f, 1f, p), seed) }
    }
    // It's one drawing that moves the water in both.
    fun swing() {
        val sec = clock.floatValue
        val dt = if (slosh.last < 0f) 0f else (sec - slosh.last).coerceIn(0f, 0.05f)
        slosh.last = sec
        // A spring that takes its time.
        repeat(2) {
            slosh.speed += ((lean[0] - slosh.at) * 34f - slosh.speed * 2.6f) * dt / 2
            slosh.at += slosh.speed * dt / 2
        }
    }
    Turns(Modifier.offset(left.dp, over.dp).size(wide.dp, tall.dp)) { at, p ->
        swing()
        val q = room()
        val g = highs().first / tall
        fill(Rect(at.left, at.bottom - at.height * mix(1f, g, p), at.right, at.bottom), q.outside, p, 0f)
    }
    Canvas(Modifier.fillMaxSize().padding(top = over.dp).goes(late = 1)) {
        val q = room()
        val (a, b) = highs()
        val r = Rect(right * density, (tall - b) * density, (right + wide) * density, tall * density)
        fill(r, q.inside, 1f, 2.4f)
        // Between 40 and 60 percent is what people are comfortable in.
        clipPath(body.glass(r, 7f * density, 26f * density, 9f * density)) { drawRect(if (look.light) look.bar else look.ink, Offset(r.left, r.bottom - r.height * 0.965f * 0.60f), Size(r.width, r.height * 0.965f * 0.20f), alpha = if (look.light) 0.16f else 0.13f) }
        // The water is as high in both of them, as long as all of it fits.
        val y = (tall - a * 0.965f * q.outside.coerceIn(0f, 1f)) * density
        val less = 1f - soft(0.94f, 1f, q.inside)
        if (less > 0f) {
            var x = (left + wide + 7f) * density
            val step = 8.4f * density
            val n = ((right - 7f) * density - x).div(step).toInt()
            x += ((right - 7f) * density - x - n * step) / 2
            for (i in 0..n) drawCircle(look.ink, 1.9f * density, Offset(x + i * step, y), alpha = 0.55f * less)
        }
    }
    val size = min(62f, wide * 0.40f)
    val type = round(size, size * 1.1f, (-0.03f).em)
    // On the rim of its glass, or inside of it if that's as high as there's room for.
    fun Modifier.rim(x: Float, high: Dp, top: () -> Float) = this.offset { IntOffset((x * density).roundToInt(), (over * density + max(top() * density - high.toPx() - 6 * density, 12 * density)).roundToInt()) }
    Box(Modifier.rim(left, highOf(type)) { tall - highs().first }.width(wide.dp), contentAlignment = Alignment.TopCenter) { Box(Modifier.goes(Part.NUMBER)) { CourseLabel(state, h, Kind.DAMP, look, size) } }
    val small = round(size * 0.62f, size * 0.68f, (-0.03f).em)
    Box(Modifier.rim(right, highOf(small)) { tall - highs().second }.width(wide.dp).goes(late = 2), contentAlignment = Alignment.TopCenter) {
        Rolling({ (room().inside * 100f).coerceAtMost(100f) }, h, small, look.ink, sign = "%", comes = false)
    }
    val band = 0.965f * 0.5f
    Box(Modifier.offset { IntOffset((right * density).roundToInt(), ((over + tall - highs().second * band) * density - 9.dp.toPx()).roundToInt()) }.width(wide.dp).height(18.dp).graphicsLayer { fade(soft(92f, 120f, highs().second)) }.goes(late = 2), contentAlignment = Alignment.Center) {
        Say("Comfortable", words(14, 18, FontWeight.SemiBold), look.ink, lines = 1)
    }
    val m = state.moment
    if (m != null) for ((x, t) in listOf(left to "Outside, ${u.degrees(m.hour.temp)}", right to "Inside, ${u.degrees(d.room(m.hour.temp, 50f).temp)}"))
        Box(Modifier.offset(x.dp, (over + tall + 8f).dp).width(wide.dp).goes(late = 1), contentAlignment = Alignment.Center) { Tell(t, words(15, 20, FontWeight.SemiBold), look.ink, lines = 1) }
}

// UV.

private val Burn = listOf(Color(0xFF8BDC8F), Color(0xFFFFD84D), Color(0xFFFFB055), Color(0xFFFF7A68), Color(0xFFB98CFF))
private val Steps5 = floatArrayOf(0f, 2.5f, 5.5f, 7.5f, 10.5f, 12.5f)

/** Half a ring with the five steps there are, and a cookie on the one that it is. */
@Composable
fun SunPicture(state: SkyState, h: Hours, look: Look, modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val wide = min(min(maxWidth.value - 40f, (maxHeight.value - 8f) / 0.60f), 380f)
    val high = wide * 0.60f
    val path = remember { Path() }
    Box(Modifier.size(wide.dp, high.dp)) {
        Turns(Modifier.fillMaxSize()) { at, p ->
            val u = density
            val t = mix(9f * u, wide * 0.088f * u, p)
            val r = (at.width - t) / 2
            val c = Offset(at.center.x, at.top + r + t / 2)
            val v = state.flow { it.hour.uv }.let { if (it.isNaN()) 0f else it.coerceIn(0f, 12.5f) }
            val box = Size(2 * r, 2 * r)
            val from = c - Offset(r, r)
            val q = soft(0.1f, 0.75f, p)
            // The small one goes up to 11, and has only one color.
            val along = mix((v / 11f).coerceAtMost(1f), v / 12.5f, p)
            if (q < 1f) {
                drawArc(look.bar, 180f, 180f, false, from, box, 0.26f * (1 - q), Stroke(t, cap = StrokeCap.Round))
                if (along > 0.004f) drawArc(look.bar, 180f, 180f * along, false, from, box, 1f - q, Stroke(t, cap = StrokeCap.Round))
            }
            if (q > 0f) for (i in 0..4) {
                val a = 180f + Steps5[i] / 12.5f * 180f + if (i == 0) 0f else 1.1f
                val b = 180f + Steps5[i + 1] / 12.5f * 180f - if (i == 4) 0f else 1.1f
                val on = 180f + 180f * along
                drawArc(Burn[i], a, b - a, false, from, box, q * (if (look.light) 0.42f else 0.34f), Stroke(t))
                if (on > a) drawArc(Burn[i], a, min(on, b) - a, false, from, box, q, Stroke(t))
                if (i == 0 || i == 4) (if (i == 0) a else b).let { e ->
                    val k = Math.toRadians(e.toDouble())
                    // Only the half that sticks out.
                    drawArc(Burn[i], if (i == 0) 0f else 0f, 180f, true, c + Offset((cos(k) * r).toFloat() - t / 2, (sin(k) * r).toFloat() - t / 2), Size(t, t), q * (if (i == 0 && v > 0.05f || i == 4 && v > 12.4f) 1f else if (look.light) 0.42f else 0.34f))
                }
            }
            val k = PI.toFloat() * (1f + along)
            val big = mix(16f * u, t * 1.62f, p)
            val at2 = c + Offset(cos(k) * r, sin(k) * r)
            if (p < 0.5f) drawCircle(look.bar, big / 2, at2) else drawPath(round(Rect(at2 - Offset(big / 2, big / 2), Size(big, big)), along * 300f - 90f, path, look), if (look.theme == Theme.SEA) look.tint else look.ink)
        }
        // Where one step ends and the next begins, right inside the ring.
        for ((v, t) in listOf(2.5f to "3", 5.5f to "6", 7.5f to "8", 10.5f to "11")) {
            val a = PI * (1 + v / 12.5)
            val r = wide * (0.5f - 0.088f) - 15f
            Box(Modifier.offset((wide * 0.5f + r * cos(a).toFloat() - 14f).dp, (wide * 0.5f + r * sin(a).toFloat() - 9f).dp).size(28.dp, 18.dp).graphicsLayer { fade(soft(0.7f, 1.5f, abs(v - state.flow { it.hour.uv }.let { if (it.isNaN()) 0f else it }))) }.goes(late = 2), contentAlignment = Alignment.Center) { Say(t, words(14, 18, FontWeight.SemiBold), look.ink.copy(alpha = look.ink.alpha * 0.75f), lines = 1) }
        }
        Rolling({ state.flow { h.details.whole(Kind.UV, it.hour) } }, h, round(wide * 0.30f, wide * 0.30f, (-0.04f).em), look.ink, Modifier.align(Alignment.BottomCenter).padding(bottom = (high * 0.05f).dp).goes(Part.NUMBER))
    }
}

/** How long bare skin lasts in the sun, from the lightest to the darkest. It takes about this much light, in joules on a square meter. */
private val Skins = listOf(Color(0xFFF7DCCB) to 200f, Color(0xFFF1C5A5) to 250f, Color(0xFFDDA37A) to 300f, Color(0xFFBE8154) to 450f, Color(0xFF8A583A) to 600f, Color(0xFF573624) to 1000f)

private fun lasts(much: Float, uv: Float): String {
    if (uv.isNaN() || uv < 0.5f) return "–"
    val m = com.glasssky.app.data.Details.burns(uv, much)
    return if (m < 58) "${(m / 5).roundToInt().coerceAtLeast(1) * 5} min" else if (m < 285) (m / 30).roundToInt().let { "${it / 2}${if (it % 2 == 1) "½" else ""} h" } else "All day"
}

/** Six kinds of skin, and how long each of them takes to burn at this hour. While there's no sun it's about the strongest hour there is. */
@Composable
fun SkinRow(h: Hours, m: Moment, look: Look, modifier: Modifier = Modifier, dot: Dp = 34.dp) = Column(modifier.fill({ look.card }, Corners(26.dp)).padding(horizontal = 10.dp, vertical = 13.dp)) {
    val best = h.moments.maxBy { if (it.hour.uv.isNaN()) 0f else it.hour.uv }
    val then = m.hour.uv < 0.5f && best.hour.uv >= 0.5f
    // At night that's about another day, and that has to be said.
    val day = if (h.report.local(best.at).toLocalDate() == h.report.local(m.at).toLocalDate()) "today" else "tomorrow"
    Tell(if (then) "Until bare skin burns, $day at ${best.label}" else "Until bare skin burns", words(14, 18), look.ink, Modifier.padding(start = 8.dp), lines = 1)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        for ((c, much) in Skins) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(dot).drawBehind { drawCircle(c) })
            Tell(lasts(much, (if (then) best else m).hour.uv), words(13, 16, FontWeight.SemiBold), look.ink, lines = 1)
        }
    }
}

// Clouds.

/** A flat cloud with its foot at [y], [w] wide. */
private fun heap(path: Path, x: Float, y: Float, w: Float, seed: Int) = with(path) {
    val h = w * 0.36f
    val a = 0.28f + 0.10f * chance(seed)
    addRoundRect(androidx.compose.ui.geometry.RoundRect(x, y - h * 0.44f, x + w, y, CornerRadius(h * 0.22f)))
    addOval(Rect(Offset(x + w * a, y - h * 0.58f), h * 0.42f))
    addOval(Rect(Offset(x + w * (a + 0.28f), y - h * 0.48f), h * (0.30f + 0.08f * chance(seed + 1))))
    addOval(Rect(Offset(x + w * 0.16f, y - h * 0.30f), h * 0.25f))
    addOval(Rect(Offset(x + w * 0.81f, y - h * 0.28f), h * 0.24f))
}

/** Many small ones next to each other, smaller toward the end. */
private fun flock(path: Path, x: Float, y: Float, w: Float, seed: Int) {
    for (r in 0..2) {
        val n = 6 - r
        for (i in 0 until n) {
            val q = chance(seed * 17 + r * 7 + i)
            val b = w * (0.078f + 0.030f * q) * (1f - 0.07f * i) * (1f - 0.10f * r)
            val cx = x + w * (0.10f + 0.09f * r + i * 0.158f + 0.025f * (q - 0.5f))
            val cy = y - b * 0.6f - r * w * 0.088f - w * 0.012f * chance(seed + i * 3)
            path.addOval(Rect(cx - b, cy - b * 0.58f, cx + b, cy + b * 0.58f))
        }
    }
}

/** Ice, drawn out by the wind up there. */
private fun wisp(path: Path, x0: Float, y0: Float, w: Float, seed: Int) = with(path) {
    for (i in 0..3) {
        val y = y0 - i * w * 0.056f
        val x = x0 + w * (0.02f + 0.10f * chance(seed * 11 + i) + 0.05f * i)
        val l = w * (0.62f + 0.26f * chance(seed * 5 + i))
        val b = w * 0.018f
        moveTo(x, y)
        cubicTo(x + l * 0.35f, y - w * 0.035f - b, x + l * 0.62f, y + w * 0.022f - b, x + l, y - w * 0.075f)
        cubicTo(x + l * 0.64f, y + w * 0.022f + b, x + l * 0.36f, y - w * 0.03f + b, x, y)
        close()
    }
}

/** The sky from the side: ice at the top, flocks in the middle and heaps at the bottom, and as much of each as there is. */
@Composable
fun CloudPicture(state: SkyState, h: Hours, m: Moment, look: Look, on: Scenery, modifier: Modifier) = BoxWithConstraints(modifier.onGloballyPositioned { on.picture = on.place(it) }) {
    val clock = rememberSeconds()
    val path = remember { Path() }
    val miles = h.units.speed == Speed.MPH
    val rows = listOf("High up" to if (miles) "Above 20,000 ft" else "Above 6 km", "In the middle" to if (miles) "From 6,500 ft" else "From 2 km", "Low" to "Down to the ground")
    val each = maxHeight / 3
    // If nobody says how high they are, they're somewhere in the middle.
    val known = !m.hour.low.isNaN()
    fun layer(x: Hour, i: Int): Float = (if (i == 0) x.high else if (i == 1) x.middle else x.low).let { if (it.isNaN()) (if (i == 1) x.cloud else 0f) else it }
    Canvas(Modifier.fillMaxSize().goes(late = 1)) {
        val t = clock.floatValue
        val u = density
        val band = size.height / 3
        val color = if (look.light) Color.White else lerp(look.ink, look.bar, 0.25f)
        // They come and go at the edges of the screen. Where there are words next to them, they have to do that sooner.
        val ends = if (on.picture.left > 12 * u) (64 * u / size.width).coerceAtMost(0.4f).let { e -> val none = color.copy(alpha = 0f); androidx.compose.ui.graphics.Brush.horizontalGradient(0f to none, e * 0.2f to none, e to color, 1f - e to color, 1f to none) } else null
        for (i in 0..2) {
            val v = state.flow { layer(it.hour, i) }.coerceIn(0f, 1f)
            val foot = band * (i + 1)
            // Where one layer ends and the next begins.
            drawLine(look.ink, Offset(24 * u, foot), Offset(size.width - 24 * u, foot), 1.5f * u, StrokeCap.Round, androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1f, 7 * u)), alpha = 0.34f)
            val wind = state.flow { it.hour.wind }.let { if (it.isNaN()) 2f else it }
            val pace = (6f + min(wind, 14f) * 1.5f) * floatArrayOf(1.9f, 1.25f, 0.9f)[i] * u
            // What's written there has the upper part of it.
            val room = (band - (if (band < 64 * u) 27 else 50) * u).coerceAtLeast(24 * u)
            val w0 = min(room * floatArrayOf(2.9f, 2.5f, 2.05f)[i], size.width * 0.50f)
            val all = size.width + 2 * w0
            val n = 9
            path.rewind()
            for (k in 0 until n) {
                // They come in one after the other, the ones between two others last.
                val turn = floatArrayOf(0f, 5f, 2f, 7f, 1f, 6f, 3f, 8f, 4f)[k]
                val seen = ((v - 0.03f) * (n + 0.4f) - turn * 0.96f).coerceIn(0f, 1f)
                if (seen <= 0.02f) continue
                val q = chance(k * 19 + i * 5 + 2)
                val w = w0 * (0.78f + 0.36f * q) * seen
                val x = ((k.toFloat() / n + i * 0.13f) * all + t * pace * (0.90f + 0.20f * q)) % all - w0 + w0 * (1 - seen) / 2
                val y = foot - (if (i == 2) 9 * u else 13 * u) - (room * 0.16f) * chance(k * 23 + i)
                when (i) { 0 -> wisp(path, x, y, w, k); 1 -> flock(path, x, y, w, k); else -> heap(path, x, y, w, k) }
            }
            // All of a layer in one go, so that nothing shows where two of them meet.
            val much = if (look.light) floatArrayOf(0.86f, 0.78f, 0.88f)[i] else floatArrayOf(0.40f, 0.34f, 0.40f)[i]
            if (ends == null) drawPath(path, color, alpha = much) else drawPath(path, ends, alpha = much)
        }
        // Somebody's up there anyway, and leaves a cloud of his own behind where there's enough water for it.
        val s = (t + 1.5f) % 17f / 11f
        if (s < 1f) {
            val x = -60 * u + s * (size.width + 200 * u)
            val y = 50 * u + (band - 50 * u) * (0.62f - 0.34f * s)
            val wet = 0.35f + 0.65f * state.flow { layer(it.hour, 0) }.coerceIn(0f, 1f)
            drawLine(androidx.compose.ui.graphics.Brush.linearGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = 0.85f)), Offset(x - 150 * u * wet, y + 9 * u * wet), Offset(x - 12 * u, y)), Offset(x - 150 * u * wet, y + 9 * u * wet), Offset(x - 12 * u, y + 0.6f * u), 2.6f * u, StrokeCap.Round)
            translate(x, y) { rotate(-5f, Offset.Zero) { plane(path, 9f * u); drawPath(path, look.ink) } }
        }
    }
    for ((i, r) in rows.withIndex()) Row(Modifier.fillMaxWidth().offset(y = each * i + 10.dp).padding(horizontal = 24.dp).goes(late = i), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Say(r.first, words(17, 22, FontWeight.SemiBold), look.ink, lines = 1)
            // On a small phone the clouds need that room.
            if (each >= 64.dp) Say(r.second, words(13, 17), look.ink.copy(alpha = look.ink.alpha * 0.8f), lines = 1)
        }
        Tell(if (!known) "" else "${(layer(m.hour, i).coerceIn(0f, 1f) * 100).roundToInt()}%", words(20, 24, FontWeight.SemiBold), look.ink, lines = 1)
    }
}

/** A plane from the side, on its way to the right. */
private fun plane(path: Path, s: Float) = path.apply {
    rewind()
    moveTo(-s, -s * 0.16f)
    lineTo(s * 0.72f, -s * 0.20f)
    quadraticTo(s * 1.10f, -s * 0.10f, s * 1.12f, s * 0.02f)
    quadraticTo(s * 0.92f, s * 0.13f, s * 0.60f, s * 0.13f)
    lineTo(-s * 0.72f, s * 0.10f)
    close()
    moveTo(-s, -s * 0.12f)
    lineTo(-s * 1.24f, -s * 0.62f)
    lineTo(-s * 0.96f, -s * 0.62f)
    lineTo(-s * 0.60f, -s * 0.14f)
    close()
    moveTo(s * 0.24f, 0f)
    lineTo(-s * 0.46f, s * 0.56f)
    lineTo(-s * 0.16f, s * 0.56f)
    lineTo(s * 0.52f, s * 0.04f)
    close()
}

// Pressure.

/**
 * A barometer like the ones in old hallways, with a second hand that stays
 * where the first one was three hours ago. People knock on those to see which
 * way they're going, and that works here, too.
 */
@Composable
fun GlassPicture(state: SkyState, h: Hours, m: Moment, look: Look, modifier: Modifier, most: Dp = 330.dp) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val size = min(min(maxWidth.value - 44f, maxHeight.value - 6f), most.value).coerceAtLeast(120f)
    val d = h.details
    val r = h.report
    val path = remember { Path() }
    val knock = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val inches = d.point(Kind.PRESSURE) > 0
    /** From one end of the scale at −1 to the other at 1. */
    fun along(hpa: Float) = ((hpa - 1010f) / 50f).coerceIn(-1.08f, 1.08f)
    val before = m.at.let { at -> r.hours.getOrNull(r.index(at) - 3)?.pressure ?: Float.NaN }
    val then by animateFloatAsState(if (before.isNaN()) along(m.hour.pressure) else along(before), spring(0.7f, 90f), label = "then")
    val going = if (before.isNaN()) 0f else m.hour.pressure - before
    Box(Modifier.size(size.dp).pointerInput(Unit) {
        detectTapGestures {
            haptics.play(Feel.STOP)
            scope.launch { knock.animateTo(0f, spring(0.16f, 260f), initialVelocity = 0.9f + (going / 3f).coerceIn(-1f, 1f) * 1.1f) }
        }
    }) {
        Turns(Modifier.fillMaxSize()) { at, p ->
            val c = at.center
            val w = at.width
            drawPath(round(at, -90f, path, look), lerp(look.bar, look.step, soft(0f, 0.7f, p)))
            val q = soft(0.45f, 0.95f, p)
            if (q > 0f) {
                // Every five, and a longer one every twenty.
                for (i in 0..20) {
                    val a = Math.toRadians(135.0 + i * 13.5)
                    val long = i % 4 == 0
                    val o = w * 0.405f
                    val n = o - w * if (long) 0.052f else 0.028f
                    drawLine(look.ink, c + Offset((cos(a) * n).toFloat(), (sin(a) * n).toFloat()), c + Offset((cos(a) * o).toFloat(), (sin(a) * o).toFloat()), w * if (long) 0.0125f else 0.0085f, StrokeCap.Round, alpha = q * if (long) 0.85f else 0.38f)
                }
            }
            val now = state.flow { it.hour.pressure }.let { if (it.isNaN()) 1013f else it }
            fun hand(turn: Float, color: Color, alpha: Float, long: Float, thick: Float) = rotate(turn, c) {
                path.rewind()
                path.moveTo(c.x, c.y - w * long)
                path.lineTo(c.x + w * thick, c.y + w * 0.02f)
                path.lineTo(c.x - w * thick, c.y + w * 0.02f)
                path.close()
                drawPath(path, color, alpha)
                drawPath(path, color, alpha, Stroke(w * mix(0.05f, 0.016f, p), join = StrokeJoin.Round))
            }
            if (q > 0f) hand(then * 135f, look.ink, 0.22f * q, 0.196f, 0.020f)
            val color = lerp(solid(look), look.hot, soft(0.1f, 0.7f, p))
            hand(mix(((now - 1013f) / 34f).coerceIn(-1f, 1f) * 118f, along(now) * 135f, p) + knock.value * 40f, color, 1f, mix(0.33f, 0.206f, p), mix(0.085f, 0.026f, p))
            drawCircle(color, w * mix(0.105f, 0.052f, p), c)
            if (p > 0.6f) drawCircle(if (look.theme == Theme.GLASS) look.onHot else look.page, w * 0.018f, c, alpha = soft(0.6f, 0.9f, p))
        }
        // The words that have always been on them.
        for ((t, v) in listOf("Stormy" to 970f, "Rain" to 988f, "Change" to 1010f, "Fair" to 1032f, "Very dry" to 1050f)) {
            val a = Math.toRadians(-90.0 + along(v) * 135.0)
            Say(t, words((size * 0.046f).roundToInt().coerceIn(11, 15), (size * 0.06f).roundToInt().coerceIn(14, 19), FontWeight.SemiBold), look.ink, Modifier.align(Alignment.Center).offset((cos(a) * size * 0.268f).dp, (sin(a) * size * 0.300f).dp).goes(late = 1), lines = 1)
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = (size * 0.115f).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Rolling({ state.flow { d.whole(Kind.PRESSURE, it.hour) } }, h, round(size * 0.125f, size * 0.125f, (-0.03f).em), look.ink, Modifier.goes(Part.NUMBER), point = d.point(Kind.PRESSURE))
            Say(d.sign(Kind.PRESSURE), words((size * 0.05f).roundToInt().coerceIn(12, 16), (size * 0.062f).roundToInt().coerceIn(15, 20), FontWeight.SemiBold), look.ink, Modifier.goes(late = 1))
        }
    }
}

// How far you can see.

/** One of the hills: how far away it is, and what's out there. */
private class Ridge(val km: Float, val name: String?)

/** The hills around a place, the farthest first. The city's landmark stands on one of them. */
private class Around(val ridges: List<Ridge>, val sight: Sight? = null, val stands: Int = -1)

private val Hill = floatArrayOf(28f, 19f, 12f, 7f, 3.5f)

/** What's about that far away from a place: the biggest town, so that everybody knows it. */
@Composable
private fun rememberAround(state: SkyState): Around {
    val context = LocalContext.current
    val p = state.place
    val empty = remember { Around(Hill.map { Ridge(it, null) }) }
    val all by produceState(empty, p?.id, p?.lat, p?.lon) {
        if (p == null) return@produceState
        value = withContext(Dispatchers.Default) {
            val used = hashSetOf(p.name, p.city)
            val a = 36.0 / 111
            val b = a / cos(Math.toRadians(p.lat)).coerceAtLeast(0.05)
            val towns = runCatching { Towns.inside(context, com.glasssky.app.data.Frame(p.lat + a, p.lat - a, p.lon - b, p.lon + b), 260) }.getOrDefault(emptyList()).map { it to far(p.lat, p.lon, it.lat, it.lon) }
            val s = Sight.near(p.lat, p.lon)
            val at = s?.takeIf { !it.itsLat.isNaN() }?.let { far(p.lat, p.lon, it.itsLat, it.itsLon).toFloat() } ?: 0f
            val all = Hill.map { km ->
                // Close enough to what it says, and nobody's named twice.
                val t = towns.firstOrNull { (t, d) -> abs(d - km) < km * 0.24f + 0.4f && t.name !in used && t.name.length < 18 }
                if (t != null) used += t.first.name
                Ridge(t?.second?.toFloat() ?: km, t?.first?.name)
            }.toMutableList()
            val mark = s?.takeIf { at in 0.6f..30f }
            // It takes the place of whatever is about as far away.
            val stands = if (mark == null) -1 else all.indices.minBy { abs(kotlin.math.ln(all[it].km / at)) }
            if (mark != null) all[stands] = Ridge(at, mark.name)
            Around(all.sortedByDescending { it.km }.let { l -> l }, mark, if (mark == null) -1 else all.sortedByDescending { it.km }.indexOfFirst { it.name == mark.name })
        }
    }
    return all
}

/** How far that is in this hour, in kilometers. Nobody measures more than about 24, so that can be any more. */
private fun sees(m: Moment) = m.hour.sight.let { if (it.isNaN()) 20f else it / 1000f }.let { if (it >= 24f) it * 1.5f else it }

/**
 * Hills behind each other, with the names of what's that far away. The number
 * is on a line that goes as far as anybody can see right now: what's in front
 * of that is there, and what's behind it is only a guess.
 */
@Composable
fun FarPicture(state: SkyState, h: Hours, look: Look, on: Scenery, foot: Dp, modifier: Modifier) {
    val around = rememberAround(state)
    val ridges = around.ridges
    val n = ridges.size
    val context = LocalContext.current
    val path = remember { Path() }
    val miles = h.units.speed == Speed.MPH
    val shape by produceState<Shape?>(null, around.sight) { value = around.sight?.let { s -> withContext(Dispatchers.Default) { Shape.of(context, s) } } }
    fun text(km: Float) = (if (miles) km * 0.621371f else km).let { "${if (it < 9.5f) "%.1f".format(java.util.Locale.US, it).removeSuffix(".0") else "${it.roundToInt()}"} ${if (miles) "mi" else "km"}" }
    BoxWithConstraints(modifier.onGloballyPositioned { on.picture = on.place(it) }) {
        val high = maxHeight.value
        val wide = maxWidth.value
        val size = (high * 0.135f).coerceIn(38f, 70f)
        val type = round(size, size * 1.1f)
        val d = LocalDensity.current
        val block = with(d) { highOf(type).toPx() / density } + 26f
        val each = (high - block) / (n + 0.16f)
        /** Where a hill is at one side of the page. */
        fun top(i: Int, x: Float) = block + each * (0.30f + i) + min(each, 70f) * ((0.21f - i * 0.012f) * sin(x * (6.4f - i * 0.75f) + i * 2.3f) + 0.05f * sin(x * (15f - i) + i * 1.1f))
        /** And how far up on the page something is that's this far away. */
        fun line(km: Float): Float {
            fun at(i: Int) = block + each * (0.04f + i)
            if (km >= ridges[0].km) return at(0)
            for (i in 0 until n) {
                val a = ridges[i].km
                val b = if (i < n - 1) ridges[i + 1].km else 0.4f
                if (km >= b || i == n - 1) return mix(at(i), at(i + 1), (kotlin.math.ln(a / max(km, 0.4f)) / kotlin.math.ln(a / b)).coerceIn(0f, 1f))
            }
            return at(n)
        }
        /** Whether one of them is there, from 0 to 1. */
        fun there(i: Int, s: Float) = soft(ridges[i].km * 0.90f, ridges[i].km * 1.02f, s)
        val spot = 0.53f
        val two = each >= 58f
        // Where the names are, and how wide each of them is.
        fun name(i: Int) = top(i, 0.86f) + min(each * 0.16f, 12f)
        val widths = remember(n) { FloatArray(n) }
        Canvas(Modifier.fillMaxSize().goes(late = 1)) {
            val s = state.flow { sees(it) }
            val low = this.size.height + foot.toPx()
            val back = if (look.theme == Theme.GLASS) look.sheet.copy(alpha = 1f) else look.page
            fun shade(a: Float) = lerp(back, look.bar, a)
            val near = if (look.light) 0.58f else 0.52f
            for (i in 0..n) {
                // The one right in front of the door is always there.
                val v = if (i == n) 1f else there(i, s)
                val a = mix(0.055f, near * (0.34f + 0.66f * i / n), v)
                if (i == around.stands) shape?.let { q ->
                    val k = min(min(each * 1.7f, high * 0.36f) / around.sight!!.tall, 0.80f) * density
                    translate(this.size.width * spot, (top(i, spot) + 6f) * density) { scale(k, k, Offset.Zero) { q.flat(drawContext.canvas.nativeCanvas, shade(mix(0.10f, near * (0.62f + 0.38f * i / n) + 0.16f, v)).toArgb()) } }
                }
                // On a wide page the picture is only one side of it, but hills go on to both.
                val left = -on.picture.left.coerceAtLeast(0f) - 10f
                val right = max(this.size.width, (on.page?.size?.width ?: 0) - on.picture.left) + 10f
                path.rewind()
                path.moveTo(left, low)
                var x = left
                while (x <= right) { path.lineTo(x, top(i, x / this.size.width) * density); x += 10f }
                path.lineTo(right, low)
                path.close()
                // What's behind doesn't shine through, or they'd all get darker toward the bottom.
                drawPath(path, shade(a))
            }
            val y = line(s) * density
            var x = 24f * density
            // It goes around a name instead of through it.
            val through = (0 until n).firstOrNull { y / density in name(it) - 1f..name(it) + (if (two && ridges[it].name != null) 39f else 19f) }
            val until = this.size.width - (if (through != null) 24f * density + widths[through] + 7f * density else 23f * density)
            while (x <= until) { drawCircle(look.ink, 1.9f * density, Offset(x, y), alpha = 0.62f); x += 8.4f * density }
        }
        Column(Modifier.offset { IntOffset(22.dp.roundToPx(), ((line(state.flow { sees(it) }) - block + 1f) * density).roundToInt()) }) {
            Box(Modifier.goes(Part.NUMBER)) { CourseLabel(state, h, Kind.SIGHT, look, size) }
            Say("That’s how far you can see", words(14, 18, FontWeight.SemiBold), look.ink, Modifier.padding(start = 2.dp).goes(late = 1), lines = 1)
        }
        for (i in 0 until n) {
            val r = ridges[i]
            Column(Modifier.align(Alignment.TopEnd).padding(end = 24.dp).offset(y = name(i).dp).onSizeChanged { widths[i] = it.width.toFloat() }.graphicsLayer { fade(mix(0.46f, 1f, there(i, state.flow { sees(it) }))) }.goes(late = 1 + (n - i) / 2), horizontalAlignment = Alignment.End) {
                if (two && r.name != null) {
                    Say(r.name, words(16, 20, FontWeight.SemiBold), look.ink, lines = 1)
                    Say(text(r.km), words(14, 18), look.ink, lines = 1)
                } else Say((r.name?.let { "$it, " } ?: "") + text(r.km), words(14, 18, FontWeight.SemiBold), look.ink, lines = 1)
            }
        }
    }
}

/** What can still be seen and what can't any more, by their names. */
@Composable
fun seen(state: SkyState, m: Moment): String? {
    val around = rememberAround(state)
    if (m.hour.sight.isNaN()) return null
    val s = sees(m)
    val named = around.ridges.filter { it.name != null }
    val far = named.firstOrNull { it.km * 0.97f <= s }?.name
    val gone = named.lastOrNull { it.km * 0.97f > s }?.name
    val by = if (m.hour.fog) "in the fog" else if (m.hour.snow && m.hour.wet) "behind the snow" else if (m.hour.wet) "behind the rain" else "in the haze"
    return if (far != null && gone != null) (if (s < 15f) "You can still see $far. $gone is hidden $by." else "You can see as far as $far. $gone is too far away for that.") else if (far != null) "On a day like this you can see as far as $far." else if (gone != null) "Even $gone is hidden $by." else null
}

// What's in the air.

/** The air under a magnifying glass: a dot for each microgram there is in a cubic meter of it. */
@Composable
fun DustPicture(state: SkyState, look: Look, color: Color, modifier: Modifier) {
    val clock = rememberSeconds()
    val path = remember { Path() }
    Box(modifier.goes(late = 1).drawBehind {
        val at = Rect(Offset.Zero, size)
        val t = clock.floatValue
        val u = density
        round(at, -90f + t * 1.5f, path, look)
        drawPath(path, look.card)
        drawPath(path, color, alpha = 0.22f)
        val v = state.flow { it.dust?.ug ?: Float.NaN }.let { if (it.isNaN()) 0f else it }
        val r = size.minDimension / 2 * 0.80f
        val dark = lerp(color, look.ink, if (look.light) 0.55f else 0.10f)
        for (i in 0 until min(v.roundToInt() + 1, 170)) {
            // The next one comes in while the last hour goes over into this one.
            val seen = (v - i + 0.5f).coerceIn(0f, 1f)
            if (seen <= 0f) continue
            val a = 2 * PI.toFloat() * chance(i * 29 + 1) + 0.30f * sin(t * (0.23f + 0.3f * chance(i)) + i)
            val b = sqrt(chance(i * 13 + 9)) * r * (0.94f + 0.06f * sin(t * 0.4f + i * 1.7f))
            val big = (1.7f + 2.3f * chance(i * 7 + 3)) * u * (size.minDimension / (150 * u)).coerceIn(0.7f, 1.4f)
            drawCircle(dark, big, at.center + Offset(cos(a) * b, sin(a) * b), alpha = seen * (0.55f + 0.4f * chance(i * 3)))
        }
    })
}
