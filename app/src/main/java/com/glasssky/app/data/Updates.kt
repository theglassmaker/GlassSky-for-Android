package com.glasssky.app.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.IntentCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** A GlassSky on GitHub that can be installed. */
class Release(
    val version: String, val notes: String, val apk: String, val size: Long,
    /** What the file has to add up to, if GitHub says. */
    val sha: String?
)

/**
 * Newer versions of GlassSky, from its page on GitHub.
 *
 * Twice a day at most it asks for the latest release there and compares its
 * number with this one's. Nothing's downloaded until somebody says so. What
 * comes in is checked against the sum that GitHub gives for it, and then
 * handed to Android, which checks that it was made with the same key as the
 * GlassSky that's here. The first time, Android asks whether GlassSky may
 * install anything at all.
 */
object Updates {
    /** Where it lives. Once the page is up its number belongs here too, in front: that stays the same whatever the page is called. */
    private val HOMES = listOf("repos/theglassmaker/GlassSky-for-Android")

    sealed interface State {
        data object Idle : State
        data object Looking : State

        /** This is the latest. */
        data object Latest : State
        class Found(val release: Release) : State
        class Loading(val release: Release, val done: Float) : State

        /** Android wants to be told first that GlassSky may do this. */
        class Asking(val release: Release) : State
        class Installing(val release: Release) : State
        class Failed(val why: String, val release: Release?) : State
    }

    private val now = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = now

    /** Asks GitHub, or in a test somebody who stands in for it. */
    @Volatile
    internal var ask: ((String) -> String?)? = null

    fun release(s: State): Release? = when (s) {
        is State.Found -> s.release
        is State.Loading -> s.release
        is State.Asking -> s.release
        is State.Installing -> s.release
        is State.Failed -> s.release
        else -> null
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private fun prefs(c: Context) = c.getSharedPreferences("updates", Context.MODE_PRIVATE)
    fun current(c: Context): String = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "0"

    // Looking.

    private var tried = 0L

    /** Looks if it's been long enough. After GitHub couldn't be reached that's half an hour. */
    fun due(c: Context) {
        val t = System.currentTimeMillis()
        if (t - prefs(c).getLong(LOOKED, 0) > 12 * 3_600_000L && t - tried > 30 * 60_000L) look(c, false)
    }

    /** Looks now. If somebody [asked], it's said that it didn't work, too. */
    fun look(c: Context, asked: Boolean) {
        val before = now.value
        if (before is State.Looking || before is State.Loading || before is State.Installing) return
        if (asked || before is State.Idle) now.value = State.Looking
        tried = System.currentTimeMillis()
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { latest(c) } }
            val it = r.getOrNull()
            if (r.isSuccess) prefs(c).edit().putLong(LOOKED, System.currentTimeMillis()).apply()
            now.value = when {
                r.isFailure -> if (asked) State.Failed(UNREACHABLE, null) else if (before is State.Looking) State.Idle else before
                it != null && newer(it.version, current(c)) -> State.Found(it)
                else -> State.Latest
            }
        }
    }

    /** The latest one there, or null if there's none yet. */
    private fun latest(c: Context): Release? {
        for (home in HOMES) {
            val o = JSONObject(get(c, "https://api.github.com/$home/releases/latest") ?: continue)
            val version = o.optString("tag_name").trim().trimStart('v', 'V')
            val files = o.optJSONArray("assets") ?: return null
            for (i in 0 until files.length()) {
                val f = files.getJSONObject(i)
                if (version.isEmpty() || !f.optString("name").endsWith(".apk", true)) continue
                return Release(version, plain(o.optString("body")), f.getString("browser_download_url"), f.optLong("size"), f.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase())
            }
            return null
        }
        return null
    }

    /** What's at an address, or null if there's nothing. */
    private fun get(c: Context, url: String): String? {
        ask?.let { return it(url) }
        val w = open(c, url)
        try {
            val code = w.responseCode
            if (code == 404) return null
            if (code != 200) error("GitHub said $code")
            return w.inputStream.bufferedReader().use { it.readText() }
        } finally { w.disconnect() }
    }

    private fun open(c: Context, url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12_000
        readTimeout = 30_000
        setRequestProperty("Accept", if ("api." in url) "application/vnd.github+json" else "*/*")
        setRequestProperty("User-Agent", "GlassSky/${current(c)}")
    }

    /** What's new, without the marks that it's written with there. */
    internal fun plain(t: String): String = t.replace(Regex("<[^>]*>|!\\[[^\\]]*]\\([^)]*\\)"), "").replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1").lines()
        .map { it.trim().replace(Regex("^#+\\s*"), "").replace(Regex("^[-*]\\s+"), "• ").replace("**", "").replace("`", "") }.filter { it.isNotEmpty() }.joinToString("\n")

    /** 1.10 is newer than 1.9, and 1.1 is the same as 1.1.0. */
    internal fun newer(there: String, here: String): Boolean {
        fun parts(v: String) = v.split('.', '-', '_', ' ').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val a = parts(there)
        val b = parts(here)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    // Installing.

    private fun dir(c: Context) = File(c.cacheDir, "updates")

    /** Downloads the newer one, unless it's here already, and has Android install it. */
    fun install(c: Context) {
        val s = now.value
        val r = release(s) ?: return
        if (s is State.Loading || s is State.Installing) return
        if (!c.packageManager.canRequestPackageInstalls()) {
            now.value = State.Asking(r)
            return
        }
        scope.launch {
            now.value = State.Loading(r, 0f)
            val got = withContext(Dispatchers.IO) {
                runCatching { File(dir(c).apply { mkdirs() }, "GlassSky-${r.version.filter { it.isLetterOrDigit() || it == '.' }}.apk").also { if (!whole(it, r)) download(c, r, it) } }
            }
            val f = got.getOrNull()
            if (f == null) {
                now.value = State.Failed(got.exceptionOrNull()?.message?.takeIf { it.endsWith(".") } ?: "The download didn’t finish.", r)
                return@launch
            }
            now.value = State.Installing(r)
            if (withContext(Dispatchers.IO) { runCatching { hand(c, f) } }.isFailure) now.value = State.Failed("Android wouldn’t take the update.", r)
        }
    }

    /** Where Android asks whether GlassSky may install its own updates. */
    fun allow(c: Context) {
        runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** GlassSky is in front again. If that's allowed by now, on with it. */
    fun back(c: Context) {
        val s = now.value
        if (s is State.Asking && c.packageManager.canRequestPackageInstalls()) {
            now.value = State.Found(s.release)
            install(c)
        }
        // Left at Android's own question without an answer: it can be asked again.
        if (s is State.Installing && confirming) {
            confirming = false
            now.value = State.Found(s.release)
        }
    }

    private var confirming = false

    private fun sum(f: File): String {
        val d = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i ->
            val b = ByteArray(64 * 1024)
            while (true) {
                val n = i.read(b)
                if (n < 0) break
                d.update(b, 0, n)
            }
        }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    private fun whole(f: File, r: Release) = f.exists() && (r.size <= 0 || f.length() == r.size) && (r.sha == null || sum(f) == r.sha)

    private fun download(c: Context, r: Release, f: File) {
        // Only ever one of them on the phone.
        f.parentFile?.listFiles()?.forEach { it.delete() }
        val w = open(c, r.apk)
        try {
            if (w.responseCode !in 200..299) error(UNREACHABLE)
            val all = w.contentLengthLong.takeIf { it > 0 } ?: r.size
            var done = 0L
            var said = -1
            w.inputStream.use { i ->
                f.outputStream().use { o ->
                    val b = ByteArray(64 * 1024)
                    while (true) {
                        val n = i.read(b)
                        if (n < 0) break
                        o.write(b, 0, n)
                        done += n
                        val p = if (all > 0) (done * 100 / all).toInt() else 0
                        if (p != said) {
                            said = p
                            now.value = State.Loading(r, p / 100f)
                        }
                    }
                }
            }
        } finally { w.disconnect() }
        if (!whole(f, r)) {
            f.delete()
            error("What came in isn’t what’s on GitHub, so it wasn’t installed.")
        }
    }

    /** Gives it to Android. From Android 12 on an app may replace itself without another question. */
    private fun hand(c: Context, f: File) {
        val into = c.packageManager.packageInstaller
        val id = into.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(c.packageName)
            setSize(f.length())
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        })
        confirming = false
        into.openSession(id).use { s ->
            s.openWrite("GlassSky", 0, f.length()).use { o ->
                f.inputStream().use { it.copyTo(o) }
                s.fsync(o)
            }
            s.commit(PendingIntent.getBroadcast(c, id, Intent(c, Installed::class.java), PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)).intentSender)
        }
    }

    /** What Android says of it. When it goes well there's nobody left to hear it: this GlassSky is gone by then. */
    class Installed : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val r = release(now.value)
            now.value = when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    confirming = true
                    val question = IntentCompat.getParcelableExtra(i, Intent.EXTRA_INTENT, Intent::class.java)
                    if (question != null && runCatching { c.startActivity(question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
                    State.Failed("This device has no installer.", r)
                }
                PackageInstaller.STATUS_SUCCESS -> State.Latest
                PackageInstaller.STATUS_FAILURE_ABORTED -> if (r != null) State.Found(r) else State.Idle
                PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> State.Failed("This one isn’t made for this device.", r)
                PackageInstaller.STATUS_FAILURE_CONFLICT -> State.Failed("It was made with another key than the GlassSky that’s here. Uninstall this one first, and then install the new one from GitHub.", r)
                PackageInstaller.STATUS_FAILURE_STORAGE -> State.Failed("There isn’t enough room for it.", r)
                else -> State.Failed("Android wouldn’t take the update.", r)
            }
        }
    }

    private const val UNREACHABLE = "GitHub can’t be reached right now."
    private const val LOOKED = "looked"
}
