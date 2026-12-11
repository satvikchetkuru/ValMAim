package com.valmaim.app.ui

import androidx.compose.runtime.Composable
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.LogLevel
import com.valmaim.app.data.SettingsStore

@Composable
fun SettingsOverlayRecording(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    SectionHeader("Overlay")
    SliderRow("Bubble opacity", "How solid the bubble looks. Lower is less distracting.", settings.bubbleOpacity, 0.2f..1f, decimals = 2) { v -> edit { it.copy(bubbleOpacity = v) } }
    ToggleRow("Ghost during fire", "Fades the bubble while the app is tapping.", settings.ghostDuringFire) { v -> edit { it.copy(ghostDuringFire = v) } }
    ToggleRow("Draw boxes", "Draws a box around each detected enemy.", settings.drawBoxes) { v -> edit { it.copy(drawBoxes = v) } }
    ToggleRow("Draw reach ring", "Shows the reach limit as a faint circle.", settings.drawReachRing) { v -> edit { it.copy(drawReachRing = v) } }

    SectionHeader("Recording")
    ToggleRow("Record clips", "Keeps a rolling buffer of frames with detections for review.", settings.recordClips) { v -> edit { it.copy(recordClips = v) } }
    SliderRow("Clip length", "Seconds kept before the oldest frames roll off.", settings.clipLength.toFloat(), 10f..60f) { v -> edit { it.copy(clipLength = v.toInt()) } }
    SliderRow("Buffer", "Total megabytes of clips kept on disk. Oldest folders go first.", settings.bufferMb.toFloat(), 500f..4096f) { v -> edit { it.copy(bufferMb = v.toInt()) } }
    ToggleRow("Flag for training", "Marks the current clip as worth keeping.", settings.flagForTraining) { v -> edit { it.copy(flagForTraining = v) } }
    SliderRow("Replay speed", "Playback speed used when reviewing clips.", settings.replaySpeed, 0.1f..1f, decimals = 2) { v -> edit { it.copy(replaySpeed = v) } }
    ToggleRow("Purge after accept", "Deletes a clip once you mark it accepted.", settings.purgeAfterAccept) { v -> edit { it.copy(purgeAfterAccept = v) } }
}

@Composable
fun SettingsWeaponsDiag(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    SectionHeader("Weapons")
    SliderRow("Scope multiplier", "How much the pull is reduced while scoped.", settings.scopeMultiplier, 0.1f..1f, decimals = 2) { v -> edit { it.copy(scopeMultiplier = v) } }
    ToggleRow("Auto switch on pickup", "Switches to a weapon profile when the game shows that weapon.", settings.autoSwitchOnPickup) { v -> edit { it.copy(autoSwitchOnPickup = v) } }
    ActionRow(
        "Active profile",
        "Which weapon profile is in use.",
        settings.profiles.getOrNull(settings.activeProfile)?.name ?: "None",
        {}
    )

    SectionHeader("Diagnostics")
    ToggleRow("Show latency", "Draws the pipeline latency under the bubble.", settings.showLatency) { v -> edit { it.copy(showLatency = v) } }
    ToggleRow("Dropped frame alarm", "Warns when frames are being thrown away faster than they are used.", settings.dropAlarm) { v -> edit { it.copy(dropAlarm = v) } }
    ChipRow(
        "Log level",
        "How much the app writes to the log.",
        listOf("Error", "Warn", "Info", "Debug"),
        settings.logLevel.ordinal,
        { i -> edit { it.copy(logLevel = LogLevel.entries[i]) } }
    )
}
