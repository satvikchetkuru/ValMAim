package com.valmaim.app.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Choreographer
import android.view.View
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.HudState
import com.valmaim.app.data.HudSnapshot

class BoxView(context: Context) : View(context) {

    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val lockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val settlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }

    private val rect = RectF()
    private val lockPath = Path()

    private var lastVersion = -1L
    private var scheduled = false
    private var active = true

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            scheduled = false
            if (!active) return
            val snapshot = HudState.snapshot
            if (snapshot.version != lastVersion) {
                lastVersion = snapshot.version
                invalidate()
            }
            schedule()
        }
    }

    init {
        setWillNotDraw(false)
    }

    private fun schedule() {
        if (scheduled || !active) return
        scheduled = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        active = true
        schedule()
    }

    override fun onDetachedFromWindow() {
        active = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val settings = ValMAimApp.store.state.value
        val snapshot = HudState.snapshot
        if (!snapshot.armed) {
            drawCrosshair(canvas, snapshot, Color.parseColor("#ECE8E1"))
            return
        }

        val scale = if (snapshot.scale > 0f) snapshot.scale else 1f
        val accent = settings.boxColor
        val faded = Color.argb(0x66, Color.red(accent), Color.green(accent), Color.blue(accent))

        if (settings.drawReachRing && snapshot.reach > 0f) {
            ringPaint.color = Color.argb(0x55, Color.red(accent), Color.green(accent), Color.blue(accent))
            canvas.drawCircle(
                snapshot.crosshairX * scale,
                snapshot.crosshairY * scale,
                snapshot.reach * scale,
                ringPaint
            )
        }

        if (settings.drawBoxes) {
            snapshot.boxes.forEach { box ->
                boxPaint.color = if (box.near) accent else faded
                rect.set(
                    box.left * scale,
                    box.top * scale,
                    box.right * scale,
                    box.bottom * scale
                )
                canvas.drawRect(rect, boxPaint)
            }
        }

        if (snapshot.lockX >= 0f) {
            lockPaint.color = Color.parseColor("#ECE8E1")
            lockPath.reset()
            lockPath.moveTo(snapshot.crosshairX * scale, snapshot.crosshairY * scale)
            lockPath.lineTo(snapshot.lockX * scale, snapshot.lockY * scale)
            canvas.drawPath(lockPath, lockPaint)
        }

        val crossColor = if (snapshot.onTarget) Color.parseColor("#22C55E") else Color.parseColor("#ECE8E1")
        drawCrosshair(canvas, snapshot, crossColor)

        if (snapshot.onTarget) {
            settlePaint.color = Color.parseColor("#22C55E")
            canvas.drawCircle(
                snapshot.crosshairX * scale,
                snapshot.crosshairY * scale,
                14f,
                settlePaint
            )
        }
    }

    private fun drawCrosshair(canvas: Canvas, snapshot: HudSnapshot, color: Int) {
        val scale = if (snapshot.scale > 0f) snapshot.scale else 1f
        val cx = snapshot.crosshairX * scale
        val cy = snapshot.crosshairY * scale
        crossPaint.color = color
        canvas.drawLine(cx - 10f, cy, cx - 3f, cy, crossPaint)
        canvas.drawLine(cx + 3f, cy, cx + 10f, cy, crossPaint)
        canvas.drawLine(cx, cy - 10f, cx, cy - 3f, crossPaint)
        canvas.drawLine(cx, cy + 3f, cx, cy + 10f, crossPaint)
    }
}
