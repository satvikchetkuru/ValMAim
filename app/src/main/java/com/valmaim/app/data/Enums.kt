package com.valmaim.app.data

enum class Preset(val label: String) {
    SNAPPY("Snappy"),
    BALANCED("Balanced"),
    STEALTH("Stealth"),
    CUSTOM("Custom")
}

enum class DetectionLayer(val label: String) {
    COLOR("Colour"),
    MODEL("Model"),
    HYBRID("Hybrid")
}

enum class LogLevel(val label: String) {
    ERROR("Error"),
    WARN("Warn"),
    INFO("Info"),
    DEBUG("Debug")
}

data class WeaponProfile(
    val name: String = "Classic",
    val scopeMultiplier: Float = 0.45f
)
