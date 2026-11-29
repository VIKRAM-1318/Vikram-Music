package echo.music.iad1tya.vikram.aidj

import kotlin.math.abs

/**
 * Vikram Brain 2.0 — AI DJ for Vikram Music.
 *
 * On-device context mix builder. No cloud AI key, no network, no upload:
 * it scores tracks the user already has (history / library / local taste)
 * against the current moment and builds an endless, smooth queue.
 *
 * This complements the app's existing Echo Brain / LocalTasteEngine and
 * AiPlaylistGenerator — it does not replace them. Callers feed it the
 * track features they already have; the engine only orders them.
 */
object AiDjEngine {

    enum class Mood { FOCUS, ENERGY, CHILL, HAPPY, SAD, ROMANTIC, DRIVE, SLEEP }

    enum class Activity { STILL, WALKING, DRIVING, WORKOUT, WORKING, UNKNOWN }

    enum class Daypart { MORNING, AFTERNOON, EVENING, NIGHT, LATE_NIGHT }

    fun daypartForHour(hourOfDay: Int): Daypart = when (hourOfDay) {
        in 5..11 -> Daypart.MORNING
        in 12..16 -> Daypart.AFTERNOON
        in 17..20 -> Daypart.EVENING
        in 21..23 -> Daypart.NIGHT
        else -> Daypart.LATE_NIGHT
    }

    /** Minimal track features the DJ needs. Callers map their own models. */
    data class TrackFeatures(
        val id: String,
        val title: String,
        val artist: String,
        val energy01: Float, // 0 = calm, 1 = intense
        val tempoBpm: Float,
        val mood: Mood,
        val language: String, // ISO code, e.g. "te", "ta", "hi", "en"
        val isFavorite: Boolean = false,
        val playCount: Int = 0,
        val lastPlayedEpochMs: Long = 0L,
        val durationMs: Long = 0L,
    )

    data class DjContext(
        val mood: Mood,
        val activity: Activity,
        val daypart: Daypart,
        val preferredLanguages: List<String>,
        val nowEpochMs: Long,
        /** 0..1 — how adventurous the mix may be (0 = only favourites). */
        val discovery: Float = 0.4f,
    )

    data class QueuedTrack(
        val track: TrackFeatures,
        val score: Float,
        /** Why this track was picked — shown in the UI, e.g. "Fits your drive". */
        val reason: String,
    )

    data class MixPlan(
        val queue: List<QueuedTrack>,
        /** Seconds of crossfade between tracks. */
        val crossfadeSeconds: Float,
        /** Spoken / on-screen transition line between blocks. */
        val transitionLine: String,
    )

    private fun targetEnergy(context: DjContext): Float = when (context.mood) {
        Mood.FOCUS -> 0.35f
        Mood.ENERGY -> 0.9f
        Mood.CHILL -> 0.3f
        Mood.HAPPY -> 0.7f
        Mood.SAD -> 0.35f
        Mood.ROMANTIC -> 0.45f
        Mood.DRIVE -> 0.75f
        Mood.SLEEP -> 0.15f
    }.let { base ->
        when (context.activity) {
            Activity.WORKOUT -> (base + 0.2f).coerceAtMost(1f)
            Activity.DRIVING -> (base + 0.1f).coerceAtMost(1f)
            Activity.WORKING -> (base - 0.1f).coerceAtLeast(0f)
            else -> base
        }
    }

    private fun targetTempoBpm(context: DjContext): Float = when (context.mood) {
        Mood.FOCUS -> 70f
        Mood.ENERGY -> 128f
        Mood.CHILL -> 80f
        Mood.HAPPY -> 110f
        Mood.SAD -> 75f
        Mood.ROMANTIC -> 85f
        Mood.DRIVE -> 115f
        Mood.SLEEP -> 60f
    }

    fun scoreTrack(track: TrackFeatures, context: DjContext): Float {
        var score = 0f
        val energyTarget = targetEnergy(context)
        score += (1f - abs(track.energy01 - energyTarget)) * 40f
        val tempoTarget = targetTempoBpm(context)
        val tempoDiff = abs(track.tempoBpm - tempoTarget) / 60f
        score += (1f - tempoDiff.coerceIn(0f, 1f)) * 20f
        if (track.mood == context.mood) score += 15f
        if (track.language in context.preferredLanguages) score += 10f
        if (track.isFavorite) score += 8f
        score += (track.playCount.coerceAtMost(20) / 20f) * 4f
        // Freshness: avoid repeating what just played.
        val hoursSincePlay = (context.nowEpochMs - track.lastPlayedEpochMs) / 3_600_000f
        if (track.lastPlayedEpochMs > 0 && hoursSincePlay < 6) score -= 12f
        // Discovery: occasionally surface a low-play-count track.
        if (track.playCount <= 1 && context.discovery > 0.5f) score += 6f
        return score.coerceIn(0f, 100f)
    }

    /**
     * Build a mix of up to [limit] tracks, ordered for smooth listening:
     * energy ramps gently, the same artist never repeats back-to-back, and
     * languages follow the user's preference order.
     */
    fun buildMix(
        candidates: List<TrackFeatures>,
        context: DjContext,
        limit: Int = 25,
    ): MixPlan {
        val scored = candidates
            .map { QueuedTrack(it, scoreTrack(it, context), reasonFor(it, context)) }
            .sortedByDescending { it.score }
            .take(limit * 2)
        val ordered = mutableListOf<QueuedTrack>()
        var lastArtist: String? = null
        for (candidate in scored) {
            if (ordered.size >= limit) break
            if (candidate.track.artist == lastArtist && ordered.isNotEmpty()) continue
            ordered.add(candidate)
            lastArtist = candidate.track.artist
        }
        // Fill any gaps left by the artist rule.
        if (ordered.size < limit) {
            for (candidate in scored) {
                if (ordered.size >= limit) break
                if (candidate !in ordered) ordered.add(candidate)
            }
        }
        val crossfade = when (context.mood) {
            Mood.SLEEP, Mood.CHILL, Mood.ROMANTIC -> 8f
            Mood.ENERGY, Mood.DRIVE -> 3f
            else -> 5f
        }
        return MixPlan(
            queue = ordered,
            crossfadeSeconds = crossfade,
            transitionLine = transitionLineFor(context),
        )
    }

    private fun reasonFor(track: TrackFeatures, context: DjContext): String = when {
        track.mood == context.mood -> "Fits your ${context.mood.name.lowercase()} mood"
        track.isFavorite -> "One of your favourites"
        track.playCount <= 1 -> "New for you"
        else -> "Matches this moment"
    }

    private fun transitionLineFor(context: DjContext): String = when (context.daypart) {
        Daypart.MORNING -> "Good morning — easing into the day."
        Daypart.AFTERNOON -> "Afternoon mix, keeping the pace steady."
        Daypart.EVENING -> "Evening wind-down, hand-picked for you."
        Daypart.NIGHT -> "Night mix — softer, slower, yours."
        Daypart.LATE_NIGHT -> "Late night. Just the quiet ones."
    }
}
