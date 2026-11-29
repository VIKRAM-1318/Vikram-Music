package echo.music.iad1tya.vikram.aidj

/**
 * Song understanding for Vikram Music.
 *
 * Extends the app's existing Music DNA (Genius annotations, Wikipedia
 * extracts) with mood/energy tags and "songs like this *feeling*".
 * This file holds only data + matching logic. Fetching annotations stays
 * with Music DNA — this code never calls Genius/Wikipedia itself and
 * needs no API key.
 */
object SongUnderstanding {

    enum class Feeling { JOY, CALM, LONGING, HOPE, NOSTALGIA, POWER, TENDERNESS, MELANCHOLY }

    data class TrackMeaning(
        val trackId: String,
        val title: String,
        val artist: String,
        val feelings: List<Feeling>,
        /** 0..1 energy, 0..1 valence (sad -> happy). */
        val energy01: Float,
        val valence01: Float,
        /** Short backstory, sourced by Music DNA (Genius/Wikipedia). */
        val backstory: String? = null,
        /** One-line lyric meaning, in the user's language when available. */
        val lyricMeaning: String? = null,
    )

    /** "Songs like this feeling" — same feeling first, then near energy. */
    fun songsLikeThisFeeling(
        seed: TrackMeaning,
        candidates: List<TrackMeaning>,
        limit: Int = 10,
    ): List<TrackMeaning> {
        return candidates
            .filter { it.trackId != seed.trackId }
            .sortedWith(
                compareByDescending<TrackMeaning> { it.feelings.intersect(seed.feelings).size }
                    .thenBy { kotlin.math.abs(it.energy01 - seed.energy01) }
                    .thenBy { kotlin.math.abs(it.valence01 - seed.valence01) },
            )
            .take(limit)
    }

    /** Plain-language feeling label for the UI. */
    fun feelingLabel(feeling: Feeling): String = when (feeling) {
        Feeling.JOY -> "Joyful"
        Feeling.CALM -> "Calm"
        Feeling.LONGING -> "Longing"
        Feeling.HOPE -> "Hopeful"
        Feeling.NOSTALGIA -> "Nostalgic"
        Feeling.POWER -> "Powerful"
        Feeling.TENDERNESS -> "Tender"
        Feeling.MELANCHOLY -> "Melancholic"
    }

    /**
     * Merge a Music DNA backstory into a [TrackMeaning]. The caller passes
     * whatever Music DNA already fetched (Genius annotation or Wikipedia
     * extract); this function only attaches it, it never fetches.
     */
    fun withBackstory(track: TrackMeaning, backstory: String?): TrackMeaning =
        track.copy(backstory = backstory?.take(600))
}
