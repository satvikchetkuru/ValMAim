package com.valmaim.app.record

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Box
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Recorder(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionDir: File? = null
    private var index = 0
    private var lastWrite = 0L
    private var lastCleanup = 0L

    fun release() {
        sessionDir = null
        index = 0
    }

    fun offer(frame: Bitmap, boxes: List<Box>, settings: AimSettings) {
        if (!settings.recordClips) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastWrite < 80L) return
        lastWrite = now

        val dir = ensureSession()
        val scaled = Bitmap.createScaledBitmap(
            frame,
            (frame.width * 480f / frame.height).toInt().coerceAtLeast(1),
            480,
            true
        )

        val frameIndex = index++
        scope.launch {
            runCatching {
                File(dir, "f%05d.jpg".format(frameIndex)).outputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                }
                File(dir, "f%05d.json".format(frameIndex))
                    .writeText(boxesJson(boxes, frame.width, frame.height))
            }.onFailure { Log.w(TAG, "write failed", it) }
            if (!scaled.isRecycled) scaled.recycle()
            if (now - lastCleanup > 20_000L) {
                lastCleanup = now
                enforceCap(settings.bufferMb)
                trimToLength(dir, settings.clipLength)
            }
        }
    }

    private fun ensureSession(): File {
        sessionDir?.let { if (it.isDirectory) return it }
        val root = root()
        if (!root.exists()) root.mkdirs()
        val dir = File(root, "s_${System.currentTimeMillis()}")
        dir.mkdirs()
        sessionDir = dir
        index = 0
        return dir
    }

    private fun root(): File = File(context.filesDir, "recordings")

    private fun boxesJson(boxes: List<Box>, width: Int, height: Int): String {
        val array = JSONArray()
        boxes.forEach { box ->
            array.put(
                JSONObject()
                    .put("x", box.left / width)
                    .put("y", box.top / height)
                    .put("w", box.width / width)
                    .put("h", box.height / height)
                    .put("c", box.confidence)
            )
        }
        return JSONObject()
            .put("w", width)
            .put("h", height)
            .put("boxes", array)
            .toString()
    }

    private fun trimToLength(dir: File, seconds: Int) {
        val maxFrames = seconds * 12
        val frames = dir.listFiles { f -> f.extension == "jpg" }?.sortedBy { it.name } ?: return
        if (frames.size <= maxFrames) return
        frames.take(frames.size - maxFrames).forEach { file ->
            file.delete()
            File(dir, file.nameWithoutExtension + ".json").delete()
        }
    }

    fun enforceCap(capMb: Int) {
        val root = root()
        val dirs = root.listFiles { f -> f.isDirectory }?.sortedBy { it.name } ?: return
        var total = dirs.sumOf { dirSize(it) }
        val cap = capMb.toLong() * 1024L * 1024L
        for (dir in dirs) {
            if (total <= cap) break
            val size = dirSize(dir)
            dir.deleteRecursively()
            total -= size
        }
    }

    private fun dirSize(dir: File): Long =
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun flagForTraining(flag: Boolean) {
        val dir = sessionDir ?: return
        val marker = File(dir, "FLAG_TRAINING")
        if (flag) marker.writeText("1") else marker.delete()
    }

    fun purgeAfterAccept(accept: Boolean) {
        val dir = sessionDir ?: return
        if (!accept) return
        File(dir, "ACCEPTED").writeText("1")
    }

    fun purgeAll() {
        root().deleteRecursively()
        release()
    }

    fun sessions(): Int = root().listFiles { f -> f.isDirectory }?.size ?: 0

    fun totalMb(): Long = dirSize(root()) / (1024L * 1024L)

    private companion object {
        const val TAG = "Recorder"
    }
}
