package com.valmaim.app.inject

import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent

class InjectionService : IInjection.Stub() {

    @Volatile
    private var scale = 1f

    private var inputManager: Any? = null
    private var injectMethod: java.lang.reflect.Method? = null

    private var downTime = 0L
    private var lastX = 0
    private var lastY = 0

    init {
        runCatching {
            val cls = Class.forName("android.hardware.input.InputManager")
            inputManager = cls.getMethod("getInstance").invoke(null)
            injectMethod = cls.getMethod(
                "injectInputEvent",
                android.view.InputEvent::class.java,
                Int::class.javaPrimitiveType
            )
        }.onFailure { Log.w(TAG, "reflection failed", it) }
    }

    override fun setScale(scale: Float) {
        this.scale = if (scale <= 0f) 1f else scale
    }

    override fun down(x: Int, y: Int) {
        downTime = SystemClock.uptimeMillis()
        inject(build(MotionEvent.ACTION_DOWN, x, y, downTime))
    }

    override fun move(x: Int, y: Int) {
        if (downTime == 0L) downTime = SystemClock.uptimeMillis()
        inject(build(MotionEvent.ACTION_MOVE, x, y, SystemClock.uptimeMillis()))
    }

    override fun up() {
        if (downTime == 0L) return
        inject(build(MotionEvent.ACTION_UP, lastX, lastY, SystemClock.uptimeMillis()))
        downTime = 0L
    }

    private fun build(action: Int, x: Int, y: Int, eventTime: Long): MotionEvent {
        lastX = x
        lastY = y
        val event = MotionEvent.obtain(
            downTime,
            eventTime,
            action,
            x * scale,
            y * scale,
            0
        )
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        return event
    }

    private fun inject(event: MotionEvent) {
        try {
            val manager = inputManager
            val method = injectMethod
            if (manager != null && method != null) {
                method.invoke(manager, event, INJECT_MODE_ASYNC)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "inject failed", t)
        } finally {
            event.recycle()
        }
    }

    private companion object {
        const val TAG = "InjectionService"
        const val INJECT_MODE_ASYNC = 2
    }
}
