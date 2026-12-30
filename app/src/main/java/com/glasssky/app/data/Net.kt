package com.glasssky.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/** Asks a server for something and gives back what it says. That's all the network this app needs. */
object Net {
    class Refused(val code: Int, what: String) : IOException("$code $what")

    /** Tests put their own answers here, so that they never go online. */
    @Volatile
    var stand: ((String) -> String)? = null

    suspend fun get(url: String, seconds: Int = 20): String {
        stand?.let { return it(url) }
        return withContext(Dispatchers.IO) {
            try {
                once(url, seconds)
            } catch (e: Refused) {
                throw e
            } catch (e: IOException) {
                // A phone that's just been woken up often needs a second try.
                delay(900)
                once(url, seconds)
            }
        }
    }

    /** The same for what isn't text. */
    @Volatile
    var load: ((String) -> ByteArray)? = null

    /** What's there, the way it was sent. */
    suspend fun bytes(url: String, seconds: Int = 20): ByteArray {
        load?.let { return it(url) }
        return withContext(Dispatchers.IO) {
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000
                c.readTimeout = seconds * 1000
                c.setRequestProperty("Accept-Encoding", "gzip")
                c.setRequestProperty("User-Agent", WHO)
                val code = c.responseCode
                if (code == 204) ByteArray(0) else if (code in 200..299) c.inputStream.use { it.readBytes() } else throw Refused(code, "")
            } finally {
                c.disconnect()
            }
        }
    }

    private const val WHO = "GlassSky for Android (github.com/theglassmaker)"

    private fun once(url: String, seconds: Int): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = seconds * 1000
            c.setRequestProperty("Accept-Encoding", "gzip")
            c.setRequestProperty("User-Agent", WHO)
            val code = c.responseCode
            val body = (if (code in 200..299) c.inputStream else c.errorStream)
            val text = body?.let { (if (c.contentEncoding == "gzip") GZIPInputStream(it) else it).bufferedReader().use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) throw Refused(code, text.take(200))
            return text
        } finally {
            c.disconnect()
        }
    }
}
