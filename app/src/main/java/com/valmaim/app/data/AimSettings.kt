package com.valmaim.app.data

data class AimSettings(
    val strength: Float = 0.62f,
    val settleDistance: Float = 2f,
    val smoothing: Float = 0.30f,
    val maxStep: Float = 170f,
    val reach: Float = 165f,
    val headOffset: Float = 0.30f,
    val verticalOnly: Boolean = false,

    val holdToArm: Boolean = false,
    val armDelay: Int = 60,
    val panicLongPress: Boolean = true,
    val autoArmOnRound: Boolean = false,

    val lockStickiness: Int = 400,
    val preferNearest: Boolean = true,
    val preferClosest: Boolean = false,
    val ignoreCovered: Boolean = true,
    val minConfidence: Float = 0.45f,

    val prediction: Int = 22,
    val wobble: Float = 0.18f,
    val microJitter: Boolean = true,
    val reactionDelay: Int = 35,

    val fireWhenSettled: Boolean = false,
    val fireHold: Int = 40,
    val recoilPull: Int = 0,
    val burstLimit: Int = 3,

    val captureRate: Int = 60,
    val captureWidth: Int = 720,
    val frameSkip: Int = 0,
    val thermalGuard: Boolean = true,
    val detectionLayer: DetectionLayer = DetectionLayer.HYBRID,
    val modelName: String = "model.tflite",

    val bubbleX: Int = 40,
    val bubbleY: Int = 420,
    val gearX: Int = 40,
    val gearY: Int = 300,
    val bubbleOpacity: Float = 0.70f,
    val ghostDuringFire: Boolean = true,
    val drawBoxes: Boolean = true,
    val drawReachRing: Boolean = false,
    val boxColor: Int = 0xFFFF4655.toInt(),

    val recordClips: Boolean = false,
    val clipLength: Int = 20,
    val bufferMb: Int = 2048,
    val flagForTraining: Boolean = false,
    val replaySpeed: Float = 0.25f,
    val purgeAfterAccept: Boolean = true,

    val profiles: List<WeaponProfile> = listOf(
        WeaponProfile("Classic", 0.45f),
        WeaponProfile("Sheriff", 0.45f),
        WeaponProfile("Vandal", 0.45f),
        WeaponProfile("Phantom", 0.45f),
        WeaponProfile("Operator", 0.45f)
    ),
    val activeProfile: Int = 0,
    val scopeMultiplier: Float = 0.45f,
    val autoSwitchOnPickup: Boolean = true,

    val showLatency: Boolean = true,
    val dropAlarm: Boolean = true,
    val logLevel: LogLevel = LogLevel.INFO,

    val preset: Preset = Preset.SNAPPY
) {
    companion object {
        fun forPreset(preset: Preset): AimSettings {
            val base = AimSettings()
            return when (preset) {
                Preset.SNAPPY -> base.copy(preset = Preset.SNAPPY)
                Preset.BALANCED -> base.copy(
                    strength = 0.50f,
                    smoothing = 0.55f,
                    settleDistance = 4f,
                    prediction = 12,
                    reactionDelay = 70,
                    maxStep = 120f,
                    preset = Preset.BALANCED
                )
                Preset.STEALTH -> base.copy(
                    strength = 0.38f,
                    smoothing = 0.75f,
                    settleDistance = 6f,
                    prediction = 8,
                    reactionDelay = 110,
                    wobble = 0.35f,
                    preset = Preset.STEALTH
                )
                Preset.CUSTOM -> base.copy(preset = Preset.CUSTOM)
            }
        }
    }
}
