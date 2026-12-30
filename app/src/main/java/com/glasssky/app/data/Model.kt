package com.glasssky.app.data

/**
 * The forecasts there are. Weather services all over the world run their own,
 * and most cover all of it; the close-up ones see more detail, but only near
 * home. Open-Meteo passes them on, each under its [id]. [who] is where it's
 * from, [house] the service itself, and [one] the way it's called in the
 * middle of a sentence.
 */
enum class Model(val id: String, val who: String, val house: String, val one: String) {
    EUROPE("ecmwf_ifs025", "Europe", "ECMWF", "the European one"),
    EUROPE_AI("ecmwf_aifs025_single", "Europe, by AI", "ECMWF’s AI", "Europe’s AI"),
    US("gfs_global", "United States", "NOAA", "the American one"),
    US_AI("ncep_aigfs025", "United States, by AI", "NOAA’s AI", "the American AI"),
    US_CLOSE("gfs_hrrr", "United States, close up", "NOAA, close up", "the close-up American one"),
    US_BLEND("ncep_nbm_conus", "United States, blended", "NOAA, blended", "the blended American one"),
    GERMANY("icon_global", "Germany", "DWD", "the German one"),
    GERMANY_EUROPE("icon_eu", "Germany, for Europe", "DWD, for Europe", "the German one for Europe"),
    GERMANY_CLOSE("icon_d2", "Germany, close up", "DWD, close up", "the close-up German one"),
    UK("ukmo_global_deterministic_10km", "United Kingdom", "Met Office", "the British one"),
    UK_CLOSE("ukmo_uk_deterministic_2km", "United Kingdom, close up", "Met Office, close up", "the close-up British one"),
    FRANCE("meteofrance_arpege_world", "France", "Météo-France", "the French one"),
    FRANCE_EUROPE("meteofrance_arpege_europe", "France, for Europe", "Météo-France, Europe", "the French one for Europe"),
    FRANCE_CLOSE("meteofrance_arome_france", "France, close up", "Météo-France, close up", "the close-up French one"),
    NETHERLANDS("knmi_harmonie_arome_europe", "Netherlands", "KNMI", "the Dutch one"),
    DENMARK("dmi_harmonie_arome_europe", "Denmark", "DMI", "the Danish one"),
    NORWAY("metno_nordic", "Norway", "MET Norway", "the Norwegian one"),
    CANADA("gem_global", "Canada", "Environment Canada", "the Canadian one"),
    CANADA_CLOSE("gem_hrdps_continental", "Canada, close up", "ECCC, close up", "the close-up Canadian one"),
    JAPAN("jma_gsm", "Japan", "JMA", "the Japanese one"),
    JAPAN_CLOSE("jma_msm", "Japan, close up", "JMA, close up", "the close-up Japanese one"),
    CHINA("cma_grapes_global", "China", "CMA", "the Chinese one");

    /** Only the country, the way it's called where there's little room. */
    val land: String get() = who.substringBefore(',').replace("United States", "US").replace("United Kingdom", "UK")

    companion object {
        private class Region(val south: Double, val north: Double, val west: Double, val east: Double, val nine: List<Model>) {
            fun has(lat: Double, lon: Double) = lat in south..north && lon in west..east
        }

        private val wide = listOf(EUROPE, EUROPE_AI, US, GERMANY, UK, FRANCE, CANADA, JAPAN, CHINA)

        /** From the closest look to the widest. The boxes stay inside of what each one really covers. */
        private val regions = listOf(
            Region(23.0, 47.0, 121.0, 149.0, listOf(EUROPE, EUROPE_AI, US, GERMANY, UK, FRANCE, CANADA, JAPAN, JAPAN_CLOSE)),
            Region(24.5, 49.4, -125.0, -66.6, listOf(EUROPE, EUROPE_AI, US, US_BLEND, US_CLOSE, GERMANY, UK, FRANCE, CANADA)),
            Region(42.0, 60.0, -128.0, -56.0, listOf(EUROPE, EUROPE_AI, US, US_AI, GERMANY, UK, FRANCE, CANADA, CANADA_CLOSE)),
            Region(50.0, 60.5, -10.5, 1.8, listOf(EUROPE, EUROPE_AI, US, GERMANY_EUROPE, UK, UK_CLOSE, FRANCE_EUROPE, NETHERLANDS, CANADA)),
            Region(56.5, 70.5, 5.0, 29.0, listOf(EUROPE, EUROPE_AI, US, GERMANY_EUROPE, UK, FRANCE_EUROPE, DENMARK, NORWAY, CANADA)),
            Region(43.6, 51.2, -4.8, 7.6, listOf(EUROPE, EUROPE_AI, US, GERMANY_CLOSE, UK, FRANCE_EUROPE, FRANCE_CLOSE, NETHERLANDS, CANADA)),
            Region(44.0, 57.0, 0.0, 18.5, listOf(EUROPE, EUROPE_AI, US, GERMANY_EUROPE, GERMANY_CLOSE, UK, FRANCE_EUROPE, NETHERLANDS, CANADA)),
            Region(31.0, 69.0, -22.0, 44.0, listOf(EUROPE, EUROPE_AI, US, US_AI, GERMANY_EUROPE, UK, FRANCE_EUROPE, CANADA, JAPAN))
        )

        /** The nine that know a place best. */
        fun nine(lat: Double, lon: Double): List<Model> = regions.firstOrNull { it.has(lat, lon) }?.nine ?: wide

        fun of(id: String): Model? = entries.firstOrNull { it.id == id }
    }
}
