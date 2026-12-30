package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.data.Details
import com.glasssky.app.data.Details.Kind
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Sun
import com.glasssky.app.data.Theme
import com.glasssky.app.sky.Drawn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Something on the window that a page grows out of, and goes back into. */
class Spot {
    var at by mutableStateOf<Rect?>(null)
    var corners = Corners(26.dp)
    var color = Color.Transparent
    var content: (@Composable () -> Unit)? = null

    /** Whether a remote is on it. Then it has the strong color, and its page comes out of that, and goes back into it. */
    var lit = 0f

    /** The tile itself, inside of what a finger or a remote does to it, what it's in, and what on it is on its page as well. */
    var box: LayoutCoordinates? = null
    var frame: LayoutCoordinates? = null
    val parts = HashMap<Part, LayoutCoordinates>()

    /** Where it can be seen right now. Under a finger that's a little smaller, and a remote makes it a little bigger. */
    fun now(): Rect? = box?.takeIf { it.isAttached }?.let { b -> frame?.takeIf { it.isAttached }?.localBoundingBoxOf(b, false) ?: b.boundsInRoot() } ?: at

    /** How big it is by itself. */
    val own: Size get() = box?.takeIf { it.isAttached }?.size?.let { Size(it.width.toFloat(), it.height.toFloat()) } ?: at?.size ?: Size(1f, 1f)

    /** What the page that's open draws all the way by itself. */
    val takes = mutableStateMapOf<Part, Boolean>()

    /** What else has a place on that page, and the way there, for as long as there is one. */
    internal val homes = mutableStateMapOf<Part, Boolean>()
    internal var travel: Travel? = null

    /** How the sun's way is drawn on this one: where the horizon is, how high it gets, and how big the sun is. */
    var way: FloatArray? = null

    /** All of it is one part: the moon on the window has nothing else on it. */
    var whole: Part? = null

    fun has(part: Part) = part == whole || parts[part]?.isAttached == true && box?.isAttached == true

    /** Where one of them is on the tile. */
    fun part(part: Part): Rect? {
        if (part == whole) return at?.let { Rect(Offset.Zero, it.size) }
        val box = box?.takeIf { it.isAttached } ?: return null
        return parts[part]?.takeIf { it.isAttached }?.let { box.localBoundingBoxOf(it, false) }
    }
}

/** Where each of them is, and which one was opened. */
@Stable
class Spots {
    private val all = HashMap<Any, Spot>()
    operator fun get(key: Any): Spot = all.getOrPut(key) { Spot() }
    var from by mutableStateOf<Any?>(null)

    /** The one whose page has taken its place. */
    var shown by mutableStateOf<Any?>(null)

    /** What all of them are in. It moves back a little while a page is up, and that doesn't count. */
    var frame: LayoutCoordinates? = null

    /** Where a remote starts when it goes below the hours, and how far down that is. */
    var first: Any? = null
    var start = 0
}

/** How round a tile is where it meets the next one, and how much is between them. A piece of glass bends what's behind it all the way round, and that takes softer corners. */
val near: Dp get() = if (Faces.theme == Theme.GLASS) 17.dp else 10.dp
val between: Dp get() = if (Faces.theme == Theme.GLASS) 6.dp else 5.dp

/** How high a tile is that has one thing in it, and one that has a picture. */
const val HALF = 134
const val SUN_HIGH = 172
const val MOON_HIGH = 118

/** A row of tiles: each with how many columns of the grid it takes. */
class Line2(val tiles: List<Pair<Block, Int>>) { val columns = tiles.sumOf { it.second } }

/** Everything there is to say about this place, laid out in [columns]. What nobody knows here isn't in it. */
fun blocks(state: SkyState, h: Hours, d: Details, m: Moment, columns: Int, rain: Boolean): List<Line2> {
    val all = buildList {
        if (rain) add(Block.RAIN to 2)
        add(Block.WIND to 1)
        if (m.dust != null) add(Block.AIR to 1)
        add(Block.FEELS to 1)
        if (d.has(Kind.DAMP, m.at)) add(Block.DAMP to 1)
        add(Block.SUN to 2)
        add(Block.UV to 1)
        add(Block.CLOUDS to 1)
        if (d.has(Kind.PRESSURE, m.at)) add(Block.PRESSURE to 1)
        if (d.has(Kind.SIGHT, m.at)) add(Block.SIGHT to 1)
        add(Block.MOON to 2)
        if (d.past(m.at) != null) add(Block.PAST to 1)
        if (d.pollen(m.at).isNotEmpty()) add(Block.POLLEN to 1)
        if (d.lying(m.hour) != null) add(Block.SNOW to 1)
    }.toMutableList()
    val out = ArrayList<Line2>()
    while (all.isNotEmpty()) {
        val row = ArrayList<Pair<Block, Int>>()
        var left = columns
        while (left > 0) {
            // What fits next. If that's nothing, the last one gets the rest.
            val i = all.indexOfFirst { it.second <= left }
            if (i < 0) break
            row += all.removeAt(i)
            left -= row.last().second
        }
        // Whatever's left over is shared, the narrowest one first.
        while (left > 0) {
            val i = row.indices.reversed().minBy { row[it].second }
            row[i] = row[i].first to row[i].second + 1
            left--
        }
        out += Line2(row)
    }
    return out
}

/** Which page a tile opens. */
fun page(b: Block): Page = when (b) {
    Block.DAYS -> Page.DAY
    Block.RAIN -> Page.RAIN
    Block.WIND -> Page.WIND
    Block.AIR -> Page.DUST
    Block.POLLEN -> Page.POLLEN
    Block.FEELS -> Page.WARMTH
    Block.PAST -> Page.PAST
    Block.DAMP -> Page.DAMP
    Block.SUN -> Page.SUN
    Block.UV -> Page.UV
    Block.CLOUDS -> Page.CLOUDS
    Block.PRESSURE -> Page.PRESSURE
    Block.SIGHT -> Page.SIGHT
    Block.MOON -> Page.MOON
    Block.SNOW -> Page.GROUND
}

/** All of the tiles, one row after the other, and what the [station] says at their end. [steer] is there when a remote goes through them. */
@Composable
fun Grid(state: SkyState, look: Look, spots: Spots, columns: Int, rain: Boolean, modifier: Modifier = Modifier, steer: Steer? = null, tall: Int = HALF, big: Dp = 30.dp, gap: Dp = between, first: Boolean = true, station: Boolean = false, seen: ((Rect) -> Unit)? = null) {
    val h = state.hours ?: return
    val m = state.moment ?: return
    val d = h.details
    // Which ones there are doesn't change from one hour to the next, or everything would jump around.
    val rows = remember(h, columns, rain) { blocks(state, h, d, h.moments.first(), columns, rain) }
    // A small one that's left over at the end shares its row with the station.
    val shares = station && columns == 3 && rows.last().tiles.singleOrNull()?.first.let { it != null && it != Block.MOON && it != Block.SUN && it != Block.RAIN }
    val right = if (h.skill() != null) Page.RIGHT else null
    // Bigger letters need more room.
    val more = (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEachIndexed { y, row ->
            val high = if (columns > 2) tall * (1 + more * 0.5f) else row.tiles.maxOf { (b, _) -> when (b) { Block.RAIN -> 92 * (1 + more * 0.3f); Block.SUN -> SUN_HIGH * (1 + more * 0.8f); Block.MOON -> MOON_HIGH * (1 + more * 0.6f); else -> (if (row.tiles.size == 1) tall - 22 else tall) * (1 + more * 0.5f) + if (more > 0.15f && row.tiles.size > 1) 20 else 0 } }
            Row(Modifier.fillMaxWidth().height(high.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.tiles.forEachIndexed { x, (b, n) ->
                    val top = y == 0 && first
                    val last = y == rows.size - 1 && (!station || shares)
                    val corners = Corners(if (top && x == 0) big else near, if (top && x == row.tiles.size - 1) big else near, if (last && x == row.tiles.size - 1 && !shares) big else near, if (last && x == 0) big else near)
                    // A tile that's as wide as two also has the gap between them.
                    val wide = if (shares && y == rows.size - 1) 1 else n
                    Card(state, look, spots, b, corners, Modifier.weight(wide + (wide - 1) * gap.value / 200f).fillMaxHeight(), steer, seen) { l -> Tile(state, b, h, d, m, l, row.tiles.size > 1) }
                }
                if (shares && y == rows.size - 1) Card(state, look, spots, "station", Corners(near, near, big, near), Modifier.weight(2 + gap.value / 200f).fillMaxHeight(), steer, seen, right) { l -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) { Station(state, l) } }
            }
        }
        if (station && !shares) Card(state, look, spots, "station", Corners(near, near, big, big), Modifier.fillMaxWidth(), steer, seen, right) { l -> Station(state, l) }
    }
}

/** A tile: it opens its page if it has one, and comes in the first time that it's scrolled to. */
@Composable
fun Card(state: SkyState, look: Look, spots: Spots, key: Any, corners: Corners, modifier: Modifier = Modifier, steer: Steer? = null, seen: ((Rect) -> Unit)? = null, page: Page? = page(key as Block), says: String? = null, bare: Boolean = false, deep: Float = 0.965f, content: @Composable (Look) -> Unit) {
    val spot = spots[key]
    val lit = steer?.glow(key)?.value ?: 0f
    val base = if (bare) Color.Transparent else if (key is Block) look.tile(key) else look.tile
    val color = if (steer == null) base else if (bare) look.bubble.copy(alpha = look.bubble.alpha * lit.coerceIn(0f, 1f)) else lerp(base, look.bubble, lit.coerceIn(0f, 1f))
    val own = (if (key is Block) look.copy(bar = look.bar(key), tile = base) else look).lit(lit)
    spot.corners = corners
    spot.color = color
    spot.lit = lit.coerceIn(0f, 1f)
    spot.content = { Box(Modifier.fillMaxSize().clip(corners.shape())) { content(own) } }
    fun open() { if (state.page == null && page != null) { spots.from = key; state.open(page) } }
    val way = remember { Animatable(0f) }
    var here by remember { mutableStateOf(false) }
    LaunchedEffect(here) { if (here) way.animateTo(1f, spring(0.74f, 320f)) }
    Box(
        (if (steer != null) modifier.steer(steer, key, if (bare) 0.02f else 0.035f, seen = seen) { open() } else modifier).graphicsLayer {
            val a = way.value
            fade(if (spots.shown == key) 0f else a * 3f)
            translationY = (1f - a) * 26.dp.toPx()
            scaleX = 0.97f + 0.03f * a
            scaleY = 0.97f + 0.03f * a
        }.onGloballyPositioned {
            spot.frame = spots.frame
            spot.at = spots.frame?.takeIf { f -> f.isAttached }?.localBoundingBoxOf(it, false) ?: it.boundsInRoot()
            if (!here && it.isAttached && it.positionInRoot().y < it.rootHigh() - 40) here = true
        }.let { if (page == null) it else it.press(says, deep, Feel.OPEN) { open() } }.onGloballyPositioned { spot.box = it }.let { if (color.alpha > 0.004f) it.pane({ color }, corners, own) else it }
    ) { CompositionLocalProvider(LocalSpot provides spot) { if (key == Block.SUN || key == Block.DAMP) Box(Modifier.fillMaxSize().clip(corners.shape())) { content(own) } else content(own) } }
}

private fun LayoutCoordinates.rootHigh(): Float {
    var c: LayoutCoordinates = this
    while (true) c = c.parentLayoutCoordinates ?: return c.size.height.toFloat()
}

/** What's on a tile. [beside] is whether there are others in its row. */
@Composable
fun Tile(state: SkyState, b: Block, h: Hours, d: Details, m: Moment, look: Look, beside: Boolean) {
    val u = h.units
    when (b) {
        Block.RAIN -> RainTile(m, look, h.words.heavy(m.at))
        Block.WIND -> Half("Wind", h.words.blows(m.hour), look, { Rolling({ state.flow { (it.hour.wind * u.speed.times).roundToInt().toFloat() } }, h, big(), look.ink, sign = u.speed.sign, signStyle = small()) }) {
            // It points where the wind goes, on the shape everything strong in here has.
            Box(Modifier.size(48.dp).cookie({ look.bar }, { m.hour.dir - 90f }), contentAlignment = Alignment.Center) { Needle(m.hour.dir, solid(look), Modifier.size(25.dp)) }
        }
        Block.AIR -> if (m.dust != null) Half(air(state), m.dust.word.replaceFirstChar { it.uppercase() } + ". " + arrayOf("Open the windows.", "Fine for a run.", "Keep the windows shut.", "Better stay inside.")[m.dust.level], look, { Rolling({ state.flow { it.dust?.ug?.toInt()?.toFloat() ?: Float.NaN } }, h, big(), look.ink) }) { Steps(m.dust.level, look, Modifier.size(15.dp, 48.dp)) }
        Block.FEELS -> Half("Feels like", d.feels(m.hour), look, { Rolling({ state.flow { u.whole(it.hour.feels).toFloat() } }, h, big(), look.ink, sign = "°") }) { Hanger(h, m, look) }
        Block.DAMP -> Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().on(Part.SIGN)) { Water(state, look) }
            Half(Kind.DAMP.title, d.note(Kind.DAMP, m.at), look, { Number(state, h, d, Kind.DAMP, look) }, null)
        }
        Block.UV -> Half(Kind.UV.title, d.note(Kind.UV, m.at), look, { Number(state, h, d, Kind.UV, look) }) { Arc(look) { state.flow { it.hour.uv } / 11f } }
        Block.CLOUDS -> Half(Kind.CLOUDS.title, d.note(Kind.CLOUDS, m.at), look, { Number(state, h, d, Kind.CLOUDS, look) }) { Layers(state, look) }
        Block.PRESSURE -> Half(Kind.PRESSURE.title, d.note(Kind.PRESSURE, m.at), look, { Number(state, h, d, Kind.PRESSURE, look) }) { Dial(look) { (state.flow { it.hour.pressure } - 1013f) / 34f } }
        Block.SIGHT -> Half(Kind.SIGHT.title, d.note(Kind.SIGHT, m.at), look, { Number(state, h, d, Kind.SIGHT, look) }) { Far(look) { state.flow { it.hour.sight } } }
        Block.PAST -> d.past(m.at)?.let { (big, note) -> Half(d.than(m.at), note, look, { Tell(big, round(if (big.length > 8) 21.5f else 25f, 30f, (-0.01f).em), look.ink, lines = 1) }) { d.pastOf(m.at)?.let { (a, c) -> Bars2(a, c, look) } } }
        Block.POLLEN -> d.pollen(m.at).firstOrNull()?.let { (name, much, level) -> Half("Pollen", "$name, ${much.roundToInt()} grains in a cubic meter.", look, { Tell(d.pollenWord(level), round(28f, 32f, (-0.01f).em), look.ink, lines = 1) }) { Steps(level, look, Modifier.size(15.dp, 48.dp)) } }
        Block.SNOW -> Half(GROUND, if (d.lying(m.hour) == null) "The snow is gone by then." else "That’s how high the snow lies.", look, { Tell(d.lying(m.hour) ?: "Nothing", round(28f, 32f, (-0.01f).em), look.ink, lines = 1) }) { Stick(state, h, look) }
        Block.SUN -> SunTile(state, h, d, m, look)
        Block.MOON -> MoonTile(h, d, m, look, beside)
        Block.DAYS -> Unit
    }
}

@Composable private fun big() = round(if (Faces.theme == Theme.SEA) 35f else 38f, 40f, (-0.03f).em)
@Composable private fun small() = words(18, 22, FontWeight.SemiBold)

@Composable
private fun Number(state: SkyState, h: Hours, d: Details, k: Kind, look: Look) = d.sign(k).let { s ->
    Rolling({ state.flow { d.whole(k, it.hour) } }, h, if (k == Kind.PRESSURE) round(if (look.theme == Theme.SEA) 28f else if (d.point(k) > 0) 31f else 33f, 40f, (-0.03f).em) else if (k == Kind.CLOUDS || k == Kind.DAMP) round(if (look.theme == Theme.SEA) 31f else 34f, 40f, (-0.03f).em) else big(), look.ink, sign = s, signStyle = if (s == "%" || s.isEmpty()) null else small(), point = d.point(k))
}

/** What it is, the number, and what that means. The number always stays at the same height. */
@Composable
private fun Half(title: String, note: String, look: Look, number: @Composable () -> Unit, sign: (@Composable BoxScope.() -> Unit)?) = Box(Modifier.fillMaxSize().padding(start = 18.dp, end = 14.dp, top = 13.dp, bottom = 10.dp)) {
    Column {
        Say(title, words(14, 18), look.ink, Modifier.on(Part.LABEL), lines = 1)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.height(37.dp), contentAlignment = Alignment.CenterStart) { Box(Modifier.on(Part.NUMBER)) { number() } }
        Spacer(Modifier.height(6.dp))
        Tell(note, words(14, 18), look.ink, Modifier.padding(end = 4.dp), lines = if (LocalDensity.current.fontScale > 1.15f) 3 else 2)
    }
    if (sign != null) Box(Modifier.align(Alignment.TopEnd).padding(top = 1.dp).on(Part.SIGN)) { sign() }
}

/** Four steps, and it's on one of them. */
@Composable
fun Steps(level: Int, look: Look, modifier: Modifier) = Box(modifier.drawBehind {
    val gap = 3.5.dp.toPx()
    val h = (size.height - 3 * gap) / 4
    for (i in 0..3) drawRoundRect(look.bar, Offset(0f, size.height - (i + 1) * h - i * gap), Size(size.width, h), CornerRadius(h / 2), alpha = if (i <= level) 1f else 0.26f)
})

/** The day before, and now. */
@Composable
private fun Bars2(a: Float, b: Float, look: Look) {
    val way by animateFloatAsState(b - a, spring(0.6f, 200f), label = "past")
    Box(Modifier.size(28.dp, 48.dp).drawBehind {
        val (then, now) = pair(Rect(Offset.Zero, size), way, density)
        for ((r, strength) in listOf(then to 0.4f, now to 1f)) drawRoundRect(look.bar, r.topLeft, r.size, CornerRadius(r.width / 2), alpha = strength)
    })
}

/** The tile fills up as high as the air is full of water. It never lies quite still. */
@Composable
private fun Water(state: SkyState, look: Look) {
    val path = remember { Path() }
    // It only has to move while it's on the screen.
    var seen by remember { mutableStateOf(true) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { seen = it.boundsInRoot().height > 1f }.drawBehind {
        if (seen) state.pane.frame
        val t = state.pane.time
        val v = state.flow { it.hour.humid.toFloat() } / 100f
        if (v.isNaN()) return@drawBehind
        val y = size.height * (1f - 0.86f * v)
        val a = 3.2.dp.toPx()
        for (n in 0..1) {
            path.rewind()
            path.moveTo(0f, size.height)
            var x = 0f
            while (x <= size.width + 8f) {
                path.lineTo(x, y + n * 5.dp.toPx() + a * sin(x / size.width * 5.2f + t * (0.8f + n * 0.35f) + n * 2.1f))
                x += 8f
            }
            path.lineTo(size.width, size.height)
            path.close()
            drawPath(path, look.bar, alpha = if (n == 0) 0.13f else 0.12f)
        }
    })
}

/** Half a ring, and where on it this is. */
@Composable
private fun Arc(look: Look, at: () -> Float) = Box(Modifier.size(54.dp, 40.dp).drawBehind {
    val w = 9.dp.toPx()
    val r = (size.width - w) / 2
    val c = Offset(size.width / 2, r + w / 2)
    val v = at().let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
    val box = Size(r * 2, r * 2)
    drawArc(look.bar, 180f, 180f, false, c - Offset(r, r), box, 0.26f, Stroke(w, cap = StrokeCap.Round))
    if (v > 0.004f) drawArc(look.bar, 180f, 180f * v, false, c - Offset(r, r), box, 1f, Stroke(w, cap = StrokeCap.Round))
    val a = PI.toFloat() * (1f + v)
    drawCircle(look.bar, 8.dp.toPx(), c + Offset(cos(a) * r, sin(a) * r))
})

/** High ones, the ones in the middle, and low ones: how much of the sky each of them covers. */
@Composable
private fun Layers(state: SkyState, look: Look) = Box(Modifier.size(42.dp, 36.dp).drawBehind {
    val h = 8.dp.toPx()
    for (i in 0..2) {
        val v = state.flow { m -> m.hour.let { if (i == 0) it.high else if (i == 1) it.middle else it.low } }.let { if (it.isNaN()) state.flow { m -> m.hour.cloud } else it }.coerceIn(0f, 1f)
        val y = i * (size.height - h) / 2
        drawRoundRect(look.bar, Offset(0f, y), Size(size.width, h), CornerRadius(h / 2), alpha = 0.26f)
        if (v > 0.02f) drawRoundRect(look.bar, Offset((size.width - h) * (1 - v) * 0.5f, y), Size(h + (size.width - h) * v, h), CornerRadius(h / 2))
    }
})

/** A barometer: straight up is as usual, and it leans over to where the weather goes. */
@Composable
private fun Dial(look: Look, at: () -> Float) {
    val path = remember { Path() }
    Box(Modifier.size(42.dp).cookie({ look.bar }, { -90f }).drawBehind {
        val v = at().let { if (it.isNaN()) 0f else it.coerceIn(-1f, 1f) }
        val ink = solid(look)
        rotate(v * 118f) {
            val w = size.width
            path.rewind()
            path.moveTo(w * 0.5f, w * 0.17f)
            path.lineTo(w * 0.585f, w * 0.52f)
            path.lineTo(w * 0.415f, w * 0.52f)
            path.close()
            drawPath(path, ink)
            drawPath(path, ink, style = Stroke(w * 0.05f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        drawCircle(ink, size.width * 0.105f)
    })
}

/** Hills, one behind the other. The farther you can see, the more of them there are. */
@Composable
private fun Far(look: Look, sight: () -> Float) {
    val path = remember { Path() }
    val box = remember { Path() }
    Box(Modifier.size(58.dp, 40.dp).drawBehind {
        val s = sight().let { if (it.isNaN()) 0f else it }
        clipPath(box.box(size, 12.dp.toPx(), 12.dp.toPx(), 12.dp.toPx(), 12.dp.toPx())) {
            drawRect(look.bar, alpha = 0.16f)
            for (i in 0..3) {
                // From the one at the back, 20 km away, to the one that's always there.
                val need = floatArrayOf(17_000f, 9_000f, 3_500f, 0f)[i]
                val a = if (i == 3) 1f else ((s - need * 0.55f) / (need * 0.6f)).coerceIn(0f, 1f) * floatArrayOf(0.28f, 0.42f, 0.62f)[i]
                if (a <= 0.01f) continue
                path.rewind()
                path.moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width + 3f) {
                    path.lineTo(x, size.height * (0.24f + i * 0.19f) + size.height * 0.10f * sin(x / size.width * (5.4f - i * 0.7f) + i * 2.3f))
                    x += 3f
                }
                path.lineTo(size.width, size.height)
                path.close()
                drawPath(path, look.bar, alpha = a)
            }
        }
    })
}

@Composable
fun RainTile(m: Moment, look: Look, more: String = "") = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    // Next to others it's as high as they are, and says the same things in the same places.
    val high = maxHeight > 116.dp
    Row(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = if (high) 13.dp else 0.dp, bottom = if (high) 16.dp else 0.dp), verticalAlignment = if (high) Alignment.Bottom else Alignment.CenterVertically) {
        Column((if (high) Modifier.fillMaxHeight() else Modifier).padding(end = 14.dp)) {
            Say("${m.chance}% chance of ${if (m.snow) "snow" else "rain"}", words(14, 18), look.ink, lines = 1)
            Tell(m.rain, if (high) round(24f, 30f, (-0.01f).em) else round(22f, 28f, (-0.01f).em), look.ink, Modifier.padding(top = 2.dp).lower(), lines = 1)
            if (high && more.isNotEmpty()) Tell(more, words(14, 18), look.ink, Modifier.padding(top = 5.dp).widthIn(max = 180.dp), lines = 3)
        }
        Bars(m.bars, look.bar, Modifier.weight(1f).height(if (high) 78.dp else 50.dp))
    }
}

/** The sun's way through the day, with the sun where it is at the hour on the bar. */
@Composable
private fun SunTile(state: SkyState, h: Hours, d: Details, m: Moment, look: Look) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val (head, note) = d.sun(m.at)
    if (maxHeight < 150.dp) {
        // A low one has no room over the words, so the sun goes past them.
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(0.80f).padding(start = 18.dp, top = 13.dp)) {
                Say("Sun", words(14, 18), look.ink, Modifier.on(Part.LABEL))
                Tell(head, round(24f, 30f, (-0.01f).em), look.ink, Modifier.padding(top = 1.dp).lower().on(Part.HEAD), lines = 1)
                Tell(note, words(14, 18), look.ink, Modifier.padding(top = 5.dp), lines = 3)
            }
            LocalSpot.current?.way = floatArrayOf(0.70f, 0.20f, 28f)
            SunWay(state, h, look, Modifier.weight(1f).fillMaxHeight().on(Part.SIGN), 0.70f, 0.20f, 28.dp)
        }
        return@BoxWithConstraints
    }
    // The same room for what's written, however high the tile is.
    val fs = LocalDensity.current.fontScale
    val lines = if (fs > 1.12f) 2 else 1
    val foot = 1f - (43 + 18 * fs * lines).dp / maxHeight
    LocalSpot.current?.way = floatArrayOf(foot, 0.30f, 26f)
    SunWay(state, h, look, Modifier.fillMaxSize().on(Part.SIGN), foot, 0.30f, 26.dp)
    Column(Modifier.padding(start = 18.dp, top = 13.dp, end = 18.dp)) {
        Say("Sun", words(14, 18), look.ink, Modifier.on(Part.LABEL))
        Tell(head, round(24f, 30f, (-0.01f).em), look.ink, Modifier.padding(top = 1.dp).lower().on(Part.HEAD), lines = 1)
    }
    Tell(note, words(14, 18), look.ink, Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 18.dp, bottom = 11.dp), lines = lines)
}

/** One day from midnight to midnight as a hill that the sun goes over. [foot] is where the horizon is, and [top] how high it gets at most. On a page it can come [from] the tile. */
@Composable
fun SunWay(state: SkyState, h: Hours, look: Look, modifier: Modifier, foot: Float, top: Float, ball: Dp, from: Boolean = false) {
    val travel = LocalTravel.current?.takeIf { from && it.spot.has(Part.SIGN) && it.spot.way != null }
    if (travel != null) DisposableEffect(travel.spot) {
        travel.spot.takes[Part.SIGN] = true
        onDispose { travel.spot.takes.remove(Part.SIGN) }
    }
    var place by remember { mutableStateOf<LayoutCoordinates?>(null) }
    /** Where it is right now, and how much of a page this is already. */
    fun now(w: Float, h: Float): Pair<Rect, Float> {
        val t = travel?.takeIf { !it.done } ?: return Rect(0f, 0f, w, h) to 1f
        val to = t.home(place) ?: return Rect(0f, 0f, w, h) to 1f
        return (t.now(Part.SIGN, to) ?: to).translate(-to.left, -to.top) to t.part
    }
    val p = h.report.place
    val zone = h.report.zone
    val path = remember { Path() }
    val m = state.moment ?: return
    val from0 = remember(h, m.at) { h.report.local(m.at).toLocalDate().atStartOfDay(zone).toEpochSecond() }
    val day = remember(h, from0) { FloatArray(97) { Sun.height(from0 + it * 900L, p.lat, p.lon).toFloat() } }
    val high = remember(day) { max(day.max(), 12f) }
    var box by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    Box((if (from && travel == null) modifier.goes() else modifier).onGloballyPositioned { place = it }.onSizeChanged { box = it }.drawBehind {
        val (r, p) = now(size.width, size.height)
        val low = mix(travel?.spot?.way?.get(0) ?: foot, foot, p)
        val up = mix(travel?.spot?.way?.get(1) ?: top, top, p)
        val y0 = r.top + r.height * low
        val k = (r.height * (low - up)) / high
        fun y(v: Float) = y0 - rise(v, k, high)
        // Where the hour on the bar is in this day.
        val now = ((h.at(state.along.value) - from0) / 86400f).coerceIn(0f, 1f)
        fun line(a: Float, b: Float) {
            path.rewind()
            var i = a
            path.moveTo(r.left + a * r.width, y(at(day, a)))
            while (i < b) { i += 1 / 96f; path.lineTo(r.left + min(i, b) * r.width, y(at(day, min(i, b)))) }
        }
        clipPath(path.apply { rewind(); addRect(Rect(r.left, r.top, r.right, y0)) }) {
            path.rewind()
            path.moveTo(r.left, y0)
            for (i in 0..96) path.lineTo(r.left + i / 96f * r.width, y(day[i]))
            path.lineTo(r.right, y0)
            path.close()
            drawPath(path, look.bar, alpha = 0.15f)
        }
        val w = 3.dp.toPx()
        line(0f, 1f)
        drawPath(path, look.bar, alpha = 0.30f, style = Stroke(w, cap = StrokeCap.Round))
        if (now > 0.002f) { line(0f, now); drawPath(path, look.bar, alpha = 0.85f, style = Stroke(w, cap = StrokeCap.Round)) }
        drawLine(look.bar, Offset(r.left, y0), Offset(r.right, y0), 1.5.dp.toPx(), alpha = 0.38f)
    }) {
        Box(Modifier.size(ball).graphicsLayer {
            val now = ((h.at(state.along.value) - from0) / 86400f).coerceIn(0f, 1f)
            val v = at(day, now)
            val (r, p) = now(box.width.toFloat(), box.height.toFloat())
            val low = mix(travel?.spot?.way?.get(0) ?: foot, foot, p)
            val up = mix(travel?.spot?.way?.get(1) ?: top, top, p)
            val y0 = r.top + r.height * low
            val k = (r.height * (low - up)) / high
            val s = mix((travel?.spot?.way?.get(2) ?: ball.value) / ball.value, 1f, p)
            scaleX = s
            scaleY = s
            translationX = r.left + now * r.width - size.width / 2
            translationY = y0 - rise(v, k, high) - size.height / 2
            alpha = if (v > -0.8f) 1f else 0.55f
        }.cookie({ look.bar }, { state.along.value * 14f }))
    }
}

/** How far above the horizon something is drawn. Below it's only a shallow dip: how deep down the sun is at night is nobody's business. */
private fun rise(v: Float, k: Float, high: Float): Float = if (v > 0) v * k else -high * k * 0.27f * (1 - kotlin.math.exp(v / high / 0.27f))

private fun at(day: FloatArray, t: Float): Float {
    val x = (t * 96f).coerceIn(0f, 96f)
    val i = x.toInt().coerceAtMost(95)
    return day[i] + (day[i + 1] - day[i]) * (x - i)
}

/** The moon in one color: as much of it as there is, leaning the way it does. */
@Composable
fun Disc(ahead: Float, limb: Float, turn: Float, look: Look, modifier: Modifier) {
    val path = remember { Path() }
    val way by animateFloatAsState(ahead, spring(1f, 60f), label = "moon")
    Box(modifier.drawBehind {
        val r = size.minDimension / 2
        // By day the page is light, and the moon has to be lighter still.
        val lit = if (look.light) MoonDay else look.bar
        if (look.light) drawCircle(lerp(look.bar, look.ink, 0.6f), r) else drawCircle(look.bar, r, alpha = 0.22f)
        path.asAndroidPath().let { p -> p.rewind(); with(Drawn) { p.lit(r, way) } }
        translate(size.width / 2, size.height / 2) { rotate(270f - limb + turn, Offset.Zero) {
            drawPath(path, lit)
            // Its seas, in what the tile itself is made of.
            clipPath(path) { for ((x, y, q) in Seas) drawCircle(if (look.light) MoonSea else look.tile.copy(alpha = 1f), r * q, Offset(x * r, y * r), alpha = if (look.light) 0.9f else 0.20f) }
        } }
    })
}

private val MoonDay = Color(0xFFFFEBB0)
private val MoonSea = Color(0xFFF6DB92)
private val Seas = listOf(Triple(-0.30f, -0.34f, 0.27f), Triple(0.10f, -0.42f, 0.17f), Triple(0.36f, -0.16f, 0.20f), Triple(-0.48f, 0.06f, 0.20f), Triple(-0.10f, 0.36f, 0.14f), Triple(0.56f, 0.18f, 0.10f))

@Composable
private fun MoonTile(h: Hours, d: Details, m: Moment, look: Look, beside: Boolean) = Row(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
    val (name, note) = d.moon(m.at)
    // Next to others it says things where they say them.
    Column(Modifier.weight(1f).let { if (beside) it.fillMaxHeight().padding(top = 13.dp) else it }.padding(end = 14.dp)) {
        Say("Moon", words(14, 18), look.ink, Modifier.on(Part.LABEL))
        Tell(name, round(24f, 30f, (-0.01f).em), look.ink, Modifier.padding(top = 1.dp).lower().on(Part.HEAD), lines = 1)
        Tell(note, words(14, 18), look.ink, Modifier.padding(top = 5.dp), lines = 2)
    }
    val c = m.scene.moon
    Disc(c.ahead, c.limb, 0f, look, Modifier.size(78.dp).on(Part.SIGN))
}

/** How often they've been right, held against the weather station that's nearest to here, and what that says right now. */
@Composable
fun Station(state: SkyState, look: Look, modifier: Modifier = Modifier) {
    val h = state.hours ?: return
    val r = h.report
    val reads = r.reading?.takeIf { it.at > state.time - 5400 }?.let { x -> "The weather station at ${x.station.name}, ${x.station.km.roundToInt().coerceAtLeast(1)} km from here, read ${h.units.degrees(x.temp)} at ${h.words.minute(x.at)}. " }.orEmpty()
    val note = reads + (if (reads.isEmpty()) sources(state) else if (r.record != null) "All nine forecasts are checked against it every day." else "")
    val s = h.skill()
    Column(modifier.padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 15.dp)) {
        if (s != null) {
            Say(RIGHT, words(14, 18), look.ink, Modifier.on(Part.LABEL), lines = 1)
            Tell(kept(s), round(24f, 30f, (-0.01f).em), look.ink, Modifier.padding(top = 1.dp, bottom = 5.dp).lower().on(Part.HEAD), lines = 1)
        }
        Say(note, words(14, if (s == null) 20 else 18), look.ink)
    }
}
