package com.valmaim.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AimSettings> = _state.asStateFlow()

    private fun load(): AimSettings {
        val raw = prefs.getString(KEY, null) ?: return AimSettings()
        return runCatching { aimSettingsFromJson(JSONObject(raw)) }.getOrDefault(AimSettings())
    }

    private fun persist(s: AimSettings) {
        prefs.edit().putString(KEY, s.toJson().toString()).apply()
    }

    fun update(block: (AimSettings) -> AimSettings) {
        val next = block(_state.value).copy(preset = Preset.CUSTOM)
        _state.value = next
        persist(next)
    }

    fun setDirect(next: AimSettings) {
        _state.value = next
        persist(next)
    }

    fun applyPreset(preset: Preset) {
        val next = AimSettings.forPreset(preset)
        _state.value = next
        persist(next)
    }

    fun setBubble(x: Int, y: Int) {
        val next = _state.value.copy(bubbleX = x, bubbleY = y)
        _state.value = next
        persist(next)
    }

    fun setGear(x: Int, y: Int) {
        val next = _state.value.copy(gearX = x, gearY = y)
        _state.value = next
        persist(next)
    }

    companion object {
        private const val PREFS = "valmaim_settings"
        private const val KEY = "aim_settings_v1"
    }
}
