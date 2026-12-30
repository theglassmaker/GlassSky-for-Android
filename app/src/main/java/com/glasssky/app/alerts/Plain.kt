package com.glasssky.app.alerts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.app.NotificationCompat
import androidx.core.graphics.PathParser
import androidx.core.graphics.drawable.IconCompat
import com.glasssky.app.R
import com.glasssky.app.data.Alert
import com.glasssky.app.data.Glyph
import com.glasssky.app.data.Report
import com.glasssky.app.data.Units
import com.glasssky.app.data.Wear
import com.glasssky.app.data.Words
import com.glasssky.app.data.glyph
import com.glasssky.app.ui.Clothes
import com.glasssky.app.ui.Glyphs

/**
 * What a notification looks like: as plain as all the others. The weather's
 * sign is there by itself, with nothing around it, and opened up there are six
 * hours next to each other, in the same letters and colors as the rest of it.
 */
internal object Plain {
    /** Since Android 17 there's the app's icon on every notification, unless it asks for its own sign. */
    val own = Bundle().apply { putBoolean("android.app.preferSmallIcon", true) }

    private val Wind: Path by lazy {
        // Two gusts that curl up at their ends, and a short one under them.
        val lines = PathParser.createPathFromPathData("M3.2,9.2H13.6A2.9,2.9 0 1 0 10.7,6.3M3.2,13.2H18A2.9,2.9 0 1 1 15.1,16.1M5.4,17.2H10.4")
        Path().also { Paint().apply { style = Paint.Style.STROKE; strokeWidth = 2.3f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }.getFillPath(lines, it) }
    }

    fun of(g: Glyph): Path = Glyphs.of(g).asAndroidPath()

    /** What stands for a message. */
    fun of(a: Alert, now: Glyph): Path = when (a) {
        Alert.AIR -> Clothes.of(Wear.MASK).asAndroidPath()
        Alert.WIND -> Wind
        Alert.ICE -> of(Glyph.SNOW)
        Alert.COLD -> Clothes.of(Wear.COAT).asAndroidPath()
        else -> of(now)
    }

    /** One of the app's own signs in white, the way Android wants them. */
    fun bitmap(context: Context, path: Path, dp: Int = 24): Bitmap {
        val px = (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(48)
        return Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { b ->
            Canvas(b).drawPath(Path(path).apply { transform(Matrix().apply { setScale(px / 24f, px / 24f) }) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1 })
        }
    }

    fun icon(context: Context, path: Path): IconCompat = IconCompat.createWithBitmap(bitmap(context, path))

    private class Hour(val time: String, val sign: Path, val much: String)

    /** How warm it is in every third hour from here on. */
    private fun warm(r: Report, words: Words, u: Units, now: Long): List<Hour> = (1..6).mapNotNull { k ->
        r.hours.getOrNull(r.index(now) + k * 3)?.let { Hour(words.label(it.at), of(glyph(it)), u.degrees(it.temp)) }
    }

    /** How likely it is that something comes down, from right before it starts. */
    private fun wet(r: Report, words: Words, u: Units, now: Long): List<Hour> {
        val s = r.spell(now) ?: r.next(now, 30) ?: return warm(r, words, u, now)
        val step = if (s.hours <= 5) 1 else if (s.hours <= 11) 2 else 3
        val from = maxOf(r.index(now), r.index(s.from) - 1)
        return (0 until 6).mapNotNull { k ->
            val most = (0 until step).mapNotNull { r.hours.getOrNull(from + k * step + it) }.maxByOrNull { it.sure } ?: return@mapNotNull null
            Hour(words.label(r.hours[from + k * step].at), of(glyph(most)), "${words.percent(most.sure)}%")
        }
    }

    /** All of it, opened up. */
    fun open(context: Context, title: String, text: String, r: Report, words: Words, u: Units, now: Long, rain: Boolean): RemoteViews {
        val all = RemoteViews(context.packageName, R.layout.note_hours)
        all.setTextViewText(R.id.title, title)
        all.setTextViewText(R.id.text, text)
        for (h in if (rain) wet(r, words, u, now) else warm(r, words, u, now)) all.addView(R.id.hours, RemoteViews(context.packageName, R.layout.note_hour).apply {
            setTextViewText(R.id.time, h.time)
            setImageViewBitmap(R.id.sign, bitmap(context, h.sign))
            setTextViewText(R.id.much, h.much)
        })
        return all
    }

    /** Puts that into a notification. Closed, it looks like any other. */
    fun NotificationCompat.Builder.opens(view: RemoteViews): NotificationCompat.Builder = setCustomBigContentView(view).setStyle(NotificationCompat.DecoratedCustomViewStyle())
}
