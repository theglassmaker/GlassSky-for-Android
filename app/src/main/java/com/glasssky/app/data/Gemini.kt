package com.glasssky.app.data

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/**
 * Writes the summary, on the phone itself. It's the Gemini that comes with
 * Android on newer phones, so nothing is sent anywhere, there's no key and it
 * works offline. On a phone that doesn't have it the app's own sentences
 * ([Words]) are there instead, and those are what alerts are made of too:
 * Android only lets it write while the app is on the screen.
 */
object Gemini {
    enum class State { UNKNOWN, NONE, LOADING, READY }

    private val _state = MutableStateFlow(State.UNKNOWN)
    val state: StateFlow<State> = _state

    /** What it wrote, and what it wrote it about. */
    class Text(val place: String, val at: Long, val facts: Int, val long: String, val short: String)

    /** Stands in for it in tests, and for looking at the design. */
    @Volatile
    var stand: (suspend (String) -> String)? = null

    private val one = Mutex()
    private var model: GenerativeModel? = null

    /** Whether it's there. The first time on a phone it has to be downloaded, which Android does by itself once it's asked to. */
    suspend fun ready(): Boolean {
        if (stand != null) return true.also { _state.value = State.READY }
        return try {
            val m = model ?: Generation.getClient().also { model = it }
            when (m.checkStatus()) {
                FeatureStatus.AVAILABLE -> _state.value = State.READY
                FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> {
                    _state.value = State.LOADING
                    m.download().collect { if (it is DownloadStatus.DownloadCompleted) _state.value = State.READY else if (it is DownloadStatus.DownloadFailed) _state.value = State.NONE }
                }
                else -> _state.value = State.NONE
            }
            _state.value == State.READY
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // A phone without any of it, which is most of them.
            _state.value = State.NONE
            false
        }
    }

    /**
     * A new one when there's something new to say: the forecast changed, or
     * three hours went by. Otherwise what it wrote before.
     */
    suspend fun about(prefs: Prefs, report: Report, words: Words, now: Long): Text? {
        one.withLock {
            val id = report.place.id
            val facts = words.facts(now)
            // The clock moves on every hour and the thermometer all the time. That alone is nothing new.
            val gist = facts.lines().drop(2).filter { it.startsWith("Rain") || it.startsWith("Light") || it.startsWith("Snow") || it.startsWith("Storm") || it.startsWith("No rain") }.joinToString().hashCode()
            val had = prefs.note("gemini2-$id")?.let { t -> runCatching { JSONObject(t).let { Text(id, it.getLong("at"), it.getInt("facts"), it.getString("long"), it.getString("short")) } }.getOrNull() }
            if (had != null && had.facts == gist && now - had.at in 0 until 3 * 3600 && warm(had.long, facts, 1) && warm(had.short, facts, 1)) return had
            if (!ready()) return null
            val long = ask(LONG + facts, 160)?.let { clean(it, facts, 60..520) }
            val short = ask(SHORT + facts, 60)?.let { clean(it, facts, 12..125) }
            // It didn't work out this time, and what it wrote before isn't true anymore.
            if (long == null) return null
            return Text(id, now, gist, long, short.orEmpty()).also {
                prefs.note("gemini2-$id", JSONObject().put("at", it.at).put("facts", it.facts).put("long", it.long).put("short", it.short).toString())
            }
        }
    }

    private suspend fun ask(what: String, most: Int): String? {
        stand?.let { return it(what) }
        val m = model ?: return null
        return try {
            m.generateContent(generateContentRequest(TextPart(what)) {
                temperature = 0.4f
                topK = 16
                candidateCount = 1
                maxOutputTokens = most
            }).candidates.firstOrNull()?.text
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Busy, or it has written enough for now. The app's own sentences will do.
            null
        }
    }

    private const val LONG = """You write the weather summary inside a weather app. Tell a friend what the next day and a half will be like, using only the facts below.
Rules: 3 to 5 short sentences. Plain everyday words. Start with rain or snow if there is any. Use only numbers from the facts, and never give a range of temperatures. Say what to wear or take along. No greeting, no lists, no emoji, no exclamation marks.
Example: Rain stops around nine. Then it clears up and gets cold fast, down to −2° by morning. Tomorrow's sunny and stays dry, up to 7°. Take the big umbrella tonight and gloves tomorrow.
Facts:
"""
    private const val SHORT = """You write one line in a weather app. From the facts below, say what comes next and what to wear or take along, in at most 16 words, as one or two short sentences. Plain everyday words. Use only numbers from the facts, and never give a range of temperatures. No greeting, no emoji, no exclamation marks.
Example: It clears up after nine and gets cold fast. Big umbrella tonight, gloves tomorrow.
Facts:
"""

    private val number = Regex("\\d+")

    /** A number that nobody knows the meaning of: "warm clothes for 4° and 6." Only a time can do without anything. */
    private val loose = Regex("(?<![\\d.:−-])(?<!\\b(?:around|at|after|before|until|till|by|from|past|about) )\\d+(?![\\d:°%]|\\.\\d|\\s?(?:AM|PM|mm|cm|in\\b|inch|hour|day|km|mph|o’clock))", RegexOption.IGNORE_CASE)

    /** Nobody dresses for a number. */
    private val clothes = Regex("\\b(?:clothes|jacket|coat|layers|gloves|scarf|hat|sweater|umbrella|dress|wear)\\b[^.]* for [−-]?\\d")

    /** A temperature without its sign gets it back: below zero there's nothing else it could be, and above only if that number isn't a time or an amount as well. */
    private fun degrees(t: String, facts: String): String = Regex("(?<![\\d.:−-])([−-]?)(\\d+)(?![\\d.:°%])(?!\\s?(AM|PM|mm|cm|in\\b|inch|hour|day|o’clock|o'clock))").replace(t) { m ->
        val n = m.groupValues[2]
        val below = m.groupValues[1].isNotEmpty()
        val heat = Regex("(?<!\\d)$n°").containsMatchIn(facts)
        val other = Regex("(?<!\\d)$n( AM| PM| mm| cm| in|:)").containsMatchIn(facts)
        if (heat && (below || !other)) "${if (below) "−" else ""}$n°" else m.value
    }

    private const val HEAT = "([−-]?\\d+)°"

    /**
     * Whether every temperature in it is one from the facts, give or take
     * [near]. And when it says from where to where they go, those have to be
     * the coldest and the warmest: "−3° to 5°" while it's −6° is nonsense,
     * even if both of them come up at some point.
     */
    private fun warm(t: String, facts: String, near: Int = 0): Boolean {
        fun one(x: String) = x.replace('−', '-').toInt()
        fun far(a: Int, b: Int) = kotlin.math.abs(a - b) > near
        val known = Regex(HEAT).findAll(facts).map { one(it.groupValues[1]) }.toHashSet()
        if (Regex(HEAT).findAll(t).any { m -> known.all { far(it, one(m.groupValues[1])) } }) return false
        val spans = Regex("$HEAT to $HEAT").findAll(facts).map { one(it.groupValues[1]) to one(it.groupValues[2]) }.toList()
        return Regex("between ([−-]?\\d+)°? and $HEAT|([−-]?\\d+)°? ?(?:to|through|–) ?$HEAT", RegexOption.IGNORE_CASE).findAll(t).all { m ->
            val (a, b) = m.groupValues.drop(1).filter { it.isNotEmpty() }.map { one(it) }
            // Falling from one to the other is something else.
            a > b || spans.any { (x, y) -> !far(a, x) && !far(b, y) }
        }
    }

    /**
     * Only lets through what can be trusted: no number that isn't in the
     * facts, no umbrella on a dry day, nothing cut off in the middle.
     */
    internal fun clean(text: String, facts: String, long: IntRange): String? {
        // Now and then it writes numbers the way a math book does: $-4^\circ$ for −4°.
        val plain = text.replace("\\circ", "°").replace(Regex("\\\\(text|mathrm)\\{([^}]*)\\}"), "$2").replace(Regex("[\\\\{}$^]"), "").replace(Regex("(?<=\\d)\\s+°"), "°").replace(Regex("(?<=\\d)\\s?(degrees|degree)\\b( Celsius| Fahrenheit)?"), "°").replace(Regex("°\\s?[CF]\\b"), "°")
        val t = degrees(plain.replace(Regex("\\b[Mm]inus (?=\\d)"), "−"), facts).trim().trim('"', '“', '”').replace(Regex("[*_#`]"), "").replace('\'', '’').replace(" — ", ", ").replace("—", ", ").replace(Regex("(?<=[\\s(]|^)-(?=\\d)"), "−").replace(Regex("\\s+"), " ").replace("!", ".")
        if (t.length !in long) return null
        val known = number.findAll(facts).map { it.value.toInt() }.toHashSet()
        if (number.findAll(t).any { it.value.toInt() !in known } || !warm(t, facts)) return null
        if (loose.containsMatchIn(t) || clothes.containsMatchIn(t)) return null
        val dry = "No rain or snow until" in facts
        if (dry && Regex("\\b(umbrella|raincoat|boots)\\b", RegexOption.IGNORE_CASE).containsMatchIn(t)) return null
        return if (t.last() in ".…°") t else t.substringBeforeLast('.', "").let { if (it.length < long.first) null else "$it." }
    }
}
