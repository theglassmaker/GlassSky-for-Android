package com.glasssky.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlin.math.roundToInt
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.glasssky.app.R
import com.glasssky.app.data.Theme
import com.glasssky.app.sky.Sky

/** The colors of a sky: of what's written on the window, and of the flat pages that open over it. */
data class Look(
    /** What's there before the picture is. */
    val ground: Color,
    val ink: Color,
    /** The tiles on the window. */
    val tile: Color,
    val bar: Color,
    /** What says which hour it is, and what's written on it. */
    val bubble: Color,
    val onBubble: Color,
    /** What's mixed into the glass, and what's written on that. */
    val tint: Color,
    val on: Color,
    // The pages.
    val page: Color,
    val card: Color,
    val step: Color,
    /** The one strong color on a page. */
    val hot: Color,
    val onHot: Color,
    val pane: Color,
    val sea: Color,
    val land: Color,
    val rain1: Color,
    val rain2: Color,
    val rain3: Color,
    val tag: Color,
    /** Whether the page is a light one: dark signs in the phone's own bars. */
    val light: Boolean,
    val theme: Theme = Theme.GLASS,
    /** 0 by day, 1 at night, and something in between on the way there. */
    val dark: Float = if (light) 0f else 1f,
    /** How the [bubble] looks where light leaves it, if it's a piece of sea glass. */
    val edge: Color = bubble,
    /** What's mixed into a page: in Material Glass that's a big piece of glass, and in the others it's only [page]. */
    val sheet: Color = page,
    /** How much of a color of its own every tile has in Original: 1, or 0 if somebody wants them all the same. */
    val many: Float = 1f
)

private fun c(argb: Long) = Color(argb)

/** What a tile is about. */
enum class Block { DAYS, RAIN, WIND, AIR, FEELS, DAMP, SUN, UV, CLOUDS, PRESSURE, SIGHT, MOON, PAST, POLLEN, SNOW }

// In Original every tile has a color of its own: by day, and by night.
private val ByDay = longArrayOf(0xFFFFFFFF, 0xFFB9D4F8, 0xFFBDE8D9, 0xFFEBDFBC, 0xFFFBCBB8, 0xFFB4E4F1, 0xFFFCE28F, 0xFFFFD2A1, 0xFFDCE0EA, 0xFFD5CEF7, 0xFFCDE5BC, 0xFFCDD1F6, 0xFFF6C9D9, 0xFFDDEBA9, 0xFFE4F1FD).map { c(it) }
private val ByNight = longArrayOf(0xFF23233A, 0xFF21497F, 0xFF1D574C, 0xFF5C4F36, 0xFF7C3540, 0xFF1D5366, 0xFF7E5A0E, 0xFF8C4418, 0xFF3D4356, 0xFF453985, 0xFF375A2D, 0xFF353B7C, 0xFF6B2F4A, 0xFF4B5820, 0xFF33506F).map { c(it) }

/** The color of a tile. The other two themes have one for all of them, and so does this one if that's what somebody wants. */
fun Look.tile(b: Block): Color = if (theme == Theme.ORIGINAL && many > 0f) lerp(tile, lerp(ByDay[b.ordinal], ByNight[b.ordinal], dark), many) else tile

/** What's strong on it. */
fun Look.bar(b: Block): Color {
    if (theme != Theme.ORIGINAL || b == Block.DAYS || many <= 0f) return bar
    fun at(q: Color, s: Float, l: Float): Color {
        val h = FloatArray(3)
        androidx.core.graphics.ColorUtils.colorToHSL(android.graphics.Color.argb(255, (q.red * 255).toInt(), (q.green * 255).toInt(), (q.blue * 255).toInt()), h)
        return Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h[0], if (h[1] < 0.2f) h[1] else s, l)))
    }
    return lerp(bar, lerp(at(ByDay[b.ordinal], 0.62f, 0.37f), at(ByNight[b.ordinal], 0.82f, 0.80f), dark), many)
}

/** The colors of a sky in a theme. */
fun lookOf(sky: Sky, theme: Theme = Theme.GLASS): Look = when (theme) { Theme.GLASS -> glass(sky); Theme.ORIGINAL -> original(sky); Theme.SEA -> sea(sky) }

/**
 * Colored glass. Everything on the window is a clear piece in the sky's own
 * color, a light one by day and a deep one at night, and one strong piece
 * among them says which hour it is. Half of what's seen is what's behind it.
 */
private fun glass(sky: Sky): Look {
    val g = base(sky)
    val day = g.light
    // The tiles, the glass that floats, the strong piece, what's written on that, and what's mixed into a page.
    val (tile, tint, strong, on, sheet) = when (sky) {
        Sky.RAIN -> listOf(0xFF24598E, 0xFF3C76B0, 0xFFB9D8FF, 0xFF0B2C4B, 0xFF16497C)
        Sky.STORM -> listOf(0xFF584C89, 0xFF7163AC, 0xFFFFD45C, 0xFF33240A, 0xFF362A80)
        Sky.NIGHT -> listOf(0xFF4F4A8C, 0xFF6A63AE, 0xFFD3CAFF, 0xFF262050, 0xFF2D2878)
        Sky.GLOW -> listOf(0xFF7A4078, 0xFFA05E92, 0xFFFFC0B0, 0xFF4A1530, 0xFF5E2A72)
        Sky.CLEAR -> listOf(0xFFF3F9FF, 0xFFD6EBFF, 0xFF1F6FC2, 0xFFFFFFFF, 0xFFCBE7FF)
        Sky.CLOUDY -> listOf(0xFFF3F6FB, 0xFFDDE7F4, 0xFF35588C, 0xFFFFFFFF, 0xFFD6E1EF)
        Sky.SNOW -> listOf(0xFFF6FAFF, 0xFFDAEAFB, 0xFF2A6DB8, 0xFFFFFFFF, 0xFFD6EAFF)
        Sky.DAWN -> listOf(0xFFFFF4F0, 0xFFFFE2DA, 0xFFC4472D, 0xFFFFFFFF, 0xFFFFE0D3)
        Sky.DUSK -> listOf(0xFFFFF3E9, 0xFFFFE1CB, 0xFFB83B25, 0xFFFFFFFF, 0xFFFFD8B8)
        Sky.DUST -> listOf(0xFFFFF9EC, 0xFFF5E8CB, 0xFF85560F, 0xFFFFFFFF, 0xFFF3E5C6)
    }.map { c(it) }
    // What's a little lighter than the page it's on.
    val over = c(when (sky) { Sky.RAIN -> 0xFF8CC0FF; Sky.STORM -> 0xFFB0A2FF; Sky.NIGHT -> 0xFFA79EFF; Sky.GLOW -> 0xFFFFA9D6; else -> 0xFFFFFFFF })
    return g.copy(
        tile = tile.copy(alpha = if (day) 0.40f else 0.46f), tint = tint.copy(alpha = 0.50f), on = g.ink, bubble = strong, onBubble = on, hot = strong, onHot = on,
        bar = if (day) strong else lerp(strong, Color.White, 0.10f), sheet = sheet.copy(alpha = if (day) 0.52f else 0.60f), page = sheet,
        card = over.copy(alpha = if (day) 0.40f else 0.18f), step = over.copy(alpha = if (day) 0.70f else 0.34f), pane = tile.copy(alpha = if (day) 0.46f else 0.52f), tag = (if (day) Color.White else sheet).copy(alpha = 0.82f)
    )
}

/** Nothing shows through anything here: a bar in one deep color, neutral pages, and tiles in all of them. */
private fun original(sky: Sky): Look {
    val g = base(sky)
    val dark = !g.light
    val (deep, soft, hot) = when (sky) {
        Sky.CLEAR -> Triple(c(0xFF123A66), c(0xFFFFD84D), c(0xFF1C66B8))
        Sky.CLOUDY -> Triple(c(0xFF2B3A52), c(0xFFD5E2F3), c(0xFF3F6296))
        Sky.RAIN -> Triple(c(0xFF0C1F36), c(0xFF9FD0FF), c(0xFFA9D3FF))
        Sky.STORM -> Triple(c(0xFF17133A), c(0xFFFFD45C), c(0xFFFFD45C))
        Sky.SNOW -> Triple(c(0xFF1F436B), c(0xFFFFFFFF), c(0xFF2A6DB8))
        Sky.NIGHT -> Triple(c(0xFF15122F), c(0xFFFFE08A), c(0xFFD2C5FF))
        Sky.DAWN -> Triple(c(0xFF3B2A5C), c(0xFFFFC9A6), c(0xFFC4472D))
        Sky.DUSK -> Triple(c(0xFF4B1B2B), c(0xFFFFB67A), c(0xFFB83B25))
        Sky.GLOW -> Triple(c(0xFF371744), c(0xFFFFA594), c(0xFFFFB3A3))
        Sky.DUST -> Triple(c(0xFF46320F), c(0xFFF2CF7A), c(0xFF85560F))
    }
    val page = if (dark) c(0xFF17171B) else c(0xFFFAFAFA)
    return g.copy(
        tile = if (dark) c(0xFF23233A) else Color.White, bubble = soft, onBubble = if (dark) c(0xFF17171B) else deep, tint = deep, on = Color.White,
        page = page, card = if (dark) c(0xFF26262D) else c(0xFFEDEDF1), step = if (dark) c(0xFF3A3A45) else c(0xFFDADAE2), hot = hot, onHot = if (dark) c(0xFF17171B) else Color.White,
        pane = if (dark) c(0xFF26262D) else Color.White, tag = if (dark) c(0xFF17171B) else Color.White, ink = if (dark) Color.White else g.ink, edge = soft, sheet = page, theme = Theme.ORIGINAL
    )
}

/** Paper and tide, and one glass color for each sky. */
private fun sea(sky: Sky): Look {
    val g = base(sky)
    val dark = !g.light
    // A piece of glass: its body, how it looks where the light leaves it, and what can be read on it.
    val (body, edge, ink) = when (sky) {
        Sky.CLEAR -> Triple(c(0xFFB5D0EB), c(0xFFD6E9FF), c(0xFF2F647C))
        Sky.CLOUDY -> Triple(c(0xFFC9D6DC), c(0xFFEAF3F6), c(0xFF3A5561))
        Sky.SNOW -> Triple(c(0xFFC4DBE6), c(0xFFEAF7FF), c(0xFF2E5D73))
        Sky.DAWN -> Triple(c(0xFFEECED6), c(0xFFFFF0F1), c(0xFF963F59))
        Sky.DUSK -> Triple(c(0xFFF0D2B0), c(0xFFFFF7DA), c(0xFF8A5230))
        Sky.GLOW -> Triple(c(0xFF9A5C84), c(0xFFF6B5AE), c(0xFFFFEFEC))
        Sky.DUST -> Triple(c(0xFFE2D3AF), c(0xFFFBF4DF), c(0xFF6B5026))
        Sky.RAIN -> Triple(c(0xFF4A7288), c(0xFFA6CCDF), c(0xFFE6F2F8))
        Sky.STORM -> Triple(c(0xFF66598A), c(0xFFC0B2E2), c(0xFFF0EAFA))
        Sky.NIGHT -> Triple(c(0xFF56598A), c(0xFFB2B6E4), c(0xFFECEDFA))
    }
    val paper = if (dark) c(0xFF0E1716) else c(0xFFF4F5F0)
    val words = if (dark) c(0xFFE8EEEA) else c(0xFF233C37)
    return g.copy(
        ink = words, tile = if (sky == Sky.GLOW) c(0xB3291B2C) else if (dark) c(0xB314201F) else c(0xBDFBFAF5), bar = if (dark) edge else lerp(ink, body, 0.12f), bubble = body, onBubble = ink, tint = if (dark) lerp(c(0xFF2C3836), body, if (sky == Sky.GLOW) 0.45f else 0.24f) else c(0xFFF1F1EA), on = words,
        page = paper, card = if (dark) c(0xFF16211F) else c(0xFFFCFBF7), step = if (dark) lerp(c(0xFF1C2826), body, 0.45f) else lerp(c(0xFFFCFBF7), body, 0.62f), hot = body, onHot = ink,
        pane = if (dark) c(0xE61C2826) else c(0xE6FBFAF5), tag = if (dark) c(0xE61C2826) else c(0xE6FBFAF5), sea = if (dark) c(0xFF13201F) else lerp(paper, body, 0.80f), land = if (dark) c(0xFF22302D) else c(0xFFECEADF),
        edge = edge, sheet = paper, theme = Theme.SEA
    )
}

/** What the themes have in common for a sky. */
private fun base(sky: Sky): Look = when (sky) {
    Sky.RAIN -> Look(
        c(0xFF3D5F7D), Color.White, c(0xA8142C46), c(0xFFA9D3FF), c(0xFF1C5F97), Color.White, c(0x8FC4D9F2), c(0xFF0F2C49),
        c(0xFF154F86), c(0xFF1F619F), c(0xFF2F7CC0), c(0xFFB4DCFF), c(0xFF0C3560), c(0xAD0E3A66), c(0xFF10437A), c(0xFF2068AB),
        c(0xFF58A5EC), c(0xFF9CD1FF), c(0xFFF0F8FF), c(0xBD0A2E54), false
    )
    Sky.STORM -> Look(
        c(0xFF3A3A68), Color.White, c(0xB0231F55), c(0xFFCDBDFF), c(0xFF5B4BB4), Color.White, c(0x94D3CCF6), c(0xFF241C52),
        c(0xFF3B2E8C), c(0xFF4B3DA6), c(0xFF6A59CC), c(0xFFFFD45C), c(0xFF33240A), c(0xAD281F6E), c(0xFF2E2373), c(0xFF4C3EA8),
        c(0xFF8E7BF0), c(0xFFC2B4FF), c(0xFFF2EEFF), c(0xC21F165C), false
    )
    Sky.NIGHT -> Look(
        c(0xFF0D0E2B), Color.White, c(0xB52B2360), c(0xFFCBBCFF), c(0xFF5B4AA3), Color.White, c(0x9ED0C9F2), c(0xFF271E52),
        c(0xFF33268A), c(0xFF4334A3), c(0xFF5D4CC6), c(0xFFD2C5FF), c(0xFF2A1D73), c(0xAD2A1E74), c(0xFF291D73), c(0xFF4638A8),
        c(0xFF8470EE), c(0xFFBAABFF), c(0xFFF0ECFF), c(0xC21F155C), false
    )
    Sky.DAWN -> Look(
        c(0xFFD3CDF0), c(0xFF2A2358), c(0xA6FFFFFF), c(0xFFD9603F), c(0xFFFFD3B8), c(0xFF4A1F35), c(0x9E302A68), Color.White,
        c(0xFFFFD9C7), c(0xFFFFEBE1), c(0xFFFFC3AB), c(0xFFC4472D), Color.White, c(0x9EFFF0E8), c(0xFFF7BFAE), c(0xFFFFEAE0),
        c(0xFF96AAF0), c(0xFF788CE4), c(0xFF5C6CD2), c(0xCCFFFFFF), true
    )
    Sky.DUSK -> Look(
        c(0xFFFFD1A3), c(0xFF4A1C1F), c(0x9EFFFFFF), c(0xFFC4472D), c(0xFFFFE3BC), c(0xFF4A1C1F), c(0x9E541E54), Color.White,
        c(0xFFFFC79E), c(0xFFFFDDC2), c(0xFFFFB27D), c(0xFFB83B25), Color.White, c(0x9EFFE9D6), c(0xFFF2A884), c(0xFFFFDEC4),
        c(0xFFA391E0), c(0xFF8570CE), c(0xFF6552B4), c(0xCCFFF6EC), true
    )
    Sky.GLOW -> Look(
        c(0xFF5B2F6B), Color.White, c(0xB04A2260), c(0xFFFFB8A8), c(0xFF9C4A6E), Color.White, c(0xCCFFBCAB), c(0xFF45183F),
        c(0xFF5E2A72), c(0xFF75398A), c(0xFF9954A8), c(0xFFFFAE9C), c(0xFF4A1530), c(0xAD512463), c(0xFF4C2160), c(0xFF7A3F8D),
        c(0xFFC277D8), c(0xFFE0A8EE), c(0xFFFCEBFF), c(0xC2391450), false
    )
    Sky.DUST -> Look(
        c(0xFFE0D2B8), c(0xFF3A2B14), c(0xA6FFFFFF), c(0xFF9A6716), c(0xFFF4DFB0), c(0xFF3A2B14), c(0x9E4A3819), Color.White,
        c(0xFFEBDCBA), c(0xFFF7EED9), c(0xFFDDC697), c(0xFF85560F), Color.White, c(0x9EFBF4E3), c(0xFFD6C39A), c(0xFFF3E9D0),
        c(0xFF8FA0CC), c(0xFF7284BA), c(0xFF5468A4), c(0xCCFFFAF0), true
    )
    Sky.CLEAR -> Look(
        c(0xFFA9D5F6), c(0xFF0A2D55), c(0xA8FFFFFF), c(0xFF1F6FC2), c(0xFFC3E2FF), c(0xFF0A2D55), c(0xA3103A6A), Color.White,
        c(0xFFB9E0FF), c(0xFFDBF0FF), c(0xFF96CEFB), c(0xFF1F6FC2), Color.White, c(0x9EECF7FF), c(0xFF8CCAFA), c(0xFFDEF1FF),
        c(0xFF78B8F4), c(0xFF5098E2), c(0xFF2874C8), c(0xCCFFFFFF), true
    )
    Sky.CLOUDY -> Look(
        c(0xFFD3DBE6), c(0xFF1E2D45), c(0xA8FFFFFF), c(0xFF46699A), c(0xFFE4ECF7), c(0xFF1E2D45), c(0xA32F435F), Color.White,
        c(0xFFCBD8E9), c(0xFFE4ECF6), c(0xFFABC1DD), c(0xFF35588C), Color.White, c(0x9EF0F5FB), c(0xFFA3BBD9), c(0xFFE6EEF7),
        c(0xFF7FA6DA), c(0xFF5D86C2), c(0xFF3C65A4), c(0xCCFFFFFF), true
    )
    Sky.SNOW -> Look(
        c(0xFFCFE2F6), c(0xFF12355C), c(0xB0FFFFFF), c(0xFF2F78C4), Color.White, c(0xFF12355C), c(0x99345C8C), Color.White,
        c(0xFFCDE6FF), c(0xFFE8F4FF), c(0xFFA9D2F8), c(0xFF2A6DB8), Color.White, c(0xA3F6FBFF), c(0xFFA6CFF4), c(0xFFF0F8FF),
        c(0xFF86BBF0), c(0xFF5F9CDE), c(0xFF3A7BC4), c(0xCCFFFFFF), true
    )
}

fun mix(a: Look, b: Look, t: Float): Look = if (t <= 0f) a else if (t >= 1f) b else Look(
    lerp(a.ground, b.ground, t), lerp(a.ink, b.ink, quick(a, b, t)), lerp(a.tile, b.tile, t), lerp(a.bar, b.bar, quick(a, b, t)), lerp(a.bubble, b.bubble, t), lerp(a.onBubble, b.onBubble, quick(a, b, t)),
    lerp(a.tint, b.tint, t), lerp(a.on, b.on, quick(a, b, t)), lerp(a.page, b.page, t), lerp(a.card, b.card, t), lerp(a.step, b.step, t), lerp(a.hot, b.hot, t), lerp(a.onHot, b.onHot, quick(a, b, t)),
    lerp(a.pane, b.pane, t), lerp(a.sea, b.sea, t), lerp(a.land, b.land, t), lerp(a.rain1, b.rain1, t), lerp(a.rain2, b.rain2, t), lerp(a.rain3, b.rain3, t), lerp(a.tag, b.tag, t),
    if (t < 0.5f) a.light else b.light, if (t < 0.5f) a.theme else b.theme, a.dark + (b.dark - a.dark) * t, lerp(a.edge, b.edge, t), lerp(a.sheet, b.sheet, t)
)

/** From dark letters to light ones it's a short way, because halfway nobody could read them. */
private fun quick(a: Look, b: Look, t: Float) = if (a.light == b.light) t else ((t - 0.36f) / 0.28f).coerceIn(0f, 1f)

/**
 * The colors of the hour on the bar. Between two hours with different skies
 * they're as far along as the window is, so that they never lag behind it.
 * Anything else, another day, place or theme, comes in softly.
 */
@Composable
fun rememberLook(state: SkyState): Look {
    val theme = Faces.theme
    val on by remember(state) {
        derivedStateOf {
            val h = state.hours
            if (h == null) Triple(state.sky, state.sky, 0) else {
                val p = state.along.value.coerceIn(0f, SPAN.toFloat())
                val (one, two, t) = h.outside(p)
                val a = one.sky
                val b = two.sky
                // In steps, because everything on the screen has to be looked at again for each.
                if (a == b) Triple(a, a, 0) else Triple(a, b, (t * t * (3 - 2 * t) * 14).roundToInt())
            }
        }
    }
    val (a, b, n) = on
    val to = remember(a, b, n, theme) { mix(lookOf(a, theme), lookOf(b, theme), n / 14f) }
    // Not from one hour to the next, but all at once.
    val there = state.hours != null
    val which = Triple(state.day, there, theme) to state.place?.id
    val held = remember { arrayOf<Any?>(null, null, null) }
    // It has only just been told that it's another one, and nothing of that can be seen before it's on its way there.
    val way = remember(which) {
        val was = held[0] as Pair<*, *>?
        // What was there before the weather had no colors of its own worth keeping.
        held[1] = if (was != null && (was.first as Triple<*, *, *>).second == true) held[2] else null
        held[0] = which
        Animatable(if (held[1] == null) 1f else 0f)
    }
    LaunchedEffect(way) { way.animateTo(1f, tween(420)) }
    val from = held[1] as Look?
    val now = if (from == null || way.value >= 1f) to else mix(from, to, way.value)
    held[2] = now
    // Colors of their own come and go softly as well.
    val colors by state.prefs.colors.collectAsState()
    val many by animateFloatAsState(if (colors) 1f else 0f, tween(420), label = "colors")
    return if (many == now.many) now else now.copy(many = many)
}

/** Which theme is on, for whatever is too small to be told: the type, and the shapes. */
object Faces { var theme by mutableStateOf(Theme.GLASS) }

private val Sans = FontFamily(Font(R.font.google_sans_400, FontWeight.Normal), Font(R.font.google_sans_500, FontWeight.Medium), Font(R.font.google_sans_600, FontWeight.SemiBold))
private val Bolder = FontFamily(Font(R.font.google_sans_500, FontWeight.Medium), Font(R.font.google_sans_700, FontWeight.SemiBold))
private val Fig = FontFamily(Font(R.font.figtree_medium, FontWeight.Medium), Font(R.font.figtree_semibold, FontWeight.SemiBold))
private val Round = FontFamily(Font(R.font.google_sans_round_580, FontWeight.SemiBold))
private val Square = FontFamily(Font(R.font.google_sans_display_630, FontWeight.SemiBold))
private val Serif = FontFamily(Font(R.font.newsreader_display, FontWeight.SemiBold))
private val Tight = PlatformTextStyle(includeFontPadding = false)

fun words(size: Int, line: Int, weight: FontWeight = FontWeight.Medium): TextStyle {
    val face = when (Faces.theme) { Theme.GLASS -> Sans; Theme.ORIGINAL -> Bolder; Theme.SEA -> Fig }
    return TextStyle(fontFamily = face, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, platformStyle = Tight, lineBreak = Evenly)
}

/** The big words: round at their ends, cut off square, or with serifs. Letters with serifs are smaller at the same size, so they get a little more of it. */
fun round(size: Float, line: Float, spacing: TextUnit = 0.sp): TextStyle {
    val sea = Faces.theme == Theme.SEA
    val face = when (Faces.theme) { Theme.GLASS -> Round; Theme.ORIGINAL -> Square; Theme.SEA -> Serif }
    return TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = (if (sea) size * 1.08f else size).sp, lineHeight = line.sp, letterSpacing = if (sea) (-0.02f).em else spacing, platformStyle = Tight, lineBreak = Evenly)
}

/** Letters with serifs reach higher in their line, so what's right under something else goes a little lower. */
fun androidx.compose.ui.Modifier.lower(by: Int = 4): androidx.compose.ui.Modifier = if (Faces.theme == Theme.SEA) this.then(androidx.compose.ui.Modifier.padding(top = by.dp)) else this

/** Two lines come out about as long as each other, and never with one word alone on the last. */
private val Evenly = LineBreak(LineBreak.Strategy.Balanced, LineBreak.Strictness.Default, LineBreak.WordBreak.Default)
