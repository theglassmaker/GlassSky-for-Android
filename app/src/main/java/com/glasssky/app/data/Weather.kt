package com.glasssky.app.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

/**
 * Gets the weather and keeps it, so that there's something to see the moment
 * the app opens, and without a connection too.
 */
class Weather(context: Context, private val clock: () -> Long = Clock::now) {
    class State(
        val report: Report? = null,
        val busy: Boolean = false,
        /** What went wrong last, or null. */
        val problem: Problem? = null,
        /** The forecasts are being checked against the station for the first time. */
        val scoring: Boolean = false,
        /** The forecast's there, but something else about the hours didn't answer yet. */
        val partly: Boolean = false
    ) {
        fun copy(report: Report? = this.report, busy: Boolean = this.busy, problem: Problem? = this.problem, scoring: Boolean = this.scoring, partly: Boolean = this.partly) = State(report, busy, problem, scoring, partly)
    }

    enum class Problem { OFFLINE, SERVER }

    companion object {
        /** Further than this, in kilometers, and what's known about a place says nothing about where the phone is now. */
        const val ELSEWHERE = 25.0
    }

    private val root = File(context.filesDir, "weather")
    private val scores = File(context.filesDir, "scores")
    private val states = ConcurrentHashMap<String, MutableStateFlow<State>>()
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val aside = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun flow(id: String) = states.getOrPut(id) { MutableStateFlow(State()) }
    fun state(place: Place): StateFlow<State> = flow(place.id)

    private fun folder(place: Place) = File(root, place.id.replace(Regex("[^A-Za-z0-9.-]"), "_"))

    /** What was there last time, from the phone. */
    suspend fun load(place: Place): Report? {
        val f = flow(place.id)
        f.value.report?.let { r ->
            if (r.place == place) return r
            val d = far(r.place.lat, r.place.lon, place.lat, place.lon)
            if (d < 3) return r.at(place).also { f.value = f.value.copy(report = it) }
            // The phone has been taken along, and this is about where it was before.
            if (d > ELSEWHERE) f.value = f.value.copy(report = null)
        }
        return withContext(Dispatchers.IO) { runCatching { build(place, emptyList()) }.getOrNull() }?.also { r -> flow(place.id).let { f -> f.value = f.value.copy(report = r) } }
    }

    /** Asks for new forecasts if the ones there are older than [older] seconds, and for what the station says now in any case. */
    suspend fun refresh(place: Place, older: Long = 1200): Report? = locks.getOrPut(place.id) { Mutex() }.withLock {
        val f = flow(place.id)
        f.value = f.value.copy(busy = true)
        try {
            val r = withContext(Dispatchers.IO) { fetch(place, older) }
            f.value = f.value.copy(report = r, busy = false, problem = null, partly = missing(folder(place)))
            r
        } catch (e: CancellationException) {
            f.value = f.value.copy(busy = false)
            throw e
        } catch (e: Exception) {
            f.value = f.value.copy(busy = false, problem = if (e is Net.Refused) Problem.SERVER else Problem.OFFLINE)
            f.value.report
        }
    }

    private class Meta(val made: Long, val lat: Double, val lon: Double, val models: List<Model>, val station: Station?)

    private fun meta(dir: File): Meta? = runCatching {
        val o = JSONObject(File(dir, "meta.json").readText())
        val models = o.getString("models").split(',').map { Model.of(it) ?: return null }
        Meta(o.getLong("made"), o.getDouble("lat"), o.getDouble("lon"), models, o.optJSONObject("station")?.let { Station.of(it) })
    }.getOrNull()

    private suspend fun fetch(place: Place, older: Long): Report = coroutineScope {
        val now = clock()
        val dir = folder(place).apply { mkdirs() }
        val was = meta(dir)?.takeIf { far(it.lat, it.lon, place.lat, place.lon) < 3 }
        // The stations sometimes take their time. The forecast doesn't wait for them, it's checked against them later then.
        val near = aside.async { runCatching { Stations.near(place.lat, place.lon) }.getOrDefault(emptyList()) }
        suspend fun closest() = withTimeoutOrNull(5000) { near.await() }.orEmpty().groupBy { it.station.id }.values.filter { it.size >= 2 && !bad(it[0].station.id) }.minByOrNull { it[0].station.km }?.first()?.station
        val fresh = was != null && now - was.made in 0 until older && File(dir, "answer.json").exists() && (was.station != null || closest() == null)
        // What there's only one opinion on comes separately, and may be missing even when the forecast isn't. Then it's asked for again.
        fun late(name: String) = !fresh || missing(dir, name)
        fun part(name: String, url: String) = if (late(name)) aside.async { runCatching { Net.get(url) }.getOrNull()?.takeIf { "\"hourly\"" in it }?.let { write(dir, name, it) } } else null
        val parts = listOf(part("extra.json", OpenMeteo.extraUrl(place.lat, place.lon)), part("air.json", OpenMeteo.airUrl(place.lat, place.lon)))
        if (!fresh) {
            // The same station as last time, or else the nearest that's awake.
            val station = was?.station?.takeIf { !bad(it.id) } ?: closest()
            val spots = listOfNotNull(place.lat to place.lon, station?.let { it.lat to it.lon })
            var models = Model.nine(place.lat, place.lon)
            val answer = try {
                Net.get(OpenMeteo.modelsUrl(spots, models), 40)
            } catch (e: Net.Refused) {
                // One of the close-up ones doesn't reach here after all.
                if (e.code != 400) throw e
                models = Model.nine(0.0, 0.0)
                Net.get(OpenMeteo.modelsUrl(spots, models), 40)
            }
            // Read it before it's kept: an answer that can't be read shouldn't replace one that can.
            OpenMeteo.said(OpenMeteo.spots(answer)[0], models)
            write(dir, "answer.json", answer)
            write(dir, "meta.json", JSONObject().put("made", now).put("lat", place.lat).put("lon", place.lon).put("models", models.joinToString(",") { it.id }).put("station", station?.json()).toString())
        }
        // Nobody waits for these for long. What comes later is there the next time.
        withTimeoutOrNull(7000) { for (p in parts) p?.await() }
        build(place, withTimeoutOrNull(5000) { near.await() }.orEmpty()) ?: throw IOException("nothing to read")
    }

    /** Older than the forecast by more than three hours, or not there at all. */
    private fun missing(dir: File, name: String): Boolean = File(dir, name).let { !it.exists() || File(dir, "answer.json").lastModified() - it.lastModified() > 3 * 3600_000L }
    private fun missing(dir: File) = missing(dir, "extra.json") || missing(dir, "air.json")

    private fun write(dir: File, name: String, text: String) {
        val part = File(dir, "$name.part")
        part.writeText(text)
        part.renameTo(File(dir, name))
    }

    private suspend fun build(place: Place, readings: List<Reading>): Report? = withContext(Dispatchers.Default) {
        val dir = folder(place)
        val m = meta(dir)?.takeIf { far(it.lat, it.lon, place.lat, place.lon) < ELSEWHERE } ?: return@withContext null
        val answer = File(dir, "answer.json").takeIf { it.exists() }?.readText() ?: return@withContext null
        val extra = runCatching { OpenMeteo.extra(File(dir, "extra.json").readText()) }.getOrNull()
        val air = runCatching { OpenMeteo.air(File(dir, "air.json").readText()) }.getOrNull()
        Report.make(place, answer, m.models, m.station?.let { score(it.id) }, extra, air, readings, m.station, m.made, clock())
    }

    // Who's been right.

    private fun scoreFile(id: String) = File(scores, "$id.json")
    private fun score(id: String): Record? = runCatching { Record.of(JSONObject(scoreFile(id).readText())) }.getOrNull()

    /** A station that has nothing to check against. */
    private fun bad(id: String) = File(scores, "$id.bad").let { it.exists() && clock() - it.lastModified() / 1000 < 20 * 86400 }

    /** Holds yesterday, or two months if it's the first time, against what the station really had. Once a day is enough. */
    suspend fun check(place: Place) {
        val report = flow(place.id).value.report ?: return
        val m = meta(folder(place)) ?: return
        val station = m.station ?: return
        val zone = report.zone
        val now = clock()
        val today = Instant.ofEpochSecond(now).atZone(zone).toLocalDate().toEpochDay()
        val was = withContext(Dispatchers.IO) { score(station.id) }?.takeIf { it.models == m.models }
        val last = was?.checks?.lastOrNull()?.day ?: 0
        // The archive needs a few hours, so not right after midnight.
        if (was != null && (last >= today - 1 || now - was.made < 5 * 3600)) return
        val f = flow(place.id)
        if (was == null) f.value = f.value.copy(scoring = true)
        try {
            val made = withContext(Dispatchers.IO) { ask(station, m.models, zone, today, was, now) }
            if (made != null) {
                withContext(Dispatchers.IO) {
                    scores.mkdirs()
                    write(scores, "${station.id}.json", made.json().toString())
                }
                build(place, emptyList())?.let { r ->
                    // What it read a minute ago still counts.
                    f.value = f.value.copy(report = r)
                }
                refresh(place)
            } else if (was == null) withContext(Dispatchers.IO) {
                scores.mkdirs()
                File(scores, "${station.id}.bad").writeText("")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Tomorrow, then. The forecasts are there without it, only mixed evenly.
        } finally {
            f.value = f.value.copy(scoring = false)
        }
    }

    private suspend fun ask(station: Station, models: List<Model>, zone: ZoneId, today: Long, was: Record?, now: Long): Record? = coroutineScope {
        val days = was?.checks?.lastOrNull()?.let { (today - it.day + 2).toInt().coerceIn(3, 62) } ?: 62
        val before = async { Net.get(OpenMeteo.beforeUrl(station.lat, station.lon, models, days), 60) }
        val past = async {
            runCatching { Stations.past(station.id, now - (days + 2) * 86400L, now + 86400) }.getOrNull()?.takeIf { it.size > days * 8 } ?: Stations.recent(station.id)
        }
        val said = OpenMeteo.said(JSONObject(before.await()), models, "_previous_day1")
        val checks = Record.check(said, past.await(), zone).filter { it.day < today }
        if (was != null) was.plus(checks, now) else if (checks.size < 8) null else Record(station, models, checks, now)
    }

    /** Lets go of a place that isn't wanted any more. */
    suspend fun forget(place: Place) = withContext(Dispatchers.IO) {
        states.remove(place.id)
        folder(place).deleteRecursively()
    }
}
