package com.valmaim.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.SettingsStore

private data class CardSpec(
    val key: String,
    val title: String,
    val summary: (AimSettings) -> String,
    val body: @Composable (SettingsStore, AimSettings) -> Unit
)

private val AIM_CARDS = listOf(
    CardSpec("preset", "Preset", { it.preset.label }) { s, v -> SettingsPreset(s, v) },
    CardSpec("aim", "Aim", {
        "Strength %.2f · Reach ${it.reach.toInt()} · Smooth %.2f".format(it.strength, it.smoothing)
    }) { s, v -> SettingsAim(s, v) },
    CardSpec("trigger", "Trigger", { if (it.holdToArm) "Hold to arm" else "Arm delay ${it.armDelay} ms" }) { s, v -> SettingsTrigger(s, v) },
    CardSpec("target", "Target", { "Stickiness ${it.lockStickiness} ms · conf %.2f".format(it.minConfidence) }) { s, v -> SettingsTarget(s, v) },
    CardSpec("feel", "Feel", { "Prediction ${it.prediction} · reaction ${it.reactionDelay} ms" }) { s, v -> SettingsFeel(s, v) },
    CardSpec("fire", "Fire", { if (it.fireWhenSettled) "Tap when settled" else "Tap off" }) { s, v -> SettingsFire(s, v) },
    CardSpec("weapons", "Weapons", { "Scope %.2f".format(it.scopeMultiplier) }) { s, v -> SettingsWeapons(s, v) }
)

private val SYSTEM_CARDS = listOf(
    CardSpec("performance", "Performance", { "${it.captureWidth} px @ ${it.captureRate} fps" }) { s, v -> SettingsPerformance(s, v) },
    CardSpec("overlay", "Overlay", { "Opacity %.2f".format(it.bubbleOpacity) }) { s, v -> SettingsOverlay(s, v) },
    CardSpec("diagnostics", "Diagnostics & calibration", { "Latency, dumps, calibrate" }) { s, v -> SettingsDiagnostics(s, v) }
)

private val DATA_CARDS = listOf(
    CardSpec("recording", "Recording", { if (it.recordClips) "On · ${it.clipLength} s" else "Off" }) { s, v -> SettingsRecording(s, v) },
    CardSpec("data", "Backup & storage", { "Export, import, reset" }) { s, v -> SettingsData(s, v) }
)

@Composable
fun SettingsScreen(store: SettingsStore, settings: AimSettings) {
    var group by remember { mutableStateOf(0) }
    val open = remember { mutableStateMapOf<String, Boolean>() }

    val cards = when (group) {
        0 -> AIM_CARDS
        1 -> SYSTEM_CARDS
        else -> DATA_CARDS
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "SETTINGS",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp)
        )
        Text(
            "Everything applies live. Touching a dial switches the preset to Custom.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp, top = 2.dp)
        )

        Segmented(listOf("Aim", "System", "Data"), group) { group = it }

        LazyColumn {
            items(cards, key = { it.key }) { card ->
                val expanded = open[card.key] == true
                AccordionCard(
                    title = card.title,
                    summary = card.summary(settings),
                    expanded = expanded,
                    onToggle = { open[card.key] = !expanded }
                ) {
                    card.body(store, settings)
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}
