package echo.music.iad1tya.vikram.sound

/**
 * Equalizer presets for Vikram Music — Adaptive Sound.
 *
 * Presets are plain data (10-band gains, same band layout as
 * [TenBandEq]: 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz).
 * A preset is combined with a device profile and the user's hearing
 * profile by [AdaptiveSoundEngine.resolveEqForDevice]; presets never
 * replace the device tuning, they layer on top of it at reduced strength.
 */
object EqualizerPresets {

    data class Preset(val id: String, val label: String, val gains: TenBandEq)

    private fun eq(vararg gains: Float): TenBandEq = TenBandEq(gains.toList())

    val FLAT = Preset("flat", "Flat", TenBandEq.FLAT)
    val BASS_BOOST = Preset(
        "bass_boost", "Bass Boost",
        eq(4f, 4f, 3f, 1f, 0f, 0f, 0f, 0f, 0f, 0f),
    )
    val VOCAL = Preset(
        "vocal", "Vocal / Podcast",
        eq(-1f, -1f, 0f, 1f, 2f, 3f, 3f, 2f, 1f, 0f),
    )
    val TREBLE = Preset(
        "treble", "Treble / Clarity",
        eq(-1f, -1f, 0f, 0f, 0f, 1f, 2f, 3f, 3f, 2f),
    )
    val NIGHT = Preset(
        "night", "Night (soft loudness)",
        eq(2f, 2f, 1f, 0f, 0f, 0f, 0f, -1f, -1f, -2f),
    )
    val WORKOUT = Preset(
        "workout", "Workout / Energy",
        eq(3f, 3f, 2f, 0f, 0f, 1f, 1f, 2f, 2f, 1f),
    )
    val CLASSICAL = Preset(
        "classical", "Classical",
        eq(0f, 0f, 0f, 0f, 0f, 0f, 1f, 2f, 3f, 3f),
    )
    val LOFI = Preset(
        "lofi", "Lo-Fi / Chill",
        eq(2f, 2f, 1f, 0f, -1f, -1f, -1f, 0f, 1f, -1f),
    )

    val all: List<Preset> = listOf(
        FLAT, BASS_BOOST, VOCAL, TREBLE, NIGHT, WORKOUT, CLASSICAL, LOFI,
    )

    fun byId(id: String?): Preset = all.firstOrNull { it.id == id } ?: FLAT
}
