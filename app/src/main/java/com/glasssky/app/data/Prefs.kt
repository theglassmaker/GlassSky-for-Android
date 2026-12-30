package com.glasssky.app.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.text.format.DateFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What there is to be told about before it happens. */
enum class Alert(val title: String, val about: String, val from: Boolean) {
    RAIN("Rain and snow", "A little before it starts, and when it stops", true),
    ICE("Ice", "In the evening, when wet streets are going to freeze", true),
    AIR("Bad air", "When fine dust gets bad where you are", true),
    COLD("Big changes", "When tomorrow is a lot colder or warmer", true),
    WIND("Strong wind", "When it’s enough to take an umbrella", true),
    MORNING("Every morning", "The day in a sentence, at 7", false)
}

/** The three looks that the family has. In here each of them is another kind of window. */
enum class Theme(val title: String, val about: String, /** The same for a TV, where nobody has a finger on the glass. */ val far: String = about) {
    GLASS("Material Glass", "Clear glass. Drops run down it, and your finger takes the fog off.", "Clear glass. It fogs up when it’s cold and wet out, and drops run down it."),
    ORIGINAL("Original", "The window’s open. Solid colors, and nothing between you and the weather."),
    SEA("Sea Glass", "Glass the sea has worn. Only water and your finger make it clear.", "Glass the sea has worn. Only the rain makes it clear.")
}

/** What somebody has set, and where they want to know about. Kept on the phone and nowhere else. */
class Prefs(private val context: Context) {
    private val store: SharedPreferences = context.getSharedPreferences("sky", Context.MODE_PRIVATE)

    private val _places = MutableStateFlow(Place.list(store.getString("places", null)))
    val places: StateFlow<List<Place>> = _places

    /** Which of them is up. */
    private val _current = MutableStateFlow(store.getString("current", null))
    val current: StateFlow<String?> = _current

    fun place(): Place? = _places.value.let { l -> l.firstOrNull { it.id == _current.value } ?: l.firstOrNull() }

    fun add(place: Place) {
        // Where the phone is goes first, and there's only one of that.
        val rest = _places.value.filter { it.id != place.id }
        keep(if (place.here) listOf(place) + rest else rest + place)
        show(place)
    }

    fun move(place: Place) = keep(_places.value.map { if (it.here && place.here) place else it })
    fun remove(place: Place) {
        keep(_places.value.filter { it.id != place.id })
        if (_current.value == place.id) _places.value.firstOrNull()?.let { show(it) }
    }

    fun show(place: Place) {
        _current.value = place.id
        store.edit().putString("current", place.id).apply()
    }

    private fun keep(places: List<Place>) {
        _places.value = places
        store.edit().putString("places", Place.text(places)).apply()
    }

    private val _units = MutableStateFlow(units())
    val units: StateFlow<Units> = _units

    /**
     * The country whose units these are: the one the phone was in when the app
     * was first opened, whatever its language is. That's decided once and then
     * stays, for places in other countries as well as on a trip. 3 degrees
     * shouldn't turn into 37 because it's another city that's up.
     */
    private fun home(): String = store.getString("home", null) ?: (_places.value.firstOrNull { it.here && it.country.isNotEmpty() }?.country ?: zone() ?: java.util.Locale.getDefault().country)
        .also { store.edit().putString("home", it).apply() }

    /** The country that the phone's clock is set to, which it finds out by itself. */
    private fun zone(): String? = runCatching { android.icu.util.TimeZone.getRegion(java.util.TimeZone.getDefault().id) }.getOrNull()?.takeIf { c -> c.length == 2 && c.all { it.isLetter() } }

    private fun units(): Units {
        val usual = Units.of(home(), DateFormat.is24HourFormat(context))
        return usual.copy(
            heat = store.getString("heat", null)?.let { n -> Heat.entries.firstOrNull { it.name == n } } ?: usual.heat,
            speed = store.getString("speed", null)?.let { n -> Speed.entries.firstOrNull { it.name == n } } ?: usual.speed,
            depth = store.getString("depth", null)?.let { n -> Depth.entries.firstOrNull { it.name == n } } ?: usual.depth,
            grades = store.getString("grades", null) ?: usual.home
        )
    }

    /** After the place or the phone's own clock changed. */
    fun again() { _units.value = units() }
    fun set(heat: Heat) = put("heat", heat.name)
    fun set(speed: Speed) = put("speed", speed.name)
    fun set(depth: Depth) = put("depth", depth.name)
    fun grades(country: String) = put("grades", country)
    private fun put(key: String, value: String) {
        store.edit().putString(key, value).apply()
        again()
    }

    private val _alerts = MutableStateFlow(Alert.entries.filter { store.getBoolean("alert-${it.name}", it.from) }.toSet())
    /** What to be told about. Nothing comes until [told] is on as well. */
    val alerts: StateFlow<Set<Alert>> = _alerts
    fun set(alert: Alert, on: Boolean) {
        store.edit().putBoolean("alert-${alert.name}", on).apply()
        _alerts.value = if (on) _alerts.value + alert else _alerts.value - alert
    }

    private val _told = MutableStateFlow(store.getBoolean("told", false))
    val told: StateFlow<Boolean> = _told
    fun setTold(on: Boolean) {
        store.edit().putBoolean("told", on).putBoolean("asked", true).apply()
        _told.value = on
    }

    private val _live = MutableStateFlow(store.getBoolean("live", true))
    /** Rain counts down in the capsule at the camera and on the lock screen, on phones that have that. */
    val live: StateFlow<Boolean> = _live
    fun setLive(on: Boolean) {
        store.edit().putBoolean("live", on).apply()
        _live.value = on
    }

    /** Whether they've been shown in. */
    var greeted: Boolean
        get() = store.getBoolean("greeted", false)
        set(v) = store.edit().putBoolean("greeted", v).apply()

    /** Whether they've been asked about alerts once. */
    var asked: Boolean
        get() = store.getBoolean("asked", false)
        set(v) = store.edit().putBoolean("asked", v).apply()

    private val _icon = MutableStateFlow(store.getBoolean("icon", !dropsIcons))
    /** Whether the app's icon goes with the weather. */
    val icon: StateFlow<Boolean> = _icon
    fun setIcon(on: Boolean) {
        store.edit().putBoolean("icon", on).apply()
        _icon.value = on
    }

    private val _flat = MutableStateFlow(store.getBoolean("flat", false))
    /** Without the glass. */
    val flat: StateFlow<Boolean> = _flat
    fun setFlat(on: Boolean) {
        store.edit().putBoolean("flat", on).apply()
        _flat.value = on
    }

    private val _theme = MutableStateFlow(store.getString("theme", null)?.let { n -> Theme.entries.firstOrNull { it.name == n } } ?: Theme.GLASS)
    val theme: StateFlow<Theme> = _theme
    fun set(theme: Theme) {
        store.edit().putString("theme", theme.name).apply()
        _theme.value = theme
    }

    private val _colors = MutableStateFlow(store.getBoolean("colors", true))
    /** Whether every card in Original has a color of its own. */
    val colors: StateFlow<Boolean> = _colors
    fun setColors(on: Boolean) {
        store.edit().putBoolean("colors", on).apply()
        _colors.value = on
    }

    private val _drawn = MutableStateFlow(store.getBoolean("drawn", false))
    /** The weather in flat shapes, instead of the way it really looks. */
    val drawn: StateFlow<Boolean> = _drawn
    fun setDrawn(on: Boolean) {
        store.edit().putBoolean("drawn", on).apply()
        _drawn.value = on
    }

    private val _sights = MutableStateFlow(store.getBoolean("sights", true))
    /** What stands outside the window in the big cities. */
    val sights: StateFlow<Boolean> = _sights
    fun setSights(on: Boolean) {
        store.edit().putBoolean("sights", on).apply()
        _sights.value = on
    }

    private val _card = MutableStateFlow(store.getBoolean("card", false))
    /** A quiet card with the weather on the lock screen. */
    val card: StateFlow<Boolean> = _card
    fun setCard(on: Boolean) {
        store.edit().putBoolean("card", on).apply()
        _card.value = on
    }

    private val _wall = MutableStateFlow(store.getInt("wall", 1))
    /** Where on the lock screen the wallpaper says how warm it is: nowhere, in the middle, or further down. */
    val wall: StateFlow<Int> = _wall
    fun setWall(where: Int) {
        store.edit().putInt("wall", where).apply()
        _wall.value = where
    }

    private val _kept = MutableStateFlow(store.getString("kept", null)?.let { n -> AppIcon.entries.firstOrNull { it.name == n } })
    /** The one that stays, when it doesn't go with the weather. */
    val kept: StateFlow<AppIcon?> = _kept
    fun keep(icon: AppIcon) {
        store.edit().putString("kept", icon.name).apply()
        _kept.value = icon
        setIcon(false)
    }

    private val _gemini = MutableStateFlow(store.getBoolean("gemini", true))
    val gemini: StateFlow<Boolean> = _gemini
    fun setGemini(on: Boolean) {
        store.edit().putBoolean("gemini", on).apply()
        _gemini.value = on
    }

    /** Small things that have to outlive the app: what was last said, and when. */
    fun note(key: String): String? = store.getString("note-$key", null)
    fun note(key: String, value: String?) = store.edit().putString("note-$key", value).apply()

    companion object {
        /** Xiaomi's home screen lets go of an icon that changes, so there it only does if somebody asks for it. */
        val dropsIcons: Boolean = Build.MANUFACTURER.orEmpty().lowercase() in setOf("xiaomi", "redmi", "poco")
    }
}
