package com.glasssky.app.ui

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.glasssky.app.R
import com.glasssky.app.data.Atlas
import com.glasssky.app.data.Coast
import com.glasssky.app.data.Frame
import com.glasssky.app.data.Locate
import com.glasssky.app.data.Place
import com.glasssky.app.data.RainField
import com.glasssky.app.data.Theme
import com.glasssky.app.data.Town
import com.glasssky.app.data.Towns
import com.glasssky.app.data.World
import com.glasssky.app.data.far
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Kilometers across the screen of a phone, and across a TV, when it's as far away as it goes. */
private const val WIDE = 175.0
private const val WIDER = 330.0

/** As near as it goes: a few streets. */
private const val NEAR = 14.6f

/** What's green on the map, and its streets. */
val Look.green: Color get() = if (theme == Theme.SEA) lerp(lerp(land, Color(0xFFC3D3B8), 0.62f * (1f - dark)), Color(0xFF4F8C74), 0.20f * dark) else lerp(land, Color(0xFF9FD4B0), 0.42f * (1f - dark)).let { lerp(it, Color(0xFF2F9A78), 0.24f * dark) }
val Look.road: Color get() = lerp(lerp(land, Color.White, 0.95f), lerp(land, ink, 0.26f), dark)

/** Where the map's looked at from. Everything on it goes by this, and nobody has to be told when it moves. */
@Stable
class Eye(place: Place, val box: Frame, val wide: Float, val tall: Float, private val density: Float, down: Float, across: Float, start: Float) {
    /** The place it's about. If that's the phone's, it can move a little. */
    var place by mutableStateOf(place)
        private set

    /** The spot on the screen that [x] and [y] are at. */
    val ax = wide * across
    val ay = tall * down
    private val west = World.x(box.west)
    private val east = World.x(box.east)
    private val north = World.y(box.north)
    private val south = World.y(box.south)
    val homeX: Double get() = World.x(place.lon)
    val homeY: Double get() = World.y(place.lat)

    /** As far away as it goes: there's nothing known about the rain any further out. */
    private val least = log2(maxOf(wide / (east - west), tall / (south - north)) / (512.0 * density)).toFloat()
    private val first = start.coerceIn(least, NEAR)

    var x by mutableDoubleStateOf(World.x(place.lon))
        private set
    var y by mutableDoubleStateOf(World.y(place.lat))
        private set
    var zoom by mutableFloatStateOf(first)
        private set

    init { set(homeX, homeY, first) }

    /** How many pixels the whole world would have. */
    fun scale(z: Float = zoom): Double = 512.0 * density * 2.0.pow(z.toDouble())
    fun px(wx: Double): Float = ((wx - x) * scale()).toFloat() + ax
    fun py(wy: Double): Float = ((wy - y) * scale()).toFloat() + ay
    fun wx(px: Float): Double = x + (px - ax) / scale()
    fun wy(py: Float): Double = y + (py - ay) / scale()

    /** Pixels for a kilometer, here. */
    fun km(): Float = (scale() / (40075.0 * kotlin.math.cos(Math.toRadians(place.lat)).coerceAtLeast(0.05))).toFloat()

    private fun set(nx: Double, ny: Double, z: Float) {
        zoom = z.coerceIn(least, NEAR)
        val s = scale()
        fun hold(v: Double, a: Double, b: Double) = if (a > b) (a + b) / 2 else v.coerceIn(a, b)
        x = hold(nx, west + ax / s, east - (wide - ax) / s)
        y = hold(ny, north + ay / s, south - (tall - ay) / s)
    }

    /** What was under the fingers stays under them. */
    fun move(at: Offset, pan: Offset, grow: Float) {
        val a = wx(at.x - pan.x)
        val b = wy(at.y - pan.y)
        val z = (zoom + log2(grow.toDouble()).toFloat()).coerceIn(least, NEAR)
        val s = scale(z)
        set(a - (at.x - ax) / s, b - (at.y - ay) / s, z)
    }

    /** What it's on its way to. Whatever it only passes doesn't have to be there. */
    class Goal(val x: Double, val y: Double, val zoom: Float)
    var goal by mutableStateOf<Goal?>(null)
        private set

    private var going: Job? = null
    fun stop() {
        going?.cancel()
        goal = null
    }

    fun fling(scope: CoroutineScope, speed: Offset) {
        if (speed.getDistance() < 60 * density) return
        stop()
        going = scope.launch {
            var was = Offset.Zero
            AnimationState(Offset.VectorConverter, Offset.Zero, speed).animateDecay(exponentialDecay(1.35f)) {
                val d = value - was
                was = value
                val a = x
                val b = y
                move(Offset(ax, ay), d, 1f)
                // Up against the edge.
                if (a == x && b == y) cancelAnimation()
            }
        }
    }

    /** Goes somewhere in one go. What it goes to comes in from where it is on the screen now. */
    fun go(scope: CoroutineScope, tx: Double, ty: Double, z: Float) {
        stop()
        going = scope.launch {
            val x0 = x
            val y0 = y
            val z0 = zoom
            val s0 = scale()
            goal = Goal(tx, ty, z.coerceIn(least, NEAR))
            Animatable(0f, 0.0002f).animateTo(1f, spring(0.95f, if (abs(z - z0) > 2f) 60f else 110f)) {
                val zn = z0 + (z - z0) * value
                val k = (1.0 - value) * s0 / scale(zn)
                set(tx + (x0 - tx) * k, ty + (y0 - ty) * k, zn)
            }
            goal = null
        }
    }

    fun nearer(scope: CoroutineScope, at: Offset) {
        val z = (zoom + 1.2f).coerceAtMost(NEAR)
        // The spot that was tapped stays where it is.
        val s = scale(z)
        go(scope, wx(at.x) - (at.x - ax) / s, wy(at.y) - (at.y - ay) / s, z)
    }

    /** Whether the place is about where it was to begin with. */
    val home: Boolean get() = abs(px(homeX) - ax) < 40 * density && abs(py(homeY) - ay) < 40 * density

    /** To the place itself: near enough for its streets, or back to all of it if that's where it is. */
    fun home(scope: CoroutineScope) = go(scope, homeX, homeY, if (home && zoom > 11.6f) first else if (home || zoom > 11.6f) 13f else maxOf(first, zoom))

    /** From close to the place back to where there's enough around it. */
    fun arrive(scope: CoroutineScope) {
        set(homeX, homeY, first + 0.8f)
        go(scope, homeX, homeY, first)
    }

    /** The phone's somewhere else now, or it knows better where it is. */
    fun at(new: Place, scope: CoroutineScope) {
        val stay = home
        place = new
        if (stay) go(scope, homeX, homeY, zoom)
    }

    private fun log2(v: Double) = ln(v) / ln(2.0)
}

/** How the map starts out: with a town around the place, or with more of it if there's rain to see. */
@Composable
fun rememberEye(state: SkyState, wide: Float, tall: Float, down: Float, across: Float): Eye? {
    val place = state.place ?: return null
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val held = remember { arrayOfNulls<Eye>(1) }
    val eye = held[0]?.takeIf { it.place.id == place.id && it.wide == wide && it.tall == tall && far((it.box.north + it.box.south) / 2, (it.box.west + it.box.east) / 2, place.lat, place.lon) < 13 } ?: run {
        val across0 = if (wide > tall) WIDER else WIDE
        val m = state.moment
        val wet = m != null && (m.hour.wet || state.hours?.report?.next(m.at, 9) != null)
        Eye(place, RainField.around(place, across0, across0 * tall / wide, state.time), wide, tall, density, down, across, if (wet) 8.6f else 9.8f)
    }.also { held[0] = it }
    LaunchedEffect(eye, place) { if (eye.place != place) eye.at(place, scope) }
    return eye
}

/** Draws the map that the rain page starts out with while nobody's asked for it yet. It's about as big as it's going to be there. */
@Composable
fun MapAhead(state: SkyState, wide: Float, tall: Float, down: Float, across: Float) {
    if (state.hours == null) return
    val eye = rememberEye(state, wide, tall, down, across) ?: return
    val context = LocalContext.current
    val density = LocalDensity.current.density
    LaunchedEffect(eye.place.id) {
        kotlinx.coroutines.delay(2200)
        try {
            Ground(context, this, eye, wide, tall, density).ahead()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Then it comes when it's needed.
        }
    }
}

/** Glass that lies on the map has more color than on the window, or it couldn't be told from it. */
private fun Look.onMap() = if (theme == Theme.GLASS) floats(page.copy(alpha = 0.72f), ink) else floats()

/** Back to the place, right up to it, and out again. */
@Composable
fun Near(look: Look, behind: Behind, eye: Eye, modifier: Modifier = Modifier, high: Dp = 48.dp) {
    val scope = rememberCoroutineScope()
    val home by remember(eye) { derivedStateOf { eye.home } }
    Box(modifier.size(high).press(if (home) "Nearer or farther" else "Back to ${eye.place.name}", 0.9f) { eye.home(scope) }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().glass(behind, { look.onMap() }, high / 2))
        Sign(Glyphs.here, look.onMap().ink, high * 0.46f)
    }
}

/** For when the phone may only say roughly where it is: then the map can't show the spot. */
@Composable
fun Exactly(state: SkyState, look: Look, behind: Behind, modifier: Modifier = Modifier, high: Dp = 48.dp) {
    val context = LocalContext.current
    var exact by remember { mutableStateOf(Locate.exact(context)) }
    if (exact || state.place?.here != true) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (Locate.exact(context)) { exact = true; state.exactly() } }
    Box(modifier.height(high).press("Show exactly where I am", 0.95f) { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, contentAlignment = Alignment.Center) {
        Box(Modifier.matchParentSize().glass(behind, { look.onMap() }, high / 2))
        Say("Show exactly where I am", words(15, 20, FontWeight.SemiBold), look.onMap().ink, Modifier.padding(horizontal = 19.dp), lines = 1)
    }
}

/** Whose map it is. */
@Composable
fun Credit(look: Look, modifier: Modifier = Modifier) = Say("© OpenStreetMap, OpenMapTiles, OpenFreeMap", words(11, 14), look.ink.copy(alpha = 0.7f), modifier, lines = 1)

/** One finger moves it, two make it bigger, and two taps bring it nearer. */
private fun Modifier.moves(eye: Eye, scope: CoroutineScope): Modifier = this.pointerInput(eye) {
    var tapped = 0L
    var where = Offset.Zero
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false)
        eye.stop()
        val speed = VelocityTracker()
        val twice = first.uptimeMillis - tapped < 300 && (first.position - where).getDistance() < 48.dp.toPx()
        var on = false
        var fingers = 1
        var pulled = Offset.Zero
        var grown = 1f
        while (true) {
            val e = awaitPointerEvent()
            val now = e.changes.count { it.pressed }
            if (now != fingers) { fingers = now; speed.resetTracking() }
            if (now == 0) break
            val pan = e.calculatePan()
            val grow = e.calculateZoom()
            if (!on) {
                pulled += pan
                grown *= grow
                if (pulled.getDistance() > viewConfiguration.touchSlop || abs(1f - grown) * e.calculateCentroidSize(useCurrent = false) > viewConfiguration.touchSlop) on = true
            }
            if (on) {
                // After a tap one finger is enough to zoom, up and down.
                if (twice && now == 1) eye.move(where, Offset.Zero, exp(pan.y / 130.dp.toPx()))
                else e.calculateCentroid(useCurrent = true).takeIf { it != Offset.Unspecified }?.let { eye.move(it, pan, grow) }
                e.changes.forEach { if (it.positionChanged()) it.consume() }
            }
            if (now == 1) e.changes.firstOrNull { it.pressed }?.let { speed.addPointerInputChange(it) }
        }
        if (on) {
            tapped = 0L
            if (!twice) speed.calculateVelocity().let { eye.fling(scope, Offset(it.x, it.y)) }
        } else if (twice) {
            tapped = 0L
            eye.nearer(scope, where)
        } else {
            tapped = first.uptimeMillis
            where = first.position
        }
    }
}

/** The rain around a place, on a map that's as flat as everything else, moving with the bar. Nothing's written where something else lies on it, [covered] in dp. */
@Composable
fun RainMap(state: SkyState, look: Look, eye: Eye, modifier: Modifier = Modifier, touch: Boolean = true, covered: List<Rect> = emptyList(), failed: (Boolean) -> Unit = {}) = BoxWithConstraints(modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val w = constraints.maxWidth.toFloat()
    val h = constraints.maxHeight.toFloat()
    val ground = remember(eye) { Ground(context, scope, eye, w, h, density) }
    var field by remember(eye) { mutableStateOf(RainField.known(eye.place, state.time)?.takeIf { it.frame == eye.box }) }
    LaunchedEffect(eye) { eye.arrive(scope) }
    LaunchedEffect(ground) { ground.live() }
    LaunchedEffect(eye) {
        try {
            field = RainField.get(eye.place, eye.box, state.time)
            failed(false)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (field == null) failed(true)
        }
    }
    val rain = remember(eye) { Falling(w, h) }
    Box(Modifier.fillMaxSize().semantics { contentDescription = "Map of the rain around ${eye.place.full}" }.then(if (touch) Modifier.moves(eye, scope) else Modifier)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { clip = true }) {
            drawIntoCanvas { c ->
                ground.draw(c.nativeCanvas, look)
                val f = field
                val hours = state.hours
                if (f != null && hours != null && rain.draw(c.nativeCanvas, f, hours.from + (state.along.value * 3600).toLong(), look, eye)) ground.over(c.nativeCanvas, look)
            }
        }
        val names = remember(eye, look.theme, eye.place.name) { Names(context, eye, w, h, density) }
        LaunchedEffect(names) { names.live() }
        Canvas(Modifier.fillMaxSize().graphicsLayer { clip = true; alpha = ground.named.value }) { drawIntoCanvas { names.draw(it.nativeCanvas, look, covered) } }
        // In the rain it's a deep one, because there everything around it is light.
        val wet by remember(eye) { derivedStateOf { val f = field; val hours = state.hours; f != null && hours != null && f.on(eye.place.lat, eye.place.lon, hours.from + (state.along.value * 3600).toLong()) > 0.12f } }
        val deep by animateFloatAsState(if (wet) 1f else 0f, tween(300), label = "mark")
        val under = if (look.light) lerp(look.hot, look.ink, 0.8f) else look.onHot
        Mark(eye, lerp(look.hot, under, deep), lerp(look.onHot, if (look.light) Color.White else look.hot, ((deep - 0.35f) / 0.3f).coerceIn(0f, 1f)))
    }
}

/** Where it is: a cookie on the very spot, and its name above. */
@Composable
private fun Mark(eye: Eye, color: Color, on: Color) {
    val p = eye.place
    // It's only breathing for as long as it takes to be found.
    val breath = remember(eye) { Animatable(0f) }
    LaunchedEffect(eye, p.within) { if (p.here) { delay(500); repeat(3) { breath.snapTo(0f); breath.animateTo(1f, tween(1500)) } } }
    Canvas(Modifier.fillMaxSize()) {
        val at = Offset(eye.px(eye.homeX), eye.py(eye.homeY))
        // As exactly as the phone knows it.
        val r = p.within / 1000f * eye.km()
        if (p.here && r > 20.dp.toPx() && p.within > 60) drawCircle(color, r, at, alpha = 0.16f)
        val b = breath.value
        if (b > 0f && b < 1f) drawCircle(color, (14 + 32 * b).dp.toPx(), at, alpha = 0.34f * (1f - b))
    }
    Column(Modifier.graphicsLayer {
        translationX = eye.px(eye.homeX) - size.width / 2
        translationY = eye.py(eye.homeY) - size.height + 15.dp.toPx()
    }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.fill({ color }, Corners(15.dp)).height(30.dp).padding(start = 13.dp, end = 13.dp), contentAlignment = Alignment.Center) { Say(p.name, words(15, 19, FontWeight.SemiBold), on, lines = 1) }
        Box(Modifier.size(30.dp).cookie({ color }, { -90f }), contentAlignment = Alignment.Center) { Canvas(Modifier.size(10.dp)) { drawCircle(on) } }
    }
}

/** Every square that's been drawn, for as long as there's room for them. */
private object Drawn {
    private var all: LruCache<Long, Bitmap>? = null
    fun key(z: Int, x: Int, y: Int) = (z.toLong() shl 48) or (x.toLong() shl 24) or y.toLong()

    fun of(context: Context): LruCache<Long, Bitmap> = all ?: run {
        val room = (context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.memoryClass ?: 192
        object : LruCache<Long, Bitmap>((room * 0.36f).toInt().coerceIn(28, 120) * 1024) { override fun sizeOf(key: Long, value: Bitmap) = value.byteCount / 1024 }.also { all = it }
    }
}

/** Land, water, woods and streets: in squares that come in one by one, and a rough coast until they're there. */
private class Ground(private val context: Context, private val scope: CoroutineScope, private val eye: Eye, private val w: Float, private val h: Float, density: Float) {
    /** How much of each square there is by now: they come in softly. */
    private val there = mutableStateMapOf<Long, Animatable<Float, *>>()
    private val all = Drawn.of(context)
    private val px = (512 * density).roundToInt().coerceIn(512, 1536)
    private val asked = HashSet<Long>()
    private var coast by mutableStateOf<Path?>(null)
    private val x0 = eye.homeX
    private val y0 = eye.homeY
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val plain = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private var colors: List<Int>? = null
    private val from = android.graphics.Rect()
    private val to = android.graphics.Rect()

    private fun level(zoom: Float) = floor(zoom + 0.3f).toInt().coerceIn(1, Atlas.MOST)

    /** The names only come once there's a map under them. Without a connection that's the rough coast, after a while. */
    val named = Animatable(0f)

    /** Draws the squares that it starts out with, so that they're there when somebody opens it. */
    suspend fun ahead() {
        val v = view()
        for (x in v.x) for (y in v.y) {
            val k = Drawn.key(v.z, Math.floorMod(x, 1 shl v.z), y)
            if (all.get(k) == null) withContext(Dispatchers.Default) { Atlas.load(context, v.z, Math.floorMod(x, 1 shl v.z), y)?.let { b -> Atlas.paint(b, v.z, px).also { it.prepareToDraw() } } }?.let { all.put(k, it) }
        }
    }

    private class View(val z: Int, val x: IntRange, val y: IntRange) {
        override fun equals(other: Any?) = other is View && z == other.z && x == other.x && y == other.y
        override fun hashCode() = z * 31 + x.hashCode() * 7 + y.hashCode()
    }

    private fun view(x: Double = eye.x, y: Double = eye.y, zoom: Float = eye.zoom): View {
        val z = level(zoom)
        val n = 1 shl z
        val s = eye.scale(zoom)
        fun at(v: Double, d: Float) = floor((v + d / s) * n).toInt()
        return View(z, at(x, -eye.ax)..at(x, w - eye.ax), at(y, -eye.ay).coerceAtLeast(0)..at(y, h - eye.ay).coerceAtMost(n - 1))
    }

    suspend fun live() {
        // What's been drawn before is there at once.
        view().let { v -> for (x in v.x) for (y in v.y) Drawn.key(v.z, Math.floorMod(x, 1 shl v.z), y).let { if (all.get(it) != null) there[it] = Animatable(1f) } }
        scope.launch {
            val shapes = withContext(Dispatchers.Default) { Coast.load(context).around(eye.box).first }
            coast = withContext(Dispatchers.Default) {
                Path().apply {
                    fillType = Path.FillType.EVEN_ODD
                    // From somewhere near, because these numbers don't have room for many digits.
                    for (s in shapes) {
                        for (i in s.lon.indices) (((World.x(s.lon[i]) - x0) * UNIT).toFloat()).let { x -> ((World.y(s.lat[i]) - y0) * UNIT).toFloat().let { y -> if (i == 0) moveTo(x, y) else lineTo(x, y) } }
                        close()
                    }
                }
            }
        }
        scope.launch { runCatching { Atlas.tidy(context) } }
        scope.launch {
            withTimeoutOrNull(1800) {
                snapshotFlow { (eye.goal?.let { view(it.x, it.y, it.zoom) } ?: view()).let { v -> v.x.all { x -> v.y.all { y -> (there[Drawn.key(v.z, Math.floorMod(x, 1 shl v.z), y)]?.value ?: 0f) > 0.7f } } } }.first { it }
            }
            named.animateTo(1f, tween(260))
        }
        snapshotFlow { eye.goal?.let { view(it.x, it.y, it.zoom) } ?: view() }.collectLatest { v ->
            // Not the ones that fingers only pass.
            delay(50)
            val n = 1 shl v.z
            val cx = (v.x.first + v.x.last) / 2.0
            val cy = (v.y.first + v.y.last) / 2.0
            val want = v.x.flatMap { x -> v.y.map { y -> x to y } }.sortedBy { (x, y) -> (x - cx) * (x - cx) + (y - cy) * (y - cy) }
            for ((x, y) in want) bring(v.z, Math.floorMod(x, n), y)
        }
    }

    private fun bring(z: Int, x: Int, y: Int) {
        val k = Drawn.key(z, x, y)
        if (all.get(k) != null) { if (there[k] == null) come(k); return }
        if (!asked.add(k)) return
        scope.launch {
            var wait = 1500L
            while (true) {
                try {
                    val art = withContext(Dispatchers.Default) { Atlas.load(context, z, x, y)?.let { b -> Atlas.paint(b, z, px).also { it.prepareToDraw() } } }
                    if (art != null) { all.put(k, art); come(k) }
                    asked -= k
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // No connection right now. As long as somebody's looking it's worth another try.
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(30_000)
                }
            }
        }
    }

    private fun come(k: Long) {
        val a = Animatable(0f)
        there[k] = a
        scope.launch { a.animateTo(1f, tween(260)) }
    }

    private fun tune(look: Look) {
        val now = listOf(look.land, look.sea, look.green, look.road).map { it.copy(alpha = 1f).toArgb() }
        if (now == colors) return
        colors = now
        val m = FloatArray(20)
        for ((row, s) in intArrayOf(16, 8, 0).withIndex()) {
            fun at(i: Int) = ((now[i] ushr s) and 255).toFloat()
            m[row * 5] = (at(1) - at(0)) / 255f
            m[row * 5 + 1] = (at(2) - at(0)) / 255f
            m[row * 5 + 2] = (at(3) - at(0)) / 255f
            m[row * 5 + 4] = at(0)
        }
        m[18] = 1f
        paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(m))
    }

    /** Where a square goes. Its edges are whole pixels, or there would be a thin line between it and the next. */
    private fun place(z: Int, x: Int, y: Int) {
        val n = 1 shl z
        to.set(eye.px(x / n.toDouble()).roundToInt(), eye.py(y / n.toDouble()).roundToInt(), eye.px((x + 1) / n.toDouble()).roundToInt(), eye.py((y + 1) / n.toDouble()).roundToInt())
    }

    fun draw(c: android.graphics.Canvas, look: Look) {
        tune(look)
        val v = view()
        val n = 1 shl v.z
        c.drawColor(look.sea.copy(alpha = 1f).toArgb())
        val whole = v.x.all { x -> v.y.all { y -> Drawn.key(v.z, Math.floorMod(x, n), y).let { k -> (there[k]?.value ?: 0f) >= 1f && all.get(k) != null } } }
        if (!whole) coast?.let { p ->
            plain.color = look.land.copy(alpha = 1f).toArgb()
            c.save()
            val k = (eye.scale() / UNIT).toFloat()
            c.translate(eye.px(x0), eye.py(y0))
            c.scale(k, k)
            c.drawPath(p, plain)
            c.restore()
        }
        squares(c, v, paint)
    }

    /** All of them, and where one isn't quite there yet, whatever there is instead. */
    private fun squares(c: android.graphics.Canvas, v: View, pen: Paint) {
        val n = 1 shl v.z
        for (x in v.x) for (y in v.y) {
            val k = Drawn.key(v.z, Math.floorMod(x, n), y)
            val a = there[k]?.value ?: 0f
            val art = if (a > 0f) all.get(k) else null
            pen.alpha = 255
            if (art == null || a < 1f) under(c, v.z, x, y, pen)
            if (art != null) {
                place(v.z, x, y)
                pen.alpha = (a * 255).toInt().coerceIn(0, 255)
                c.drawBitmap(art, null, to, pen)
            }
        }
        pen.alpha = 255
    }

    /** What there is for a spot from further away or nearer, until its own square is there. */
    private fun under(c: android.graphics.Canvas, z: Int, x: Int, y: Int, pen: Paint) {
        val n = 1 shl z
        for (u in 1..5) {
            if (z - u < 1) break
            val art = all.get(Drawn.key(z - u, Math.floorMod(x, n) shr u, y shr u)) ?: continue
            val part = art.width shr u
            if (part < 1) break
            val i = Math.floorMod(x, n) and ((1 shl u) - 1)
            val j = y and ((1 shl u) - 1)
            from.set(i * part, j * part, (i + 1) * part, (j + 1) * part)
            place(z, x, y)
            c.drawBitmap(art, from, to, pen)
            return
        }
        if (z < Atlas.MOST) for (i in 0..1) for (j in 0..1) {
            val art = all.get(Drawn.key(z + 1, Math.floorMod(x, n) * 2 + i, y * 2 + j)) ?: continue
            place(z + 1, x * 2 + i, y * 2 + j)
            c.drawBitmap(art, null, to, pen)
        }
    }

    /** Where the water and the streets are can still be told under a lot of rain. */
    fun over(c: android.graphics.Canvas, look: Look) {
        lines(look)
        squares(c, view(), thin)
    }

    private val thin = Paint(Paint.FILTER_BITMAP_FLAG)
    private var lined = 0

    /** Only the streets and the water, and nothing where there's land. */
    private fun lines(look: Look) {
        val road = look.road.copy(alpha = 1f).toArgb()
        val sea = look.sea.copy(alpha = 1f).toArgb()
        if (road * 31 + sea == lined) return
        lined = road * 31 + sea
        val m = FloatArray(20)
        for ((row, s) in intArrayOf(16, 8, 0).withIndex()) {
            m[row * 5] = (((sea ushr s) and 255) - ((road ushr s) and 255)) / 255f
            m[row * 5 + 4] = ((road ushr s) and 255).toFloat()
        }
        m[15] = 0.22f
        m[17] = 0.36f
        thin.colorFilter = ColorMatrixColorFilter(ColorMatrix(m))
    }

    private companion object {
        /** What the rough coast is measured in. */
        const val UNIT = 1e6
    }
}

/** What the towns are called. Which ones there's room for only depends on how near it is, so they stay put while it's moved around. */
private class Names(private val context: Context, private val eye: Eye, private val w: Float, private val h: Float, private val density: Float) {
    private class Name(val town: Town, val x: Double, val y: Double, val size: Float, val wide: Float, val part: Boolean)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = runCatching { ResourcesCompat.getFont(context, when (Faces.theme) { Theme.GLASS -> R.font.google_sans_600; Theme.ORIGINAL -> R.font.google_sans_700; Theme.SEA -> R.font.figtree_semibold }) }.getOrNull()
    }
    private var now by mutableStateOf<List<Name>>(emptyList())
    private var was: List<Name> = emptyList()
    private var before: Set<Town> = emptySet()
    private var after: Set<Town> = emptySet()
    private val way = Animatable(1f)

    /** They change every third of a step. */
    private fun step(zoom: Float) = floor(zoom * 3).toInt()

    suspend fun live() {
        val all = withContext(Dispatchers.Default) { Towns.inside(context, eye.box, 5000) }
        // On the way somewhere it's already the names from there.
        snapshotFlow { step(eye.goal?.zoom ?: eye.zoom) }.collectLatest { s ->
            val next = withContext(Dispatchers.Default) { pick(all, s / 3f) }
            was = now
            before = after
            after = next.mapTo(HashSet()) { it.town }
            way.snapTo(0f)
            now = next
            way.animateTo(1f, tween(220))
        }
    }

    /** The squares of [cell] pixels that a box is in. */
    private inline fun parts(r: RectF, cell: Float, what: (Long) -> Unit) {
        for (i in floor(r.left / cell).toInt()..floor(r.right / cell).toInt()) for (j in floor(r.top / cell).toInt()..floor(r.bottom / cell).toInt()) what((i.toLong() shl 32) xor (j.toLong() and 0xFFFFFFFFL))
    }

    private fun pick(all: List<Town>, zoom: Float): List<Name> {
        val s = eye.scale(zoom)
        val out = ArrayList<Name>()
        // What's written already, by which part of the map it's in, so that only its neighbors have to be asked.
        val cell = 130 * density
        val cells = HashMap<Long, ArrayList<RectF>>()
        fun put(r: RectF) = parts(r, cell) { cells.getOrPut(it) { ArrayList(4) }.add(r) }
        fun taken(r: RectF): Boolean {
            parts(r, cell) { k -> cells[k]?.let { l -> for (o in l) if (RectF.intersects(o, r)) return true } }
            return false
        }
        // The place itself says what it's called.
        val own = Paint(fill).apply { textSize = 15 * density }.measureText(eye.place.name) / 2 + 18 * density
        val hx = (eye.homeX * s)
        val hy = (eye.homeY * s)
        put(RectF(-own, -52 * density, own, 20 * density))
        val m = Paint(fill)
        for (t in all.sortedBy { it.kind * 100 - it.size }) {
            val part = t.kind != Town.TOWN
            if (zoom < when (t.kind) { Town.DISTRICT -> 10.3f; Town.NEIGHBORHOOD -> 12.3f; Town.STATION -> 12.9f; else -> 0f }) continue
            if (t.name == eye.place.name && far(t.lat, t.lon, eye.place.lat, eye.place.lon) < 14) continue
            // From far away only the ones that everybody knows.
            if (!part && t.size < 5.2f - (zoom - 8f) * 0.62f) continue
            // Up close, a town's name in its middle says less than what its parts are called.
            if (!part && zoom > 11.9f && t.size > 5.2f) continue
            val size = if (part) (if (t.kind == Town.DISTRICT) 13.5f else 12.5f) else if (t.size >= 6.4f) 18f else if (t.size >= 5.8f) 16f else if (t.size >= 5f) 14f else 13f
            m.textSize = size * density
            val wide = m.measureText(t.name)
            val x = World.x(t.lon)
            val y = World.y(t.lat)
            val more = if (zoom < 10f) 8 else 0
            val r = RectF((x * s - hx).toFloat() - wide / 2 - (9 + more) * density, (y * s - hy).toFloat() - (size * 0.62f + 5 + more) * density, (x * s - hx).toFloat() + wide / 2 + (9 + more) * density, (y * s - hy).toFloat() + (size * 0.62f + 5 + more) * density)
            if (taken(r)) continue
            put(r)
            out += Name(t, x, y, size * density, wide, part)
        }
        return out
    }

    private var covered: List<Rect> = emptyList()

    fun draw(c: android.graphics.Canvas, look: Look, covered: List<Rect>) {
        this.covered = covered
        val list = now
        val t = way.value
        val ink = look.ink.toArgb()
        val soft = look.land.toArgb()
        for (n in list) one(c, n, ink, soft, if (t >= 1f || n.town in before) 1f else t)
        if (t < 1f) for (n in was) if (n.town !in after) one(c, n, ink, soft, 1f - t)
    }

    private fun one(c: android.graphics.Canvas, n: Name, ink: Int, soft: Int, all: Float) {
        val x = eye.px(n.x)
        val y = eye.py(n.y)
        if (y < -n.size || y > h + n.size) return
        // Half a name says nothing, so it goes before it gets to the edge.
        val inside = ((minOf(x, w - x) - n.wide / 2) / density / 10f - 0.2f).coerceIn(0f, 1f)
        var much = all * inside
        for (r in covered) {
            val dx = maxOf(r.left * density - x - n.wide / 2, x - n.wide / 2 - r.right * density)
            val dy = maxOf(r.top * density - y - n.size / 2, y - n.size / 2 - r.bottom * density)
            much *= (maxOf(dx, dy) / density / 10f).coerceIn(0f, 1f)
        }
        if (much <= 0.01f) return
        val base = y + n.size * 0.36f
        fill.textSize = n.size
        fill.color = ink
        fill.alpha = (much * if (n.part) 215 else 255).toInt()
        // The ground behind it comes up a little around the letters: softly, not as a line.
        val round = (soft and 0xFFFFFF) or ((much * 235).toInt() shl 24)
        fill.setShadowLayer(5f * density, 0f, 0f, round)
        c.drawText(n.town.name, x, base, fill)
        fill.setShadowLayer(1.8f * density, 0f, 0f, round)
        c.drawText(n.town.name, x, base, fill)
        fill.clearShadowLayer()
    }
}

/**
 * Turns the coarse grid into soft shapes in three flat steps: some, rain, a
 * lot of rain. Only for the part of the map that can be seen, and only worked
 * out again when that or the hour has moved.
 */
private class Falling(private val wide: Float, private val tall: Float) {
    private val w = if (wide > tall) 230 else 150
    private val h = (w * tall / wide).roundToInt()
    private val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private val pixels = IntArray(w * h)
    private val grid = FloatArray(RainField.SPOTS)
    private val lines = FloatArray(w * 14)
    private var done = Long.MIN_VALUE
    private var colors = 0
    private var any = false
    private val soft = Paint(Paint.FILTER_BITMAP_FLAG)
    private val box = RectF()

    /** The part of the world that was worked out last. */
    private var x0 = 0.0
    private var x1 = -1.0
    private var y0 = 0.0
    private var y1 = -1.0

    // Four neighbors and how much each counts, for a curve without corners.
    private fun weights(t: Float, o: FloatArray) {
        val u = 1 - t
        o[0] = u * u * u / 6
        o[1] = (3 * t * t * t - 6 * t * t + 4) / 6
        o[2] = (3 * u * u * u - 6 * u * u + 4) / 6
        o[3] = t * t * t / 6
    }

    /** Whether there was anything to draw. */
    fun draw(c: android.graphics.Canvas, f: RainField, at: Long, look: Look, eye: Eye): Boolean {
        val key = at / 240
        val hue = look.rain1.toArgb() * 31 + look.rain3.toArgb()
        val a = eye.wx(0f)
        val b = eye.wx(wide)
        val d = eye.wy(0f)
        val e = eye.wy(tall)
        val out = a < x0 || b > x1 || d < y0 || e > y1 || (b - a) < (x1 - x0) * 0.42
        if (key != done || hue != colors || out) {
            if (out) {
                // A little more than what can be seen, so that moving it doesn't mean working it out every time.
                val mx = (b - a) * 0.22
                val my = (e - d) * 0.22
                x0 = a - mx
                x1 = b + mx
                y0 = d - my
                y1 = e + my
            }
            if (key != done) any = f.at(at, grid) && grid.any { it > 0.03f }
            done = key
            colors = hue
            if (any) work(look, f)
        }
        if (!any) return false
        box.set(eye.px(x0), eye.py(y0), eye.px(x1), eye.py(y1))
        c.drawBitmap(bitmap, null, box, soft)
        return true
    }

    private fun work(look: Look, f: RainField) {
        val cols = f.columns
        val rows = f.rows
        val o = FloatArray(4)
        // The root of it, so that a drizzle isn't lost next to a cloudburst.
        for (x in 0 until w) {
            val lon = World.lon(x0 + (x1 - x0) * (x + 0.5) / w)
            val p = (f.frame.x(lon) * (cols - 1)).coerceIn(0f, cols - 1f)
            val i = p.toInt().coerceAtMost(cols - 2)
            weights(p - i, o)
            for (r in 0 until rows) {
                var v = 0f
                for (k in 0..3) v += o[k] * sqrt(grid[r * cols + (i - 1 + k).coerceIn(0, cols - 1)])
                lines[r * w + x] = v
            }
        }
        // How sharp an edge is doesn't depend on how near it is.
        val edge = (((World.lon(x1) - World.lon(x0)) / (f.frame.east - f.frame.west)).toFloat() * 0.035f).coerceIn(0.006f, 0.035f)
        // The more there is, the less of the map can be seen through it.
        val a = look.rain1.copy(alpha = 0.80f).toArgb()
        val b = look.rain2.copy(alpha = 0.88f).toArgb()
        val d = look.rain3.copy(alpha = 0.95f).toArgb()
        for (y in 0 until h) {
            val lat = World.lat(y0 + (y1 - y0) * (y + 0.5) / h)
            val p = (f.frame.y(lat) * (rows - 1)).coerceIn(0f, rows - 1f)
            val i = p.toInt().coerceAtMost(rows - 2)
            weights(p - i, o)
            for (x in 0 until w) {
                var v = 0f
                for (k in 0..3) v += o[k] * lines[(i - 1 + k).coerceIn(0, rows - 1) * w + x]
                pixels[y * w + x] = when {
                    v < SOME - edge -> 0
                    v < SOME + edge -> fade(a, (v - SOME + edge) / (2 * edge))
                    v < MORE - edge -> a
                    v < MORE + edge -> blend(a, b, (v - MORE + edge) / (2 * edge))
                    v < MOST - edge -> b
                    v < MOST + edge -> blend(b, d, (v - MOST + edge) / (2 * edge))
                    else -> d
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun fade(c: Int, t: Float) = ((t * (c ushr 24)).toInt() shl 24) or (c and 0xFFFFFF)
    private fun blend(a: Int, b: Int, t: Float): Int {
        fun m(s: Int) = (((a ushr s) and 255) + (((b ushr s) and 255) - ((a ushr s) and 255)) * t).toInt() shl s
        return m(24) or m(16) or m(8) or m(0)
    }

    private companion object {
        /** Roots of 0.12, 1.1 and 3.6 millimeters an hour. */
        const val SOME = 0.35f
        const val MORE = 1.05f
        const val MOST = 1.9f
    }
}
