package echo.music.iad1tya.vikram.sound

/**
 * Universal headphone database for Vikram Music — Adaptive Sound.
 *
 * Works for ALL Bluetooth buds and headphones, not one brand. A device is
 * matched by its Bluetooth name (case-insensitive substring / token match);
 * anything unmatched falls back to a Generic profile the user can tune.
 *
 * Pure Kotlin, no Android dependency: callers pass the Bluetooth device
 * name they already have (e.g. from the app's existing BluetoothUtils) and
 * get back a [HeadphoneProfile]. Applying the profile to the real DSP is
 * done by the caller via the app's existing equalizer (see
 * AdaptiveSoundEngine.resolveEqForDevice and INTEGRATION.md).
 */

enum class CodecHint {
    LDAC, APTX_HD, APTX, AAC, SBC, LC3, UNKNOWN
}

enum class DriverType {
    DYNAMIC, BALANCED_ARMATURE, HYBRID, PLANAR, UNKNOWN
}

enum class FormFactor {
    IN_EAR_BUDS, OVER_EAR, ON_EAR, NECKBAND, OPEN_EAR, UNKNOWN
}

/** Ten-band EQ gains in dB, bands: 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz. */
data class TenBandEq(val gainsDb: List<Float>) {
    init {
        require(gainsDb.size == 10) { "TenBandEq needs exactly 10 gains" }
        require(gainsDb.all { it in -12f..12f }) { "EQ gains must be in -12..+12 dB" }
    }

    operator fun plus(other: TenBandEq): TenBandEq =
        TenBandEq(gainsDb.zip(other.gainsDb) { a, b -> (a + b).coerceIn(-12f, 12f) })

    fun scaled(factor: Float): TenBandEq =
        TenBandEq(gainsDb.map { (it * factor).coerceIn(-12f, 12f) })

    companion object {
        val FLAT: TenBandEq = TenBandEq(List(10) { 0f })
    }
}

data class HeadphoneProfile(
    val id: String,
    val brand: String,
    val label: String,
    /** Lower-case name fragments that identify this device, e.g. "wh-1000xm5", "airpods pro". */
    val namePatterns: List<String>,
    val formFactor: FormFactor,
    val driverType: DriverType,
    val preferredCodecs: List<CodecHint>,
    /** Default tuning that flatters this device's known sound signature. */
    val defaultEq: TenBandEq,
    /** 0..1 — how bass-heavy the device already is; used to avoid double-boosting. */
    val nativeBassLevel: Float,
    val notes: String = "",
)

/**
 * Curated profiles. Gains are starting points, not measurements: every
 * device varies by fit and firmware, and the user can always override.
 * "Generic" profiles are the fallback for anything unknown.
 */
object HeadphoneDatabase {

    private fun eq(vararg gains: Float): TenBandEq = TenBandEq(gains.toList())

    val sonyWh1000xm5 = HeadphoneProfile(
        id = "sony-wh1000xm5", brand = "Sony", label = "Sony WH-1000XM5",
        namePatterns = listOf("wh-1000xm5", "wh1000xm5", "1000xm5"),
        formFactor = FormFactor.OVER_EAR, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.LDAC, CodecHint.AAC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 2f, 2f),
        nativeBassLevel = 0.6f, notes = "Warm stock tuning; lift the top end slightly.",
    )
    val sonyWf1000xm5 = HeadphoneProfile(
        id = "sony-wf1000xm5", brand = "Sony", label = "Sony WF-1000XM5",
        namePatterns = listOf("wf-1000xm5", "wf1000xm5"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.LDAC, CodecHint.AAC),
        defaultEq = eq(0f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 2f, 1f),
        nativeBassLevel = 0.55f,
    )
    val jblTune = HeadphoneProfile(
        id = "jbl-tune", brand = "JBL", label = "JBL Tune / Live series",
        namePatterns = listOf("jbl tune", "jbl live", "jbl flip", "jbl charge", "jbl go"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(2f, 2f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 1f),
        nativeBassLevel = 0.7f, notes = "JBL's signature bass; keep boosts small.",
    )
    val boatAirdopes = HeadphoneProfile(
        id = "boat-airdopes", brand = "boAt", label = "boAt Airdopes",
        namePatterns = listOf("airdopes", "boat bassheads", "boat rockerz", "boat nirvana"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 1f, 2f, 2f, 1f),
        nativeBassLevel = 0.75f, notes = "Very bass-forward; lift mids/highs for clarity.",
    )
    val noiseBuds = HeadphoneProfile(
        id = "noise-buds", brand = "Noise", label = "Noise Buds / Air Buds",
        namePatterns = listOf("noise buds", "noise air buds", "noise shots", "noise aura"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 2f, 1f),
        nativeBassLevel = 0.65f,
    )
    val samsungBuds = HeadphoneProfile(
        id = "samsung-buds", brand = "Samsung", label = "Samsung Galaxy Buds",
        namePatterns = listOf("galaxy buds", "buds2", "buds pro", "buds live", "buds fe"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.HYBRID,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f),
        nativeBassLevel = 0.5f, notes = "Fairly neutral; gentle lift only.",
    )
    val airPods = HeadphoneProfile(
        id = "apple-airpods", brand = "Apple", label = "Apple AirPods",
        namePatterns = listOf("airpods", "airpods pro", "airpods max"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC),
        defaultEq = eq(0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 0f),
        nativeBassLevel = 0.45f,
    )
    val onePlusBuds = HeadphoneProfile(
        id = "oneplus-buds", brand = "OnePlus", label = "OnePlus Buds",
        namePatterns = listOf("oneplus buds", "oneplus nord buds"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 2f, 1f),
        nativeBassLevel = 0.6f,
    )
    val realmeBuds = HeadphoneProfile(
        id = "realme-buds", brand = "Realme", label = "Realme Buds",
        namePatterns = listOf("realme buds", "realme techlife"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 2f, 1f),
        nativeBassLevel = 0.65f,
    )
    val skullcandy = HeadphoneProfile(
        id = "skullcandy", brand = "Skullcandy", label = "Skullcandy",
        namePatterns = listOf("skullcandy", "indy", "dime", "crusher", "riff"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(2f, 2f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f),
        nativeBassLevel = 0.8f, notes = "Heavy bass; do not add more low end.",
    )
    val sennheiser = HeadphoneProfile(
        id = "sennheiser", brand = "Sennheiser", label = "Sennheiser Momentum / Accentum",
        namePatterns = listOf("momentum", "accentum", "sennheiser"),
        formFactor = FormFactor.OVER_EAR, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.APTX_HD, CodecHint.APTX, CodecHint.AAC),
        defaultEq = eq(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f),
        nativeBassLevel = 0.45f, notes = "Near-neutral reference tuning.",
    )
    val bose = HeadphoneProfile(
        id = "bose", brand = "Bose", label = "Bose QC / SoundLink",
        namePatterns = listOf("bose qc", "bose quietcomfort", "bose soundlink", "bose nc"),
        formFactor = FormFactor.OVER_EAR, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f),
        nativeBassLevel = 0.55f,
    )
    val nothingEar = HeadphoneProfile(
        id = "nothing-ear", brand = "Nothing", label = "Nothing Ear",
        namePatterns = listOf("nothing ear", "ear (2)", "ear (a)"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.LDAC, CodecHint.AAC),
        defaultEq = eq(0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f),
        nativeBassLevel = 0.5f,
    )
    val redmiBuds = HeadphoneProfile(
        id = "redmi-buds", brand = "Redmi / Mi", label = "Redmi Buds / Mi Earbuds",
        namePatterns = listOf("redmi buds", "mi true wireless", "mi earbuds", "redmi earbuds"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 1f, 2f, 2f, 1f),
        nativeBassLevel = 0.65f,
    )
    val oppoEnco = HeadphoneProfile(
        id = "oppo-enco", brand = "Oppo", label = "Oppo Enco",
        namePatterns = listOf("oppo enco", "enco buds", "enco air"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 2f, 1f),
        nativeBassLevel = 0.6f,
    )
    val ptron = HeadphoneProfile(
        id = "ptron", brand = "pTron", label = "pTron (Bassbuds / Studio)",
        namePatterns = listOf("ptron", "bassbuds", "ptron studio"),
        formFactor = FormFactor.IN_EAR_BUDS, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.AAC, CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 1f, 2f, 2f, 1f),
        nativeBassLevel = 0.7f, notes = "Bass-forward budget tuning; lift clarity bands.",
    )

    val genericBuds = HeadphoneProfile(
        id = "generic-buds", brand = "Generic", label = "Generic earbuds",
        namePatterns = emptyList(), formFactor = FormFactor.IN_EAR_BUDS,
        driverType = DriverType.UNKNOWN, preferredCodecs = listOf(CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 2f, 1f),
        nativeBassLevel = 0.6f, notes = "Fallback when no brand matches.",
    )
    val genericOverEar = HeadphoneProfile(
        id = "generic-over-ear", brand = "Generic", label = "Generic over-ear headphones",
        namePatterns = emptyList(), formFactor = FormFactor.OVER_EAR,
        driverType = DriverType.UNKNOWN, preferredCodecs = listOf(CodecHint.SBC),
        defaultEq = eq(1f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f),
        nativeBassLevel = 0.55f, notes = "Fallback for unknown over-ear headphones.",
    )
    val genericNeckband = HeadphoneProfile(
        id = "generic-neckband", brand = "Generic", label = "Generic neckband",
        namePatterns = listOf("neckband"),
        formFactor = FormFactor.NECKBAND, driverType = DriverType.DYNAMIC,
        preferredCodecs = listOf(CodecHint.SBC),
        defaultEq = eq(1f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 0f),
        nativeBassLevel = 0.65f,
    )

    val all: List<HeadphoneProfile> = listOf(
        sonyWh1000xm5, sonyWf1000xm5, jblTune, boatAirdopes, noiseBuds,
        samsungBuds, airPods, onePlusBuds, realmeBuds, skullcandy,
        sennheiser, bose, nothingEar, redmiBuds, oppoEnco, ptron,
        genericNeckband,
    )

    /**
     * Best match for a Bluetooth device name. Returns a [Match] with a
     * confidence 0..1; confidence < 0.5 means "no confident brand match"
     * and the caller should offer the Generic profiles instead.
     */
    data class Match(val profile: HeadphoneProfile, val confidence: Float)

    fun match(bluetoothName: String?): Match {
        val name = bluetoothName?.trim()?.lowercase().orEmpty()
        if (name.isEmpty()) return Match(genericBuds, 0f)
        var best: HeadphoneProfile? = null
        var bestScore = 0
        for (profile in all) {
            for (pattern in profile.namePatterns) {
                val score = when {
                    name == pattern -> 100
                    name.startsWith(pattern) -> 90
                    name.contains(pattern) -> 80
                    pattern.split(" ").all { it.length > 2 && name.contains(it) } -> 60
                    else -> 0
                }
                if (score > bestScore) {
                    bestScore = score
                    best = profile
                }
            }
        }
        if (best == null || bestScore < 60) {
            val fallback = if (name.contains("headphone") || name.contains("headset")) {
                genericOverEar
            } else {
                genericBuds
            }
            return Match(fallback, 0f)
        }
        return Match(best, (bestScore / 100f).coerceIn(0f, 1f))
    }
}
