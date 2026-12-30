package com.glasssky.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** What Open-Meteo knows besides: the things there's only one opinion on. */
class Extra(
    val from: Long,
    val hours: Int,
    val zone: String,
    val temp: FloatArray, val feels: FloatArray, val humid: FloatArray, val dew: FloatArray, val sight: FloatArray,
    val wind: FloatArray, val gust: FloatArray, val dir: FloatArray, val uv: FloatArray,
    val pressure: FloatArray, val low: FloatArray, val middle: FloatArray, val high: FloatArray, val lying: FloatArray
)

/** What's in the air, hour by hour. */
class Air(
    val from: Long, val hours: Int, val pm10: FloatArray, val pm25: FloatArray, val ozone: FloatArray,
    val nitrogen: FloatArray, val sulfur: FloatArray, val carbon: FloatArray,
    /** Grains in a cubic meter, by what they come from. Only Europe has a forecast for it. */
    val pollen: Map<String, FloatArray>
) {
    fun at(t: Long): Int? = ((t - from) / 3600).toInt().takeIf { it in 0 until hours && !pm25[it].isNaN() }
}

/**
 * open-meteo.com passes on what the weather services of the world compute.
 * Free for apps without ads and subscriptions, credited in Settings.
 */
object OpenMeteo {
    private const val HOURLY = "temperature_2m,precipitation,cloud_cover,wind_speed_10m,weather_code"
    private val POLLEN = linkedMapOf("alder_pollen" to "Alder", "birch_pollen" to "Birch", "grass_pollen" to "Grass", "mugwort_pollen" to "Mugwort", "olive_pollen" to "Olive", "ragweed_pollen" to "Ragweed")
    private fun n(v: Double) = "%.3f".format(Locale.ROOT, v)

    /** To about a kilometer. The weather's the same all over that, and the exact spot stays on the phone. */
    private fun about(v: Double) = "%.2f".format(Locale.ROOT, v)

    fun modelsUrl(spots: List<Pair<Double, Double>>, models: List<Model>) =
        "https://api.open-meteo.com/v1/forecast?latitude=${spots.joinToString(",") { about(it.first) }}&longitude=${spots.joinToString(",") { about(it.second) }}" +
            "&hourly=$HOURLY&models=${models.joinToString(",") { it.id }}&past_days=1&forecast_days=11&timeformat=unixtime&timezone=auto&wind_speed_unit=ms"

    fun extraUrl(lat: Double, lon: Double) =
        "https://api.open-meteo.com/v1/forecast?latitude=${about(lat)}&longitude=${about(lon)}" +
            "&hourly=temperature_2m,apparent_temperature,relative_humidity_2m,dew_point_2m,visibility,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,pressure_msl,cloud_cover_low,cloud_cover_mid,cloud_cover_high,snow_depth" +
            "&past_days=1&forecast_days=11&timeformat=unixtime&timezone=auto&wind_speed_unit=ms"

    fun airUrl(lat: Double, lon: Double) =
        "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${about(lat)}&longitude=${about(lon)}&hourly=pm10,pm2_5,ozone,nitrogen_dioxide,sulphur_dioxide,carbon_monoxide,${POLLEN.keys.joinToString(",")}&past_days=1&forecast_days=5&timeformat=unixtime&timezone=auto"

    /** What every forecast had said a day ahead, for the last [days]. */
    fun beforeUrl(lat: Double, lon: Double, models: List<Model>, days: Int) =
        "https://previous-runs-api.open-meteo.com/v1/forecast?latitude=${n(lat)}&longitude=${n(lon)}&hourly=temperature_2m_previous_day1,precipitation_previous_day1" +
            "&models=${models.joinToString(",") { it.id }}&past_days=$days&forecast_days=1&timeformat=unixtime&timezone=auto"

    fun rainUrl(spots: List<Pair<Double, Double>>) =
        "https://api.open-meteo.com/v1/forecast?latitude=${spots.joinToString(",") { about(it.first) }}&longitude=${spots.joinToString(",") { about(it.second) }}" +
            "&hourly=precipitation&forecast_hours=26&past_hours=1&timeformat=unixtime&timezone=UTC"

    fun findUrl(what: String, language: String) =
        "https://geocoding-api.open-meteo.com/v1/search?name=${java.net.URLEncoder.encode(what, "UTF-8")}&count=12&language=$language&format=json"

    /** One object for one spot, a list for more. */
    fun spots(text: String): List<JSONObject> = if (text.trimStart().startsWith("[")) JSONArray(text).let { a -> List(a.length()) { a.getJSONObject(it) } } else listOf(JSONObject(text))

    private fun JSONObject.floats(name: String, size: Int): FloatArray {
        val a = optJSONArray(name) ?: return FloatArray(size) { Float.NaN }
        return FloatArray(size) { if (it >= a.length() || a.isNull(it)) Float.NaN else a.getDouble(it).toFloat() }
    }

    private fun start(h: JSONObject): Pair<Long, Int> = h.getJSONArray("time").let { it.getLong(0) to it.length() }

    /** [suffix] is what the numbers from a day before have in their names. */
    fun said(o: JSONObject, models: List<Model>, suffix: String = ""): Said {
        val h = o.getJSONObject("hourly")
        val (from, n) = start(h)
        fun all(what: String) = Array(models.size) { h.floats("$what${suffix}_${models[it].id}", n) }
        return Said(from, n, models, all("temperature_2m"), all("precipitation"), all("cloud_cover"), all("wind_speed_10m"), all("weather_code"))
    }

    fun extra(text: String): Extra {
        val o = JSONObject(text)
        val h = o.getJSONObject("hourly")
        val (from, n) = start(h)
        return Extra(
            from, n, o.getString("timezone"), h.floats("temperature_2m", n), h.floats("apparent_temperature", n), h.floats("relative_humidity_2m", n), h.floats("dew_point_2m", n), h.floats("visibility", n),
            h.floats("wind_speed_10m", n), h.floats("wind_gusts_10m", n), h.floats("wind_direction_10m", n), h.floats("uv_index", n),
            h.floats("pressure_msl", n), h.floats("cloud_cover_low", n), h.floats("cloud_cover_mid", n), h.floats("cloud_cover_high", n), h.floats("snow_depth", n)
        )
    }

    fun air(text: String): Air {
        val h = JSONObject(text).getJSONObject("hourly")
        val (from, n) = start(h)
        return Air(
            from, n, h.floats("pm10", n), h.floats("pm2_5", n), h.floats("ozone", n), h.floats("nitrogen_dioxide", n), h.floats("sulphur_dioxide", n), h.floats("carbon_monoxide", n),
            POLLEN.mapNotNull { (k, name) -> h.floats(k, n).takeIf { a -> a.any { !it.isNaN() } }?.let { name to it } }.toMap()
        )
    }

    fun found(text: String): List<Place> {
        val a = JSONObject(text).optJSONArray("results") ?: return emptyList()
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val name = o.getString("name")
            val parts = listOf(o.optString("admin1"), o.optString("country")).filter { it.isNotBlank() && it != name }
            Place(name, parts.joinToString(", "), o.optString("country_code"), o.getDouble("latitude"), o.getDouble("longitude"))
        }.distinctBy { it.name + it.region }
    }
}
