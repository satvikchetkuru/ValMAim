package com.valmaim.app.ui

import androidx.compose.runtime.Composable
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.DetectionLayer
import com.valmaim.app.data.SettingsStore

@Composable
fun SettingsFeel(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    SliderRow("Movement prediction", "Leads a moving enemy slightly so the pull lands ahead of them.", settings.prediction.toFloat(), 0f..60f) { v -> edit { it.copy(prediction = v.toInt()) } }
    SliderRow("Wobble", "Adds a slow sway so the motion is not perfectly straight.", settings.wobble, 0f..1f, decimals = 2) { v -> edit { it.copy(wobble = v) } }
    ToggleRow("Micro jitter", "Tiny random offsets so the pull never looks mechanical.", settings.microJitter) { v -> edit { it.copy(microJitter = v) } }
    SliderRow("Reaction delay", "Pause after the target changes before the pull starts.", settings.reactionDelay.toFloat(), 0f..200f) { v -> edit { it.copy(reactionDelay = v.toInt()) } }
}

@Composable
fun SettingsFire(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

    ToggleRow("Tap when settled", "Taps the screen once the crosshair is settled on target.", settings.fireWhenSettled) { v -> edit { it.copy(fireWhenSettled = v) } }
    SliderRow("Fire hold", "How long the tap stays pressed.", settings.fireHold.toFloat(), 10f..120f) { v -> edit { it.copy(fireHold = v.toInt()) } }
    SliderRow("Recoil pull", "Nudges down after a shot to fight kick.", settings.recoilPull.toFloat(), 0f..40f) { v -> edit { it.copy(recoilPull = v.toInt()) } }
    SliderRow("Burst limit", "Maximum taps before it stops and waits for a new target.", settings.burstLimit.toFloat(), 1f..10f) { v -> edit { it.copy(burstLimit = v.toInt()) } }
}

@Composable
fun SettingsPerformance(store: SettingsStore, settings: AimSettings) {
    fun edit(block: (AimSettings) -> AimSettings) = store.update(block)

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
    SliderRow("Frame skip", "Skips this many frames before each detection. Saves heat, adds lag.", settings.frameSkip.toFloat(), 0f..5f) { v -> edit { it.copy(frameSkip = v.toInt()) } }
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
}
