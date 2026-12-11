package com.valmaim.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import com.valmaim.app.ValMAimApp
import kotlin.math.hypot

@SuppressLint("ViewConstructor")
class GearView(context: Context) : View(context) {

    var onTap: () -> Unit = {}
    var onPanic: () -> Unit = {}
    var onMoved: (Int, Int) -> Unit = { _, _ -> }

    private val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#1A242E")
    }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#2C3A47")
    }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#ECE8E1")
    }
    private val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FF4655")
    }

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false
    private var downAt = 0L

    init {
        setWillNotDraw(false)
        isClickable = true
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
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!dragging && hypot(dx, dy) > 12f) dragging = true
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
                val held = System.currentTimeMillis() - downAt
                if (dragging) {
                    val params = layoutParams as? android.view.WindowManager.LayoutParams ?: return true
                    onMoved(params.x, params.y)
                } else if (held >= LONG_PRESS_MS && ValMAimApp.store.state.value.panicLongPress) {
                    onPanic()
                } else {
                    onTap()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val alpha = ValMAimApp.store.state.value.bubbleOpacity.coerceIn(0.35f, 1f)
        val inset = 4f
        val radius = (width - inset * 2f) / 2f
        val cx = width / 2f
        val cy = height / 2f

        body.alpha = (alpha * 255).toInt()
        ring.alpha = (alpha * 255).toInt()
        glyph.alpha = (alpha * 255).toInt()
        knob.alpha = (alpha * 255).toInt()

        canvas.drawCircle(cx, cy, radius, body)
        canvas.drawCircle(cx, cy, radius, ring)

        val span = radius * 0.5f
        val offsets = floatArrayOf(-0.34f, 0f, 0.34f)
        offsets.forEachIndexed { index, offset ->
            val y = cy + radius * offset
            canvas.drawLine(cx - span, y, cx + span, y, glyph)
            val knobX = cx + span * when (index) {
                0 -> 0.45f
                1 -> -0.5f
                else -> 0.1f
            }
            canvas.drawCircle(knobX, y, 2.6f, knob)
        }
    }

    companion object {
        const val SIZE = 52
        private const val LONG_PRESS_MS = 420L
    }
}
