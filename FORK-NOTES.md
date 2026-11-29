# Vikram Music — Fork Notes

## What this is
A learning / personal fork of **Echo Music** by EchoMusicApp, rebranded as
**Vikram Music**. All existing Echo Music features are kept intact; new
features (Universal Adaptive Sound, AI DJ / Vikram Brain 2.0, song
understanding, India-first, karaoke, shared listening, plugin API) are added
in new modules only.

## Upstream
- Repository: https://github.com/EchoMusicApp/Echo-Music
- Cloned into: `Echo-Music/` (shallow, depth-1, single-branch clone — see AUDIT.md)
- Upstream tip commit: `08b7708bd393f99bbc92914fe9dd55eaad174191`
  ("chore(android): bump version to 1.4.10 (171)", 2026-11-28)
- License: **GPL-3.0** — the `LICENSE` file is preserved untouched.
- Upstream project is strictly non-commercial / educational and personal use.
  This fork is likewise **non-commercial**: it must not be sold as a closed
  paid app, and any distributed version must stay open-source under GPL-3.0.

## Credit (the only place the Echo name remains, by design)
> Based on Echo Music by EchoMusicApp, GPL-3.0.

Original copyright / attribution notices inside source files are NOT removed
(GPL-3.0 requires they stay). User-facing strings are rebranded to
"Vikram Music" / "Vikram Connect" / "Vikram Brain" / "Vikram Find" — see
AUDIT.md for the rename count once the rename is applied.

## New modules — ADDED 29 Nov 2026 (as an overlay, see Status)
Delivered in `vikram-music-additions/` (outside the clone — see
INTEGRATION.md for copy-in + wiring steps). Target package
`echo.music.iad1tya.vikram.*`:
- `sound/HeadphoneDatabase.kt` (268 lines) + `sound/AdaptiveSoundEngine.kt`
  (205 lines) + `sound/EqualizerPresets.kt` + `sound/AdaptiveSoundScreen.kt`
  — Universal Adaptive Sound for ALL Bluetooth buds/headphones (Sony, JBL,
  boAt, Noise, Samsung, AirPods, OnePlus, Realme, Skullcandy, Sennheiser,
  Bose, Nothing, Redmi/Mi, Oppo, pTron, Generic buds/over-ear/neckband).
- `aidj/AiDjEngine.kt`, `aidj/SongUnderstanding.kt` — AI DJ / Vikram Brain 2.0.
- `india/IndiaFirst.kt` — Telugu/Tamil/Hindi, regional charts, low-data mode.
- `lyrics/KaraokeMode.kt` — karaoke mode reusing synced-lyrics data
  (pitch guide is a clearly-marked stub).
- `shared/SharedListening.kt` — local Wi-Fi shared queue, on top of the
  app's existing Listen Together transport (not a replacement).
- `plugins/PluginApi.kt` — plugin interface (AudioSource, LyricsProvider,
  AiModel) + registry + one example stub.
- `INTEGRATION.md` + `REBRAND.md` — copy-in/wiring steps and the exact
  rebrand apply-list.

## Status (29 Nov 2026)
**User approved processing the clone — but the clone still was NOT edited
in this VM.** The cloned tree failed an execution-risk check (hooks /
Gradle scripts can run code), so in this VM I did not run git inside it,
did not edit/delete any file inside it, and did not run any build. All new
work was delivered as an overlay in `vikram-music-additions/` and the
rebrand as an apply-list in `REBRAND.md`, to be applied in Android Studio.
No APK was built here (no Android SDK in this VM) and nothing was tested
on a phone. See AUDIT.md for the full honest record.
