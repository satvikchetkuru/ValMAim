package com.valmaim.app.ui

import androidx.compose.runtime.Composable
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Preset
import com.valmaim.app.data.SettingsStore

@Composable
fun SettingsPreset(store: SettingsStore, settings: AimSettings) {
    ChipRow(
        "Preset",
        "Snappy pulls fast and hard. Balanced is calmer. Stealth is slow and quiet so it looks more human. Touching any dial makes it Custom.",
        listOf("Snappy", "Balanced", "Stealth", "Custom"),
        settings.preset.ordinal,
        { i -> store.applyPreset(Preset.entries[i]) }
    )
}

@Composable
fun SettingsAim(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    SliderRow("Strength", "How hard the crosshair is pulled. Higher is faster and snappier. Too high overshoots.", settings.strength, 0.2f..1.2f, decimals = 2) { v -> edit { it.copy(strength = v) } }
    SliderRow("Settle distance", "How close counts as on target. Inside this the pull stops. Bigger is calmer, smaller is more precise.", settings.settleDistance, 0f..12f) { v -> edit { it.copy(settleDistance = v) } }
    SliderRow("Smoothing", "Smears the motion over several frames. Higher is smoother but laggier.", settings.smoothing, 0f..0.9f, decimals = 2) { v -> edit { it.copy(smoothing = v) } }
    SliderRow("Max step", "Hard cap on how far the finger may travel in one frame. Stops flings.", settings.maxStep, 40f..240f) { v -> edit { it.copy(maxStep = v) } }
    SliderRow("Reach", "Only enemies inside this radius from the crosshair are considered.", settings.reach, 80f..300f) { v -> edit { it.copy(reach = v) } }
    SliderRow("Head offset", "Where in the box to aim. 0 is the feet, 1 is the head.", settings.headOffset, 0f..1f, decimals = 2) { v -> edit { it.copy(headOffset = v) } }
    ToggleRow("Vertical only", "Leaves the horizontal aim alone and only corrects height.", settings.verticalOnly) { v -> edit { it.copy(verticalOnly = v) } }
}

@Composable
fun SettingsTrigger(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    ToggleRow("Hold to arm", "Arms while the bubble is held and releases when you let go.", settings.holdToArm) { v -> edit { it.copy(holdToArm = v) } }
    SliderRow("Arm delay", "Wait before the first press after arming. Gives the game time to settle.", settings.armDelay.toFloat(), 0f..400f) { v -> edit { it.copy(armDelay = v.toInt()) } }
    ToggleRow("Panic long press", "Long pressing the bubble lifts the finger at once. Keep this on.", settings.panicLongPress) { v -> edit { it.copy(panicLongPress = v) } }
    ToggleRow("Auto-arm on round", "Arms itself when a new round starts and nothing is on screen.", settings.autoArmOnRound) { v -> edit { it.copy(autoArmOnRound = v) } }
}

@Composable
fun SettingsTarget(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    SliderRow("Lock stickiness", "How long the app keeps the same target before it may switch. Longer is steadier.", settings.lockStickiness.toFloat(), 0f..600f) { v -> edit { it.copy(lockStickiness = v.toInt()) } }
    ToggleRow("Prefer nearest", "Picks whichever enemy is closest to the crosshair.", settings.preferNearest) { v -> edit { it.copy(preferNearest = v) } }
    ToggleRow("Prefer closest", "Picks the biggest enemy, meaning the one physically nearest to you.", settings.preferClosest) { v -> edit { it.copy(preferClosest = v) } }
    ToggleRow("Ignore covered", "Drops boxes hidden inside another box so a body behind a body is not picked.", settings.ignoreCovered) { v -> edit { it.copy(ignoreCovered = v) } }
    SliderRow("Min confidence", "How sure a detection must be before it is used.", settings.minConfidence, 0.3f..0.95f, decimals = 2) { v -> edit { it.copy(minConfidence = v) } }
}
