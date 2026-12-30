package com.glasssky.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos

/** A weather station: airports have one, and say what it reads every hour or half hour. */
data class Station(val id: String, val name: String, val lat: Double, val lon: Double, val up: Int, val km: Double) {
    fun json(): JSONObject = JSONObject().put("id", id).put("name", name).put("lat", lat).put("lon", lon).put("up", up).put("km", km)

    companion object {
        fun of(o: JSONObject) = Station(o.getString("id"), o.getString("name"), o.getDouble("lat"), o.getDouble("lon"), o.optInt("up"), o.optDouble("km", 0.0))
    }
}

/** What's coming down, from the short words stations use for it. */
class Seen(words: String) {
    /** 0 is nothing, 1 light, 2 is rain and 3 is a lot of it. */
    val wet: Int
    val snow: Boolean
    val storm: Boolean
    val fog: Boolean
    val haze: Boolean

    init {
        var w = 0
        var s = false
        var t = false
        var f = false
        var h = false
        for (one in words.trim().split(' ')) {
            // VC is only nearby, and RE was a while ago.
            if (one.isEmpty() || one.startsWith("VC") || one.startsWith("RE")) continue
            val kind = one.trimStart('+', '-')
            if (kind.startsWith("TS")) t = true
            if (FALLS.any { it in kind }) {
                w = maxOf(w, if (one.startsWith("+")) 3 else if (one.startsWith("-") || kind == "DZ") 1 else 2)
                if ("SN" in kind || "SG" in kind) s = true
            }
            if ("FG" in kind && "MIFG" !in kind && "BCFG" !in kind) f = true
            if ("HZ" in kind || "DU" in kind || "SA" in kind || "FU" in kind) h = true
        }
        wet = w
        snow = s
        storm = t
        fog = f
        haze = h
    }

    private companion object {
        val FALLS = listOf("RA", "DZ", "SN", "SG", "PL", "GR", "GS", "UP")
    }
}

/** One reading. */
class Reading(val station: Station, val at: Long, val temp: Float, val dew: Float, val wind: Float, val gust: Float, val dir: Int, val words: String, val cover: String, val pressure: Float = Float.NaN, val sight: Float = Float.NaN) {
    val seen = Seen(words)
}

object Stations {
    private const val KNOT = 0.514444f

    /** What the stations around somewhere have been reading, the nearest first and each one's newest first. */
    suspend fun near(lat: Double, lon: Double, km: Double = 90.0): List<Reading> {
        val a = km / 111.0
        val b = a / cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val box = "%.2f,%.2f,%.2f,%.2f".format(Locale.ROOT, lat - a, lon - b, lat + a, lon + b)
        return parse(Net.get("https://aviationweather.gov/api/data/metar?bbox=$box&format=json&hours=3"), lat, lon).filter { it.station.km <= km }
    }

    fun parse(text: String, lat: Double, lon: Double): List<Reading> {
        val list = if (text.isBlank()) JSONArray() else JSONArray(text)
        val out = ArrayList<Reading>()
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            if (o.isNull("temp") || o.isNull("lat") || o.isNull("lon")) continue
            val y = o.getDouble("lat")
            val x = o.getDouble("lon")
            // "Seoul/Gimpo Intl, 41, KR": only the first part is a name.
            val s = Station(o.getString("icaoId"), o.optString("name").substringBefore(',').trim(), y, x, o.optInt("elev"), far(lat, lon, y, x))
            val clouds = o.optJSONArray("clouds")
            val cover = o.optString("cover").ifEmpty { clouds?.let { c -> (0 until c.length()).map { c.getJSONObject(it).optString("cover") }.maxByOrNull { COVER.indexOf(it) } }.orEmpty() }
            out += Reading(
                s, o.optLong("obsTime"), o.getDouble("temp").toFloat(), o.optDouble("dewp", Double.NaN).toFloat(), o.optDouble("wspd", Double.NaN).toFloat() * KNOT,
                o.optDouble("wgst", Double.NaN).toFloat() * KNOT, o.optInt("wdir", -1), o.optString("wxString").let { if (it == "null") "" else it }, cover,
                // "10+" miles, or a number. More than that nobody at an airport counts.
                o.optDouble("altim", Double.NaN).toFloat(), o.optString("visib").trimEnd('+').toFloatOrNull()?.let { it * 1609.344f } ?: Float.NaN
            )
        }
        return out.sortedWith(compareBy<Reading> { it.station.km }.thenBy { it.station.id }.thenByDescending { it.at })
    }

    val COVER = listOf("", "CLR", "SKC", "CAVOK", "NSC", "FEW", "SCT", "BKN", "OVC", "OVX")

    /** An hour as a station had it, to check a forecast against. */
    class Past(val at: Long, val temp: Float, val wet: Int)

    /** What a station has read since a day, from the archive at Iowa State University. */
    suspend fun past(id: String, since: Long, until: Long): List<Past> {
        val a = Instant.ofEpochSecond(since).atOffset(ZoneOffset.UTC)
        val b = Instant.ofEpochSecond(until).atOffset(ZoneOffset.UTC)
        // American ones go without their K there.
        val name = if (id.length == 4 && id[0] == 'K') id.drop(1) else id
        val text = Net.get(
            "https://mesonet.agron.iastate.edu/cgi-bin/request/asos.py?station=$name&data=tmpc&data=wxcodes" +
                "&year1=${a.year}&month1=${a.monthValue}&day1=${a.dayOfMonth}&year2=${b.year}&month2=${b.monthValue}&day2=${b.dayOfMonth}" +
                "&tz=Etc%2FUTC&format=onlycomma&latlon=no&missing=empty&trace=T&report_type=3&report_type=4", 60
        )
        return pastOf(text)
    }

    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun pastOf(csv: String): List<Past> = csv.lineSequence().drop(1).mapNotNull { line ->
        val p = line.split(',', limit = 4)
        if (p.size < 4) return@mapNotNull null
        val at = runCatching { LocalDateTime.parse(p[1], stamp).toEpochSecond(ZoneOffset.UTC) }.getOrNull() ?: return@mapNotNull null
        Past(at, p[2].toFloatOrNull() ?: Float.NaN, Seen(p[3]).wet)
    }.toList()

    /** The same from what the weather service itself still has: two weeks. For when the archive can't be reached. */
    suspend fun recent(id: String): List<Past> =
        parse(Net.get("https://aviationweather.gov/api/data/metar?ids=$id&format=json&hours=360", 60), 0.0, 0.0).map { Past(it.at, it.temp, it.seen.wet) }.sortedBy { it.at }
}
