package com.glasssky.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.glasssky.app.App
import com.glasssky.app.R
import com.glasssky.app.data.Glyph
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Theme
import com.glasssky.app.sky.Course
import com.glasssky.app.sky.Ground
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Skies
import com.glasssky.app.sky.Sky
import com.glasssky.app.sky.WindowEngine
import com.glasssky.app.ui.Block
import com.glasssky.app.ui.Glyphs
import com.glasssky.app.ui.Hours
import com.glasssky.app.ui.Look
import com.glasssky.app.ui.Made
import com.glasssky.app.ui.SPAN
import com.glasssky.app.ui.Sea
import com.glasssky.app.ui.Tumble
import com.glasssky.app.ui.bar
import com.glasssky.app.ui.cookie
import com.glasssky.app.ui.floats
import com.glasssky.app.ui.glassOf
import com.glasssky.app.ui.knit
import com.glasssky.app.ui.lookOf
import com.glasssky.app.ui.whole
import com.glasssky.app.ui.tile
import com.glasssky.app.wall.Wall
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

enum class Kind { WINDOW, STRIP, COOKIE, DAYS }

/** How tall the glass bar is in a low window and in a tall one, and how far it is from the edges. */
const val LOW_BAR = 64f
const val TALL_BAR = 78f
const val EDGE = 10f

/**
 * Paints a widget. It's the same window as in the app, by the same code: the
 * sky, the drops, the fog, and glass that really blurs what's behind it. A
 * widget lives in the home screen's own process, where none of that could be
 * done, so it's painted here and handed over as a picture, in exactly as many
 * pixels as it takes up. It goes with the [theme], and has the drawn skies if
 * the app has them.
 */
class Painter(private val context: Context, private val theme: Theme = App.of(context).prefs.theme.value, flat: Boolean = App.of(context).prefs.drawn.value, sights: Boolean = App.of(context).prefs.sights.value, private val colors: Boolean = App.of(context).prefs.colors.value) {
    private fun font(id: Int) = runCatching { ResourcesCompat.getFont(context, id) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    private val big = font(when (theme) { Theme.GLASS -> R.font.google_sans_round_580; Theme.ORIGINAL -> R.font.google_sans_display_630; Theme.SEA -> R.font.newsreader_display })
    private val mid = font(if (theme == Theme.SEA) R.font.figtree_medium else R.font.google_sans_500)
    private val bold = font(when (theme) { Theme.GLASS -> R.font.google_sans_600; Theme.ORIGINAL -> R.font.google_sans_700; Theme.SEA -> R.font.figtree_semibold })
    private val skies = Skies(context, soft = true, flat = flat).apply { glass = glassOf(theme); landmarks = sights }

    /** How high a digit stands in the big type, for how big that is. */
    private val digit: Float = Rect().let { b -> Paint().apply { typeface = big; textSize = 200f }.getTextBounds("0", 0, 1, b); b.height() / 200f }

    /** The spacing of the big digits. */
    private val near = if (theme == Theme.SEA) -0.02f else -0.036f

    private fun colorsOf(sky: Sky) = lookOf(sky, theme).let { if (colors) it else it.copy(many = 0f) }

    /** [w] and [h] are in dp. */
    suspend fun paint(kind: Kind, w: Float, h: Float, density: Float, corner: Float, hours: Hours, pick: Int): Bitmap {
        val m = hours.moments[pick.coerceIn(0, hours.moments.size - 1)]
        val ground = if (kind == Kind.WINDOW && m.scene.sight != null) spot(w, h, m, hours, colorsOf(m.scene.sky)) else null
        out(m.scene, ground, w, density)
        if (m.scene.moon.height > -3f) skies.light(m.scene.moon)
        val o = Bitmap.createBitmap((w * density).roundToInt().coerceAtLeast(1), (h * density).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(o)
        c.scale(density, density)
        val look = colorsOf(m.scene.sky)
        when (kind) {
            Kind.WINDOW -> {
                sky(c, w, h, m.scene, ground = ground)
                if (w < 240f || h < 72f) small(c, w, h, m, hours, look) else if (h < 128f) beside(c, w, h, m, hours, look) else wide(o, c, w, h, density, m, hours, look, pick)
                round(c, w, h, corner)
            }
            Kind.STRIP -> strip(o, c, w, h, density, m, hours, look, pick)
            Kind.COOKIE -> cookie(c, w, h, m, look)
            Kind.DAYS -> {
                // An open window has no fog to write on, so there it's a tile.
                if (theme == Theme.ORIGINAL) c.drawColor(look.tile(Block.DAYS).int()) else sky(c, w, h, m.scene.copy(fog = 1f, wet = m.scene.wet * 0.5f, pour = 0f))
                // Right after the sunset it's too bright down there for small white letters.
                if (m.scene.sky == Sky.GLOW && theme != Theme.ORIGINAL) c.drawColor(look.tile.copy(alpha = 0.52f).int())
                days(c, w, h, hours, look, o = o, density = density)
                round(c, w, h, corner)
            }
        }
        return o
    }

    /** Has everything there that can be seen, and what stands outside if there's a place for that. */
    private suspend fun out(s: Scene, ground: Ground?, w: Float, density: Float) {
        if (ground != null) skies.room(ground, w, density)
        skies.want(listOf(s.sky), if (ground != null) s.sight else null)
    }

    /** Only the window, with whatever's outside. */
    suspend fun view(w: Float, h: Float, density: Float, s: Scene, ground: Ground? = null): Bitmap {
        out(s, ground, w, density)
        if (s.moon.height > -3f) skies.light(s.moon)
        val o = Bitmap.createBitmap((w * density).roundToInt().coerceAtLeast(1), (h * density).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(o)
        c.scale(density, density)
        sky(c, w, h, s, ground = ground)
        return o
    }

    /** What the theme does with a rainy day, small, for picking one. */
    suspend fun sample(w: Float, h: Float, density: Float, temp: String): Bitmap {
        val s = Scene(Sky.RAIN, 1f, fog = 0.92f, wet = 0.62f, pour = 0.9f, wind = 2.6f)
        skies.want(listOf(s.sky))
        val o = Bitmap.createBitmap((w * density).roundToInt().coerceAtLeast(1), (h * density).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(o)
        c.scale(density, density)
        // Everything on it is as big as it would be on a whole one that's looked at from farther away.
        val k = w / 210f
        c.save()
        c.scale(k, k)
        WindowEngine(skies, 23).run {
            resize(w / k, h / k)
            set(s, s, 0f)
            settle(560)
            if (theme != Theme.ORIGINAL) {
                // Somebody's finger has been here.
                var x = w / k * 0.16f
                var y = h / k * 0.62f
                for (i in 1..16) {
                    val t = i / 16f
                    val a = w / k * (0.16f + 0.70f * t)
                    val b = h / k * (0.62f - 0.10f * kotlin.math.sin(t * 6.6f) - 0.06f * t)
                    wipe(x, y, a, b, 34f)
                    x = a
                    y = b
                }
            }
            draw(c)
        }
        c.restore()
        val look = colorsOf(s.sky)
        degrees(c, temp, w * 0.10f, h * 0.085f, w * 0.35f, look.ink.int())
        val high = w * 0.30f
        val r = RectF(w * 0.06f, h - w * 0.06f - high, w * 0.94f, h - w * 0.06f)
        glass(o, c, r, high / 2, look, density)
        val d = high * 0.88f
        bubble(o, c, r.left + high / 2, r.centerY(), d, look, -90f, density)
        sign(c, Glyph.RAIN, r.left + high / 2 - d * 0.24f, r.centerY() - d * 0.24f, d * 0.48f, look.onBubble.int())
        for (i in 1..2) sign(c, if (i == 1) Glyph.CLOUD else Glyph.SUN, r.left + r.width() * (0.29f + 0.255f * i) - high * 0.19f, r.centerY() - high * 0.19f, high * 0.38f, look.on.int())
        return o
    }

    /** What the wallpaper looks like on a lock screen, small. [place] is where on it the words are, as in the settings. */
    suspend fun lock(w: Float, h: Float, density: Float, m: Moment, clock: String, place: Int): Bitmap {
        val k = w / 400f
        val high = h / k
        // Where the words are further down there's no room for anything else.
        val ground = if (place != 2) Wall.stands(400f, high) else null
        out(m.scene, ground, 400f, density * k)
        if (m.scene.moon.height > -3f) skies.light(m.scene.moon)
        val o = Bitmap.createBitmap((w * density).roundToInt().coerceAtLeast(1), (h * density).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(o)
        c.scale(density * k, density * k)
        sky(c, 400f, high, m.scene, if (place > 0) Wall.high(place) else 0f, ground)
        val look = colorsOf(m.scene.sky)
        val ink = look.ink.int()
        if (!look.light) fill.setShadowLayer(16f, 0f, 0f, look.ground.copy(alpha = 0.55f).int())
        fun middle(text: String, size: Float, y: Float) {
            fill.typeface = big
            fill.textSize = size
            fill.letterSpacing = near
            val wide = fill.measureText(text.removeSuffix("°"))
            fill.letterSpacing = 0f
            degrees(c, text, (400f - wide) / 2, y, size, ink)
        }
        middle(clock, 104f, high * 0.13f)
        if (place > 0) {
            val y = high * Wall.high(place)
            middle(m.temp, 84f, y)
            say(m.line, 32f, y + 84f * digit + 12f, 336f, 24f, bold, ink, 2, center = true).also { if (!look.light) it.layout.paint.setShadowLayer(16f, 0f, 0f, look.ground.copy(alpha = 0.55f).int()) }.draw(c)
        }
        fill.clearShadowLayer()
        return o
    }

    /** Before there's any weather to show. */
    fun empty(w: Float, h: Float, density: Float, corner: Float, text: String): Bitmap {
        val o = Bitmap.createBitmap((w * density).roundToInt().coerceAtLeast(1), (h * density).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(o)
        c.scale(density, density)
        fill.shader = android.graphics.LinearGradient(0f, 0f, 0f, h, 0xFF438BFF.toInt(), 0xFF5FA8FF.toInt(), android.graphics.Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, fill)
        fill.shader = null
        say(text, 16f, h - 16f, w - 32f, 17f, big, -1, 3, bottom = true).also { it.draw(c) }
        round(c, w, h, corner)
        return o
    }

    // Drawing.

    // Letters are measured small and drawn large, so their widths must not be rounded in between.
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply { hinting = Paint.HINTING_OFF }
    private val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }

    private fun sky(c: Canvas, w: Float, h: Float, s: Scene, words: Float = 0f, ground: Ground? = null) = WindowEngine(skies, 5 + (w * 7 + h).toInt()).run {
        this.words = words
        this.ground = ground
        picture = true
        resize(w, h)
        set(s, s, 0f)
        if (s.wet > 0f || s.snow > 0f || s.pour > 0f) settle(620)
        polished()
        draw(c)
    }

    /** Takes the corners off. */
    private fun round(c: Canvas, w: Float, h: Float, r: Float) {
        val p = Path()
        p.fillType = Path.FillType.INVERSE_EVEN_ODD
        p.addRoundRect(RectF(0f, 0f, w, h), r, r, Path.Direction.CW)
        c.drawPath(p, cut)
    }

    /** A line or more, laid out. [y] is its top, or its foot with [bottom]. */
    private inner class Said(val layout: StaticLayout, val x: Float, val y: Float) {
        val wide: Float get() = (0 until layout.lineCount).maxOf { layout.getLineWidth(it) }
        val tall: Float get() = layout.height.toFloat()
        fun draw(c: Canvas) {
            c.save()
            c.translate(x, y)
            layout.draw(c)
            c.restore()
        }
    }

    private fun say(said: String, x: Float, y: Float, wide: Float, size: Float, font: Typeface, color: Int, lines: Int = 1, line: Float = 1.18f, bottom: Boolean = false, center: Boolean = false, spacing: Float = 0f): Said {
        val text = if (lines > 1) knit(said) else whole(said)
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply { hinting = Paint.HINTING_OFF; textSize = size; typeface = font; this.color = color; letterSpacing = spacing }
        val own = p.fontMetrics.let { it.descent - it.ascent }
        val l = StaticLayout.Builder.obtain(text, 0, text.length, p, wide.coerceAtLeast(1f).roundToInt()).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false)
            .setLineSpacing(0f, size * line / own).setAlignment(if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL).setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED).build()
        return Said(l, x, if (bottom) y - l.height else y)
    }

    /** As many of the sentences as there's room for. Half a sentence is worse than one less. */
    private fun sentences(text: String, x: Float, y: Float, wide: Float, size: Float, color: Int, lines: Int, line: Float = 1.18f, bottom: Boolean = false): Said {
        var t = text
        while (true) {
            val s = say(t, x, y, wide, size, mid, color, lines, line, bottom)
            val cut = s.layout.getEllipsisCount(s.layout.lineCount - 1) > 0
            val shorter = t.trimEnd('.').substringBeforeLast(". ", "")
            if (!cut || shorter.isEmpty()) return s
            t = "$shorter."
        }
    }

    /** One line, as big as it can be up to [size] without being cut off. */
    private fun fit(text: String, wide: Float, size: Float, least: Float, font: Typeface): Float {
        val p = Paint().apply { typeface = font; textSize = size }
        val w = p.measureText(text)
        return if (w <= wide) size else (size * wide / w).coerceAtLeast(least)
    }

    private fun degrees(c: Canvas, text: String, x: Float, top: Float, size: Float, color: Int): Float {
        fill.color = color
        fill.typeface = big
        fill.textSize = size
        fill.letterSpacing = near
        val b = Rect()
        fill.getTextBounds("0", 0, 1, b)
        c.drawText(text, x, top - b.top, fill)
        val w = fill.measureText(text)
        fill.letterSpacing = 0f
        return w
    }

    private fun sign(c: Canvas, g: Glyph, x: Float, y: Float, size: Float, color: Int) = sign(c, Glyphs.of(g).asAndroidPath(), x, y, size, color)
    private fun sign(c: Canvas, p: Path, x: Float, y: Float, size: Float, color: Int) {
        fill.color = color
        c.save()
        c.translate(x, y)
        c.scale(size / 24f, size / 24f)
        c.drawPath(p, fill)
        c.restore()
    }

    private fun box(c: Canvas, r: RectF, a: Float, b: Float, d: Float, e: Float, color: Int) {
        val p = Path()
        p.addRoundRect(r, floatArrayOf(a, a, b, b, d, d, e, e), Path.Direction.CW)
        fill.color = color
        c.drawPath(p, fill)
    }

    /** What says which hour it is: a cookie, or a pebble. */
    private fun bubble(o: Bitmap, c: Canvas, x: Float, y: Float, d: Float, look: Look, turn: Float, density: Float) {
        if (theme == Theme.GLASS) return Carved.piece(o, RectF(x - d / 2, y - d / 2, x + d / 2, y + d / 2), FloatArray(4), Made(look.bubble.copy(alpha = 0.90f), look.onBubble, look.dark, bend = 20.dp, edge = 16.dp), density, 6f, true, turn)
        c.save()
        c.translate(x - d / 2, y - d / 2)
        if (theme == Theme.SEA) sea(c, d, d) { with(Sea) { piece(size, look.bubble.copy(alpha = 1f), look.edge, Tumble.Pebble, ComposePath(), seed = 2f, turn = turn / 154f) } }
        else {
            fill.color = look.bubble.int()
            c.drawPath(cookie(Size(d, d), turn).asAndroidPath(), fill)
        }
        c.restore()
    }

    /** The same pieces that the app has, on a canvas that counts in dp. */
    private fun sea(c: Canvas, w: Float, h: Float, what: DrawScope.() -> Unit) = CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, ComposeCanvas(c), Size(w, h)) { what() }

    /** Glass: what's already painted under it, out of focus, with its own color on top. */
    private fun glass(o: Bitmap, c: Canvas, r: RectF, round: Float, look: Look, density: Float, soft: Float = 5f, tint: Color = look.tint) {
        if (theme == Theme.ORIGINAL) {
            fill.color = tint.int() or (255 shl 24)
            c.drawRoundRect(r, round, round, fill)
            return
        }
        if (theme == Theme.SEA) {
            val body = tint.copy(alpha = 1f)
            c.save()
            c.translate(r.left, r.top)
            sea(c, r.width(), r.height()) { with(Sea) { piece(size, body, if (body.luminance() > 0.5f) Color.White else lerp(body, Color.White, 0.20f), Tumble.Quiet, ComposePath(), minOf(round, 60f), 3f, 0f, shade = 0.6f) } }
            c.restore()
            return
        }
        Carved.piece(o, r, FloatArray(4) { minOf(round, r.width() / 2, r.height() / 2) }, look.floats(tint, look.on), density, soft)
    }

    /** A tile: in Material Glass that's a piece of glass as well. */
    private fun tile(o: Bitmap, c: Canvas, r: RectF, a: Float, b: Float, d: Float, e: Float, look: Look, block: Block, density: Float) {
        if (theme == Theme.GLASS) Carved.piece(o, r, floatArrayOf(a, b, d, e), Made(look.tile(block), look.ink, look.dark), density, 7f)
        else box(c, r, a, b, d, e, look.tile(block).int())
    }

    private fun Color.int() = toArgb()

    // The window.

    /** Which town a part of it is in, if there's room to say so. */
    private fun where(hours: Hours, wide: Float, size: Float): String = hours.report.place.let { p -> if (Paint().apply { typeface = bold; textSize = size }.measureText(p.full) <= wide) p.full else p.name }

    private fun name(hours: Hours, m: Moment, wide: Float, size: Float): String {
        val old = (hours.moments[0].at - hours.report.made) / 3600
        val more = if (m.label != "Now") ", ${m.label}" else if (old >= 5) ", $old h ago" else ""
        return if (more.isEmpty()) where(hours, wide, size) else hours.report.place.name + more
    }

    /** How wide the number is when it's that big. */
    private fun wide(temp: String, size: Float): Float = Paint(fill).apply { typeface = big; textSize = size; letterSpacing = near }.measureText(temp)

    /** Where there's room for what stands outside: right of the number, and on top of what's written. Null if there's none. */
    private fun spot(w: Float, h: Float, m: Moment, hours: Hours, look: Look): Ground? {
        // Where the number ends, where the words begin, and how much of the width that's all in.
        val number: Float
        val foot: Float
        val all: Float
        if (w < 240f || h < 72f) {
            if (h < 104f) return null
            val (line, s) = smallWords(w, h, m, look)
            number = 14f + wide(m.temp, s)
            foot = line.y
            all = w
        } else {
            if (h < 236f) return null
            val t = tallWords(w, h, m, look)
            number = 15f + wide(m.temp, t.size)
            foot = t.line.y
            all = t.left
        }
        val y = foot + 3f
        val size = minOf((y - 36f) / 207f, 0.95f)
        if (size < 0.30f) return null
        // Its left side may go behind the number a little, but not its middle.
        val x = maxOf(all * 0.76f, number + 6f + 34f * size)
        return if (x > all - 30f * size) null else Ground(x, y, size)
    }

    /** Too small for the hours: how warm it is, and what's coming. */
    private fun small(c: Canvas, w: Float, h: Float, m: Moment, hours: Hours, look: Look) {
        val ink = look.ink.int()
        if (h < 104f) {
            // One row: side by side.
            val s = (h * 0.52f).coerceIn(26f, 52f)
            val x = 16f + degrees(c, m.temp, 14f, (h - s * digit) / 2, s, ink) + 10f
            val t = say(m.line, x, 0f, w - x - 14f, (h * 0.23f).coerceIn(13f, 18f), big, ink, 2)
            c.save()
            c.translate(0f, (h - t.tall) / 2)
            t.draw(c)
            c.restore()
            return
        }
        say(name(hours, m, w - 32f, 14f), 16f, 14f, w - 32f, 14f, bold, ink).draw(c)
        val (line, s) = smallWords(w, h, m, look)
        val room = line.y - 46f
        degrees(c, m.temp, 14f, 40f + ((room - s * digit) / 2 - 2f).coerceIn(0f, 18f), s, ink)
        line.draw(c)
    }

    /** What's written at the foot of a small one, and how big the number over it is. */
    private fun smallWords(w: Float, h: Float, m: Moment, look: Look): Pair<Said, Float> {
        val line = say(m.line, 16f, h - 14f, w - 30f, (w * 0.112f).coerceIn(15f, 21f), big, look.ink.int(), 2, bottom = true)
        return line to minOf((line.y - 46f) / (digit + 0.04f), w * 0.52f).coerceIn(34f, 120f)
    }

    /** How warm it is on the left, and what that means beside it. */
    private fun beside(c: Canvas, w: Float, room: Float, m: Moment, hours: Hours, look: Look, down: Float = 0f) {
        val ink = look.ink.int()
        val s = (room * 0.72f).coerceIn(40f, 88f)
        val x = 16f + degrees(c, m.temp, 15f, (room - s * digit) / 2 + down, s, ink) + 12f
        val left = w - x - 16f
        val size = fit(m.line, left, (room * 0.24f).coerceIn(16f, 22f), 14f, big)
        val a = say(name(hours, m, left, 13f), x, 0f, left, 13f, bold, ink)
        val b = say(m.line, x, 0f, left, size, big, ink, 1)
        val d = if (room >= 84f) sentences(m.sub, x, 0f, left, 13f, ink, if (room >= 98f) 2 else 1) else null
        // Letters with serifs reach higher in their line.
        val air = if (theme == Theme.SEA) 4f else 1f
        val whole = a.tall + air + b.tall + (d?.let { it.tall + 2f } ?: 0f)
        c.save()
        c.translate(0f, (room - whole) / 2 + down)
        a.draw(c)
        c.translate(0f, a.tall + air)
        b.draw(c)
        if (d != null) {
            c.translate(0f, b.tall + 2f)
            d.draw(c)
        }
        c.restore()
    }

    /** The words of a tall one, how big its number is, and how much of the width they have. */
    private inner class Tall(val line: Said, val sub: Said, val size: Float, val left: Float)

    private fun tallWords(w: Float, h: Float, m: Moment, look: Look): Tall {
        val ink = look.ink.int()
        val room = h - EDGE - TALL_BAR
        val aside = if (w >= 540f) minOf(w * 0.52f, 6 * 58f + 16f) else 0f
        val left = w - if (aside > 0f) aside + 8f else 0f
        val foot = if (room >= 252f) room - 5f - 66f - 8f else room - 8f
        val sub = sentences(m.sub, 18f, foot, left - 36f, 15f, ink, if (foot > 190f || room > 205f) 2 else 1, 1.32f, bottom = true)
        val line = say(m.line, 18f, sub.y - 3f, left - 36f, fit(m.line, left - 36f, (foot * 0.13f).coerceIn(21f, 30f), 18f, big), big, ink, 1, bottom = true)
        return Tall(line, sub, minOf((line.y - 50f) / (digit + 0.04f), w * 0.44f).coerceIn(48f, 170f), left)
    }

    /** With the hours at its foot. */
    private fun wide(o: Bitmap, c: Canvas, w: Float, h: Float, density: Float, m: Moment, hours: Hours, look: Look, pick: Int) {
        val ink = look.ink.int()
        val tall = h >= 236f
        val high = if (tall) TALL_BAR else LOW_BAR
        val bar = RectF(EDGE, h - EDGE - high, w - EDGE, h - EDGE)
        val room = bar.top
        val tile = tall && room >= 252f
        // On a tablet it can be so wide that the next days fit beside the words.
        val aside = if (w >= 540f) minOf(w * 0.52f, 6 * 58f + 16f) else 0f
        if (aside > 0f) {
            val r = RectF(w - EDGE - aside, EDGE, w - EDGE, (if (tile) room - 71f else room) - 5f)
            tile(o, c, r, 24f, 24f, 24f, 24f, look, Block.DAYS, density)
            c.save()
            c.translate(r.left, r.top)
            days(c, r.width(), minOf(r.height(), 240f), hours, look.copy(bar = look.bar(Block.DAYS)), r.height() < 150f)
            c.restore()
        }
        val left = w - if (aside > 0f) aside + 8f else 0f
        if (!tall) {
            beside(c, left, room, m, hours, look, 2f)
        } else {
            say(name(hours, m, left - 36f, 16f), 18f, 16f, left - 36f, 16f, bold, ink).draw(c)
            if (tile) {
                val r = RectF(EDGE, room - 5f - 66f, w - EDGE, room - 5f)
                tile(o, c, r, 26f, 26f, 26f, 26f, look, Block.RAIN, density)
                say(if (m.hour.snow && m.hour.wet) "Snow" else "Rain", r.left + 18f, r.top + 13f, 120f, 13f, mid, ink).draw(c)
                val t = say(m.rain, r.left + 18f, r.top + 29f, w * 0.55f, 16f, bold, ink)
                t.draw(c)
                bars(c, m.bars, RectF(maxOf(r.left + 18f + t.wide + 14f, r.right - 18f - 162f), r.top + 14f, r.right - 18f, r.bottom - 14f), look.bar(Block.RAIN).int())
            }
            val t = tallWords(w, h, m, look)
            degrees(c, m.temp, 15f, 42f + ((t.line.y - 50f - t.size * digit) / 2 - 2f).coerceIn(0f, 16f), t.size, ink)
            t.line.draw(c)
            t.sub.draw(c)
        }
        hours(o, c, bar, density, hours, look, pick, false)
    }

    /** The glass bar with the hours on it, and the cookie on the one that's up. */
    private fun hours(o: Bitmap, c: Canvas, r: RectF, density: Float, hours: Hours, look: Look, pick: Int, temp: Boolean) {
        val h = r.height()
        val k = h / 86f
        // Where the whole widget is glass, nothing behind it should look like a stain.
        glass(o, c, r, h / 2, look, density, if (temp) 14f else 5f)
        val end = h / 2
        val wide = r.width() - 2 * end
        // Fewer of them where there's less room.
        val step = stops(r.width())
        val n = SPAN / step
        val at = pick.toFloat() / step
        val on = look.on.int()
        for (i in 0..n) {
            val m = hours.moments.getOrNull(i * step) ?: continue
            val d = i - at
            val far = abs(d)
            if (far < 0.75f) continue
            val push = if (far < 1) 11f * far * k else 11f * 0.5f.pow(far - 1) * k
            var x = r.left + end + wide * i / n
            x += sign(d) * push
            x = x.coerceIn(r.left + 24f, r.right - 24f)
            val s = 11f * k.coerceIn(0.85f, 1.1f)
            val g = 20f * k.coerceIn(0.85f, 1.1f)
            val t = 13.5f * k.coerceIn(0.88f, 1.1f)
            val all = s * 1.1f + 3f + g + 2f + t * 1.1f
            var y = r.centerY() - all / 2
            say(m.label, x - 30f, y, 60f, s, mid, on, center = true).draw(c)
            y += s * 1.1f + 3f
            sign(c, m.glyph, x - g / 2, y, g, on)
            y += g + 2f
            say(m.temp, x - 30f + t * 0.14f, y, 60f, t, bold, on, center = true).draw(c)
        }
        val m = hours.moments[pick.coerceIn(0, hours.moments.size - 1)]
        val d = h - 8f * k
        val cx = r.left + end + wide * pick / SPAN
        val ink = look.onBubble.int()
        bubble(o, c, cx, r.centerY(), d, look, -90f + pick / 3f * 51.43f, density)
        if (temp) {
            val s = d * 0.36f
            fill.typeface = big
            fill.textSize = s
            fill.letterSpacing = near
            val w = fill.measureText(m.temp)
            fill.letterSpacing = 0f
            // The little circle doesn't count when it's about the middle.
            degrees(c, m.temp, cx - w / 2 + s * 0.12f, r.centerY() - d * 0.02f, s, ink)
            sign(c, m.glyph, cx - d * 0.13f, r.centerY() - d * 0.34f, d * 0.27f, ink)
        } else {
            val g = d * 0.34f
            sign(c, m.glyph, cx - g / 2, r.centerY() - g * 0.92f, g, ink)
            say(m.label, cx - 34f, r.centerY() + g * 0.2f, 68f, (d * 0.17f).coerceIn(10f, 13f), bold, ink, center = true).draw(c)
        }
    }

    private fun bars(c: Canvas, all: FloatArray, r: RectF, color: Int) {
        val step = minOf(14f, r.width() / all.size)
        val w = step * 0.643f
        val left = r.right - step * all.size + (step - w)
        fill.color = color
        all.forEachIndexed { i, v ->
            val h = 7f + (r.height() - 7f) * v
            c.drawRoundRect(RectF(left + i * step, r.bottom - h, left + i * step + w, r.bottom), w / 2, w / 2, fill)
        }
    }

    // Only the hours.

    private fun strip(o: Bitmap, c: Canvas, w: Float, h: Float, density: Float, m: Moment, hours: Hours, look: Look, pick: Int) {
        val high = minOf(h, 96f, w * 0.44f)
        val top = (h - high) / 2
        // Only clear glass shows what's behind it. The sun back there would look like a stain on something this narrow.
        if (theme == Theme.GLASS) {
            c.save()
            c.translate(0f, top)
            sky(c, w, high, m.scene.copy(sun = Course.NONE))
            c.restore()
        }
        val r = RectF(0f, top, w, top + high)
        if (w >= 220f) hours(o, c, r, density, hours, look, pick, true)
        else {
            glass(o, c, r, high / 2, look, density, 14f)
            val s = high * 0.42f
            val x = high * 0.3f + degrees(c, m.temp, high * 0.3f, top + (high - s * digit) / 2, s, look.on.int()) + 8f
            val t = say(m.line, x, 0f, w - x - high * 0.3f, high * 0.19f, big, look.on.int(), 2)
            c.save()
            c.translate(0f, top + (high - t.tall) / 2)
            t.draw(c)
            c.restore()
        }
        val p = Path()
        p.fillType = Path.FillType.INVERSE_EVEN_ODD
        p.addRoundRect(r, high / 2, high / 2, Path.Direction.CW)
        c.drawPath(p, cut)
    }

    // The cookie.

    private fun cookie(c: Canvas, w: Float, h: Float, m: Moment, look: Look) {
        val d = minOf(w, h)
        val shape = if (theme == Theme.SEA) ComposePath().also { p -> sea(Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)), d, d) { with(Sea) { piece(size, Color.White, Color.White, Tumble.Pebble, p, seed = 2f, shade = 0f) } } }.asAndroidPath() else cookie(Size(d, d), -90f).asAndroidPath()
        c.save()
        c.translate((w - d) / 2, (h - d) / 2)
        sky(c, d, d, m.scene)
        val ink = look.ink.int()
        val words = d >= 128f
        val s = d * if (words) 0.38f else 0.40f
        fill.typeface = big
        fill.textSize = s
        fill.letterSpacing = near
        val wide = fill.measureText(m.temp)
        fill.letterSpacing = 0f
        val g = d * if (words) 0.17f else 0.23f
        val top = if (words) d * 0.36f else d * 0.465f
        sign(c, m.glyph, d / 2 - g / 2, top - g - d * (if (words) 0.035f else 0.02f), g, ink)
        degrees(c, m.temp, d / 2 - wide / 2 + s * 0.12f, top, s, ink)
        if (words) say(m.line, d * 0.16f, top + s * digit + d * 0.045f, d * 0.68f, (d * 0.088f).coerceIn(12f, 19f), bold, ink, 2, center = true).draw(c)
        shape.fillType = Path.FillType.INVERSE_WINDING
        c.drawPath(shape, cut)
        c.restore()
        // What's left beside it stays empty.
        if (w > d + 0.5f) {
            c.drawRect(0f, 0f, (w - d) / 2, h, cut)
            c.drawRect((w + d) / 2, 0f, w, h, cut)
        }
        if (h > d + 0.5f) {
            c.drawRect(0f, 0f, w, (h - d) / 2, cut)
            c.drawRect(0f, (h + d) / 2, w, h, cut)
        }
    }

    // The days.

    private fun days(c: Canvas, w: Float, h: Float, hours: Hours, look: Look, low: Boolean = h < 124f, o: Bitmap? = null, density: Float = 1f) {
        val ink = look.ink.int()
        val all = hours.report.days
        val u = hours.units
        if (h >= 250f) {
            // As a list, the way it is in the app.
            val n = ((h - 48f) / 42f).toInt().coerceIn(3, all.size)
            say(where(hours, w - 36f, 15f), 18f, 15f, w - 36f, 15f, bold, ink).draw(c)
            val top = 42f
            val each = (h - top - EDGE - (n - 1) * 4f) / n
            val least = all.take(n).minOf { it.low }
            val most = all.take(n).maxOf { it.high }
            for (i in 0 until n) {
                val d = all[i]
                val y = top + i * (each + 4f)
                val a = if (i == 0) 24f else 9f
                val b = if (i == n - 1) 24f else 9f
                val r = RectF(EDGE, y, w - EDGE, y + each)
                if (o != null && theme == Theme.GLASS) tile(o, c, r, a, a, b, b, look, Block.DAYS, density) else box(c, r, a, a, b, b, (if (theme == Theme.ORIGINAL) look.card else look.tile).int())
                val t = y + each / 2
                say(day(d.date, i), EDGE + 16f, t - 10f, 60f, 15f, bold, ink).draw(c)
                sign(c, d.glyph, EDGE + 66f, t - 11f, 22f, ink)
                say(u.degrees(d.low), w * 0.42f - 40f, t - 10f, 40f, 15f, bold, (ink and 0xFFFFFF) or (0xC8 shl 24), center = true).draw(c)
                val x0 = w * 0.42f + 6f
                val x1 = w - EDGE - 52f
                range(c, x0, t - 4f, x1, t + 4f, (d.low - least) / (most - least).coerceAtLeast(1f), (d.high - least) / (most - least).coerceAtLeast(1f), look)
                say(u.degrees(d.high), w - EDGE - 48f, t - 10f, 40f, 15f, bold, ink, center = true).draw(c)
            }
            return
        }
        val n = ((w - 16f) / 58f).toInt().coerceIn(2, minOf(8, all.size))
        val each = (w - 16f) / n
        val least = all.take(n).minOf { it.low }
        val most = all.take(n).maxOf { it.high }
        for (i in 0 until n) {
            val d = all[i]
            val x = 8f + each * i + each / 2
            var y = if (low) (h - 74f) / 2 else 15f
            say(day(d.date, i), x - each / 2, y, each, 13f, bold, ink, center = true).draw(c)
            y += 20f
            sign(c, d.glyph, x - 13f, y, 26f, ink)
            y += 32f
            if (low) {
                say(u.degrees(d.high), x - each / 2 + 2f, y, each, 16f, bold, ink, center = true).draw(c)
                continue
            }
            // How warm it gets stands on top of its bar, and how cold hangs under it, so a glance tells where it's going.
            val a = y + 18f
            val b = h - 14f - 18f
            fun at(t: Float) = b - (t - least) / (most - least).coerceAtLeast(3f) * (b - a - 8f)
            val y0 = at(d.high) - 8f
            val y1 = at(d.low)
            fill.color = look.bar.int()
            c.drawRoundRect(RectF(x - 4f, y0, x + 4f, maxOf(y1, y0 + 8f)), 4f, 4f, fill)
            say(u.degrees(d.high), x - each / 2 + 2f, y0 - 19f, each, 15f, bold, ink, center = true).draw(c)
            say(u.degrees(d.low), x - each / 2 + 2f, maxOf(y1, y0 + 8f) + 1f, each, 14f, bold, (ink and 0xFFFFFF) or (0xC8 shl 24), center = true).draw(c)
        }
    }

    private fun range(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, a: Float, b: Float, look: Look) {
        val r = (y1 - y0) / 2
        fill.color = look.ink.copy(alpha = 0.14f).int()
        c.drawRoundRect(RectF(x0, y0, x1, y1), r, r, fill)
        fill.color = look.bar.int()
        val w = x1 - x0 - 2 * r
        c.drawRoundRect(RectF(x0 + a * w, y0, x0 + b * w + 2 * r, y1), r, r, fill)
    }

    private fun day(date: java.time.LocalDate, i: Int) = if (i == 0) "Today" else date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)

    companion object {
        /** How many hours are between two stops in a bar this wide. */
        fun stops(wide: Float) = if (wide >= 520f) 2 else if (wide >= 296f) 3 else if (wide >= 200f) 6 else 9
    }
}
