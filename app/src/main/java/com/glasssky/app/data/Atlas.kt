package com.glasssky.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.ConnectivityManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.sinh
import kotlin.math.tan

/** The world as one square, from 0 to 1 across and down, the way maps on screens have it. */
object World {
    fun x(lon: Double) = (lon + 180) / 360
    fun y(lat: Double) = (1 - asinh(tan(Math.toRadians(lat.coerceIn(-85.0, 85.0)))) / PI) / 2
    fun lon(x: Double) = x * 360 - 180
    fun lat(y: Double) = Math.toDegrees(atan(sinh(PI * (1 - 2 * y))))
}

/**
 * Rivers, woods, streets and borders, from OpenStreetMap by way of
 * OpenFreeMap: squares with shapes in them, which are only asked for when
 * somebody looks at the map, and kept on the phone after that. They're drawn
 * here, so that the map has the app's own colors.
 */
object Atlas {
    /** The closest there is. */
    const val MOST = 14
    private const val ABOUT = "https://tiles.openfreemap.org/planet"
    private const val WEEK = 7 * 86400_000L

    /** Not more than four at once, as they ask. */
    private val line = Semaphore(4)

    @Volatile
    private var where: String? = null
    private val asking = Mutex()

    private fun dir(context: Context) = File(context.cacheDir, "map")

    /** What the squares' addresses look like. They change with every new edition of the map. */
    private suspend fun address(context: Context, again: Boolean = false): String = asking.withLock {
        where?.let { if (!again) return it }
        val kept = File(dir(context), "where.txt")
        if (!again && kept.exists() && System.currentTimeMillis() - kept.lastModified() < WEEK) kept.readText().takeIf { "{z}" in it }?.let { where = it; return it }
        return try {
            JSONObject(Net.get(ABOUT)).getJSONArray("tiles").getString(0).also { where = it; dir(context).mkdirs(); kept.writeText(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // An old edition is better than none.
            if (kept.exists()) kept.readText().also { where = it } else throw e
        }
    }

    private fun file(context: Context, z: Int, x: Int, y: Int) = File(dir(context), "$z-$x-$y")

    /** The shapes in a square, from the phone if they've been here before. */
    suspend fun load(context: Context, z: Int, x: Int, y: Int): ByteArray? = withContext(Dispatchers.IO) {
        val f = file(context, z, x, y)
        val b = if (f.exists()) f.readBytes().also { f.setLastModified(System.currentTimeMillis()) } else line.withPermit {
            fun at(way: String) = way.replace("{z}", "$z").replace("{x}", "$x").replace("{y}", "$y")
            val new = try {
                Net.bytes(at(address(context)))
            } catch (e: Net.Refused) {
                Net.bytes(at(address(context, true)))
            }
            dir(context).mkdirs()
            val part = File(dir(context), "$z-$x-$y.part")
            part.writeBytes(new)
            part.renameTo(f)
            new
        }
        if (b.size < 3) null else if (b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) GZIPInputStream(ByteArrayInputStream(b)).use { it.readBytes() } else b
    }

    /** Lets go of what nobody has looked at for the longest time, once it's a lot. */
    suspend fun tidy(context: Context) = withContext(Dispatchers.IO) {
        val all = dir(context).listFiles().orEmpty().filter { it.name != "where.txt" }.sortedByDescending { it.lastModified() }
        var sum = 0L
        for (f in all) {
            sum += f.length()
            if (sum > 48_000_000L) f.delete()
        }
    }

    /** Has the map around a place there before it's opened, if that doesn't cost anybody anything. */
    suspend fun ahead(context: Context, place: Place) {
        val net = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (net == null || net.isActiveNetworkMetered) return
        for ((z, r) in listOf(10 to 1, 8 to 1)) {
            val n = 1 shl z
            val x = floor(World.x(place.lon) * n).toInt()
            val y = floor(World.y(place.lat) * n).toInt()
            // Only the ones that it's nearly certain to need.
            val dx = if (World.x(place.lon) * n - x < 0.5) -1 else 1
            for (i in setOf(0, dx)) for (j in -r..r) if (y + j in 0 until n) {
                val k = Math.floorMod(x + i, n)
                if (file(context, z, k, y + j).exists()) continue
                try { load(context, z, k, y + j) } catch (e: CancellationException) { throw e } catch (_: Exception) { return }
            }
        }
    }

    // Reading them. They're in Mapbox's format for vector tiles, which is a small dialect of Protocol Buffers.

    private class Read(val b: ByteArray, var at: Int, val end: Int) {
        val more get() = at < end
        fun long(): Long {
            var r = 0L
            var s = 0
            while (true) {
                val v = b[at++].toInt()
                r = r or ((v and 127).toLong() shl s)
                if (v >= 0) return r
                s += 7
            }
        }
        fun int() = long().toInt()
        fun part(): Read { val n = int(); return Read(b, at, at + n).also { at += n } }
        fun text(): String { val n = int(); return String(b, at, n, Charsets.UTF_8).also { at += n } }
        fun skip(kind: Int) { when (kind) { 0 -> long(); 1 -> at += 8; 2 -> { val n = int(); at += n }; else -> at += 4 } }
    }

    private class Layer(val shapes: List<Read>, val keys: List<String>, val values: List<Any?>, val extent: Int)

    private fun layer(r: Read): Layer {
        val shapes = ArrayList<Read>()
        val keys = ArrayList<String>()
        val values = ArrayList<Any?>()
        var extent = 4096
        while (r.more) {
            val t = r.int()
            when (t ushr 3) {
                2 -> shapes += r.part()
                3 -> keys += r.text()
                4 -> {
                    val v = r.part()
                    var o: Any? = null
                    while (v.more) {
                        val k = v.int()
                        when (k ushr 3) { 1 -> o = v.text(); 4, 5 -> o = v.int(); 6 -> o = v.long().let { ((it ushr 1) xor -(it and 1)).toInt() }; 7 -> o = v.int(); else -> v.skip(k and 7) }
                    }
                    values += o
                }
                5 -> extent = r.int()
                else -> r.skip(t and 7)
            }
        }
        return Layer(shapes, keys, values, extent)
    }

    /** Puts a shape into the path that [into] picks for it, or nowhere. */
    private fun Layer.each(k: Float, into: (String, (String) -> Any?) -> Path?) {
        val c = keys.indexOf("class")
        for (s in shapes) {
            val r = Read(s.b, s.at, s.end)
            var tags: Read? = null
            var points: Read? = null
            var area = false
            while (r.more) {
                val t = r.int()
                when (t ushr 3) { 2 -> tags = r.part(); 3 -> area = r.int() == 3; 4 -> points = r.part(); else -> r.skip(t and 7) }
            }
            val g = points ?: continue
            fun about(what: Int): Any? {
                val q = tags ?: return null
                val at = q.at
                var v: Any? = null
                while (q.more) { val a = q.int(); val b = q.int(); if (a == what) { v = values.getOrNull(b); break } }
                q.at = at
                return v
            }
            val path = into(if (c < 0) "" else about(c) as? String ?: "") { w -> keys.indexOf(w).let { if (it < 0) null else about(it) } } ?: continue
            var x = 0
            var y = 0
            while (g.more) {
                val o = g.int()
                when (o and 7) {
                    1, 2 -> repeat(o ushr 3) {
                        val a = g.int()
                        val b = g.int()
                        x += (a ushr 1) xor -(a and 1)
                        y += (b ushr 1) xor -(b and 1)
                        if (o and 7 == 1) path.moveTo(x * k, y * k) else path.lineTo(x * k, y * k)
                    }
                    else -> if (area) path.close()
                }
            }
        }
    }

    /**
     * A square in four plain colors: black for land, red for water, green for
     * what's green, and blue for streets. Which ones they really are only comes
     * in when it's shown, so nothing has to be drawn again when the sky changes.
     */
    fun paint(b: ByteArray, z: Int, px: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.RGB_565)
        val c = Canvas(out)
        val layers = HashMap<String, Read>()
        val all = Read(b, 0, b.size)
        while (all.more) {
            val t = all.int()
            if (t ushr 3 == 3) all.part().let { p ->
                // What a layer is called comes first in it.
                val n = Read(b, p.at, p.end)
                while (n.more) { val k = n.int(); if (k ushr 3 == 1) { layers[n.text()] = p; break } else n.skip(k and 7) }
            } else all.skip(t and 7)
        }
        val dp = px / 512f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
        fun shape(name: String, color: Int, much: Float, which: (String, (String) -> Any?) -> Boolean) {
            val l = layer(layers[name] ?: return)
            val path = Path()
            l.each(px / l.extent.toFloat()) { k, about -> if (which(k, about)) path else null }
            fill.color = color
            fill.alpha = (much * 255).toInt()
            c.drawPath(path, fill)
        }
        shape("landcover", GREEN, 0.55f) { k, _ -> k == "wood" || k == "grass" }
        shape("park", GREEN, 0.35f) { _, _ -> true }
        shape("water", RED, 1f) { k, about -> k != "swimming_pool" && about("brunnel") != "tunnel" }
        fun lines(path: Path, color: Int, much: Float, wide: Float) {
            pen.color = color
            pen.alpha = (much * 255).toInt()
            pen.strokeWidth = wide * dp
            c.drawPath(path, pen)
        }
        layers["waterway"]?.let { layer(it) }?.let { l ->
            val rivers = Path()
            val small = Path()
            l.each(px / l.extent.toFloat()) { k, about -> if (about("brunnel") == "tunnel") null else if (k == "river") rivers else if (z >= 12 && (k == "canal" || k == "stream")) small else null }
            lines(small, RED, 0.8f, 0.9f)
            lines(rivers, RED, 1f, if (z >= 12) 2.2f else 1.6f)
        }
        layers["boundary"]?.let { layer(it) }?.let { l ->
            val edge = Path()
            l.each(px / l.extent.toFloat()) { _, about -> if ((about("admin_level") as? Int ?: 9) <= 4 && about("maritime") != 1) edge else null }
            lines(edge, RED, 0.62f, 1.2f)
        }
        layers["transportation"]?.let { layer(it) }?.let { l ->
            val roads = Array(5) { Path() }
            l.each(px / l.extent.toFloat()) { k, about ->
                if (about("brunnel") == "tunnel") null else when (k) {
                    "motorway" -> if (z >= 11 || about("ramp") != 1) roads[4] else null
                    "trunk" -> if (z >= 11 || about("ramp") != 1) roads[3] else null
                    "primary" -> if (z >= 9) roads[2] else null
                    "secondary" -> if (z >= 11) roads[1] else null
                    "tertiary", "minor" -> if (z >= 13 || (z == 12 && k == "tertiary")) roads[0] else null
                    else -> null
                }
            }
            // The closer it is, the wider the streets are.
            val w = floatArrayOf(1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.2f, 1.3f, 1.6f, 2.3f, 2.7f, 3.4f, 4.6f, 6.4f)[z.coerceIn(0, 14)]
            lines(roads[0], BLUE, 0.6f, if (z >= 14) 2.2f else 1.1f)
            lines(roads[1], BLUE, 0.65f, w * 0.44f)
            lines(roads[2], BLUE, 0.78f, w * 0.58f)
            lines(roads[3], BLUE, 0.92f, w * 0.78f)
            lines(roads[4], BLUE, 1f, w)
        }
        return out
    }

    private const val RED = 0xFFFF0000.toInt()
    private const val GREEN = 0xFF00FF00.toInt()
    private const val BLUE = 0xFF0000FF.toInt()
}
