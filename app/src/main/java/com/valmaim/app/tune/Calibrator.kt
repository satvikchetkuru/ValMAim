package com.valmaim.app.tune

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.imgproc.Imgproc
import kotlin.math.hypot

object Calibrator {

    const val PATCH = 120
    const val SWIPE = 600f
    const val MIN_CORRELATION = 0.4

    private var patch: Mat? = null
    private var patchOrigin = Point()
    private var armed = false

    val isArmed: Boolean get() = armed

    fun begin(frame: Bitmap): Boolean {
        cancel()
        val x = (frame.width - PATCH) / 2
        val y = (frame.height - PATCH) / 2
        if (x < 0 || y < 0) return false

        val full = Mat()
        Utils.bitmapToMat(frame, full)
        val grey = Mat()
        Imgproc.cvtColor(full, grey, Imgproc.COLOR_RGBA2GRAY)
        patch = Mat(grey, Rect(x, y, PATCH, PATCH)).clone()
        grey.release()
        full.release()
        patchOrigin = Point(x.toDouble(), y.toDouble())
        armed = true
        return true
    }

    fun finish(frame: Bitmap, swipePx: Float = SWIPE): Float? {
        val template = patch ?: return null
        val full = Mat()
        Utils.bitmapToMat(frame, full)
        val grey = Mat()
        Imgproc.cvtColor(full, grey, Imgproc.COLOR_RGBA2GRAY)

        val result = Mat()
        Imgproc.matchTemplate(grey, template, result, Imgproc.TM_CCOEFF_NORMED)
        val minMax = Core.minMaxLoc(result)
        val correlation = minMax.maxVal.toFloat()

        val foundX = minMax.maxLoc.x + PATCH / 2.0
        val foundY = minMax.maxLoc.y + PATCH / 2.0
        val startX = patchOrigin.x + PATCH / 2.0
        val startY = patchOrigin.y + PATCH / 2.0
        val travelled = hypot(foundX - startX, foundY - startY)

        result.release()
        grey.release()
        full.release()

        if (correlation < MIN_CORRELATION || travelled < 8.0) {
            armed = false
            return null
        }
        val magnification = (swipePx / travelled).toFloat()
        armed = false
        if (magnification < 0.15f || magnification > 8f) return null
        return magnification
    }

    fun lastCorrelationHint(): String = "correlation must be at least %.2f".format(MIN_CORRELATION)

    fun cancel() {
        patch?.release()
        patch = null
        armed = false
    }

    fun patchBitmap(): Bitmap? {
        val template = patch ?: return null
        val bmp = Bitmap.createBitmap(template.cols(), template.rows(), Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(template, bmp)
        return bmp
    }
}
