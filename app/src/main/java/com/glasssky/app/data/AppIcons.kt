package com.glasssky.app.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.glasssky.app.R

/**
 * The app's icon, one for each kind of weather, and each of them made of glass
 * or flat. Every one is a launcher alias in the manifest. The first is the one
 * it's known by, and what it has until there's weather to show.
 */
enum class AppIcon(val alias: String, val glass: Int, val flat: Int) {
    PARTLY("Partly", R.drawable.day_partly, R.drawable.flat_partly),
    CLEAR("Clear", R.drawable.day_clear, R.drawable.flat_clear),
    CLOUDY("Cloudy", R.drawable.day_cloudy, R.drawable.flat_cloudy),
    RAIN("Rain", R.drawable.day_rain, R.drawable.flat_rain),
    STORM("Storm", R.drawable.day_storm, R.drawable.flat_storm),
    SNOW("Snow", R.drawable.day_snow, R.drawable.flat_snow),
    FOG("Fog", R.drawable.day_fog, R.drawable.flat_fog),
    DAWN("Dawn", R.drawable.day_dawn, R.drawable.flat_dawn),
    DUSK("Dusk", R.drawable.day_dusk, R.drawable.flat_dusk),
    NIGHT("Night", R.drawable.day_night, R.drawable.flat_night),
    CLOUDY_NIGHT("CloudyNight", R.drawable.day_cloudynight, R.drawable.flat_cloudynight),
    RAINY_NIGHT("RainyNight", R.drawable.day_rainnight, R.drawable.flat_rainnight);

    fun component(context: Context, flat: Boolean) = ComponentName(context.packageName, "com.glasssky.app.icon.${if (flat) "Flat" else ""}$alias")
    fun small(flat: Boolean) = if (flat) this.flat else glass

    companion object {
        /** The one for an hour. */
        fun of(h: Hour): AppIcon = when {
            h.wet && h.storm -> STORM
            h.wet && h.snow -> SNOW
            h.wet -> if (h.night) RAINY_NIGHT else RAIN
            h.fog -> FOG
            h.night -> if (h.cloud > 0.5f) CLOUDY_NIGHT else NIGHT
            h.cloud >= 0.7f && (h.sun >= 7 || h.cloud >= 0.8f) -> CLOUDY
            h.sun < 7 -> if (h.rising) DAWN else DUSK
            h.cloud > 0.3f -> PARTLY
            else -> CLEAR
        }
    }
}

/**
 * Switches it. The new one goes on before the others go off, so there's never
 * a moment without any. The home screen puts it in place by itself, some of
 * them after a second or two. Never while somebody's looking at the app: on
 * some phones that would close it.
 */
object AppIcons {
    private fun isOn(pm: PackageManager, context: Context, icon: AppIcon, flat: Boolean): Boolean = when (runCatching { pm.getComponentEnabledSetting(icon.component(context, flat)) }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon == AppIcon.PARTLY && !flat
        else -> false
    }

    private val all = AppIcon.entries.flatMap { listOf(it to false, it to true) }

    /** The one that's up, and whether it's a flat one. */
    fun current(context: Context): Pair<AppIcon, Boolean> = context.packageManager.let { pm -> all.firstOrNull { (i, f) -> isOn(pm, context, i, f) } ?: (AppIcon.PARTLY to false) }

    /** True when it really changed. */
    fun set(context: Context, icon: AppIcon, flat: Boolean): Boolean {
        val pm = context.packageManager
        val next = icon to flat
        if (current(context) == next) return false
        val on = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val off = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val stay = PackageManager.DONT_KILL_APP
        val others = all.filter { it != next }
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.setComponentEnabledSettings(listOf(PackageManager.ComponentEnabledSetting(icon.component(context, flat), on, stay)) + others.map { (i, f) -> PackageManager.ComponentEnabledSetting(i.component(context, f), off, stay) })
            } else {
                pm.setComponentEnabledSetting(icon.component(context, flat), on, stay)
                others.forEach { (i, f) -> pm.setComponentEnabledSetting(i.component(context, f), off, stay) }
            }
            true
        }.getOrDefault(false)
    }

    /** The one somebody wants: a certain one, or whatever fits the weather. */
    fun wanted(prefs: Prefs, report: Report?, now: Long): AppIcon? = if (prefs.icon.value) report?.let { AppIcon.of(it.right(now)) } else prefs.kept.value ?: AppIcon.PARTLY
}
