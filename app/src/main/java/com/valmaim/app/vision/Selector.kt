package com.valmaim.app.vision

import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Box
import kotlin.math.hypot
import kotlin.math.max

class Selector {

    private var lockedId = Int.MIN_VALUE
    private var lockedAt = 0L
    private var lastTarget: Box? = null

    fun reset() {
        lockedId = Int.MIN_VALUE
        lockedAt = 0L
        lastTarget = null
    }

    fun current(): Box? = lastTarget

    fun select(
        candidates: List<Box>,
        crossX: Float,
        crossY: Float,
        settings: AimSettings,
        now: Long
    ): Box? {
        val reach = settings.reach
        var pool = candidates.filter { box ->
            box.confidence >= settings.minConfidence &&
                hypot(box.centerX - crossX, box.centerY - crossY) <= reach
        }

        if (settings.ignoreCovered && pool.size > 1) {
            pool = pool.filter { inner ->
                pool.none { outer ->
                    outer !== inner && contains(outer, inner) && outer.confidence >= inner.confidence
                }
            }
        }

        if (pool.isEmpty()) {
            reset()
            return null
        }

        if (lockedId != Int.MIN_VALUE && now - lockedAt <= settings.lockStickiness) {
            val kept = pool.firstOrNull { it.id == lockedId }
            if (kept != null) {
                lastTarget = kept
                return kept
            }
        }

        val chosen = when {
            settings.preferClosest -> pool.maxByOrNull { it.height }
            settings.preferNearest -> pool.minByOrNull {
                hypot(it.centerX - crossX, it.centerY - crossY)
            }
            else -> pool.minByOrNull { score(it, crossX, crossY) }
        }

        if (chosen != null) {
            if (chosen.id != lockedId) {
                lockedId = chosen.id
                lockedAt = now
            }
            lastTarget = chosen
        }
        return chosen
    }

    private fun score(box: Box, crossX: Float, crossY: Float): Float {
        val distance = hypot(box.centerX - crossX, box.centerY - crossY)
        val bias = 1f + (1f - box.confidence) * 0.6f
        return distance * bias
    }

    private fun contains(outer: Box, inner: Box): Boolean =
        inner.left >= outer.left &&
            inner.right <= outer.right &&
            inner.top >= outer.top &&
            inner.bottom <= outer.bottom &&
            inner.width * inner.height < outer.width * outer.height * 0.92f

    companion object {
        fun reachGate(box: Box, crossX: Float, crossY: Float, reach: Float): Boolean =
            hypot(box.centerX - crossX, box.centerY - crossY) <= max(reach, 1f)
    }
}
