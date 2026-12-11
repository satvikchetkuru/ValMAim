package com.valmaim.app.data

import android.graphics.RectF

data class Box(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val confidence: Float,
    val id: Int,
    val near: Boolean
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun toRect(out: RectF): RectF {
        out.set(left, top, right, bottom)
        return out
    }
}

data class HudSnapshot(
    val boxes: List<Box> = emptyList(),
    val armed: Boolean = false,
    val crosshairX: Float = 0f,
    val crosshairY: Float = 0f,
    val reach: Float = 0f,
    val latencyMs: Float = 0f,
    val onTarget: Boolean = false,
    val lockX: Float = -1f,
    val lockY: Float = -1f,
    val firing: Boolean = false,
    val scale: Float = 1f,
    val droppedFrames: Long = 0,
    val version: Long = 0
)

object HudState {

    @Volatile
    var snapshot: HudSnapshot = HudSnapshot()
        private set

    private var counter = 0L

    fun write(block: (HudSnapshot) -> HudSnapshot) {
        synchronized(this) {
            counter += 1
            snapshot = block(snapshot).copy(version = counter)
        }
    }

    fun clear() {
        write {
            HudSnapshot(
                scale = it.scale,
                crosshairX = it.crosshairX,
                crosshairY = it.crosshairY,
                reach = it.reach
            )
        }
    }
}
