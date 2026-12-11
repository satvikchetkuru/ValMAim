package com.valmaim.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.DetectionLayer
import com.valmaim.app.data.LogLevel
import com.valmaim.app.data.Preset
import com.valmaim.app.data.SettingsStore

@Composable
fun SettingsScreen(store: SettingsStore, settings: AimSettings) {

    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            "SETTINGS",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp)
        )
        Text(
            "Everything applies live. Touching a dial switches the preset to Custom.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 4.dp)
        )

        SectionHeader("Preset")
        ChipRow(
            label = "Preset",
            info = "Snappy pulls fast and hard. Balanced is calmer. Stealth is slow and quiet so it looks more human. Touching any dial makes it Custom.",
            options = listOf("Snappy", "Balanced", "Stealth", "Custom"),
            selected = settings.preset.ordinal,
            onSelect = { index -> store.applyPreset(Preset.entries[index]) }
        )

        SectionHeader("Aim")
        SliderRow("Strength", "How hard the crosshair is pulled. Higher is faster and snappier. Too high overshoots.", settings.strength, 0.2f..1.2f, decimals = 2) { v -> edit { it.copy(strength = v) } }
        SliderRow("Settle distance", "How close counts as on target. Inside this the pull stops. Bigger is calmer, smaller is more precise.", settings.settleDistance, 0f..12f) { v -> edit { it.copy(settleDistance = v) } }
        SliderRow("Smoothing", "Smears the motion over several frames. Higher is smoother but laggier.", settings.smoothing, 0f..0.9f, decimals = 2) { v -> edit { it.copy(smoothing = v) } }
        SliderRow("Max step", "Hard cap on how far the finger may travel in one frame. Stops flings.", settings.maxStep, 40f..240f) { v -> edit { it.copy(maxStep = v) } }
        SliderRow("Reach", "Only enemies inside this radius from the crosshair are considered.", settings.reach, 80f..300f) { v -> edit { it.copy(reach = v) } }
        SliderRow("Head offset", "Where in the box to aim. 0 is the feet, 1 is the head.", settings.headOffset, 0f..1f, decimals = 2) { v -> edit { it.copy(headOffset = v) } }
        ToggleRow("Vertical only", "Leaves the horizontal aim alone and only corrects height.", settings.verticalOnly) { v -> edit { it.copy(verticalOnly = v) } }

        SectionHeader("Trigger")
        ToggleRow("Hold to arm", "Arms while the bubble is held and releases when you let go.", settings.holdToArm) { v -> edit { it.copy(holdToArm = v) } }
        SliderRow("Arm delay", "Wait before the first press after arming. Gives the game time to settle.", settings.armDelay.toFloat(), 0f..400f) { v -> edit { it.copy(armDelay = v.toInt()) } }
        ToggleRow("Panic long press", "Long pressing the bubble lifts the finger at once. Keep this on.", settings.panicLongPress) { v -> edit { it.copy(panicLongPress = v) } }
        ToggleRow("Auto-arm on round", "Arms itself when a new round starts and nothing is on screen.", settings.autoArmOnRound) { v -> edit { it.copy(autoArmOnRound = v) } }

        SectionHeader("Target")
        SliderRow("Lock stickiness", "How long the app keeps the same target before it may switch. Longer is steadier.", settings.lockStickiness.toFloat(), 0f..600f) { v -> edit { it.copy(lockStickiness = v.toInt()) } }
        ToggleRow("Prefer nearest", "Picks whichever enemy is closest to the crosshair.", settings.preferNearest) { v -> edit { it.copy(preferNearest = v) } }
        ToggleRow("Prefer closest", "Picks the biggest enemy, meaning the one physically nearest to you.", settings.preferClosest) { v -> edit { it.copy(preferClosest = v) } }
        ToggleRow("Ignore covered", "Drops boxes hidden inside another box so a body behind a body is not picked.", settings.ignoreCovered) { v -> edit { it.copy(ignoreCovered = v) } }
        SliderRow("Min confidence", "How sure a detection must be before it is used.", settings.minConfidence, 0.3f..0.95f, decimals = 2) { v -> edit { it.copy(minConfidence = v) } }

        SectionHeader("Feel")
        SliderRow("Movement prediction", "Leads a moving enemy slightly so the pull lands ahead of them.", settings.prediction.toFloat(), 0f..60f) { v -> edit { it.copy(prediction = v.toInt()) } }
        SliderRow("Wobble", "Adds a slow sway so the motion is not perfectly straight.", settings.wobble, 0f..1f, decimals = 2) { v -> edit { it.copy(wobble = v) } }
        ToggleRow("Micro jitter", "Tiny random offsets so the pull never looks mechanical.", settings.microJitter) { v -> edit { it.copy(microJitter = v) } }
        SliderRow("Reaction delay", "Pause after the target changes before the pull starts.", settings.reactionDelay.toFloat(), 0f..200f) { v -> edit { it.copy(reactionDelay = v.toInt()) } }

        SectionHeader("Fire")
        ToggleRow("Tap when settled", "Taps the screen once the crosshair is settled on target.", settings.fireWhenSettled) { v -> edit { it.copy(fireWhenSettled = v) } }
        SliderRow("Fire hold", "How long the tap stays pressed.", settings.fireHold.toFloat(), 10f..120f) { v -> edit { it.copy(fireHold = v.toInt()) } }
        SliderRow("Recoil pull", "Nudges down after a shot to fight kick.", settings.recoilPull.toFloat(), 0f..40f) { v -> edit { it.copy(recoilPull = v.toInt()) } }
        SliderRow("Burst limit", "Maximum taps before it stops and waits for a new target.", settings.burstLimit.toFloat(), 1f..10f) { v -> edit { it.copy(burstLimit = v.toInt()) } }

        SectionHeader("Performance")
        ChipRow(
            "Capture rate",
            "Frames per second read from the screen. Lower saves battery and heat.",
            listOf("30", "60", "120"),
            listOf(30, 60, 120).indexOf(settings.captureRate).coerceAtLeast(1),
            { i -> edit { it.copy(captureRate = listOf(30, 60, 120)[i]) } }
        )
        ChipRow(
            "Capture width",
           
