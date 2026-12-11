package com.valmaim.app.aim

import com.valmaim.app.data.AimSettings
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class AimController {

    private var smoothX = 0f
    private var smoothY = 0f
    private var wobblePhase = 0f
    private var reactionAccum = 0f
    private var lastTargetId = Int.MIN_VALUE

    private val random = Random(System.nanoTime())

    fun reset() {
        smoothX = 0f
        smoothY = 0f
        wobblePhase = 0f
        reactionAccum = 0f
        lastTargetId = Int.MIN_VALUE
    }

    fun step(
        errorX: Float,
        errorY: Float,
        targetId: Int,
        settings: AimSettings,
        magnification: Float,
        dtMs: Float
    ): Pair<Float, Float> {
        if (targetId != lastTargetId) {
            lastTargetId = targetId
            reactionAccum = 0f
        }

        if (settings.reactionDelay > 0) {
            reactionAccum += dtMs
            if (reactionAccum < settings.reactionDelay) return 0f to 0f
        }

        val distance = hypot(errorX, errorY)
        if (distance < settings.settleDistance) {
            smoothX = 0f
            smoothY = 0f
            return 0f to 0f
        }

        val gain = settings.strength / max(magnification, 0.15f)
        var stepX = errorX * gain
        var stepY = errorY * gain

        if (settings.verticalOnly) stepX = 0f

        stepX = stepX.coerceIn(-settings.maxStep, settings.maxStep)
        stepY = stepY.coerceIn(-settings.maxStep, settings.maxStep)

        val keep = settings.smoothing.coerceIn(0f, 0.95f)
        smoothX = smoothX * keep + stepX * (1f - keep)
        smoothY = smoothY * keep + stepY * (1f - keep)

        if (settings.wobble > 0f) {
            wobblePhase += dtMs * 0.012f
            smoothY += sin(wobblePhase) * settings.wobble * 6f
        }

        if (settings.microJitter) {
            smoothX += (random.nextFloat() - 0.5f) * 0.9f
            smoothY += (random.nextFloat() - 0.5f) * 0.9f
        }

        if (abs(smoothX) < 0.05f) smoothX = 0f
        if (abs(smoothY) < 0.05f) smoothY = 0f

        return smoothX to smoothY
    }

    fun settled(errorX: Float, errorY: Float, settings: AimSettings): Boolean =
        hypot(errorX, errorY) <= max(settings.settleDistance, 0.75f)

    fun recoil(settings: AimSettings): Float = min(settings.recoilPull.toFloat(), 40f)
}
