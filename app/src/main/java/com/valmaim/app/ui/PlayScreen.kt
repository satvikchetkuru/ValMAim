package com.valmaim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.valmaim.app.capture.CaptureService
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Holder
import com.valmaim.app.inject.ShizukuBridge
import com.valmaim.app.overlay.OverlayService
import kotlinx.coroutines.delay

@Composable
fun PlayScreen(
    settings: AimSettings,
    onFixShizuku: () -> Unit,
    onFixOverlay: () -> Unit,
    onFixCapture: () -> Unit,
    onFixNotifications: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopCapture: () -> Unit
) {
    var shizuku by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(false) }
    var capture by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            shizuku = ShizukuBridge.ready()
            overlay = OverlayService.running
            capture = CaptureService.running
            armed = Holder.armed
            delay(600)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("VALMAIM", style = MaterialTheme.typography.titleLarge, color = Theme.OnSurface)
        Text("on-device aim assist", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(20.dp))

        StateRow("Shizuku service", shizuku, "Fix", onFixShizuku)
        StateRow("Overlay permission", overlay, "Fix", onFixOverlay)
        StateRow("Screen capture", capture, if (capture) "Stop" else "Fix", {
            if (capture) onStopCapture() else onFixCapture()
        })

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlatButton("Notifications", onFixNotifications)
            if (!overlay) FlatButton("Start overlay", onStartOverlay)
        }

        Spacer(Modifier.height(22.dp))

        val ready = shizuku && overlay && capture
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (ready) Theme.SurfaceRaised else Theme.Surface,
                    RoundedCornerShape(4.dp)
                )
                .border(
                    1.dp,
                    if (ready) Theme.Accent else Theme.Outline,
                    RoundedCornerShape(4.dp)
                )
                .padding(18.dp)
        ) {
            Column {
                Text(
                    if (armed) "ARMED" else if (ready) "READY" else "NOT READY",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (armed) Theme.Accent else if (ready) Theme.Confirm else Theme.Muted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        armed -> "Tap the bubble again to release. Long press to panic."
                        ready -> "Tap the bubble to arm. Everything else is drawn over the game."
                        else -> "Resolve the grey rows above first."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("LIVE VALUES", style = MaterialTheme.typography.labelSmall, color = Theme.Accent)
        Spacer(Modifier.height(6.dp))
        ValueLine("Strength", "%.2f".format(settings.strength))
        ValueLine("Reach", "${settings.reach.toInt()} px")
        ValueLine("Smoothing", "%.2f".format(settings.smoothing))
        ValueLine("Preset", settings.preset.label)
        ValueLine("Layer", settings.detectionLayer.label)
        ValueLine("Capture", "${settings.captureWidth} px @ ${settings.captureRate} fps")

        Spacer(Modifier.height(18.dp))
        Text(
            "Long press the bubble at any moment to release the finger and disarm.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun StateRow(label: String, ok: Boolean, action: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(if (ok) Theme.Confirm else Theme.Muted)
        )
        Spacer(Modifier.size(10.dp))
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        FlatButton(action, onAction)
    }
}

@Composable
private fun FlatButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .background(Theme.SurfaceRaised, RoundedCornerShape(2.dp))
            .border(1.dp, Theme.Outline, RoundedCornerShape(2.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) Theme.OnSurface else Theme.Muted
        )
    }
}

@Composable
private fun ValueLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = Theme.LabelMedium),
            color = Theme.OnSurface
        )
    }
}
