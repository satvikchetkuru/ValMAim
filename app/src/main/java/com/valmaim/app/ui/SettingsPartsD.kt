package com.valmaim.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Holder
import com.valmaim.app.data.LogLevel
import com.valmaim.app.data.Preset
import com.valmaim.app.data.SettingsStore
import com.valmaim.app.record.Recorder
import com.valmaim.app.tune.Calibrator
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import com.valmaim.app.data.aimSettingsFromJson
import com.valmaim.app.data.toJson
@Composable
fun SettingsDiagnostics(store: SettingsStore, settings: AimSettings) {
    var latency by remember { mutableStateOf(0f) }
    var dropped by remember { mutableStateOf(0L) }
    var boxes by remember { mutableStateOf(0) }
    var thermal by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf("") }
    val recorder = remember { Recorder(ValMAimApp.ctx) }

    LaunchedEffect(Unit) {
        while (true) {
            val engine = Holder.engine
            latency = engine?.snapshot()?.latencyMs ?: 0f
            dropped = engine?.droppedFrames() ?: 0L
            boxes = engine?.targetCount() ?: 0
            thermal = engine?.thermalStatus() ?: 0
            delay(500)
        }
    }

    Metric("Latency", "%.1f ms".format(latency))
    Metric("Dropped frames", dropped.toString())
    Metric("Boxes this frame", boxes.toString())
    Metric("Thermal status", thermal.toString())

    ToggleRow("Show latency", "Draws the pipeline latency under the bubble.", settings.showLatency) { v ->
        store.update { it.copy(showLatency = v) }
    }
    ToggleRow("Dropped frame alarm", "Warns when frames are thrown away faster than they are used.", settings.dropAlarm) { v ->
        store.update { it.copy(dropAlarm = v) }
    }
    ChipRow(
        "Log level",
        "How much the app writes to the log.",
        listOf("Error", "Warn", "Info", "Debug"),
        settings.logLevel.ordinal,
        { i -> store.update { it.copy(logLevel = LogLevel.entries[i]) } }
    )

    Spacer(Modifier.height(8.dp))
    Text(
        "CALIBRATION",
        style = MaterialTheme.typography.labelSmall,
        color = Theme.Accent,
        modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
    )
    Text(
        "Stand still on a textured wall. Grab the patch, swipe 600 px in one motion, then measure.",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SmallButton("Grab patch") {
            val frame = Holder.engine?.lastFrame
            if (frame == null) {
                message = "No frame yet. Start capture first."
            } else {
                val ok = Calibrator.begin(frame)
                message = if (ok) "Patch grabbed. Swipe 600 px now." else "Frame too small."
            }
        }
        SmallButton("Measure") {
            val frame = Holder.engine?.lastFrame
            if (frame == null || !Calibrator.isArmed) {
                message = "Grab a patch first."
            } else {
                val mag = Calibrator.finish(frame)
                if (mag == null) {
                    message = "Patch not found. Try a busier wall."
                } else {
                    Holder.engine?.applyMagnification(mag)
                    message = "Magnification %.2f saved.".format(mag)
                }
            }
        }
        SmallButton("Cancel") {
            Calibrator.cancel()
            message = "Cancelled."
        }
    }
    if (message.isNotEmpty()) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = Theme.Confirm,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }

    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SmallButton("Dump frame") {
            val frame = Holder.engine?.lastFrame
            message = if (frame == null) "Nothing to dump." else "Saved to ${dump(frame)}"
        }
        SmallButton("Purge clips") {
            recorder.purgeAll()
            message = "Clips purged."
        }
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
fun SettingsData(store: SettingsStore, settings: AimSettings) {
    var message by remember { mutableStateOf("") }
    val recorder = remember { Recorder(ValMAimApp.ctx) }

    Metric("Clips on disk", recorder.sessions().toString())
    Metric("Storage used", "${recorder.totalMb()} MB")

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SmallButton("Export") {
            message = "Saved to ${export(settings)}"
        }
        SmallButton("Import") {
            val loaded = importSettings()
            if (loaded == null) {
                message = "No export found."
            } else {
                store.setDirect(loaded)
                message = "Settings imported."
            }
        }
        SmallButton("Reset") {
            store.applyPreset(Preset.SNAPPY)
            message = "Reset to Snappy."
        }
    }
    if (message.isNotEmpty()) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = Theme.Confirm,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(
            value,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            color = Theme.OnSurface
        )
    }
}

@Composable
private fun SmallButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(Theme.SurfaceRaised, RoundedCornerShape(2.dp))
            .border(1.dp, Theme.Outline, RoundedCornerShape(2.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Theme.OnSurface)
    }
}

private fun exportDir(): File = File(ValMAimApp.ctx.filesDir, "exports").apply { mkdirs() }

private fun export(settings: AimSettings): String {
    val file = File(exportDir(), "settings_${System.currentTimeMillis()}.json")
    runCatching { file.writeText(settings.toJson().toString()) }
    return file.name
}

private fun importSettings(): AimSettings? {
    val newest = exportDir().listFiles { f -> f.extension == "json" }
        ?.maxByOrNull { it.lastModified() }
        ?: return null
    return runCatching {
        aimSettingsFromJson(org.json.JSONObject(newest.readText()))
    }.getOrNull()
}

private fun dump(bitmap: Bitmap): String {
    val dir = File(ValMAimApp.ctx.filesDir, "dumps").apply { mkdirs() }
    val file = File(dir, "dump_${System.currentTimeMillis()}.jpg")
    runCatching {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
    }
    return file.name
}
