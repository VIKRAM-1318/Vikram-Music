package echo.music.iad1tya.vikram.sound

import kotlin.math.roundToInt

/**
 * Adaptive Sound engine for Vikram Music.
 *
 * Pure Kotlin logic — no Android framework dependency, no network, no
 * cloud. The caller (UI / playback service) supplies the Bluetooth device
 * name and the current context; this engine returns the EQ to apply and
 * the safe-volume limit. Applying the EQ to the real DSP is the caller's
 * job, via the app's existing equalizer (see INTEGRATION.md) — this file
 * deliberately does not call any unverified internal DSP API.
 *
 * Pipeline: device profile -> hearing profile -> context rule -> preset.
 * Each layer is capped so the result always stays in -12..+12 dB per band.
 */
object AdaptiveSoundEngine {

    /** Hearing-test frequencies (Hz), one threshold per band. */
    val TEST_FREQUENCIES_HZ: List<Int> = listOf(250, 500, 1000, 2000, 4000, 8000)

    /** Per-frequency hearing threshold in dB HL, as measured by the test. */
    data class HearingProfile(
        /** Map frequency Hz -> threshold dB HL (0 = normal, higher = loss). */
        val thresholdsDbHl: Map<Int, Float>,
        val testedAtEpochMs: Long = 0L,
    ) {
        /** Average loss across speech frequencies (500–4000 Hz). */
        fun speechLossDb(): Float {
            val speech = listOf(500, 1000, 2000, 4000)
                .mapNotNull { thresholdsDbHl[it] }
            if (speech.isEmpty()) return 0f
            return speech.sum() / speech.size
        }

        /** Compensation gains per EQ band, derived from the thresholds. */
        fun compensationEq(): TenBandEq {
            // Map 6 test frequencies onto the 10 EQ bands by nearest band.
            val bandFreqs = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
            val gains = bandFreqs.map { band ->
                val nearest = TEST_FREQUENCIES_HZ.minByOrNull { kotlin.math.abs(it - band) }
                    ?: return@map 0f
                val loss = thresholdsDbHl[nearest] ?: 0f
                // Compensate at most half the measured loss, capped at +6 dB,
                // and never boost below 250 Hz for hearing reasons.
                if (band < 250) 0f else (loss * 0.5f).coerceIn(0f, 6f)
            }
            return TenBandEq(gains)
        }
    }

    /** The 60-second hearing test: a fixed, deterministic tone sequence. */
    data class TestTone(val frequencyHz: Int, val levelDbHl: Float, val durationMs: Long = 1200L)

    fun hearingTestSequence(): List<TestTone> {
        val levels = listOf(40f, 25f, 15f, 5f)
        val tones = mutableListOf<TestTone>()
        for (freq in TEST_FREQUENCIES_HZ) {
            for (level in levels) tones.add(TestTone(freq, level))
        }
        return tones
    }

    /**
     * Build a [HearingProfile] from test answers: for each frequency, the
     * quietest level the user heard. Missing frequencies default to 0 dB.
     */
    fun profileFromAnswers(
        quietestHeardDbHl: Map<Int, Float>,
        testedAtEpochMs: Long,
    ): HearingProfile = HearingProfile(
        thresholdsDbHl = TEST_FREQUENCIES_HZ.associateWith { freq ->
            quietestHeardDbHl[freq]?.coerceIn(0f, 80f) ?: 0f
        },
        testedAtEpochMs = testedAtEpochMs,
    )

    enum class ListeningContext {
        NORMAL, NOISY_BUS, NIGHT, WORKOUT, FOCUS, PODCAST
    }

    /** Context rule: small, safe adjustments layered on the base tuning. */
    fun contextEq(context: ListeningContext): TenBandEq = when (context) {
        ListeningContext.NORMAL -> TenBandEq.FLAT
        // Bus / street: lift vocals, trim boomy bass so speech cuts through.
        ListeningContext.NOISY_BUS -> TenBandEq(listOf( -1f, -1f, 0f, 0f, 1f, 2f, 2f, 2f, 1f, 0f ))
        // Night: gentle loudness curve, tame the top end.
        ListeningContext.NIGHT -> TenBandEq(listOf( 2f, 2f, 1f, 0f, 0f, 0f, 0f, -1f, -1f, -2f ))
        ListeningContext.WORKOUT -> TenBandEq(listOf( 2f, 2f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 1f ))
        ListeningContext.FOCUS -> TenBandEq(listOf( 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 0f ))
        ListeningContext.PODCAST -> TenBandEq(listOf( -1f, -1f, 0f, 1f, 2f, 3f, 3f, 2f, 1f, 0f ))
    }

    data class ResolvedSound(
        val profile: HeadphoneProfile,
        val matchConfidence: Float,
        val eq: TenBandEq,
        /** 0..100 — cap the UI volume slider at this value. */
        val safeVolumePercent: Int,
        val appliedLayers: List<String>,
    )

    /**
     * Full pipeline for one connected device.
     *
     * @param bluetoothName Bluetooth device name, or null for phone speaker.
     * @param hearing Hearing profile from the test, or null if never tested.
     * @param context Current listening context.
     * @param presetId User-chosen preset, or null for Flat.
     * @param userEqOffset Optional manual per-band offset from the EQ screen.
     */
    fun resolveEqForDevice(
        bluetoothName: String?,
        hearing: HearingProfile?,
        context: ListeningContext = ListeningContext.NORMAL,
        presetId: String? = null,
        userEqOffset: TenBandEq? = null,
    ): ResolvedSound {
        val match = HeadphoneDatabase.match(bluetoothName)
        val layers = mutableListOf<String>()
        var eq = match.profile.defaultEq
        layers.add("device:${match.profile.id}")

        // Avoid double-boosting bass on already bass-heavy devices.
        if (match.profile.nativeBassLevel > 0.7f) {
            eq = eq + TenBandEq(listOf(-1f, -1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f))
            layers.add("bass-guard")
        }
        if (hearing != null) {
            eq = eq + hearing.compensationEq().scaled(0.5f)
            layers.add("hearing")
        }
        eq = eq + contextEq(context).scaled(0.6f)
        if (context != ListeningContext.NORMAL) layers.add("context:${context.name.lowercase()}")
        val preset = EqualizerPresets.byId(presetId)
        if (preset.id != EqualizerPresets.FLAT.id) {
            eq = eq + preset.gains.scaled(0.5f)
            layers.add("preset:${preset.id}")
        }
        if (userEqOffset != null) {
            eq = eq + userEqOffset
            layers.add("manual")
        }

        // Safe volume: lower cap at night, and for high-sensitivity buds.
        val safeVolume = when {
            context == ListeningContext.NIGHT -> 60
            match.profile.nativeBassLevel > 0.75f -> 80
            else -> 85
        }
        return ResolvedSound(
            profile = match.profile,
            matchConfidence = match.confidence,
            eq = eq,
            safeVolumePercent = safeVolume,
            appliedLayers = layers,
        )
    }

    /** Suggested daily listening budget reminder (minutes at >85 dB). */
    fun safeListeningMinutesPerDay(safeVolumePercent: Int): Int = when {
        safeVolumePercent >= 85 -> 60
        safeVolumePercent >= 70 -> 180
        else -> 480
    }
}

/** Local-only storage contract. The Android implementation stores these
 *  in DataStore/SharedPreferences under keys "vikram_sound_*". Nothing
 *  here ever leaves the device. */
interface AdaptiveSoundStore {
    fun saveHearingProfile(profile: AdaptiveSoundEngine.HearingProfile)
    fun loadHearingProfile(): AdaptiveSoundEngine.HearingProfile?
    fun saveDeviceOverride(bluetoothName: String, profileId: String)
    fun loadDeviceOverride(bluetoothName: String): String?
    fun savePresetId(presetId: String)
    fun loadPresetId(): String?
}

/** In-memory store for tests / previews. */
class InMemoryAdaptiveSoundStore : AdaptiveSoundStore {
    private var hearing: AdaptiveSoundEngine.HearingProfile? = null
    private val overrides = mutableMapOf<String, String>()
    private var presetId: String? = null

    override fun saveHearingProfile(profile: AdaptiveSoundEngine.HearingProfile) {
        hearing = profile
    }

    override fun loadHearingProfile(): AdaptiveSoundEngine.HearingProfile? = hearing

    override fun saveDeviceOverride(bluetoothName: String, profileId: String) {
        overrides[bluetoothName.lowercase()] = profileId
    }

    override fun loadDeviceOverride(bluetoothName: String): String? =
        overrides[bluetoothName.lowercase()]

    override fun savePresetId(presetId: String) {
        this.presetId = presetId
    }

    override fun loadPresetId(): String? = presetId
}
