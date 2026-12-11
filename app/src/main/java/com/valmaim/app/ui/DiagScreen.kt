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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Holder
import com.valmaim.app.record.Recorder
import com.valmaim.app.tune.Calibrator
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

@Composable
fun DiagScreen(settings: AimSettings) {
    var latency by remember { mutableStateOf(0f) }
    var dropped by remember { mutableStateOf(0L) }
    var boxes by remember { mutableStateOf(0) }
    var thermal by remember { mutableStateOf(0) }
    var calState by remember { mutableStateOf("idle") }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("DIAGNOSTICS", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))

        Metric("Latency", "%.1f ms".format(latency))
        Metric("Dropped frames", dropped.toString())
        Metric("Boxes this frame", boxes.toString())
        Metric("Thermal status", thermal.toString())
        Metric("Sessions on disk", recorder.sessions().toString())
        Metric("Storage used", "${recorder.totalMb()} MB")

        Spacer(Modifier.height(18.dp))
        Text("CALIBRATION", style = MaterialTheme.typography.labelSmall, color = Theme.Accent)
        Spacer(Modifier.height(6.dp))
        Text(
            "Stand still on a textured wall. Grab the patch, swipe 600 px in one motion, then measure.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton("Grab patch") {
                val frame = Holder.engine?.lastFrame
                if (frame == null) {
                    message = "No frame yet. Start capture first."
                } else {
                    val ok = Calibrator.begin(frame)
                    calState = if (ok) "armed" else "failed"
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
                        calState = "failed"
                    } else {
                        Holder.engine?.applyMagnification(mag)
                        message = "Magnification %.2f saved.".format(mag)
                        calState = "done"
                    }
                }
            }
            SmallButton("Cancel") {
                Calibrator.cancel()
                calState = "idle"
                message = "Cancelled."
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "state: $calState",
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        )
        if (message.isNotEmpty()) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = Theme.Confirm)
        }

        Spacer(Modifier.height(18.dp))
        Text("CAPTURE DUMP", style = MaterialTheme.typography.labelSmall, color = Theme.Accent)
        Spacer(Modifier.height(6.dp))
        SmallButton("Dump current frame") {
            val frame = Holder.engine?.lastFrame
            if (frame == null) {
                message = "Nothing to dump."
            } else {
                message = "Saved to ${dump(frame)}"
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("STORAGE", style = MaterialTheme.typography.labelSmall, color = Theme.Accent)
        Spacer(Modifier.height(6.dp))
        SmallButton("Purge all clips") {
            recorder.purgeAll()
            message = "Clips purged."
        }
        Spacer(Modifier.height(6.dp))
        SmallButton("Flag current clip") {
            recorder.flagForTraining(settings.flagForTraining)
            message = "Flagged."
        }

        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun Metric(label: String, value: String) {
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
