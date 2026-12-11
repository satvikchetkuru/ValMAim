package com.valmaim.app.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.valmaim.app.data.Box
import com.valmaim.app.data.DetectionLayer
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object Detector {

    private const val MIN_HEIGHT_RATIO = 0.085f
    private const val MAX_HEIGHT_RATIO = 0.98f
    private const val MIN_ASPECT = 0.18f
    private const val MAX_ASPECT = 1.7f
    private const val IOU_THRESHOLD = 0.45f

    private var interpreter: Interpreter? = null
    private var gpuDelegate: GpuDelegate? = null
    private var modelSize = 320
    private var modelChannels = 3
    private var modelName: String? = null

    private val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))

    fun modelPresent(context: Context, name: String): Boolean =
        File(context.filesDir, name).isFile

    fun modelLoaded(name: String): Boolean = interpreter != null && modelName == name

    @Synchronized
    fun loadModel(context: Context, name: String): Boolean {
        if (modelLoaded(name)) return true
        closeModel()
        val file = File(context.filesDir, name)
        if (!file.isFile) return false

        val options = Interpreter.Options()
        options.setNumThreads(4)
        val compat = CompatibilityList()
        if (compat.isDelegateSupportedOnThisDevice) {
            runCatching {
                val delegate = GpuDelegate(compat.bestOptionsForThisDevice)
                gpuDelegate = delegate
                options.addDelegate(delegate)
            }
        }
        return runCatching {
            val created = Interpreter(file, options)
            val input = created.getInputTensor(0).shape()
            if (input.size == 4 && input[3] <= 4) {
                modelSize = max(input[1], input[2])
                modelChannels = input[3]
            } else if (input.size == 4) {
                modelSize = max(input[2], input[3])
                modelChannels = input[1]
            } else {
                modelSize = 320
                modelChannels = 3
            }
            interpreter = created
            modelName = name
            true
        }.getOrElse {
            closeModel()
            false
        }
    }

    @Synchronized
    fun closeModel() {
        runCatching { interpreter?.close() }
        runCatching { gpuDelegate?.close() }
        interpreter = null
        gpuDelegate = null
        modelName = null
    }

    fun detect(
        bitmap: Bitmap,
        layer: DetectionLayer,
        minConfidence: Float,
        context: Context,
        modelFile: String
    ): List<Box> {
        val results = ArrayList<Box>(16)
        val useModel = layer != DetectionLayer.COLOR
        if (useModel) {
            if (!modelLoaded(modelFile)) loadModel(context, modelFile)
            if (interpreter != null) {
                runCatching { results += detectModel(bitmap, minConfidence) }
            }
        }
        if (layer != DetectionLayer.MODEL || results.isEmpty()) {
            runCatching { results += detectColor(bitmap, minConfidence) }
        }
        return if (results.size > 1) nms(results) else results
    }

    private fun detectColor(bitmap: Bitmap, minConfidence: Float): List<Box> {
        val rgba = Mat()
        Utils.bitmapToMat(bitmap, rgba)
        val rgb = Mat()
        val hsv = Mat()
        val lowA = Mat()
        val lowB = Mat()
        val mask = Mat()
        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()

        try {
            Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)
            Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)

            Core.inRange(hsv, Scalar(0.0, 110.0, 90.0), Scalar(10.0, 255.0, 255.0), lowA)
            Core.inRange(hsv, Scalar(168.0, 110.0, 90.0), Scalar(180.0, 255.0, 255.0), lowB)
            Core.bitwise_or(lowA, lowB, mask)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kernel)
            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)

            val frameH = bitmap.height.toFloat()
            val minHeight = frameH * MIN_HEIGHT_RATIO
            val maxHeight = frameH * MAX_HEIGHT_RATIO
            val out = ArrayList<Box>(contours.size)

            contours.forEachIndexed { _, contour ->
                val rect: Rect = Imgproc.boundingRect(contour)
                val h = rect.height.toFloat()
                val w = rect.width.toFloat()
                if (h < minHeight || h > maxHeight) return@forEachIndexed
                if (w < 2f) return@forEachIndexed
                val aspect = w / h
                if (aspect < MIN_ASPECT || aspect > MAX_ASPECT) return@forEachIndexed
                val area = Imgproc.contourArea(contour)
                if (area < 40.0) return@forEachIndexed

                val relative = (h / frameH - MIN_HEIGHT_RATIO) / 0.55f
                val confidence = (0.35f + relative * 0.75f).coerceIn(0.05f, 1f)
                if (confidence < minConfidence) return@forEachIndexed

                out += Box(
                    left = rect.x.toFloat(),
                    top = rect.y.toFloat(),
                    right = (rect.x + rect.width).toFloat(),
                    bottom = (rect.y + rect.height).toFloat(),
                    confidence = confidence,
                    id = ((rect.x / 12) shl 16) or ((rect.y / 12) and 0xFFFF),
                    near = false
                )
            }
            return out
        } finally {
            rgba.release()
            rgb.release()
            hsv.release()
            lowA.release()
            lowB.release()
            mask.release()
            hierarchy.release()
            contours.forEach { it.release() }
        }
    }

    private fun detectModel(bitmap: Bitmap, minConfidence: Float): List<Box> {
        val interp = interpreter ?: return emptyList()

        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        val scale = min(modelSize / srcW, modelSize / srcH)
        val drawW = (srcW * scale).toInt().coerceAtLeast(1)
        val drawH = (srcH * scale).toInt().coerceAtLeast(1)
        val padX = (modelSize - drawW) / 2
        val padY = (modelSize - drawH) / 2

        val canvasBitmap = Bitmap.createBitmap(modelSize, modelSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(Color.BLACK)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            bitmap,
            android.graphics.Rect(0, 0, bitmap.width, bitmap.height),
            android.graphics.Rect(padX, padY, padX + drawW, padY + drawH),
            paint
        )

        val bytes = modelSize * modelSize * modelChannels
        val buffer = ByteBuffer.allocateDirect(bytes * 4).order(ByteOrder.nativeOrder())
        val pixels = IntArray(modelSize * modelSize)
        canvasBitmap.getPixels(pixels, 0, modelSize, 0, 0, modelSize, modelSize)
        buffer.rewind()
        for (pixel in pixels) {
            val r = (pixel shr 16 and 0xFF) / 255f
            val g = (pixel shr 8 and 0xFF) / 255f
            val b = (pixel and 0xFF) / 255f
            if (modelChannels == 1) {
                buffer.putFloat((r + g + b) / 3f)
            } else {
                buffer.putFloat(r)
                buffer.putFloat(g)
                buffer.putFloat(b)
                if (modelChannels > 3) buffer.putFloat(1f)
            }
        }
        buffer.rewind()
        canvasBitmap.recycle()

        val outShape = interp.getOutputTensor(0).shape()
        val flat = outShape.fold(1) { acc, v -> acc * v }
        val outputBuffer = ByteBuffer.allocateDirect(flat * 4).order(ByteOrder.nativeOrder())
        runCatching { interp.run(buffer, outputBuffer) }
        outputBuffer.rewind()
        val scores = FloatArray(flat)
        for (i in 0 until flat) scores[i] = outputBuffer.float

        val isTransposed = outShape.size == 3 && outShape[1] < outShape[2]
        val count = if (outShape.size >= 3) {
            if (isTransposed) outShape[2] else outShape[1]
        } else flat / 6
        val stride = if (outShape.size >= 3) {
            if (isTransposed) outShape[1] else outShape[2]
        } else 6

        fun at(row: Int, col: Int): Float =
            if (isTransposed) scores[col * count + row] else scores[row * stride + col]

        val boxes = ArrayList<Box>(count)
        for (row in 0 until count) {
            if (stride < 5) break
            val score = at(row, 4)
            if (score < minConfidence) continue
            val x1 = at(row, 0)
            val y1 = at(row, 1)
            val x2 = at(row, 2)
            val y2 = at(row, 3)
            val normalised = x2 <= 1.5f && y2 <= 1.5f && x1 <= 1.5f && y1 <= 1.5f
            val left: Float
            val top: Float
            val right: Float
            val bottom: Float
            if (normalised) {
                left = x1 * modelSize
                top = y1 * modelSize
                right = x2 * modelSize
                bottom = y2 * modelSize
            } else {
                left = x1
                top = y1
                right = x2
                bottom = y2
            }
            val fx1 = ((left - padX) / scale).coerceIn(0f, srcW)
            val fy1 = ((top - padY) / scale).coerceIn(0f, srcH)
            val fx2 = ((right - padX) / scale).coerceIn(0f, srcW)
            val fy2 = ((bottom - padY) / scale).coerceIn(0f, srcH)
            if (fx2 - fx1 < 2f || fy2 - fy1 < 2f) continue
            boxes += Box(
                left = fx1,
                top = fy1,
                right = fx2,
                bottom = fy2,
                confidence = score,
                id = ((fx1.toInt() / 12) shl 16) or ((fy1.toInt() / 12) and 0xFFFF),
                near = false
            )
        }
        return boxes
    }

    private fun nms(input: List<Box>): List<Box> {
        val sorted = input.sortedByDescending { it.confidence }.toMutableList()
        val kept = ArrayList<Box>(sorted.size)
        while (sorted.isNotEmpty()) {
            val best = sorted.removeAt(0)
            kept += best
            sorted.removeAll { iou(best, it) > IOU_THRESHOLD }
        }
        return kept
    }

    private fun iou(a: Box, b: Box): Float {
        val x1 = max(a.left, b.left)
        val y1 = max(a.top, b.top)
        val x2 = min(a.right, b.right)
        val y2 = min(a.bottom, b.bottom)
        val w = x2 - x1
        val h = y2 - y1
        if (w <= 0f || h <= 0f) return 0f
        val intersection = w * h
        val union = a.width * a.height + b.width * b.height - intersection
        if (union <= 0f) return 0f
        return intersection / union
    }

    fun aspectOf(box: Box): Float = abs(box.width / max(box.height, 1f))
}
