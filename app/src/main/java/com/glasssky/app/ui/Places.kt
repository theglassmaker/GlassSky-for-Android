package com.glasssky.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.glasssky.app.App
import com.glasssky.app.data.Alert
import com.glasssky.app.data.AppIcon
import com.glasssky.app.data.Depth
import com.glasssky.app.data.Gemini
import com.glasssky.app.data.Heat
import com.glasssky.app.data.Locate
import com.glasssky.app.data.Moment
import com.glasssky.app.data.Net
import com.glasssky.app.data.OpenMeteo
import com.glasssky.app.data.Place
import com.glasssky.app.data.Speed
import com.glasssky.app.data.Theme
import com.glasssky.app.data.Towns
import com.glasssky.app.data.Updates
import com.glasssky.app.data.Words
import com.glasssky.app.data.far
import com.glasssky.app.sky.Scene
import com.glasssky.app.sky.Sky
import com.glasssky.app.wall.Wall
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Asks Android for something, and goes on once it's been answered. */
@Composable
internal fun asking(what: String, then: (Boolean) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { then(it) }
    return { launcher.launch(what) }
}

@Composable
fun finder(state: SkyState): () -> Unit {
    val context = LocalContext.current
    // Android lets them choose between the exact spot and only the area. Either will do.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r.values.any { it }) state.here() }
    return { if (Locate.exact(context)) state.here() else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
}

/** The very first thing there is: a window with nothing in it yet. */
@Composable
fun Welcome(state: SkyState, look: Look, top: Dp, low: Dp) {
    val find = finder(state)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = top + 76.dp, start = 24.dp, end = 24.dp)) {
            Say("Where are you?", round(44f, 50f, (-0.016f).em), look.ink)
            Say("It asks nine forecasts, and checks them against the weather station nearest to you.", words(18, 26), look.ink, Modifier.padding(top = 10.dp).width(300.dp))
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = barLow(low)), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (state.lost) Say("Your phone doesn’t know where it is right now. Type a town instead.", words(16, 23), look.ink, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp))
            Choice(if (state.finding) "Looking around" else "Use my location", Glyphs.here, look, stacked(0, 2, 34.dp)) { find() }
            Choice("Find a place", Glyphs.find, look, stacked(1, 2, 34.dp)) { state.open(Page.PLACES) }
        }
    }
}

@Composable
internal fun Choice(text: String, sign: Path, look: Look, corners: Corners, on: () -> Unit) =
    Row(Modifier.fillMaxWidth().press(text, on = on).pane({ look.tile }, corners, look).height(74.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Say(text, words(20, 26, FontWeight.SemiBold), look.ink)
        Sign(sign, look.bar, 26.dp)
    }

/** Once, after the first forecast: whether they'd like to hear about rain before it's there. */
@Composable
fun AskAlerts(state: SkyState, look: Look) {
    val context = LocalContext.current
    fun yes() {
        state.prefs.setTold(true)
        App.of(context).watch()
    }
    val ask = asking(Manifest.permission.POST_NOTIFICATIONS) { if (it) yes() else state.prefs.asked = true; state.asked = true }
    Row(Modifier.fillMaxWidth().pane({ look.tile }, Corners(26.dp), look).height(60.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Say("Want to know before it rains?", words(16, 22, FontWeight.SemiBold), look.ink, Modifier.weight(1f), lines = 1)
        Box(Modifier.size(44.dp).press("Yes, tell me", 0.88f) {
            if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) ask() else { yes(); state.asked = true }
        }.cookie({ look.bar }, { -90f }), contentAlignment = Alignment.Center) { Sign(Glyphs.check, look.tile.copy(alpha = 1f), 20.dp) }
        Box(Modifier.size(44.dp).press("No, thanks", 0.88f) { state.prefs.asked = true; state.asked = true }, contentAlignment = Alignment.Center) { Sign(Glyphs.cross, look.ink, 18.dp) }
    }
}

/** What's been typed, and the places that have that name. */
class Search {
    var what by mutableStateOf("")
    var found by mutableStateOf<List<Place>?>(null)

    /** Nothing so far, but not everybody has been asked yet. */
    var looking by mutableStateOf(false)
}

/** The app knows most places by itself, so those are there with every letter. Villages come a moment later, from Open-Meteo. */
@Composable
fun rememberSearch(state: SkyState): Search {
    val context = LocalContext.current
    val s = remember { Search() }
    LaunchedEffect(s.what) {
        val q = s.what.trim()
        if (q.isEmpty()) { s.found = null; s.looking = false; return@LaunchedEffect }
        val own = withContext(Dispatchers.Default) { Towns.find(context, q, state.prefs.places.value.firstOrNull { it.here } ?: state.place) }.map { it.place() }
        // Better what was there a letter ago than nothing for a moment.
        s.looking = own.isEmpty()
        if (own.isNotEmpty() || s.found == null) s.found = own
        if (q.length < 3 && q.all { it.code < 0x250 }) { s.found = own; s.looking = false; return@LaunchedEffect }
        delay(320)
        val more = try {
            // Korean, Japanese and Chinese names are looked up in their own language.
            val language = when { q.any { it in '가'..'힣' } -> "ko"; q.any { it in 'ぁ'..'ヿ' } -> "ja"; q.any { it in '一'..'鿿' } -> "zh"; else -> "en" }
            OpenMeteo.found(Net.get(OpenMeteo.findUrl(q.substringBefore(',').trim(), language)))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        // What the app has itself stays where it is.
        s.found = (own + more.filter { m -> own.none { o -> far(o.lat, o.lon, m.lat, m.lon) < (if (Towns.plain(o.name) == Towns.plain(m.name)) 30 else 2) } }).take(maxOf(own.size, 6))
        s.looking = false
    }
    return s
}

/** Something new comes up, one after the other. */
@Composable
private fun Modifier.comes(i: Int): Modifier {
    val way = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(i * 24L); way.animateTo(1f, spring(0.78f, 460f)) }
    return this.graphicsLayer { fade(way.value); translationY = (1f - way.value) * 16.dp.toPx() }
}

/** The first things on the page with the places, painted before anybody goes there. [w] is how wide the screen is. */
@Composable
fun PlacesAhead(state: SkyState, w: Float) {
    if (state.hours == null) return
    val places by state.prefs.places.collectAsState()
    val units by state.prefs.units.collectAsState()
    val theme by state.prefs.theme.collectAsState()
    val drawn by state.prefs.drawn.collectAsState()
    val sights by state.prefs.sights.collectAsState()
    val d = fine
    LaunchedEffect(places) { delay(1200); for (p in places) state.weather.load(p) }
    val cards = places.take(4).mapNotNull { p ->
        val r = state.weather.state(p).collectAsState().value.report ?: return@mapNotNull null
        remember(r, units, theme, drawn, sights, state.time / 3600) { card(Words(r, units, state.time).moment(state.time - state.time % 3600, true).scene, theme, drawn, w - 32, CARD.value, d, sights) }
    }
    val third = (w - 50) / 3
    Ahead(cards + Theme.entries.map { themed(it, drawn, state.sampled(), third, 176f, d) } + listOf(false, true).map { kind(state.bare(), it, (w - 41) / 2, 118f, d) })
}

/** The other places' weather may be a little older than the one that's up. */
@Composable
fun Others(state: SkyState, places: List<Place>) = LaunchedEffect(places) { for (p in places) if (p.id != state.place?.id) { state.weather.load(p); state.weather.refresh(p, 3600) } }

/** Where a name is typed. [field] is what makes it the one that's being typed into. */
@Composable
fun Finder(search: Search, look: Look, modifier: Modifier = Modifier, field: Modifier = Modifier, done: (() -> Unit)? = null) = Row(modifier.fillMaxWidth().fill({ look.card }, Corners(28.dp)).height(56.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
    Sign(Glyphs.find, look.ink, 22.dp)
    Box(Modifier.weight(1f).padding(start = 12.dp)) {
        val style = words(18, 24)
        if (search.what.isEmpty()) Say("Find a place", style, look.ink.copy(alpha = 0.6f))
        BasicTextField(search.what, { search.what = it }, field.fillMaxWidth(), textStyle = style.copy(color = look.ink), singleLine = true, cursorBrush = SolidColor(look.hot), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Search), keyboardActions = KeyboardActions { if (done != null) done() else defaultKeyboardAction(ImeAction.Done) })
    }
    val some by animateFloatAsState(if (search.what.isNotEmpty()) 1f else 0f, spring(0.62f, 420f), label = "clear")
    if (some > 0.01f) Box(Modifier.size(40.dp).graphicsLayer { scaleX = some; scaleY = some; rotationZ = (1f - some) * 90f; alpha = some.coerceIn(0f, 1f) }.press("Clear", 0.85f) { search.what = "" }, contentAlignment = Alignment.Center) { Sign(Glyphs.cross, look.ink, 18.dp) }
}

/** A place that was found. */
@Composable
fun Found(p: Place, i: Int, n: Int, look: Look, modifier: Modifier = Modifier, on: () -> Unit) =
    Column(modifier.fillMaxWidth().comes(i).press("${p.full}, ${p.region}", feel = Feel.OPEN, on = on).fill({ look.card }, stacked(i, n)).heightIn(min = 62.dp).padding(horizontal = 20.dp, vertical = 9.dp), verticalArrangement = Arrangement.Center) {
        Say(p.full, words(18, 24, FontWeight.SemiBold), look.ink, lines = 1)
        if (p.region.isNotEmpty()) Say(p.region, words(14, 18), look.ink, lines = 1)
    }

/** When there's nothing to list. */
@Composable
fun Nothing(search: Search, look: Look, modifier: Modifier = Modifier) = Say(if (search.looking) "Looking further away" else "Nothing by that name. Try the next bigger town.", words(16, 23), look.ink, modifier)

@Composable
fun PlacesPage(state: SkyState, look: Look, top: Dp, low: Dp) {
    val search = rememberSearch(state)
    var edit by remember { mutableStateOf(false) }
    val places by state.prefs.places.collectAsState()
    val find = finder(state)
    val focus = LocalFocusManager.current
    val searched = remember { booleanArrayOf(false) }
    // The last one can't be taken out, so there's nothing left to edit.
    LaunchedEffect(places.size) { if (places.size < 2) edit = false }
    Others(state, places)

    val far = rememberScrollState()
    Column(Modifier.fillMaxSize().goes().under(far, look, top).imePadding().verticalScroll(far).padding(top = top)) {
        Row(Modifier.height(56.dp).padding(start = 24.dp, end = 90.dp), verticalAlignment = Alignment.CenterVertically) { Say("Your places", words(20, 24, FontWeight.SemiBold), look.ink) }
        Finder(search, look, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
        if (search.found == null) News(look, Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp))
        val list = search.found
        if (list != null) {
            searched[0] = true
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                list.forEachIndexed { i, p -> key(p.id) { Found(p, i, list.size, look) { focus.clearFocus(); state.add(p) } } }
                if (list.isEmpty()) Nothing(search, look, Modifier.padding(horizontal = 8.dp))
            }
        } else {
            // Back from a search it comes up again. With the page it's just there.
            Column(if (searched[0]) Modifier.comes(0) else Modifier) {
                Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) { PlaceList(places) { p, i, n -> PlaceCard(state, p, i, n, edit, look) } }
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (places.none { it.here }) Pill(if (state.finding) "Looking around" else "Where I am", look) { find() }
                    if (places.size > 1) Pill(if (edit) "Done" else "Edit", look) { edit = !edit }
                }
                if (state.place != null) Choices(state, look)
            }
        }
        Spacer(Modifier.height(low + 40.dp))
    }
}

/** A small button. When it says something else it gets as wide as that needs. */
@Composable
fun Pill(text: String, look: Look, on: () -> Unit) = Box(
    Modifier.press(text, on = on).fill({ look.step }, Corners(21.dp)).height(42.dp).animateContentSize(spring(0.75f, 420f)).padding(horizontal = 18.dp), contentAlignment = Alignment.Center
) { Tell(text, words(16, 22, FontWeight.SemiBold), look.ink, lines = 1) }

/** How tall a place is in the list. */
val CARD = 124.dp

/** How much room the cross takes next to a place that can be taken out. */
private val CROSS = 56.dp

/**
 * A place, as a small window of its own: how warm it is there on the left, like
 * on the big one, and on the right what stands there. To [edit] the list, all
 * of them move over a little, one after the other, and a cross rolls in.
 */
@Composable
fun PlaceCard(state: SkyState, p: Place, i: Int, n: Int, edit: Boolean, look: Look, tall: Dp = CARD, modifier: Modifier = Modifier, dim: () -> Float = { 0f }) {
    val report = state.weather.state(p).collectAsState().value.report
    val units by state.prefs.units.collectAsState()
    val last = remember { arrayOfNulls<Moment>(1) }
    // Once it's taken out nothing's known about it any more, and it's still there for a moment.
    val moment = remember(report, units) { report?.let { Words(it, units, state.time).moment(state.time - state.time % 3600, true) } ?: last[0] }.also { last[0] = it }
    val sky = moment?.scene?.sky ?: Sky.CLEAR
    val theme by state.prefs.theme.collectAsState()
    val drawn by state.prefs.drawn.collectAsState()
    val sights by state.prefs.sights.collectAsState()
    val own = lookOf(sky, theme)
    val on = p.id == state.place?.id
    val path = remember { Path() }
    val c = stacked(i, n, 30.dp)
    // When the one next to it goes, it's the one at the end, and gets as round as that.
    val round = spring<Dp>(0.8f, 380f)
    val a by animateDpAsState(c.topLeft, round, label = "corner")
    val b by animateDpAsState(c.bottomLeft, round, label = "corner")
    val can = edit && n > 1
    val over = remember { Animatable(if (can) 1f else 0f) }
    LaunchedEffect(can) { delay(i * 32L); over.animateTo(if (can) 1f else 0f, spring(if (can) 0.68f else 0.9f, 340f)) }
    Box(modifier.fillMaxWidth().height(tall)) {
        Box(Modifier.matchParentSize().press("${p.full}, ${moment?.temp.orEmpty()}, ${moment?.line.orEmpty()}", feel = Feel.OPEN) { if (!edit) state.choose(p) }.drawWithContent {
            val wide = size.width - CROSS.toPx() * over.value
            clipPath(path.box(Size(wide, size.height), a.toPx(), a.toPx(), b.toPx(), b.toPx())) {
                drawRect(own.ground)
                this@drawWithContent.drawContent()
                dim().let { if (it > 0f) drawRect(look.page, alpha = it) }
            }
        }) {
            // What's outside goes along with the edge, so that what stands there isn't cut off.
            BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { translationX = -CROSS.toPx() * over.value }) {
                Painted(card(moment?.scene ?: Scene(sky), theme, drawn, maxWidth.value, maxHeight.value, fine, sights), scale = ContentScale.Crop)
            }
            // Whatever goes by behind the words, they can be read.
            Column(Modifier.fillMaxSize().drawBehind { drawRect(Brush.horizontalGradient(0f to own.ground.copy(alpha = 0.40f), 0.34f to own.ground.copy(alpha = 0.26f), 0.66f to own.ground.copy(alpha = 0f))) }.padding(start = 20.dp, end = 20.dp), verticalArrangement = Arrangement.Center) {
                val size = if (tall < CARD) 40f else 48f
                Say(moment?.temp.orEmpty(), round(size, size * 1.06f, (-0.03f).em), own.ink)
                Row(Modifier.fillMaxWidth(0.74f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Say(p.full, words(18, 24, FontWeight.SemiBold), own.ink, Modifier.weight(1f, false), lines = 1)
                    if (p.here) Sign(Glyphs.here, own.ink, 14.dp)
                    if (on) Box(Modifier.size(13.dp).cookie({ own.bar }, { -90f }))
                }
                Say(moment?.line ?: p.region, words(14, 18), own.ink, Modifier.fillMaxWidth(0.62f), lines = 1)
            }
        }
        val there by remember { derivedStateOf { over.value > 0.01f } }
        if (there) Box(Modifier.align(Alignment.CenterEnd).size(46.dp).graphicsLayer {
            // It rolls in from the edge of the screen, and out again.
            val v = over.value
            scaleX = v.coerceAtLeast(0f)
            scaleY = scaleX
            rotationZ = (1f - v) * 154f
            translationX = (1f - v) * 30.dp.toPx()
            fade(v * 2f)
        }.press("Remove ${p.name}", 0.88f, Feel.SHUT) { if (can) state.remove(p) }.cookie({ look.hot }, { -90f }), contentAlignment = Alignment.Center) { Sign(Glyphs.cross, look.onHot, 20.dp) }
    }
}

/** What's in the list now, and whoever's still on the way out of it. */
private class Shown(var all: List<Place>)

/**
 * A list of places. One that's taken out gets small, and the ones below it
 * come up to where it was. [each] gets the place, how many there are above it,
 * and how many in all.
 */
@Composable
fun PlaceList(places: List<Place>, gap: Dp = 5.dp, each: @Composable (Place, Int, Int) -> Unit) {
    val row = remember { Shown(places) }
    var left by remember { mutableIntStateOf(0) }
    val all = remember(places, left) {
        val old = row.all
        val out = places.toMutableList()
        // Whoever has gone stays behind the one that was before it, until it's closed.
        old.forEachIndexed { i, p -> if (out.none { it.id == p.id }) { val at = (i - 1 downTo 0).firstNotNullOfOrNull { k -> out.indexOfFirst { it.id == old[k].id }.takeIf { it >= 0 } }; out.add((at ?: -1) + 1, p) } }
        out.toList().also { row.all = it }
    }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(Unit) { first[0] = false }
    Column {
        for (p in all) key(p.id) {
            val at = places.indexOfFirst { it.id == p.id }
            val stays = at >= 0
            val way = remember { Animatable(if (first[0]) 1f else 0f) }
            LaunchedEffect(stays) {
                way.animateTo(if (stays) 1f else 0f, spring(if (stays) 0.8f else 1f, 260f))
                if (!stays) { row.all = row.all.filter { it.id != p.id }; left++ }
            }
            val held = remember { intArrayOf(at.coerceAtLeast(0), places.size) }
            if (stays) { held[0] = at; held[1] = places.size }
            Box(Modifier.layout { it, limits ->
                val m = it.measure(limits)
                val v = way.value.coerceIn(0f, 1f)
                layout(m.width, ((m.height + gap.toPx()) * soft(0f, 0.86f, v)).roundToInt()) {
                    m.placeWithLayer(0, 0) {
                        fade(soft(0.30f, 0.95f, v))
                        val k = 0.86f + 0.14f * soft(0.1f, 1f, v)
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(0.5f, 0.35f)
                    }
                }
            }) { each(p, held[0], held[1]) }
        }
    }
}

// Settings. There aren't many, so they live under the places.

@Composable
fun Title(text: String, look: Look, top: Dp = 36.dp) = Say(text, words(20, 24, FontWeight.SemiBold), look.ink, Modifier.padding(start = 24.dp, top = top, bottom = 12.dp))

@Composable
fun Group(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(5.dp), content = content)

@Composable
fun Choices(state: SkyState, look: Look, top: Dp = 36.dp) {
    val context = LocalContext.current
    val app = App.of(context)
    val told by state.prefs.told.collectAsState()
    val alerts by state.prefs.alerts.collectAsState()
    val units by state.prefs.units.collectAsState()
    val icon by state.prefs.icon.collectAsState()
    val gemini by state.prefs.gemini.collectAsState()
    val can by Gemini.state.collectAsState()
    var refused by remember { mutableStateOf(false) }

    Title("Theme", look, top)
    Looks(state, look)
    Cards(state, look)
    Title("Weather", look)
    Kinds(state, look)
    Spacer(Modifier.height(10.dp))
    Group {
        val sights by state.prefs.sights.collectAsState()
        Switch("Landmarks", "Outside the window in ${com.glasssky.app.sky.Everywhere.size} cities. Tap one to hear about it", sights, Corners(28.dp), look) { state.prefs.setSights(it) }
    }

    LockScreen(state, look)

    Title("Alerts", look)
    Group {
        fun on() {
            refused = false
            state.prefs.setTold(true)
            app.watch()
        }
        val ask = asking(Manifest.permission.POST_NOTIFICATIONS) { if (it) on() else refused = true }
        // Android 16 has a place for what's going on right now. Not every phone lets an app in there that isn't from its store.
        val live by state.prefs.live.collectAsState()
        val has = Build.VERSION.SDK_INT >= 36 && !state.tv
        val may = has && rememberAllowed { com.glasssky.app.alerts.Live.allowed(context) }
        val n = if (told) Alert.entries.size + 1 + (if (has) 1 else 0) else 1
        Switch("Tell me about the weather", if (refused) "Android keeps them back. Allow notifications for GlassSky first." else "For ${state.place?.name}, before it’s there", told, stacked(0, n), look) { v ->
            if (!v) { state.prefs.setTold(false); app.watch() }
            else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                if (refused) runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) } else ask()
            } else on()
        }
        if (told && has) Switch(if (oppo) "Rain in the capsule" else "Rain as it happens", if (live && !may) "Android keeps this back. Tap to allow live updates for GlassSky" else if (oppo) "Up at the camera, and in Live Space on the lock screen" else "At the top of the screen, and on the lock screen", live && may, stacked(1, n), look) { on ->
            if (on && !may) { state.prefs.setLive(true); com.glasssky.app.alerts.Live.settings(context) } else state.prefs.setLive(on)
            app.watch()
        }
        if (told) Alert.entries.forEachIndexed { i, a -> Switch(a.title, a.about, a in alerts, stacked(i + n - Alert.entries.size, n), look) { state.prefs.set(a, it) } }
    }

    Title("Units", look)
    Group {
        Pick(listOf("°C", "°F"), if (units.heat == Heat.C) 0 else 1, stacked(0, 3), look) { state.prefs.set(Heat.entries[it]) }
        Pick(Speed.entries.map { it.sign }, units.speed.ordinal, stacked(1, 3), look) { state.prefs.set(Speed.entries[it]) }
        Pick(listOf("mm", "inches"), units.depth.ordinal, stacked(2, 3), look) { state.prefs.set(Depth.entries[it]) }
    }

    Title("App icon", look)
    Group {
        val flat by state.prefs.flat.collectAsState()
        val kept by state.prefs.kept.collectAsState()
        Pick(listOf("Glass", "Flat"), if (flat) 1 else 0, stacked(0, 3), look) { state.prefs.setFlat(it == 1); app.picked = true }
        Switch("Goes with the weather", if (com.glasssky.app.data.Prefs.dropsIcons) "On Xiaomi phones an icon that changes can drop off the home screen" else "It changes after you’ve left the app", icon, stacked(1, 3), look) { state.prefs.setIcon(it); app.picked = true; app.watch() }
        // Any of them can stay for good, too.
        Column(Modifier.fillMaxWidth().fill({ look.card }, stacked(2, 3)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (row in AppIcon.entries.chunked(6)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (one in row) {
                    val path = remember { Path() }
                    val mine = !icon && one == (kept ?: AppIcon.PARTLY)
                    val way by animateFloatAsState(if (mine) 1f else 0f, spring(0.6f, 420f), label = "icon")
                    Box(Modifier.size(54.dp).press("Keep this icon", 0.9f) { state.prefs.keep(one); app.picked = true; app.watch() }.drawBehind { drawRoundRect(look.hot, cornerRadius = CornerRadius(17.dp.toPx()), alpha = way.coerceIn(0f, 1f)) }, contentAlignment = Alignment.Center) {
                        Image(painterResource(one.small(flat)), null, Modifier.size(46.dp).drawWithContent { clipPath(path.box(size, 13.dp.toPx(), 13.dp.toPx(), 13.dp.toPx(), 13.dp.toPx())) { this@drawWithContent.drawContent() } })
                    }
                }
            }
        }
    }

    Title("Summary", look)
    Group {
        Switch(
            "Written by Gemini", when {
                !gemini -> "The app puts it together itself"
                can == Gemini.State.READY -> "On this phone. Nothing is sent anywhere"
                can == Gemini.State.LOADING -> "Android is getting it ready. That can take a while"
                can == Gemini.State.NONE -> "This phone doesn’t have it, so the app puts it together itself"
                else -> "On your phone, if it has it"
            }, gemini, Corners(28.dp), look
        ) { state.prefs.setGemini(it); state.again() }
    }

    Title("Where it comes from", look)
    Group {
        Text2("Forecasts", "From the weather services of ${state.state.report?.said?.models?.map { it.who.substringBefore(',') }?.distinct()?.joinToString(", ") ?: "nine countries"}, passed on by Open-Meteo.com (CC BY 4.0).", stacked(0, 4), look)
        Text2("Right now", "Airport weather stations, from the US National Weather Service. Older readings come from Iowa State University.", stacked(1, 4), look)
        Text2("Air", "The Copernicus Atmosphere Monitoring Service of the European Union.", stacked(2, 4), look)
        Text2("Maps, type and glass", MADE, stacked(3, 4), look)
    }
    Title("Updates", look)
    Group {
        Version(look, stacked(0, 2))
        Again(state, look, stacked(1, 2))
    }
    Say("By The Glass Maker. No\u00A0account, no\u00A0ads, and nobody’s watching.", words(15, 22), look.ink, Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp))
}

/** Which GlassSky this is, and whether there's a newer one. A tap asks GitHub. */
@Composable
fun Version(look: Look, corners: Corners, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val s by Updates.state.collectAsState()
    val here = remember { Updates.current(context) }
    Row(modifier.fillMaxWidth().press("GlassSky $here. Look for updates", 0.985f) { Updates.look(context, true) }.fill({ look.card }, corners).heightIn(min = 68.dp).padding(start = 20.dp, end = 16.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Say("GlassSky $here", words(17, 24, FontWeight.SemiBold), look.ink)
            Tell(when (val x = s) {
                Updates.State.Looking -> "Asking GitHub"
                Updates.State.Latest -> "That’s the latest one"
                is Updates.State.Failed -> x.why
                Updates.State.Idle -> "New ones come from GitHub, right in here"
                else -> "${Updates.release(x)?.version} is here. It’s at the top of this page"
            }, words(14, 19), look.ink)
        }
        val turn by animateFloatAsState(if (s == Updates.State.Looking) 360f else 0f, if (s == Updates.State.Looking) infiniteRepeatable(tween(1100, easing = LinearEasing)) else snap(), label = "looking")
        Box(Modifier.size(40.dp).cookie({ look.step }, { -90f + turn }), contentAlignment = Alignment.Center) { Sign(if (s == Updates.State.Latest) Glyphs.check else Glyphs.find, look.ink, 18.dp) }
    }
}

/** Shows somebody in once more. */
@Composable
fun Again(state: SkyState, look: Look, corners: Corners, modifier: Modifier = Modifier) =
    Row(modifier.fillMaxWidth().press("See the welcome again", 0.985f) { state.greet() }.fill({ look.card }, corners).heightIn(min = 68.dp).padding(start = 20.dp, end = 16.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Say("The welcome", words(17, 24, FontWeight.SemiBold), look.ink)
            Say("See it again, from the first drop on", words(14, 19), look.ink)
        }
        Box(Modifier.size(40.dp).cookie({ look.step }, { -90f }), contentAlignment = Alignment.Center) { Sign(Glyphs.of(com.glasssky.app.data.Glyph.PARTLY), look.ink, 22.dp) }
    }

/** A newer GlassSky: what's new in it, and a button that gets it. */
@Composable
fun News(look: Look, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val s by Updates.state.collectAsState()
    val r = Updates.release(s) ?: return
    var all by remember { mutableStateOf(false) }
    val done by animateFloatAsState((s as? Updates.State.Loading)?.done ?: if (s is Updates.State.Installing) 1f else 0f, spring(1f, 300f), label = "done")
    Column(modifier.fillMaxWidth().press("What’s new in GlassSky ${r.version}", 0.985f) { all = !all }.fill({ look.step }, Corners(30.dp)).padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Say("GlassSky ${r.version} is here", words(19, 25, FontWeight.SemiBold), look.ink)
                Tell(when (val x = s) {
                    is Updates.State.Loading -> "Coming in"
                    is Updates.State.Installing -> "Android puts it in"
                    is Updates.State.Asking -> "Android wants to hear first that GlassSky may update itself"
                    is Updates.State.Failed -> x.why
                    else -> "You have ${Updates.current(context)}"
                }, words(14, 19), look.ink)
            }
            val busy = s is Updates.State.Loading || s is Updates.State.Installing
            Box(
                Modifier.press("Update", 0.94f, Feel.OPEN) { if (s is Updates.State.Asking) Updates.allow(context) else if (!busy) Updates.install(context) }.size(108.dp, 46.dp).drawWithContent {
                    val c = CornerRadius(size.height / 2)
                    drawRoundRect(look.hot, cornerRadius = c, alpha = if (busy) 0.35f else 1f)
                    if (busy) drawRoundRect(look.hot, size = Size(size.height + (size.width - size.height) * done, size.height), cornerRadius = c)
                    drawContent()
                }, contentAlignment = Alignment.Center
            ) { Say(when (val x = s) { is Updates.State.Loading -> "${(x.done * 100).roundToInt()}%"; is Updates.State.Installing -> "Nearly"; is Updates.State.Asking -> "Allow"; is Updates.State.Failed -> "Again"; else -> "Update" }, words(17, 22, FontWeight.SemiBold), look.onHot, lines = 1) }
        }
        if (r.notes.isNotEmpty()) Say(r.notes, words(15, 22), look.ink, Modifier.padding(top = 10.dp, end = 6.dp), lines = if (all) 40 else 4)
    }
}

/** Asks again whenever somebody comes back: they may just have been to where it's allowed. */
@Composable
private fun rememberAllowed(ask: () -> Boolean): Boolean {
    var yes by remember { mutableStateOf(ask()) }
    val owner = androidx.compose.ui.platform.LocalView.current.context as? androidx.lifecycle.LifecycleOwner
    androidx.compose.runtime.DisposableEffect(owner) {
        val eye = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) yes = ask() }
        owner?.lifecycle?.addObserver(eye)
        onDispose { owner?.lifecycle?.removeObserver(eye) }
    }
    return yes
}

/** Phones with ColorOS on them. */
private val oppo = Build.MANUFACTURER.orEmpty().lowercase() in setOf("oppo", "oneplus", "realme")

/** The window behind the phone's clock, what it says there, and a card that stays. */
@Composable
private fun LockScreen(state: SkyState, look: Look) {
    val context = LocalContext.current
    val app = App.of(context)
    val where by state.prefs.wall.collectAsState()
    val card by state.prefs.card.collectAsState()
    val theme by state.prefs.theme.collectAsState()
    val drawn by state.prefs.drawn.collectAsState()
    var none by remember { mutableStateOf(false) }
    // Whether it's up can change while the phone's own page for it is open.
    var up by remember { mutableStateOf(Wall.on(context)) }
    val owner = androidx.compose.ui.platform.LocalView.current.context as? androidx.lifecycle.LifecycleOwner
    androidx.compose.runtime.DisposableEffect(owner) {
        val eye = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { up = Wall.on(context); app.watch() } }
        owner?.lifecycle?.addObserver(eye)
        onDispose { owner?.lifecycle?.removeObserver(eye) }
    }
    var refused by remember { mutableStateOf(false) }
    fun show() {
        refused = false
        state.prefs.note("card-gone", null)
        state.prefs.setCard(true)
        app.watch()
    }
    val ask = asking(Manifest.permission.POST_NOTIFICATIONS) { if (it) show() else refused = true }

    Title("Lock screen", look)
    Group {
        val rows = 3
        run {
            Row(Modifier.fillMaxWidth().fill({ look.card }, stacked(0, rows)).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                val path = remember { Path() }
                val m = state.hours?.moments?.firstOrNull()
                val density = LocalDensity.current.density.coerceAtMost(2.5f)
                val clock = state.hours?.words?.minute(state.time) ?: "9:41"
                Box(Modifier.size(104.dp, 214.dp).drawWithContent { clipPath(path.box(size, 20.dp.toPx(), 20.dp.toPx(), 20.dp.toPx(), 20.dp.toPx())) { drawRect(look.step); this@drawWithContent.drawContent() } }) {
                    if (m != null) rememberStill("lock ${m.scene.key()} ${m.temp} ${m.line} $clock $where $theme $drawn", theme, drawn) { lock(104f, 214f, density, m, clock, where) }?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                }
                Column(Modifier.weight(1f)) {
                    Say("The window behind your clock", round(21f, 26f, (-0.01f).em), look.ink)
                    Say(if (none) "This phone doesn’t let other apps put a wallpaper up." else if (up) "It’s your wallpaper. The weather on it is always the real one." else "A wallpaper with the real weather on it. It rests when nobody’s looking.", words(15, 21), look.ink, Modifier.padding(top = 6.dp, bottom = 14.dp))
                    Box(Modifier.press(if (up) "Change the wallpaper" else "Use as wallpaper", 0.95f, Feel.OPEN) { none = !Wall.choose(context) }.fill({ if (up) look.step else look.hot }, Corners(22.dp)).height(44.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) { Say(if (up) "Change it" else "Use it", words(16, 22, FontWeight.SemiBold), if (up) look.ink else look.onHot, lines = 1) }
                }
            }
            Pick(listOf("No words", "Middle", "Lower"), where, stacked(1, rows), look) { state.prefs.setWall(it) }
        }
        Switch("A card that stays", if (refused) "Android keeps it back. Allow notifications for GlassSky first." else "Among your notifications, without a sound", card, stacked(rows - 1, rows), look) { v ->
            if (!v) state.prefs.setCard(false)
            else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                if (refused) runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) } else ask()
            } else show()
        }
    }
    if (oppo) Say("The spots under OPPO’s own clock only take OPPO’s widgets. These don’t need them.", words(15, 21), look.ink, Modifier.padding(start = 24.dp, end = 30.dp, top = 12.dp))
}

/** Whose work is in here. */
const val MADE = "The map is by OpenFreeMap and OpenMapTiles, with data from OpenStreetMap (ODbL). Names of places are from GeoNames (CC BY 4.0), and coasts from Natural Earth. Google Sans Flex, Newsreader and Figtree under the SIL Open Font License. The Sea Glass library for Compose under the Apache License 2.0."

@Composable
fun Text2(title: String, text: String, corners: Corners, look: Look) = Column(Modifier.fillMaxWidth().fill({ look.card }, corners).padding(horizontal = 20.dp, vertical = 13.dp)) {
    Say(title, words(17, 24, FontWeight.SemiBold), look.ink)
    Say(text, words(15, 21), look.ink)
}

/** What color a switch's cookie has. When it's off that's a dark one, or nobody would see it. A pebble is lighter than what it lies on, or it would look like a hole. */
private fun knob(look: Look, way: Float) = if (look.theme != com.glasssky.app.data.Theme.SEA) lerp(lerp(look.step.copy(alpha = 1f), look.ink, 0.62f), look.onHot, way) else if (look.light) androidx.compose.ui.graphics.Color(0xFFFCFBF7) else lerp(lerp(look.step, look.ink, 0.30f), look.edge, way)

/** A row that's on or off. The cookie rolls over. */
@Composable
fun Switch(title: String, about: String, on: Boolean, corners: Corners, look: Look, set: (Boolean) -> Unit) {
    val way by animateFloatAsState(if (on) 1f else 0f, spring(0.62f, 420f), label = "switch")
    Row(Modifier.fillMaxWidth().press("$title, ${if (on) "on" else "off"}", 0.985f) { set(!on) }.fill({ look.card }, corners).heightIn(min = 68.dp).padding(start = 20.dp, end = 16.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Say(title, words(17, 24, FontWeight.SemiBold), look.ink)
            Say(about, words(14, 19), look.ink)
        }
        Box(Modifier.size(58.dp, 36.dp).drawBehind { drawRoundRect(lerp(look.step, look.hot, way.coerceIn(0f, 1f)), cornerRadius = CornerRadius(size.height / 2)) }) {
            // It's smaller while it's off, and grows on its way over.
            Box(Modifier.align(Alignment.CenterStart).size(28.dp).graphicsLayer {
                translationX = (4 + 22 * way).dp.toPx()
                scaleX = (0.74f + 0.26f * way).coerceIn(0.6f, 1.1f)
                scaleY = scaleX
            }.cookie({ knob(look, way.coerceIn(0f, 1f)) }, { -90f + way * 180f }))
        }
    }
}

/** One of a few. What's picked has a shape behind it that slides over. */
@Composable
fun Pick(all: List<String>, at: Int, corners: Corners, look: Look, set: (Int) -> Unit) {
    val way by animateFloatAsState(at.toFloat(), spring(0.68f, 380f), label = "pick")
    Row(Modifier.fillMaxWidth().fill({ look.card }, corners).height(58.dp).padding(6.dp).drawBehind {
        val w = size.width / all.size
        val r = (minOf(corners.topLeft, corners.bottomLeft).toPx() - 6.dp.toPx()).coerceAtLeast(8.dp.toPx())
        drawRoundRect(look.hot, Offset(way * w, 0f), Size(w, size.height), CornerRadius(maxOf(r, 16.dp.toPx())))
    }) {
        all.forEachIndexed { i, t ->
            Box(Modifier.weight(1f).fillMaxSize().press(t, 0.94f) { set(i) }, contentAlignment = Alignment.Center) { Say(t, words(17, 24, FontWeight.SemiBold), lerp(look.ink, look.onHot, (1f - kotlin.math.abs(way - i)).coerceIn(0f, 1f))) }
        }
    }
}
