package com.glasssky.app.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.ref.SoftReference
import java.text.Normalizer
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp

/** A town, a part of one, or a station. */
class Town(
    val name: String,
    /** What it's a part of, the nearest first: "Seoul" for a district, "Gangnam, Seoul" for a neighborhood in it. */
    val of: String,
    val region: String,
    val land: String,
    val code: String,
    val lat: Double,
    val lon: Double,
    val kind: Int,
    /** Ten times as many people are one more. */
    val size: Float
) {
    fun place(lat: Double = this.lat, lon: Double = this.lon, here: Boolean = false): Place {
        val up = of.split(", ").filter { it.isNotEmpty() }
        return Place(name, (up.dropLast(1) + region + land).filter { it.isNotEmpty() && it != name }.joinToString(", "), code, lat, lon, here, up.lastOrNull().orEmpty())
    }

    companion object {
        const val TOWN = 0
        const val DISTRICT = 1
        const val NEIGHBORHOOD = 2
        const val STATION = 3
    }
}

/**
 * 97,000 towns, districts, neighborhoods and stations. They come with the app
 * (GeoNames, CC BY 4.0, put together by tools/towns.py), so a name is found
 * while it's still being typed, and a spot has one without a connection too.
 */
object Towns {
    /** What's in the file, as it is, and where in it everything starts. */
    private class Book(val b: ByteArray, val at: IntArray, val lat: FloatArray, val lon: FloatArray, val kind: ByteArray, val size: ByteArray, val regions: Array<String>, val codes: Array<String>, val lands: Array<String>) {
        fun end(i: Int) = at[i].let { it + 2 + (b[it].toInt() and 255) + (b[it + 1].toInt() and 255) }
        fun two(o: Int) = ((b[o].toInt() and 255) shl 8) or (b[o + 1].toInt() and 255)

        fun town(i: Int): Town {
            val o = at[i]
            val e = end(i)
            val c = b[e + 4].toInt() and 255
            return Town(String(b, o + 2, b[o].toInt() and 255, Charsets.UTF_8), regions[two(e + 2)], regions[two(e)], lands[c], codes[c], lat[i].toDouble(), lon[i].toDouble(), kind[i].toInt(), (size[i].toInt() and 255) / 32f)
        }
    }

    @Volatile
    private var kept: SoftReference<Book>? = null

    private fun book(context: Context): Book = kept?.get() ?: synchronized(this) {
        kept?.get() ?: read(context.assets.open("places.bin").use { it.readBytes() }).also { kept = SoftReference(it) }
    }

    private fun read(b: ByteArray): Book {
        var o = 4
        fun one() = b[o++].toInt() and 255
        fun text(n: Int) = String(b, o, n, Charsets.UTF_8).also { o += n }
        val n = (one() shl 24) or (one() shl 16) or (one() shl 8) or one()
        val r = (one() shl 8) or one()
        val c = one()
        val regions = Array(r) { text(one()) }
        val codes = Array(c) { "" }
        val lands = Array(c) { i -> codes[i] = text(2); text(one()) }
        val at = IntArray(n)
        val lat = FloatArray(n)
        val lon = FloatArray(n)
        val kind = ByteArray(n)
        val size = ByteArray(n)
        for (i in 0 until n) {
            at[i] = o
            o += 2 + (b[o].toInt() and 255) + (b[o + 1].toInt() and 255) + 5
            kind[i] = b[o++]
            size[i] = b[o++]
            lat[i] = (((one() shl 16) or (one() shl 8) or one()) - 0x800000) / 10000f
            lon[i] = (((one() shl 16) or (one() shl 8) or one()) - 0x800000) / 10000f
        }
        return Book(b, at, lat, lon, kind, size, regions, codes, lands)
    }

    // Looking a name up.

    private const val FIRST = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private val SECOND = "ㅏ ㅐ ㅑ ㅒ ㅓ ㅔ ㅕ ㅖ ㅗ ㅗㅏ ㅗㅐ ㅗㅣ ㅛ ㅜ ㅜㅓ ㅜㅔ ㅜㅣ ㅠ ㅡ ㅡㅣ ㅣ".split(' ')
    private val THIRD = " ㄱ ㄲ ㄱㅅ ㄴ ㄴㅈ ㄴㅎ ㄷ ㄹ ㄹㄱ ㄹㅁ ㄹㅂ ㄹㅅ ㄹㅌ ㄹㅍ ㄹㅎ ㅁ ㅂ ㅂㅅ ㅅ ㅆ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ".split(' ')
    private val marks = Regex("\\p{Mn}+")
    private val small = Regex("['`´.’‘ʻ]")
    private val others = mapOf('ß' to "ss", 'ø' to "o", 'đ' to "d", 'ł' to "l", 'æ' to "ae", 'œ' to "oe", 'ð' to "d", 'þ' to "th", 'ı' to "i")

    /** A name without its accents, in small letters: nobody types those on the way. */
    fun plain(s: String): String {
        val t = s.lowercase(Locale.ROOT).map { others[it] ?: it.toString() }.joinToString("")
        return (if (t.any { it in '\uAC00'..'\uD7A3' }) Normalizer.normalize(t, Normalizer.Form.NFC) else Normalizer.normalize(t, Normalizer.Form.NFD).replace(marks, "")).replace(small, "").trim()
    }

    /** Korean goes letter by letter, so what's been typed so far is always the start of what it's going to be. */
    private fun bytes(s: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        for (c in s) {
            if (c in '\uAC00'..'\uD7A3') {
                val o = c - '\uAC00'
                for (j in FIRST[o / 588] + SECOND[o / 28 % 21] + THIRD[o % 28]) out.write(0x80 + (j - '\u3131'))
            } else if (c in '\u3131'..'\u3163') out.write(0x80 + (c - '\u3131')) else out.write(c.toString().toByteArray())
        }
        return out.toByteArray()
    }

    private val STATES = "al alabama,ak alaska,az arizona,ar arkansas,ca california,co colorado,ct connecticut,de delaware,dc district of columbia,fl florida,ga georgia,hi hawaii,id idaho,il illinois,in indiana,ia iowa,ks kansas,ky kentucky,la louisiana,me maine,md maryland,ma massachusetts,mi michigan,mn minnesota,ms mississippi,mo missouri,mt montana,ne nebraska,nv nevada,nh new hampshire,nj new jersey,nm new mexico,ny new york,nc north carolina,nd north dakota,oh ohio,ok oklahoma,or oregon,pa pennsylvania,ri rhode island,sc south carolina,sd south dakota,tn tennessee,tx texas,ut utah,vt vermont,va virginia,wa washington,wv west virginia,wi wisconsin,wy wyoming".split(',').associate { it.substring(3) to it.take(2) }
    private val ALSO = mapOf("US" to "usa america", "GB" to "uk britain great", "AE" to "uae", "KR" to "korea rok", "NL" to "holland", "CZ" to "czech republic", "TR" to "turkey")

    private class Hit(val i: Int, val score: Double)

    /** How well a town's names go with what's been typed: 3 for all of it, less for only the start, 0 for not at all. */
    private fun fits(k: Book, i: Int, q: ByteArray): Double {
        val b = k.b
        var o = k.at[i].let { it + 2 + (b[it].toInt() and 255) }
        val e = k.end(i)
        var best = 0.0
        var own = 1.0
        while (o < e) {
            var stop = o
            while (stop < e && b[stop] != NEXT) stop++
            var s = o
            while (stop - s >= q.size) {
                var n = 0
                while (n < q.size && b[s + n] == q[n]) n++
                if (n == q.size) {
                    val v = if (s > o) 0.8 else if (stop - s == n) 3.0 else if (b[s + n] == SPACE || b[s + n] == DASH) 2.0 else 1.6
                    if (v * own > best) best = v * own
                    break
                }
                // The next word of the name.
                s++
                while (s < stop && b[s - 1] != SPACE && b[s - 1] != DASH) s++
            }
            // Its other names count a little less than the one that's shown.
            own = 0.93
            o = stop + 1
        }
        return best
    }

    private const val NEXT = '\n'.code.toByte()
    private const val SPACE = ' '.code.toByte()
    private const val DASH = '-'.code.toByte()

    /** Places by that name, the likeliest first: big ones, and ones that are near [near]. "Gangnam, Seoul" and "seoul gangnam" work, too. */
    fun find(context: Context, what: String, near: Place?, most: Int = 8): List<Town> {
        val k = book(context)
        val words = plain(what.substringBefore(',')).split(' ').filter { it.isNotEmpty() }
        val after = plain(what.substringAfter(',', "").replace(',', ' ')).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val ways = ArrayList<Pair<List<String>, List<String>>>()
        ways += words to after
        for (n in words.size - 1 downTo 1) {
            ways += words.take(n) to words.drop(n) + after
            ways += words.takeLast(n) to words.dropLast(n) + after
        }
        for ((name, rest) in ways) look(k, name.joinToString(" "), rest, near, most).let { if (it.isNotEmpty()) return it }
        return emptyList()
    }

    private fun look(k: Book, name: String, rest: List<String>, near: Place?, most: Int): List<Town> {
        val q = bytes(name)
        if (q.isEmpty()) return emptyList()
        val few = q.size < if (q[0] < 0) 6 else 4
        val hits = ArrayList<Hit>()
        for (i in k.at.indices) {
            val f = fits(k, i, q)
            if (f == 0.0) continue
            val part = k.kind[i] >= Town.NEIGHBORHOOD
            var s = f * 1.1 + (k.size[i].toInt() and 255) / 32.0 - (if (k.kind[i].toInt() == Town.STATION) 0.9 else if (part) 0.3 else 0.0)
            // Two or three letters mean a town. Small corners of one come up once there's more to go by.
            if (part && few && f < 2.7) s -= 1.6
            if (near != null) {
                val d = far(near.lat, near.lon, k.lat[i].toDouble(), k.lon[i].toDouble())
                s += (if (part) 1.3 else 2.2) * exp(-d / 45) + 0.9 * exp(-d / 1500) + if (k.codes[k.b[k.end(i) + 4].toInt() and 255] == near.country) 0.9 else 0.0
            }
            hits += Hit(i, s)
        }
        hits.sortByDescending { it.score }
        if (rest.isEmpty()) return hits.take(most).map { k.town(it.i) }
        // "Seoul" may have been typed in Korean as well.
        val same = rest.map { w -> bytes(w).let { b -> listOf(w) + if (b.isNotEmpty() && b[0] < 0) k.at.indices.filter { k.kind[it] < Town.NEIGHBORHOOD && fits(k, it, b) >= 2.7 }.map { plain(k.town(it).name) } else emptyList() } }
        val out = ArrayList<Town>()
        for (h in hits) {
            val t = k.town(h.i)
            val region = plain(t.region)
            val about = (plain("${t.of} ${t.region} ${t.land} ${t.code}").replace(',', ' ') + " " + (if (t.code == "US") STATES[region].orEmpty() else "") + " " + ALSO[t.code].orEmpty()).split(' ', '-')
            if (same.all { ws -> ws.any { w -> about.any { it.isNotEmpty() && it.startsWith(w) } } }) out += t
            if (out.size >= most) break
        }
        return out
    }

    // What a spot is called.

    /** What a spot is called: by the phone if it can say, and by what's nearest if it can't. */
    suspend fun name(context: Context, lat: Double, lon: Double): Place = withContext(Dispatchers.IO) {
        val a = withTimeoutOrNull(6000) { address(context, lat, lon) }
        named(context, lat, lon, a?.countryCode, a?.adminArea, a?.locality ?: a?.subAdminArea, a?.subLocality)
    }

    private val ONES = setOf("Jung", "Dong", "Seo", "Nam", "Buk")
    private val ends = Regex("(-(si|gun|gu|shi|ku|do|to|fu|ken)| (District|City|Ward|County|Special City|Metropolitan City))$")

    /** "Gangnam-gu" and "Gangnam District" are Gangnam to whoever lives there. "Jung-gu" is Jung-gu. */
    private fun short(s: String): String {
        val t = s.removePrefix("Bezirk ").removePrefix("London Borough of ").removePrefix("City of ").trim()
        val e = ends.find(t) ?: return t
        val r = t.substring(0, e.range.first)
        return if (r in ONES) "$r-gu" else r
    }

    internal fun named(context: Context, lat: Double, lon: Double, code: String?, region: String?, town: String?, part: String?): Place {
        val own = around(context, lat, lon)
        var city = short(town ?: region ?: "")
        var name = part?.let { short(it) }.orEmpty()
        // Tokyo's districts are towns to whoever counts them.
        if (code == "JP" && region?.startsWith("Tokyo") == true && town != null && city != "Tokyo" && ends.containsMatchIn(town)) { name = city; city = "Tokyo" }
        if (city.isEmpty() && name.isEmpty()) return own?.place(lat, lon, true) ?: Place("Here", "", code.orEmpty(), lat, lon, here = true)
        if (name.isEmpty()) {
            // Only the town: the part of it is worth knowing if it's right around here.
            if (own != null && own.of.substringAfterLast(", ") == city) return own.place(lat, lon, true)
            name = city
            city = ""
        }
        if (name == city) city = ""
        // Written the way the list has it, if it's in there.
        val q = plain(name)
        val known = book(context).let { k -> bytes(q).let { b -> near(k, lat, lon, 25.0) { fits(k, it, b) >= 2.7 && k.kind[it] < Town.STATION }.map { k.town(it) } } }.filter { city.isEmpty() || it.of.isEmpty() || plain(it.of).endsWith(plain(city)) }.minByOrNull { it.kind * 5 + far(lat, lon, it.lat, it.lon) }
        if (known != null && (city.isEmpty() || known.of.isNotEmpty())) return known.place(lat, lon, true)
        val land = own?.takeIf { it.code == code }?.land ?: code?.let { Locale("", it).getDisplayCountry(Locale.US) }.orEmpty()
        return Place(name, listOfNotNull(region?.let { short(it) }?.takeIf { it != name && it != city }, land.takeIf { it.isNotEmpty() }).joinToString(", "), code.orEmpty(), lat, lon, true, city)
    }

    private inline fun near(k: Book, lat: Double, lon: Double, km: Double, fits: (Int) -> Boolean): List<Int> {
        val a = km / 111
        val b = a / cos(Math.toRadians(lat)).coerceAtLeast(0.05)
        val out = ArrayList<Int>()
        for (i in k.at.indices) if (abs(k.lat[i] - lat) < a && abs(k.lon[i] - lon) < b && fits(i)) out += i
        return out
    }

    /** The town that a spot is in, or the part of it, going by what's nearest. */
    fun around(context: Context, lat: Double, lon: Double): Town? {
        val k = book(context)
        val all = near(k, lat, lon, 60.0) { k.kind[it] < Town.STATION }.ifEmpty { return null }
        fun d(i: Int) = far(lat, lon, k.lat[i].toDouble(), k.lon[i].toDouble())
        // A neighborhood knows its district better than the district's own middle does.
        all.filter { k.kind[it].toInt() == Town.NEIGHBORHOOD && d(it) < 3 }.minByOrNull { d(it) }?.let { i ->
            val t = k.town(i)
            val up = t.of.split(", ")
            if (up.size > 1) near(k, lat, lon, 25.0) { k.kind[it].toInt() == Town.DISTRICT }.map { k.town(it) }.firstOrNull { it.name == up[0] && it.of == up[1] }?.let { return it }
        }
        all.filter { k.kind[it].toInt() == Town.DISTRICT }.minByOrNull { d(it) }?.let { if (d(it) < 1.6) return k.town(it) }
        // A big town reaches further than a small one.
        fun reach(i: Int) = 1.2 * Math.pow(10.0, ((k.size[i].toInt() and 255) / 32.0 - 3) * 0.32)
        return k.town(all.filter { k.kind[it].toInt() == Town.TOWN }.ifEmpty { all }.minBy { d(it) / reach(it) })
    }

    /** Everything inside a piece of the map, the biggest first. */
    fun inside(context: Context, f: Frame, most: Int = 90): List<Town> {
        val k = book(context)
        val out = ArrayList<Int>()
        for (i in k.at.indices) if (k.lat[i] > f.south && k.lat[i] < f.north && k.lon[i] > f.west && k.lon[i] < f.east) out += i
        // They're in the file by how big they are.
        return out.groupBy { k.kind[it] }.values.flatMap { it.take(most) }.map { k.town(it) }
    }

    private suspend fun address(context: Context, lat: Double, lon: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val g = Geocoder(context, Locale.US)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) suspendCancellableCoroutine { c ->
            runCatching {
                g.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(found: MutableList<Address>) { if (c.isActive) c.resume(found.firstOrNull()) }
                    override fun onError(message: String?) { if (c.isActive) c.resume(null) }
                })
            }.onFailure { if (c.isActive) c.resume(null) }
        } else @Suppress("DEPRECATION") runCatching { g.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
    }
}
