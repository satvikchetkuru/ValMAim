package com.valmaim.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.HudState
import kotlin.math.abs
import kotlin.math.hypot

@SuppressLint("ViewConstructor")
class BubbleView(context: Context) : View(context) {

    var onToggle: () -> Unit = {}
    var onPanic: () -> Unit = {}
    var onMoved: (Int, Int) -> Unit = { _, _ -> }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#2C3A47")
    }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
        strokeCap = Paint.Cap.SQUARE
        color = Color.BLACK
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#ECE8E1")
        textSize = 22f
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.MONOSPACE
    }

    private val bounds = RectF()
    private val glyphPath = Path()

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false
    private var downAt = 0L

    private var lastVersion = -1L
    private var scheduled = false
    private var active = true
    private var ghost = 1f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            scheduled = false
            if (!active) return
            val snapshot = HudState.snapshot
            val target = if (snapshot.firing && ValMAimApp.store.state.value.ghostDuringFire) 0.32f else 1f
            val next = ghost + (target - ghost) * 0.22f
            val moved = abs(next - ghost) > 0.004f
            ghost = next
            if (moved || snapshot.version != lastVersion) {
                lastVersion = snapshot.version
                invalidate()
            }
            schedule()
        }
    }

    init {
        setWillNotDraw(false)
        isClickable = true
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

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                startX = (layoutParams as? android.view.WindowManager.LayoutParams)?.x ?: 0
                startY = (layoutParams as? android.view.WindowManager.LayoutParams)?.y ?: 0
                dragging = false
                downAt = System.currentTimeMillis()
                isPressed = true
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!dragging && hypot(dx, dy) > 14f) dragging = true
                if (dragging) {
                    val params = layoutParams as? android.view.WindowManager.LayoutParams ?: return true
                    params.x = (startX + dx).toInt()
                    params.y = (startY + dy).toInt()
                    runCatching {
                        val wm = context.getSystemService(android.view.WindowManager::class.java)
                        wm.updateViewLayout(this, params)
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                isPressed = false
                invalidate()
                val held = System.currentTimeMillis() - downAt
                if (!dragging) {
                    if (held >= LONG_PRESS_MS && ValMAimApp.store.state.value.panicLongPress) {
                        onPanic()
                    } else {
                        onToggle()
                    }
                } else {
                    val params = layoutParams as? android.view.WindowManager.LayoutParams ?: return true
                    onMoved(params.x, params.y)
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val settings = ValMAimApp.store.state.value
        val armed = HudState.snapshot.armed
        val alphaBase = settings.bubbleOpacity.coerceIn(0.2f, 1f) * ghost

        val inset = 4f
        bounds.set(inset, inset, width - inset, height - inset)

        fill.color = if (armed) Color.parseColor("#FF4655") else Color.parseColor("#1A242E")
        fill.alpha = (alphaBase * 255).toInt()
        canvas.drawRoundRect(bounds, 4f, 4f, fill)

        stroke.alpha = (alphaBase * 200).toInt()
        canvas.drawRoundRect(bounds, 4f, 4f, stroke)

        val cx = width / 2f
        val cy = height / 2f
        val arm = width * 0.26f

        if (armed) {
            fill.color = Color.BLACK
            fill.alpha = (alphaBase * 255).toInt()
            canvas.drawCircle(cx, cy, arm * 0.55f, fill)
        } else {
            glyph.alpha = (alphaBase * 255).toInt()
            glyph.color = Color.parseColor("#ECE8E1")
            glyphPath.reset()
            glyphPath.moveTo(cx - arm, cy - arm * 0.5f)
            glyphPath.lineTo(cx, cy + arm * 0.6f)
            glyphPath.lineTo(cx + arm, cy - arm * 0.5f)
            canvas.drawPath(glyphPath, glyph)
        }

        if (settings.showLatency) {
            val latency = HudState.snapshot.latencyMs
            if (latency > 0f) {
                text.alpha = (alphaBase * 220).toInt()
                canvas.drawText("%.1f".format(latency), cx, height - 6f, text)
            }
        }
    }

    companion object {
        const val SIZE = 74
        private const val LONG_PRESS_MS = 420L
    }
}
