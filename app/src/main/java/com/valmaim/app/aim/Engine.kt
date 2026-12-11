package com.valmaim.app.aim

import android.content.Context
import android.graphics.Bitmap
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.DetectionLayer
import com.valmaim.app.data.FrameBus
import com.valmaim.app.data.HudState
import com.valmaim.app.data.HudSnapshot
import com.valmaim.app.inject.ShizukuBridge
import com.valmaim.app.record.Recorder
import com.valmaim.app.vision.Detector
import com.valmaim.app.vision.Selector
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

class Engine(
    private val context: Context,
    private val bus: FrameBus
) {

    @Volatile
    var armed: Boolean = false
        private set

    @Volatile
    var magnification: Float = 1f

    @Volatile
    var lastFrame: Bitmap? = null
        private set

    private val selector = Selector()
    private val controller = AimController()
    private val recorder = Recorder(context)

    private val running = AtomicBoolean(false)
    private var thread: Thread? = null

    private var capWidth = 720
    private var capHeight = 1600

    private var anchorX = 0f
    private var anchorY = 0f
    private var pressed = false

    private var skipCounter = 0
    private var lastTargetSeen = 0L
    private var settledSince = 0L
    private var burstCount = 0
    private var firing = false
    private var lastTick = 0L
    private var armAt = 0L
    private var recoilOffset = 0f

    private val powerManager: PowerManager? =
        context.getSystemService(PowerManager::class.java)

    fun start() {
        if (!running.compareAndSet(false, true)) return
        thread = Thread({ loop() }, "valmaim-engine").also {
            it.priority = Thread.MAX_PRIORITY
            it.start()
        }
    }

    fun stop() {
        running.set(false)
        runCatching { thread?.join(600) }
        thread = null
        if (pressed) {
            ShizukuBridge.up()
            pressed = false
        }
        armed = false
        lastFrame?.let { if (!it.isRecycled) it.recycle() }
        lastFrame = null
        recorder.release()
    }

    fun onGeometryChanged(width: Int, height: Int) {
        capWidth = width
        capHeight = height
        if (armed) placeAnchor(force = true)
    }

    fun arm() {
        if (armed) return
        val settings = ValMAimApp.store.state.value
        if (!ShizukuBridge.ready()) return
        armed = true
        armAt = SystemClock.elapsedRealtime()
        burstCount = 0
        recoilOffset = 0f
        selector.reset()
        controller.reset()
        applyScale()
        placeAnchor(force = true)
        if (settings.armDelay <= 0) press()
    }

    fun disarm() {
        if (!armed) return
        armed = false
        release()
        selector.reset()
        controller.reset()
        HudState.clear()
    }

    fun panic() {
        release()
        armed = false
        selector.reset()
        controller.reset()
        HudState.clear()
    }

    private fun applyScale() {
        val native = context.resources.displayMetrics.widthPixels.toFloat()
        val scale = if (capWidth > 0) native / capWidth else 1f
        ShizukuBridge.setScale(scale)
    }

    private fun placeAnchor(force: Boolean = false) {
        val bandLeft = 60f
        val bandRight = (capWidth - 60).toFloat()
        val bandTop = 120f
        val bandBottom = (capHeight - 200).toFloat()
        val cx = capWidth / 2f
        val cy = capHeight / 2f
        if (force || !pressed) {
            anchorX = cx.coerceIn(bandLeft, max(bandLeft, bandRight))
            anchorY = cy.coerceIn(bandTop, max(bandTop, bandBottom))
        }
    }

    private fun press() {
        if (!ShizukuBridge.ready()) return
        ShizukuBridge.down(anchorX.roundToInt(), anchorY.roundToInt())
        pressed = true
        settledSince = 0L
    }

    private fun release() {
        if (!pressed) return
        ShizukuBridge.up()
        pressed = false
    }

    private fun loop() {
        while (running.get()) {
            val frame = bus.take()
            if (frame == null) {
                SystemClock.sleep(1)
                continue
            }

            val settings = ValMAimApp.store.state.value
            val started = SystemClock.elapsedRealtimeNanos()

            if (settings.frameSkip > 0) {
                skipCounter += 1
                if (skipCounter <= settings.frameSkip) {
                    bus.release(frame)
                    continue
                }
                skipCounter = 0
            }

            if (frame.width != capWidth || frame.height != capHeight) {
                capWidth = frame.width
                capHeight = frame.height
            }

            keepFrame(frame)

            try {
                process(frame, settings, started)
            } catch (t: Throwable) {
                Log.w(TAG, "frame failed", t)
            } finally {
                bus.release(frame)
            }
        }
    }

    private fun keepFrame(frame: Bitmap) {
        val previous = lastFrame
        lastFrame = frame
        if (previous != null && previous !== frame && !previous.isRecycled) previous.recycle()
    }

    private fun process(frame: Bitmap, settings: AimSettings, startedNanos: Long) {
        val crossX = capWidth / 2f
        val crossY = capHeight / 2f
        val now = SystemClock.elapsedRealtime()

        val layer: DetectionLayer =
            if (settings.detectionLayer == DetectionLayer.MODEL &&
                !Detector.modelPresent(context, settings.modelName)
            ) DetectionLayer.COLOR else settings.detectionLayer

        val boxes = Detector.detect(
            frame,
            layer,
            settings.minConfidence,
            context,
            settings.modelName
        )

        if (armed) recorder.offer(frame, boxes, settings)

        val reach = settings.reach
        val marked = boxes.map { box ->
            val near = hypot(box.centerX - crossX, box.centerY - crossY) <= reach
            if (near == box.near) box else box.copy(near = near)
        }

        if (!armed) {
            HudState.write {
                it.copy(
                    boxes = if (settings.drawBoxes) marked else emptyList(),
                    armed = false,
                    crosshairX = crossX,
                    crosshairY = crossY,
                    reach = reach,
                    scale = nativeScale(),
                    onTarget = false,
                    lockX = -1f,
                    lockY = -1f,
                    firing = false,
                    droppedFrames = bus.dropped.get()
                )
            }
            return
        }

        if (!pressed && now - armAt >= settings.armDelay) {
            placeAnchor(force = true)
            press()
        }

        val target = selector.select(boxes, crossX, crossY, settings, now)

        if (target == null) {
            if (now - lastTargetSeen > 40) {
                release()
                placeAnchor(force = true)
                if (now - lastTargetSeen > 120 && settings.armDelay == 0) press()
                burstCount = 0
                firing = false
            }
            HudState.write {
                it.copy(
                    boxes = if (settings.drawBoxes) marked else emptyList(),
                    armed = true,
                    crosshairX = crossX,
                    crosshairY = crossY,
                    reach = reach,
                    scale = nativeScale(),
                    onTarget = false,
                    lockX = -1f,
                    lockY = -1f,
                    firing = false,
                    latencyMs = latencyMs(startedNanos),
                    droppedFrames = bus.dropped.get()
                )
            }
            return
        }

        lastTargetSeen = now

        val aimY = target.top + target.height * settings.headOffset
        val aimX = target.centerX

        val errorX = aimX - crossX
        val errorY = aimY - crossY

        val dt = if (lastTick == 0L) 16f else (now - lastTick).toFloat().coerceIn(1f, 80f)
        lastTick = now

        val settled = controller.settled(errorX, errorY, settings)

        if (!settled) {
            val (dx, dy) = controller.step(errorX, errorY, target.id, settings, magnification, dt)
            if (pressed && (dx != 0f || dy != 0f)) {
                moveAnchor(dx, dy + recoilOffset * 0.1f)
                recoilOffset *= 0.85f
            }
            settledSince = 0L
        } else {
            if (settledSince == 0L) settledSince = now
        }

        if (settings.fireWhenSettled &&
            settled &&
            pressed &&
            burstCount < settings.burstLimit &&
            now - settledSince >= 45
        ) {
            tap(settings)
            settledSince = 0L
        }

        HudState.write {
            it.copy(
                boxes = if (settings.drawBoxes) marked else emptyList(),
                armed = true,
                crosshairX = crossX,
                crosshairY = crossY,
                reach = reach,
                scale = nativeScale(),
                onTarget = settled,
                lockX = aimX,
                lockY = aimY,
                firing = firing,
                latencyMs = latencyMs(startedNanos),
                droppedFrames = bus.dropped.get()
            )
        }
    }

    private fun moveAnchor(dx: Float, dy: Float) {
        val bandLeft = 60f
        val bandRight = (capWidth - 60).toFloat()
        val bandTop = 120f
        val bandBottom = (capHeight - 200).toFloat()

        var nextX = anchorX + dx
        var nextY = anchorY + dy

        var escaped = false
        if (nextX < bandLeft || nextX > bandRight) {
            nextX = nextX.coerceIn(bandLeft, max(bandLeft, bandRight))
            escaped = true
        }
        if (nextY < bandTop || nextY > bandBottom) {
            nextY = nextY.coerceIn(bandTop, max(bandTop, bandBottom))
            escaped = true
        }

        if (escaped) {
            release()
            anchorX = (capWidth / 2f).coerceIn(bandLeft, max(bandLeft, bandRight))
            anchorY = (capHeight / 2f).coerceIn(bandTop, max(bandTop, bandBottom))
            press()
        } else {
            anchorX = nextX
            anchorY = nextY
            ShizukuBridge.move(anchorX.roundToInt(), anchorY.roundToInt())
        }
    }

    private fun tap(settings: AimSettings) {
        burstCount += 1
        firing = true
        ShizukuBridge.up()
        pressed = false
        recoilOffset += controller.recoil(settings)
        val hold = settings.fireHold.coerceIn(10, 120).toLong()
        SystemClock.sleep(hold)
        if (armed) {
            ShizukuBridge.down(anchorX.roundToInt(), anchorY.roundToInt())
            pressed = true
        }
        firing = false
    }

    private fun nativeScale(): Float {
        val native = context.resources.displayMetrics.widthPixels.toFloat()
        return if (capWidth > 0) native / capWidth else 1f
    }

    private fun latencyMs(startedNanos: Long): Float =
        (SystemClock.elapsedRealtimeNanos() - startedNanos) / 1_000_000f

    fun droppedFrames(): Long = bus.dropped.get()

    fun thermalStatus(): Int = powerManager?.currentThermalStatus ?: 0

    fun applyMagnification(value: Float) {
        magnification = value.coerceIn(0.15f, 8f)
    }

    fun targetCount(): Int = HudState.snapshot.boxes.size

    fun snapshot(): HudSnapshot = HudState.snapshot

    companion object {
        private const val TAG = "Engine"
    }
}
