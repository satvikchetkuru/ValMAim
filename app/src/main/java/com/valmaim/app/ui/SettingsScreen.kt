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
import com.valmaim.app.data.SettingsStore

@Composable
fun SettingsScreen(store: SettingsStore, settings: AimSettings) {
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
        SettingsPresetAim(store, settings)
        SettingsTriggerTarget(store, settings)
        SettingsFeelFire(store, settings)
        SettingsPerformance(store, settings)
        SettingsOverlayRecording(store, settings)
        SettingsWeaponsDiag(store, settings)
        Spacer(Modifier.height(40.dp))
    }
}
