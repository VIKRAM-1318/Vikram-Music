package echo.music.iad1tya.vikram.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * "Adaptive Sound" Settings screen for Vikram Music.
 *
 * WIRING NOTE (read before use in Android Studio): this is a UI shell
 * over [AdaptiveSoundEngine] and [HeadphoneDatabase]. The host app must
 * supply the connected Bluetooth device name (from its existing
 * BluetoothUtils), the stored hearing profile, and a callback that hands
 * the resolved [TenBandEq] to the app's existing equalizer
 * (EQViewModel / DspController). Nothing here talks to the DSP directly.
 * Verify in Android Studio — this file was NOT compiled in this VM
 * (no Android SDK here).
 */
@Composable
fun AdaptiveSoundScreen(
    bluetoothDeviceName: String?,
    hearingProfile: AdaptiveSoundEngine.HearingProfile?,
    onApplyEq: (TenBandEq) -> Unit,
    modifier: Modifier = Modifier,
) {
    var adaptiveEnabled by remember { mutableStateOf(true) }
    var selectedPresetId by remember { mutableStateOf(EqualizerPresets.FLAT.id) }
    var context by remember { mutableStateOf(AdaptiveSoundEngine.ListeningContext.NORMAL) }

    val resolved = remember(bluetoothDeviceName, hearingProfile, selectedPresetId, context, adaptiveEnabled) {
        if (!adaptiveEnabled) {
            null
        } else {
            AdaptiveSoundEngine.resolveEqForDevice(
                bluetoothName = bluetoothDeviceName,
                hearing = hearingProfile,
                context = context,
                presetId = selectedPresetId,
            )
        }
    }

    LazyColumn(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Adaptive Sound")
            Text(
                "Tuned for your headphones — any brand. " +
                    "Detected: ${resolved?.profile?.label ?: "No Bluetooth device"} " +
                    "(match: ${((resolved?.matchConfidence ?: 0f) * 100).toInt()}%).",
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Adaptive Sound")
                Switch(checked = adaptiveEnabled, onCheckedChange = { adaptiveEnabled = it })
            }
        }
        item {
            Text("Preset")
        }
        items(EqualizerPresets.all) { preset ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(preset.label)
                Button(onClick = { selectedPresetId = preset.id }) {
                    Text(if (preset.id == selectedPresetId) "Selected" else "Use")
                }
            }
        }
        item {
            Text("Context")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in AdaptiveSoundEngine.ListeningContext.entries) {
                    Button(onClick = { context = option }) {
                        Text(option.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                }
            }
        }
        item {
            val sound = resolved
            if (sound != null) {
                Text("Safe volume cap: ${sound.safeVolumePercent}%")
                Text("Applied: ${sound.appliedLayers.joinToString(", ")}")
                Button(onClick = { onApplyEq(sound.eq) }) {
                    Text("Apply to equalizer")
                }
            }
        }
        item {
            // Hearing test entry point: the test itself plays tones through
            // the existing player; answers feed AdaptiveSoundEngine.profileFromAnswers.
            Text("Hearing test: 60 seconds, 6 tones. Start it from the player screen.")
            Slider(value = 0.5f, onValueChange = {})
        }
    }
}
