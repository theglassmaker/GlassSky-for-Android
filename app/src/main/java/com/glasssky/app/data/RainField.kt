package com.glasssky.app.data

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream
import kotlin.math.cos
import kotlin.math.floor

/** Where it's going to rain around a place, hour by hour, on a coarse grid. */
class RainField(val from: Long, val hours: Int, val columns: Int, val rows: Int, val frame: Frame, private val mm: Array<FloatArray>) {
    /** Millimeters in the hour that starts at [at], at each point of the grid, the north-west one first. */
    fun at(at: Long, into: FloatArray): Boolean {
        // What's said for a full hour is what came down in the one before it.
        val x = (at - from) / 3600f + 1f
        if (x < 0f || x > hours - 1f) return false
        val i = floor(x).toInt().coerceIn(0, hours - 1)
        val j = (i + 1).coerceAtMost(hours - 1)
        val t = x - i
        for (k in into.indices) into[k] = mm[k][i] + (mm[k][j] - mm[k][i]) * t
        return true
    }

    /** Millimeters an hour at one spot. */
    fun on(lat: Double, lon: Double, at: Long): Float {
        val t = (at - from) / 3600f + 1f
        if (t < 0f || t > hours - 1f) return 0f
        val x = (frame.x(lon) * (columns - 1)).coerceIn(0f, columns - 1f)
        val y = (frame.y(lat) * (rows - 1)).coerceIn(0f, rows - 1f)
        val i = x.toInt().coerceAtMost(columns - 2)
        val j = y.toInt().coerceAtMost(rows - 2)
        val k = t.toInt().coerceAtMost(hours - 2)
        fun one(c: Int, r: Int) = mm[r * columns + c].let { it[k] + (it[k + 1] - it[k]) * (t - k) }
        val a = one(i, j) + (one(i + 1, j) - one(i, j)) * (x - i)
        val b = one(i, j + 1) + (one(i + 1, j + 1) - one(i, j + 1)) * (x - i)
        return a + (b - a) * (y - j)
    }

    companion object {
        private const val COLUMNS = 9
        private const val ROWS = 14
        const val SPOTS = COLUMNS * ROWS
        private val had = ConcurrentHashMap<String, Pair<Long, RainField>>()

        fun known(place: Place, now: Long): RainField? = had[place.id]?.takeIf { now - it.first < 3600 }?.second

        /** The piece of the world that's asked about. The one from before, if there's one and the place is still about in the middle of it: that's a lot of spots to ask about again. */
        fun around(place: Place, wide: Double, tall: Double, now: Long): Frame {
            val new = Frame.around(place.lat, place.lon, wide, tall)
            val was = known(place, now)?.frame ?: return new
            val same = kotlin.math.abs((was.north - was.south) / (new.north - new.south) - 1) < 0.02 && was.lies == new.lies
            return if (same && far((was.north + was.south) / 2, (was.west + was.east) / 2, place.lat, place.lon) < 12) was else new
        }

        suspend fun get(place: Place, frame: Frame, now: Long): RainField {
            known(place, now)?.let { if (it.frame == frame) return it }
            // As many of them, whichever way it lies.
            val columns = if (frame.lies) ROWS else COLUMNS
            val rows = if (frame.lies) COLUMNS else ROWS
            val spots = List(columns * rows) { k -> (frame.north - (frame.north - frame.south) * (k / columns) / (rows - 1)) to (frame.west + (frame.east - frame.west) * (k % columns) / (columns - 1)) }
            val list = OpenMeteo.spots(Net.get(OpenMeteo.rainUrl(spots), 40))
            val t = list[0].getJSONObject("hourly").getJSONArray("time")
            val mm = Array(spots.size) { k ->
                val p = list[k].getJSONObject("hourly").getJSONArray("precipitation")
                FloatArray(t.length()) { if (p.isNull(it)) 0f else p.getDouble(it).toFloat() }
            }
            return RainField(t.getLong(0), t.length(), columns, rows, frame, mm).also { had[place.id] = now to it }
        }
    }
}

/** A piece of the world: flat, and as wide in kilometers at the middle as it is tall. */
data class Frame(val north: Double, val south: Double, val west: Double, val east: Double, val lies: Boolean = false) {
    /** From 0 to 1 across and down. */
    fun x(lon: Double) = ((lon - west) / (east - west)).toFloat()
    fun y(lat: Double) = ((north - lat) / (north - south)).toFloat()

    companion object {
        /** [down] and [across] say where in it the place is, from 0 to 1. */
        fun around(lat: Double, lon: Double, wide: Double, tall: Double, down: Double = 0.5, across: Double = 0.5): Frame {
            val a = tall / 111.2
            val b = wide / (111.2 * cos(Math.toRadians(lat)).coerceAtLeast(0.05))
            return Frame(lat + a * down, lat - a * (1 - down), lon - b * across, lon + b * (1 - across), wide > tall)
        }
    }
}

/** Coasts and rivers of the whole world, in squares of five degrees. Natural Earth, public domain. */
class Coast private constructor(private val all: ByteArray, private val index: Map<Int, IntArray>, private val start: Int) {
    class Shape(val lon: DoubleArray, val lat: DoubleArray)

    fun around(f: Frame): Pair<List<Shape>, List<Shape>> {
        val land = ArrayList<Shape>()
        val rivers = ArrayList<Shape>()
        for (ix in floor(f.west / 5).toInt()..floor(f.east / 5).toInt()) for (iy in floor(f.south / 5).toInt()..floor(f.north / 5).toInt()) {
            // Past the date line it goes on from the other side.
            val round = Math.floorMod(ix + 36, 72) - 36
            val at = index[key(round, iy)] ?: continue
            val d = DataInputStream(GZIPInputStream(ByteArrayInputStream(all, start + at[0], at[1])).buffered())
            for (into in listOf(land, rivers)) repeat(d.readUnsignedShort()) {
                val n = d.readUnsignedShort()
                val x = DoubleArray(n)
                val y = DoubleArray(n)
                for (i in 0 until n) {
                    x[i] = ix * 5 + d.readUnsignedShort() / 65535.0 * 5
                    y[i] = iy * 5 + d.readUnsignedShort() / 65535.0 * 5
                }
                into += Shape(x, y)
            }
        }
        return land to rivers
    }

    companion object {
        private fun key(x: Int, y: Int) = (x + 100) * 1000 + y + 100

        @Volatile
        private var one: Coast? = null

        fun load(context: Context): Coast = one ?: synchronized(this) {
            one ?: run {
                val all = context.assets.open("coast.bin").use { it.readBytes() }
                val d = DataInputStream(ByteArrayInputStream(all))
                val n = d.readInt()
                val index = HashMap<Int, IntArray>()
                repeat(n) {
                    val x = d.readByte().toInt()
                    val y = d.readByte().toInt()
                    index[key(x, y)] = intArrayOf(d.readInt(), d.readInt())
                }
                Coast(all, index, 4 + n * 10)
            }.also { one = it }
        }
    }
}
