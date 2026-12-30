package com.glasssky.app.sky

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.glasssky.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max

/** The skies there's a picture of. What the weather makes of them is a [Scene]. */
enum class Sky { CLEAR, CLOUDY, RAIN, STORM, SNOW, NIGHT, DAWN, DUSK, GLOW, DUST }

/** A color on the way to another one. */
internal fun blend(a: Int, b: Int, t: Float): Int {
    fun of(at: Int) = ((a ushr at and 255) + ((b ushr at and 255) - (a ushr at and 255)) * t).toInt() shl at
    return of(24) or of(16) or of(8) or of(0)
}

/** What the window's made of: clear glass that things run down, nothing at all because it's open, or glass that the sea has worn. */
enum class Glass { CLEAR, OPEN, WORN }

/**
 * What's outside the window, and what it does to the glass. All of them go
 * from 0 to 1.
 */
data class Scene(
    val sky: Sky,
    /** How much of the sky is clouds. */
    val cover: Float = 0.4f,
    /** How fogged up the glass is. */
    val fog: Float = 0f,
    /** How many drops are on it. */
    val wet: Float = 0f,
    /** How hard it's raining behind it. */
    val pour: Float = 0f,
    val snow: Float = 0f,
    /** Where the two are that go over it. */
    val sun: Course = Course.NONE,
    val moon: Course = Course.NONE,
    /** How fast the wind goes across the window, in meters a second: to the right above 0. */
    val wind: Float = 1.6f,
    /** How thick the fog is out there, whatever the glass does. */
    val haze: Float = 0f,
    /** What stands out there, if that's a city that has something. */
    val sight: Sight? = null,
    /** What its light says, if it says something. */
    val lamp: Signal? = null,
    /** What time it is there, from 0 to 24. */
    val clock: Float = 0f,
    /** How fast the wind really is, wherever it goes, in meters a second. */
    val blow: Float = abs(wind)
) {
    /** Somewhere on the way to another one. */
    fun toward(b: Scene, t: Float): Scene {
        val e = t * t * (3 - 2 * t)
        fun mix(p: Float, q: Float, f: Float) = p + (q - p) * f
        fun mix(p: Course, q: Course) = Course(mix(p.along, q.along, t), mix(p.height, q.height, t), p.turn + (((q.turn - p.turn) % 360 + 540) % 360 - 180) * t, mix(p.ahead, q.ahead, t), if (t < 0.5f) p.limb else q.limb)
        return Scene(if (t < 0.5f) sky else b.sky, mix(cover, b.cover, e), mix(fog, b.fog, e), mix(wet, b.wet, e), mix(pour, b.pour, e), mix(snow, b.snow, e), mix(sun, b.sun), mix(moon, b.moon), mix(wind, b.wind, t), mix(haze, b.haze, e),
            if (t < 0.5f) sight else b.sight, between(lamp, b.lamp, t), clock + ((b.clock - clock) % 24 + 36) % 24 * t - 12 * t, mix(blow, b.blow, t))
    }
}

/** What a light says on the way from one hour to the next: its color changes slowly, and the rest in the middle. */
internal fun between(a: Signal?, b: Signal?, t: Float): Signal? = if (a == null || b == null) a ?: b else if (a == b) a else (if (t < 0.5f) a else b).copy(color = blend(a.color, b.color, t))

/**
 * From one hour to the next. The sun doesn't wait for a full hour, though:
 * what the sky looks like while it goes down or comes up is on the way, even
 * if it's over again by the time the next hour begins. [a] and [b] are how
 * high the sun is in those hours.
 */
class Way(val from: Scene, val to: Scene, a: Float = from.sun.height, b: Float = to.sun.height) {
    private val stops: List<Pair<Float, Scene>> = buildList {
        val i = Evening.indexOfFirst { it.first == from.sky }
        val j = Evening.indexOfFirst { it.first == to.sky }
        val between = if (a > b && i >= 0 && j > i + 1) Evening.subList(i + 1, j) else if (a < b && from.sky == Sky.NIGHT && to.sky == Sky.CLEAR) listOf(Sky.DAWN to 1f) else emptyList()
        add(0f to from)
        for ((n, stop) in between.withIndex()) {
            val t = ((a - stop.second) / (a - b)).coerceIn(0.12f + 0.12f * n, 0.88f - 0.12f * (between.size - 1 - n))
            add(t to from.toward(to, t).copy(sky = stop.first))
        }
        add(1f to to)
    }

    /** The skies that are on it. */
    val skies: List<Sky> = stops.map { it.second.sky }

    /** The two that a moment is between, and how far it is from the one to the other. */
    fun at(t: Float): Triple<Scene, Scene, Float> {
        val n = (1 until stops.size - 1).firstOrNull { t < stops[it].first } ?: (stops.size - 1)
        val (x, a) = stops[n - 1]
        val (y, b) = stops[n]
        return Triple(a, b, ((t - x) / (y - x)).coerceIn(0f, 1f))
    }

    private companion object {
        /** The skies that only the sun makes, and how high it is in the middle of each in the evening. */
        val Evening = listOf(Sky.CLEAR to 12f, Sky.DUSK to 2.5f, Sky.GLOW to -3.8f, Sky.NIGHT to -12f)
    }
}

/** A cloud: where it is on a sky 491 wide and 891 tall, and how much cloud there has to be for it to be there. */
class Cloud(val res: Int, val x: Float, val y: Float, val w: Float, val tall: Float, val speed: Float, val from: Float, val alpha: Float = 1f, val flip: Boolean = false)

const val WIDE = 491f
const val TALL = 891f

/** How wide a sky is that was painted lying down. It's as tall as the others. */
const val LYING = 1584f

/** The hills are a picture of their own, because the sun goes down behind them. It begins here. */
const val HILLS = 580f

private fun clouds(sky: Sky): List<Cloud> = when (sky) {
    Sky.CLEAR -> listOf(
        Cloud(R.drawable.wx_sun3, 214f, 262f, 150f, .2062f, 1.2f, .10f, .85f), Cloud(R.drawable.wx_sun2, 318f, 486f, 190f, .3173f, 1.8f, .16f, .92f),
        Cloud(R.drawable.wx_sun1, 306f, 300f, 214f, .525f, 2.6f, .26f), Cloud(R.drawable.wx_sun0, -96f, 190f, 290f, .5721f, 3.4f, .36f),
        Cloud(R.drawable.wx_sun2, -64f, 560f, 250f, .3173f, 2.4f, .48f), Cloud(R.drawable.wx_sun0, 150f, 96f, 330f, .5721f, 3f, .58f, 1f, true),
        Cloud(R.drawable.wx_sun1, 30f, 400f, 260f, .525f, 2.8f, .68f, 1f, true)
    )
    Sky.CLOUDY -> listOf(
        Cloud(R.drawable.wx_cloud4, 150f, 186f, 330f, .1788f, 1.4f, 0f, .95f), Cloud(R.drawable.wx_cloud1, 326f, 300f, 220f, .5458f, 2.2f, 0f),
        Cloud(R.drawable.wx_cloud2, -76f, 470f, 230f, .3979f, 2f, 0f), Cloud(R.drawable.wx_cloud0, -128f, 180f, 260f, .5106f, 3f, 0f),
        Cloud(R.drawable.wx_cloud3, 268f, 690f, 300f, .3667f, 2.6f, 0f)
    )
    Sky.RAIN -> listOf(Cloud(R.drawable.wx_rainfar, -34f, -34f, 560f, .3768f, 0f, 0f), Cloud(R.drawable.wx_rain0, -140f, -150f, 760f, .377f, 0f, 0f))
    Sky.STORM -> listOf(Cloud(R.drawable.wx_stormfar, -34f, -20f, 560f, .4f, 0f, 0f), Cloud(R.drawable.wx_storm0, -140f, -168f, 760f, .4007f, 0f, 0f))
    Sky.SNOW, Sky.DUST -> emptyList()
    Sky.NIGHT -> listOf(
        Cloud(R.drawable.wx_night0, 96f, 236f, 330f, .1313f, 1.4f, .12f, .95f), Cloud(R.drawable.wx_night1, -34f, 420f, 214f, .2795f, 2.2f, .22f),
        Cloud(R.drawable.wx_night2, 246f, 584f, 280f, .1083f, 1.8f, .32f), Cloud(R.drawable.wx_night1, 210f, 330f, 300f, .2795f, 2.6f, .52f, 1f, true),
        Cloud(R.drawable.wx_night0, -60f, 150f, 460f, .1313f, 2f, .62f), Cloud(R.drawable.wx_night1, 40f, 500f, 380f, .2795f, 2.4f, .74f), Cloud(R.drawable.wx_night0, 90f, 410f, 480f, .1313f, 1.6f, .84f, 1f, true)
    )
    Sky.DAWN -> listOf(
        Cloud(R.drawable.wx_dawn3, 176f, 176f, 330f, .2197f, 1.3f, .08f, .9f), Cloud(R.drawable.wx_dawn2, 40f, 360f, 118f, .5152f, 1.8f, .16f, .95f),
        Cloud(R.drawable.wx_dawn1, 296f, 288f, 236f, .4938f, 2.4f, .28f), Cloud(R.drawable.wx_dawn0, -140f, 176f, 318f, .4909f, 3f, .36f),
        Cloud(R.drawable.wx_dawn1, 40f, 480f, 270f, .4938f, 2.6f, .62f, 1f, true)
    )
    Sky.DUSK -> listOf(
        Cloud(R.drawable.wx_gold0, -96f, 188f, 470f, .0955f, 1.4f, .08f), Cloud(R.drawable.wx_gold3, 268f, 306f, 270f, .0896f, 1.8f, .14f),
        Cloud(R.drawable.wx_gold1, 276f, 378f, 276f, .263f, 2.4f, .28f), Cloud(R.drawable.wx_gold2, -60f, 470f, 300f, .1565f, 2f, .36f),
        Cloud(R.drawable.wx_gold1, -40f, 280f, 330f, .263f, 2.8f, .64f, 1f, true)
    )
    Sky.GLOW -> listOf(
        // Behind the big number, or below everything that's written small.
        Cloud(R.drawable.wx_glow2, 60f, 112f, 430f, .1043f, 1.4f, -.1f), Cloud(R.drawable.wx_glow3, -40f, 380f, 290f, .1234f, 1.8f, -.1f),
        Cloud(R.drawable.wx_glow1, 214f, 428f, 330f, .2084f, 2.4f, .16f), Cloud(R.drawable.wx_glow0, -130f, 492f, 440f, .2091f, 2f, .30f),
        Cloud(R.drawable.wx_glow0, 170f, 362f, 420f, .2091f, 2.8f, .50f, 1f, true), Cloud(R.drawable.wx_glow1, -60f, 556f, 330f, .2084f, 2.6f, .60f, 1f, true)
    )
}

/** The clouds of the skies that lie down: farther away, because there's more of the sky to see. */
private fun wideClouds(sky: Sky): List<Cloud> = when (sky) {
    Sky.CLEAR -> listOf(
        Cloud(R.drawable.wx_sun3, 150f, 150f, 220f, .2062f, 1.6f, .10f, .85f), Cloud(R.drawable.wx_sun2, 1230f, 470f, 300f, .3173f, 2.4f, .16f, .92f),
        Cloud(R.drawable.wx_sun1, 690f, 300f, 330f, .525f, 3.4f, .26f), Cloud(R.drawable.wx_sun0, -150f, 60f, 430f, .5721f, 4.4f, .36f),
        Cloud(R.drawable.wx_sun2, 420f, 90f, 340f, .3173f, 3f, .46f), Cloud(R.drawable.wx_sun0, 900f, 60f, 400f, .5721f, 3.8f, .54f, 1f, true),
        Cloud(R.drawable.wx_sun1, 60f, 430f, 360f, .525f, 3.6f, .62f, 1f, true), Cloud(R.drawable.wx_sun0, 560f, 480f, 380f, .5721f, 3.2f, .70f)
    )
    Sky.CLOUDY -> listOf(
        Cloud(R.drawable.wx_cloud4, 470f, 70f, 560f, .1788f, 1.8f, 0f, .95f), Cloud(R.drawable.wx_cloud1, 1180f, 130f, 400f, .5458f, 2.8f, 0f),
        Cloud(R.drawable.wx_cloud2, -70f, 300f, 400f, .3979f, 2.6f, 0f), Cloud(R.drawable.wx_cloud0, 560f, 250f, 470f, .5106f, 3.8f, 0f),
        Cloud(R.drawable.wx_cloud3, 980f, 430f, 520f, .3667f, 3.2f, 0f), Cloud(R.drawable.wx_cloud0, -150f, 560f, 460f, .5106f, 3.6f, 0f, 1f, true)
    )
    Sky.RAIN -> listOf(Cloud(R.drawable.wide_rain_deck, -60f, 0f, 1704f, .1937f, 0f, 0f))
    Sky.STORM -> listOf(Cloud(R.drawable.wide_storm_deck, -60f, 0f, 1704f, .1937f, 0f, 0f))
    Sky.SNOW, Sky.DUST -> emptyList()
    Sky.NIGHT -> listOf(
        Cloud(R.drawable.wx_night0, 120f, 150f, 560f, .1313f, 1.8f, .12f, .95f), Cloud(R.drawable.wx_night1, 880f, 330f, 360f, .2795f, 2.8f, .22f),
        Cloud(R.drawable.wx_night2, 430f, 430f, 480f, .1083f, 2.2f, .32f), Cloud(R.drawable.wx_night0, 900f, 210f, 620f, .1313f, 2f, .42f),
        Cloud(R.drawable.wx_night1, 260f, 260f, 430f, .2795f, 3f, .52f, 1f, true), Cloud(R.drawable.wx_night0, -100f, 380f, 640f, .1313f, 2.4f, .62f, 1f, true),
        Cloud(R.drawable.wx_night1, 1080f, 90f, 460f, .2795f, 2.6f, .72f), Cloud(R.drawable.wx_night0, 420f, 70f, 700f, .1313f, 1.8f, .82f)
    )
    Sky.DAWN -> listOf(
        Cloud(R.drawable.wx_dawn3, 620f, 110f, 520f, .2197f, 1.8f, .08f, .9f), Cloud(R.drawable.wx_dawn2, 250f, 330f, 220f, .5152f, 2.4f, .16f, .95f),
        Cloud(R.drawable.wx_dawn1, 1120f, 190f, 380f, .4938f, 3.2f, .28f), Cloud(R.drawable.wx_dawn0, -130f, 150f, 500f, .4909f, 4f, .36f),
        Cloud(R.drawable.wx_dawn1, 560f, 330f, 400f, .4938f, 3.4f, .56f, 1f, true), Cloud(R.drawable.wx_dawn0, 830f, 60f, 420f, .4909f, 3.6f, .68f, 1f, true)
    )
    Sky.DUSK -> listOf(
        Cloud(R.drawable.wx_gold0, 80f, 210f, 720f, .0955f, 1.8f, .08f), Cloud(R.drawable.wx_gold3, 980f, 360f, 440f, .0896f, 2.4f, .14f),
        Cloud(R.drawable.wx_gold1, 1150f, 150f, 440f, .263f, 3.2f, .28f), Cloud(R.drawable.wx_gold2, 300f, 400f, 480f, .1565f, 2.6f, .36f),
        Cloud(R.drawable.wx_gold1, 520f, 60f, 480f, .263f, 3.6f, .56f, 1f, true), Cloud(R.drawable.wx_gold1, -60f, 460f, 460f, .263f, 3f, .68f)
    )
    Sky.GLOW -> listOf(
        Cloud(R.drawable.wx_glow2, 760f, 190f, 640f, .1043f, 1.8f, -.1f), Cloud(R.drawable.wx_glow3, 560f, 430f, 460f, .1234f, 2.4f, -.1f),
        Cloud(R.drawable.wx_glow1, 1090f, 300f, 440f, .2084f, 3.2f, .16f), Cloud(R.drawable.wx_glow0, 180f, 400f, 560f, .2091f, 2.6f, .30f),
        Cloud(R.drawable.wx_glow0, 600f, 210f, 560f, .2091f, 3.6f, .54f, 1f, true), Cloud(R.drawable.wx_glow1, -80f, 270f, 460f, .2084f, 3f, .66f, 1f, true)
    )
}

/** A sky's pictures. */
class Art(
    /** All that stands still in it. */
    val base: Bitmap,
    /** The hills, if there's something going down behind them. */
    val front: Bitmap?,
    /** The sun as it looks at that time of day. */
    val sun: Bitmap?,
    /** The whole of it as it looks through fogged up glass, small, because there's nothing sharp in it. */
    val fog: Bitmap,
    /** The whole of it, tiny: what a drop shows. */
    val mini: Bitmap,
    val clouds: List<Pair<Cloud, Bitmap>>,
    /** How wide it is, in the same measure that its clouds are in. */
    val wide: Float = WIDE,
    /** How far the sun's picture reaches from its middle. */
    val reach: Float = 0f,
    val drawn: Boolean = false,
    /** A drawn one's hills have a bit more to them. */
    val land: Land? = null
)

/** The hills of a drawn sky: where their picture begins and ends, and the ones that are nearest, for where no city stands. Each of the two ends in one color. */
class Land(val top: Float, val end: Float, val near: Bitmap, val under: Float, val foot: Int, val nearFoot: Int)

/**
 * Keeps the skies that are up, and the ones that are about to be. On the
 * screen they live in graphics memory; [soft] ones can be drawn into a picture
 * as well, which is what widgets are.
 */
class Skies(private val context: Context, private val soft: Boolean = Testing, lies: Boolean = false, flat: Boolean = false) {
    private val art = ConcurrentHashMap<Sky, Art>()
    private var needed: List<Sky> = emptyList()

    /** The window is wider than tall: on a TV, or a tablet that's lying down. */
    @Volatile
    var lying = lies
        private set

    /** Drawn ones, instead of the ones that look real. */
    @Volatile
    var drawn = flat
        private set

    @Volatile
    var glass = Glass.CLEAR

    private val bolts = arrayOfNulls<Bitmap>(3)
    private val drawnBolts = arrayOfNulls<Bitmap>(3)
    private val balloons = arrayOfNulls<Bitmap>(2)
    private val birds = arrayOfNulls<Bitmap>(3)

    operator fun get(sky: Sky): Art? = art[sky]

    /** The moon as it's lit now, or null until somebody has seen to that. */
    @Volatile
    var moon: Bitmap? = null
        private set
    private var moonOf: Triple<Int, Int, Boolean>? = null

    /** Lights the moon. It takes a moment, but once a day is enough. */
    suspend fun light(c: Course) = withContext(Dispatchers.Default) {
        val flat = drawn
        val key = Triple((c.ahead / 3).toInt(), (c.limb / 5).toInt(), flat)
        if (moon != null && moonOf == key) return@withContext
        if (flat) {
            moon = Drawn.moon(c.ahead, c.limb)
            moonOf = key
            return@withContext
        }
        val map = BitmapFactory.decodeResource(context.resources, R.drawable.orb_moon, BitmapFactory.Options().apply { inScaled = false })
        moon = Moonlight.paint(map, c.ahead, c.limb)
        moonOf = key
    }

    fun bird(n: Int): Bitmap? = birds[n]

    /** Lightning. Only there once a storm has been. */
    fun bolt(n: Int): Bitmap? = if (drawn) drawnBolts[n] else bolts[n]
    fun balloon(n: Int): Bitmap? = balloons[n]

    /** The rings around the light of a drawn sky, and a flake for its snow. Made once, for all of them. */
    fun rings(n: Int): Bitmap = rings[n] ?: Drawn.rings(n).also { rings[n] = it }
    private val rings = arrayOfNulls<Bitmap>(2)
    val flake: Bitmap by lazy { Drawn.flake() }

    suspend fun load(sky: Sky): Art {
        val way = lying
        val flat = drawn
        art[sky]?.let { if ((it.wide == LYING) == way && it.drawn == flat) return it }
        return withContext(if (flat) Dispatchers.Default else Dispatchers.IO) { if (flat) draw(sky, way) else read(sky, way) }.also { if (way == lying && flat == drawn) art[sky] = it }
    }

    /** Has these there, the first one first, and lets go of all others, except for what can still be seen. */
    suspend fun want(skies: List<Sky>, sight: Sight? = null, seen: () -> Set<Sky> = { emptySet() }) {
        needed = skies
        this.sight = sight
        for ((n, s) in skies.withIndex()) {
            load(s)
            // The one that's up right now comes with everything that's in it.
            if (n == 0) raise(s)
        }
        art.keys.retainAll(skies.toSet() + seen())
        for (s in skies) raise(s)
        stands.keys.removeAll { it.second !in art.keys || it.first != sight?.id && it.second !in seen() }
    }

    // What stands outside in a big city.

    /** Whether there's to be any of that. */
    @Volatile
    var landmarks = true
    private var sight: Sight? = null
    private val stands = ConcurrentHashMap<Pair<String, Sky>, Stand>()

    /** How many pixels there are to a unit, and how much window there is to its left and its right. Nothing's painted as long as nobody has said so. */
    private var fine = 0f
    private var from = 0f
    private var until = 0f

    fun stand(s: Sight, sky: Sky): Stand? = if (landmarks) stands[s.id to sky]?.takeIf { it.drawn == drawn } else null

    /** The window has been laid out: that's where it's going to stand, in a window that's [w] wide. */
    fun room(g: Ground, w: Float, density: Float) {
        fine = (g.size * density).coerceAtMost(3.4f)
        from = -g.x / g.size - 4f
        until = (w - g.x) / g.size + 4f
    }

    /** Paints what's missing. */
    suspend fun raise() { for (s in needed) raise(s) }

    private suspend fun raise(sky: Sky) {
        val s = sight ?: return
        if (fine <= 0f || !landmarks) return
        val flat = drawn
        // A little larger or smaller is still as good.
        stands[s.id to sky]?.let { if (it.drawn == flat && it.fine in fine * 0.8f..fine * 1.3f && it.from <= from + 6f && it.until >= until - 6f) return }
        withContext(Dispatchers.Default) { Stand.of(context, s, sky, flat, fine, from, until, soft) }?.let { new ->
            // What's only painted anew doesn't have to come up again.
            stands.put(s.id to sky, new)?.let { new.there = it.there }
        }
    }

    /** It was turned around: the same skies again, the other way. What's there stays up until then. */
    suspend fun turn(lies: Boolean) {
        if (lies == lying) return
        lying = lies
        for (s in needed.ifEmpty { art.keys.toList() }) load(s)
        raise()
    }

    /** From the real ones to the drawn ones, or back. */
    suspend fun kind(flat: Boolean) {
        if (flat == drawn) return
        drawn = flat
        for (s in needed.ifEmpty { art.keys.toList() }) load(s)
        raise()
    }

    private fun draw(sky: Sky, lies: Boolean): Art {
        for (i in 0..1) rings(i)
        if (sky == Sky.STORM && drawnBolts[0] == null) for (i in 0..2) drawnBolts[i] = Drawn.bolt(i)
        if (sky == Sky.DAWN && balloons[0] == null) for (i in 0..1) balloons[i] = Drawn.balloon(i)
        return Drawn.art(sky, lies, soft)
    }

    private fun read(sky: Sky, lies: Boolean): Art {
        val (base, fog, mini) = if (lies) when (sky) {
            Sky.CLEAR -> Triple(R.drawable.wide_clear, R.drawable.wide_clear_fog, R.drawable.wide_clear_mini)
            Sky.CLOUDY -> Triple(R.drawable.wide_cloud, R.drawable.wide_cloud_fog, R.drawable.wide_cloud_mini)
            Sky.RAIN -> Triple(R.drawable.wide_rain, R.drawable.wide_rain_fog, R.drawable.wide_rain_mini)
            Sky.STORM -> Triple(R.drawable.wide_storm, R.drawable.wide_storm_fog, R.drawable.wide_storm_mini)
            Sky.SNOW -> Triple(R.drawable.wide_snow, R.drawable.wide_snow_fog, R.drawable.wide_snow_mini)
            Sky.NIGHT -> Triple(R.drawable.wide_night, R.drawable.wide_night_fog, R.drawable.wide_night_mini)
            Sky.DAWN -> Triple(R.drawable.wide_dawn, R.drawable.wide_dawn_fog, R.drawable.wide_dawn_mini)
            Sky.DUSK -> Triple(R.drawable.wide_gold, R.drawable.wide_gold_fog, R.drawable.wide_gold_mini)
            Sky.GLOW -> Triple(R.drawable.wide_glow, R.drawable.wide_glow_fog, R.drawable.wide_glow_mini)
            Sky.DUST -> Triple(R.drawable.wide_dust, R.drawable.wide_dust_fog, R.drawable.wide_dust_mini)
        } else when (sky) {
            Sky.CLEAR -> Triple(R.drawable.sky_clear, R.drawable.sky_clear_fog, R.drawable.sky_clear_mini)
            Sky.CLOUDY -> Triple(R.drawable.sky_cloud, R.drawable.sky_cloud_fog, R.drawable.sky_cloud_mini)
            Sky.RAIN -> Triple(R.drawable.sky_rain, R.drawable.sky_rain_fog, R.drawable.sky_rain_mini)
            Sky.STORM -> Triple(R.drawable.sky_storm, R.drawable.sky_storm_fog, R.drawable.sky_storm_mini)
            Sky.SNOW -> Triple(R.drawable.sky_snow, R.drawable.sky_snow_fog, R.drawable.sky_snow_mini)
            Sky.NIGHT -> Triple(R.drawable.sky_night, R.drawable.sky_night_fog, R.drawable.sky_night_mini)
            Sky.DAWN -> Triple(R.drawable.sky_dawn, R.drawable.sky_dawn_fog, R.drawable.sky_dawn_mini)
            Sky.DUSK -> Triple(R.drawable.sky_gold, R.drawable.sky_gold_fog, R.drawable.sky_gold_mini)
            Sky.GLOW -> Triple(R.drawable.sky_glow, R.drawable.sky_glow_fog, R.drawable.sky_glow_mini)
            Sky.DUST -> Triple(R.drawable.sky_dust, R.drawable.sky_dust_fog, R.drawable.sky_dust_mini)
        }
        val front = when (sky) {
            Sky.NIGHT -> if (lies) R.drawable.wide_night_front else R.drawable.sky_night_front
            Sky.DAWN -> if (lies) R.drawable.wide_dawn_front else R.drawable.sky_dawn_front
            Sky.DUSK -> if (lies) R.drawable.wide_gold_front else R.drawable.sky_gold_front
            Sky.GLOW -> if (lies) R.drawable.wide_glow_front else R.drawable.sky_glow_front
            Sky.DUST -> if (lies) R.drawable.wide_dust_front else R.drawable.sky_dust_front
            else -> 0
        }
        val sun = when (sky) { Sky.CLEAR -> R.drawable.orb_day; Sky.DAWN -> R.drawable.orb_dawn; Sky.DUSK -> R.drawable.orb_gold; Sky.DUST -> R.drawable.orb_dust; else -> 0 }
        if ((sky == Sky.DUSK || sky == Sky.GLOW) && birds[0] == null) intArrayOf(R.drawable.orb_bird0, R.drawable.orb_bird1, R.drawable.orb_bird2).forEachIndexed { i, res -> birds[i] = pic(res, true) }
        if (sky == Sky.STORM && bolts[0] == null) intArrayOf(R.drawable.wx_bolt0, R.drawable.wx_bolt1, R.drawable.wx_bolt2).forEachIndexed { i, res -> bolts[i] = pic(res, true) }
        val seen = HashMap<Int, Bitmap>()
        return Art(pic(base, true), if (front != 0) pic(front, true) else null, if (sun != 0) pic(sun, true) else null, pic(fog, true), pic(mini, false), (if (lies) wideClouds(sky) else clouds(sky)).map { it to seen.getOrPut(it.res) { pic(it.res, true) } }, if (lies) LYING else WIDE, when (sky) { Sky.CLEAR -> 383f; Sky.DAWN -> if (lies) 250f else 205f; Sky.DUST -> if (lies) 78f else 62f; else -> if (lies) 165f else 104f })
    }

    private fun pic(res: Int, still: Boolean): Bitmap = BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply {
        inScaled = false
        if (still && !soft) inPreferredConfig = Bitmap.Config.HARDWARE
    })

    companion object {
        /** Off a phone there's no graphics memory to put a picture in. */
        val Testing = Build.FINGERPRINT == null || Build.FINGERPRINT.contains("robolectric")
    }
}
