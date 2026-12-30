package com.glasssky.app.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Somewhere there's weather. */
data class Place(
    val name: String,
    /** What tells it apart from others with its name. */
    val region: String,
    /** Two letters, or nothing out at sea. */
    val country: String,
    val lat: Double,
    val lon: Double,
    /** Where the phone is, rather than somewhere that was looked up. */
    val here: Boolean = false,
    /** The town that it's a part of, if it's a part of one. */
    val city: String = "",
    /** How many meters off that can be, if it's where the phone is. */
    val within: Int = 0
) {
    /** "Gangnam, Seoul". */
    val full: String get() = if (city.isEmpty()) name else "$name, $city"

    val id: String get() = if (here) "here" else "%.3f,%.3f".format(java.util.Locale.ROOT, lat, lon)

    fun json(): JSONObject = JSONObject().put("name", name).put("region", region).put("country", country).put("lat", lat).put("lon", lon).put("here", here).put("city", city).put("within", within)

    companion object {
        fun of(o: JSONObject) = Place(o.getString("name"), o.optString("region"), o.optString("country"), o.getDouble("lat"), o.getDouble("lon"), o.optBoolean("here"), o.optString("city"), o.optInt("within"))
        fun list(text: String?): List<Place> = runCatching { JSONArray(text).let { a -> List(a.length()) { of(a.getJSONObject(it)) } } }.getOrDefault(emptyList())
        fun text(places: List<Place>): String = JSONArray(places.map { it.json() }).toString()
    }
}

/** Kilometers between two spots. */
fun far(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = Math.PI / 180
    val a = sin((lat2 - lat1) * r / 2).let { it * it } + cos(lat1 * r) * cos(lat2 * r) * sin((lon2 - lon1) * r / 2).let { it * it }
    return 2 * 6371.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

/** Which way the second spot is from the first, in degrees from the north. */
fun toward(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = Math.PI / 180
    val d = (lon2 - lon1) * r
    return (Math.toDegrees(atan2(sin(d) * cos(lat2 * r), cos(lat1 * r) * sin(lat2 * r) - sin(lat1 * r) * cos(lat2 * r) * cos(d))) + 360) % 360
}
