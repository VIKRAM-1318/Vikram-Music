package echo.music.iad1tya.vikram.lyrics

/**
 * Karaoke mode for Vikram Music.
 *
 * Reuses the app's existing synced-lyrics data (word-level timing where
 * available). This file is the timing/highlight model only — it does not
 * fetch lyrics and does not do pitch detection.
 *
 * STUB (clearly marked): [PitchGuide] is a model, not a working pitch
 * detector. Real pitch detection needs a microphone + FFT pipeline and is
 * not implemented here.
 */
object KaraokeMode {

    /** One word with its timing in the song, in milliseconds. */
    data class LyricWord(val text: String, val startMs: Long, val endMs: Long)

    data class LyricLine(val words: List<LyricWord>) {
        val startMs: Long get() = words.firstOrNull()?.startMs ?: 0L
        val endMs: Long get() = words.lastOrNull()?.endMs ?: 0L
        val text: String get() = words.joinToString(" ") { it.text }
    }

    data class HighlightState(
        val lineIndex: Int,
        /** Index of the word being sung right now, or -1 between words. */
        val wordIndex: Int,
        /** 0..1 progress through the current word. */
        val wordProgress: Float,
    )

    /** Which word is active at [positionMs], for highlighting. */
    fun highlightAt(lines: List<LyricLine>, positionMs: Long): HighlightState {
        for ((lineIndex, line) in lines.withIndex()) {
            if (positionMs in line.startMs..line.endMs) {
                for ((wordIndex, word) in line.words.withIndex()) {
                    if (positionMs in word.startMs..word.endMs) {
                        val span = (word.endMs - word.startMs).coerceAtLeast(1L)
                        val progress = ((positionMs - word.startMs).toFloat() / span)
                            .coerceIn(0f, 1f)
                        return HighlightState(lineIndex, wordIndex, progress)
                    }
                }
                return HighlightState(lineIndex, -1, 0f)
            }
        }
        return HighlightState(-1, -1, 0f)
    }

    /** Next line to show as a preview ("up next"). */
    fun nextLine(lines: List<LyricLine>, positionMs: Long): LyricLine? =
        lines.firstOrNull { it.startMs > positionMs }

    // ---- Pitch guide: STUB / MODEL ONLY — not a working detector. ----
    /** Target note for the current word, e.g. "C4", "G#3", or null if unknown. */
    data class PitchTarget(val note: String, val frequencyHz: Float)

    data class PitchGuideState(
        val target: PitchTarget?,
        /** STUB: always null until a real mic+FFT detector is wired in. */
        val detectedNote: String? = null,
        val inTune: Boolean? = null,
    )

    fun pitchGuideFor(word: LyricWord, target: PitchTarget?): PitchGuideState =
        PitchGuideState(target = target, detectedNote = null, inTune = null)
}
