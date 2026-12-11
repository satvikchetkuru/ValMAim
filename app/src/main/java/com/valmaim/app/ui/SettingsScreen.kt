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
        SliderRow("Arm delay", "Wait before the first press after arming. Gives the game time to settle.", settings.armDelay, 0f..400f) { v -> edit { it.copy(armDelay = v.toInt()) } }
        ToggleRow("Panic long press", "Long pressing the bubble lifts the finger at once. Keep this on.", settings.panicLongPress) { v -> edit { it.copy(panicLongPress = v) } }
        ToggleRow("Auto-arm on round", "Arms itself when a new round starts and nothing is on screen.", settings.autoArmOnRound) { v -> edit { it.copy(autoArmOnRound = v) } }

        SectionHeader("Target")
        SliderRow("Lock stickiness", "How long the app keeps the same target before it may switch. Longer is steadier.", settings.lockStickiness, 0f..600f) { v -> edit { it.copy(lockStickiness = v.toInt()) } }
        ToggleRow("Prefer nearest", "Picks whichever enemy is closest to the crosshair.", settings.preferNearest) { v -> edit { it.copy(preferNearest = v) } }
        ToggleRow("Prefer closest", "Picks the biggest enemy, meaning the one physically nearest to you.", settings.preferClosest) { v -> edit { it.copy(preferClosest = v) } }
        ToggleRow("Ignore covered", "Drops boxes hidden inside another box so a body behind a body is not picked.", settings.ignoreCovered) { v -> edit { it.copy(ignoreCovered = v) } }
        SliderRow("Min confidence", "How sure a detection must be before it is used.", settings.minConfidence, 0.3f..0.95f, decimals = 2) { v -> edit { it.copy(minConfidence = v) } }

        SectionHeader("Feel")
        SliderRow("Movement prediction", "Leads a moving enemy slightly so the pull lands ahead of them.", settings.prediction, 0f..60f) { v -> edit { it.copy(prediction = v.toInt()) } }
        SliderRow("Wobble", "Adds a slow sway so the motion is not perfectly straight.", settings.wobble, 0f..1f, decimals = 2) { v -> edit { it.copy(wobble = v) } }
        ToggleRow("Micro jitter", "Tiny random offsets so the pull never looks mechanical.", settings.microJitter) { v -> edit { it.copy(microJitter = v) } }
        SliderRow("Reaction delay", "Pause after the target changes before the pull starts.", settings.reactionDelay, 0f..200f) { v -> edit { it.copy(reactionDelay = v.toInt()) } }

        SectionHeader("Fire")
        ToggleRow("Tap when settled", "Taps the screen once the crosshair is settled on target.", settings.fireWhenSettled) { v -> edit { it.copy(fireWhenSettled = v) } }
        SliderRow("Fire hold", "How long the tap stays pressed.", settings.fireHold, 10f..120f) { v -> edit { it.copy(fireHold = v.toInt()) } }
        SliderRow("Recoil pull", "Nudges down after a shot to fight kick.", settings.recoilPull, 0f..40f) { v -> edit { it.copy(recoilPull = v.toInt()) } }
        SliderRow("Burst limit", "Maximum taps before it stops and waits for a new target.", settings.burstLimit, 1f..10f) { v -> edit { it.copy(burstLimit = v.toInt()) } }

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
            "Resolution the screen is read at. Smaller is faster, bigger sees further.",
            listOf("360", "480", "720"),
            listOf(360, 480, 720).indexOf(settings.captureWidth).coerceAtLeast(2),
            { i -> edit { it.copy(captureWidth = listOf(360, 480, 720)[i]) } }
        )
        SliderRow("Frame skip", "Skips this many frames before each detection. Saves heat, adds lag.", settings.frameSkip, 0f..5f) { v -> edit { it.copy(frameSkip = v.toInt()) } }
        ToggleRow("Thermal guard", "Halves the capture rate and drops resolution when the phone warms up.", settings.thermalGuard) { v -> edit { it.copy(thermalGuard = v) } }
        ChipRow(
            "Detection layer",
            "Colour uses red outlines only. Model uses a neural net from your files. Hybrid runs both.",
            listOf("Colour", "Model", "Hybrid"),
            settings.detectionLayer.ordinal,
            { i -> edit { it.copy(detectionLayer = DetectionLayer.entries[i]) } }
        )
        ActionRow(
            "Model file",
            "Place model.tflite in the app files folder. Without it the app runs colour-only.",
            settings.modelName,
            {}
        )

        SectionHeader("Overlay")
        SliderRow("Bubble opacity", "How solid the bubble looks. Lower is less distracting.", settings.bubbleOpacity, 0.2f..1f, decimals = 2) { v -> edit { it.copy(bubbleOpacity = v) } }
        ToggleRow("Ghost during fire", "Fades the bubble while the app is tapping.", settings.ghostDuringFire) { v -> edit { it.copy(ghostDuringFire = v) } }
        ToggleRow("Draw boxes", "Draws a box around each detected enemy.", settings.drawBoxes) { v -> edit { it.copy(drawBoxes = v) } }
        ToggleRow("Draw reach ring", "Shows the reach limit as a faint circle.", settings.drawReachRing) { v -> edit { it.copy(drawReachRing = v) } }

        SectionHeader("Recording")
        ToggleRow("Record clips", "Keeps a rolling buffer of frames with detections for review.", settings.recordClips) { v -> edit { it.copy(recordClips = v) } }
        SliderRow("Clip length", "Seconds kept before the oldest frames roll off.", settings.clipLength, 10f..60f) { v -> edit { it.copy(clipLength = v.toInt()) } }
        SliderRow("Buffer", "Total megabytes of clips kept on disk. Oldest folders go first.", settings.bufferMb, 500f..4096f) { v -> edit { it.copy(bufferMb = v.toInt()) } }
        ToggleRow("Flag for training", "Marks the current clip as worth keeping.", settings.flagForTraining) { v -> edit { it.copy(flagForTraining = v) } }
        SliderRow("Replay speed", "Playback speed used when reviewing clips.", settings.replaySpeed, 0.1f..1f, decimals = 2) { v -> edit { it.copy(replaySpeed = v) } }
        ToggleRow("Purge after accept", "Deletes a clip once you mark it accepted.", settings.purgeAfterAccept) { v -> edit { it.copy(purgeAfterAccept = v) } }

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

        Spacer(Modifier.height(40.dp))
    }
}
