package echo.music.iad1tya.vikram.india

/**
 * India-first features for Vikram Music.
 *
 * Telugu / Tamil / Hindi-first discovery, low-data offline mixes, and a
 * unified library (local files + YouTube Music). Pure logic + data; the
 * actual download and chart fetching stay with the app's existing
 * download manager and browsing code.
 */
object IndiaFirst {

    /** Language codes in preference order. First = primary. */
    val SUPPORTED_LANGUAGES: List<String> = listOf("te", "ta", "hi", "en", "ml", "kn", "bn", "mr")

    val LANGUAGE_LABELS: Map<String, String> = mapOf(
        "te" to "Telugu",
        "ta" to "Tamil",
        "hi" to "Hindi",
        "en" to "English",
        "ml" to "Malayalam",
        "kn" to "Kannada",
        "bn" to "Bengali",
        "mr" to "Marathi",
    )

    fun languageLabel(code: String): String = LANGUAGE_LABELS[code] ?: code

    /** Regional chart slots the UI can offer per language. */
    data class RegionalChart(val language: String, val title: String, val query: String)

    fun regionalCharts(preferredLanguages: List<String>): List<RegionalChart> =
        preferredLanguages.map { code ->
            RegionalChart(
                language = code,
                title = "${languageLabel(code)} Top Songs",
                query = "${languageLabel(code)} top songs",
            )
        }

    /** Low-data mode: plan a Wi-Fi-only pre-download of today's mix. */
    data class DownloadPlan(
        val trackCount: Int,
        val estimatedSizeMb: Int,
        val wifiOnly: Boolean,
        val note: String,
    )

    /**
     * Estimate the download size of a mix. Uses 1.5 MB per minute at the
     * app's standard quality as a planning estimate — the real download
     * manager reports actual bytes; this is only for the pre-download prompt.
     */
    fun planDailyMixDownload(
        trackDurationsMs: List<Long>,
        wifiOnly: Boolean = true,
    ): DownloadPlan {
        val totalMinutes = trackDurationsMs.sum() / 60_000.0
        val sizeMb = (totalMinutes * 1.5).toInt().coerceAtLeast(1)
        return DownloadPlan(
            trackCount = trackDurationsMs.size,
            estimatedSizeMb = sizeMb,
            wifiOnly = wifiOnly,
            note = if (wifiOnly) {
                "Downloads on Wi-Fi only, about ${sizeMb} MB for today's mix."
            } else {
                "About ${sizeMb} MB for today's mix."
            },
        )
    }

    /** Unified library: one entry per song, wherever it lives. */
    enum class TrackSource { YOUTUBE_MUSIC, LOCAL_FILE, DOWNLOADED }

    data class UnifiedTrack(
        val id: String,
        val title: String,
        val artist: String,
        val source: TrackSource,
        val language: String,
    )

    /**
     * Merge local files and YouTube Music tracks, de-duplicating by
     * normalised title + artist. Local files win ties (they play offline).
     */
    fun mergeLibrary(
        localTracks: List<UnifiedTrack>,
        streamingTracks: List<UnifiedTrack>,
    ): List<UnifiedTrack> {
        fun key(t: UnifiedTrack): String =
            "${t.title.trim().lowercase()}|${t.artist.trim().lowercase()}"
        val merged = linkedMapOf<String, UnifiedTrack>()
        for (track in streamingTracks) merged[key(track)] = track
        for (track in localTracks) merged[key(track)] = track
        return merged.values.sortedBy { it.title.lowercase() }
    }
}
