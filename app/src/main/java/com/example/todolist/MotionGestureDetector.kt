package com.example.todolist

import kotlin.math.sqrt

internal class MotionGestureDetector(
    private val shakeThreshold: Float = 16.5f,
    private val rotationThreshold: Float = 2.4f,
    private val cooldownMillis: Long = 1_000L
) {
    private var lastShakeAt: Long? = null
    private var lastRotationAt: Long? = null

    fun detectShake(x: Float, y: Float, z: Float, timestampMillis: Long): Boolean {
        val magnitude = sqrt(x * x + y * y + z * z)
        if (!canTrigger(magnitude, shakeThreshold, timestampMillis, lastShakeAt)) return false
        lastShakeAt = timestampMillis
        return true
    }

    fun detectRotation(x: Float, y: Float, z: Float, timestampMillis: Long): Boolean {
        val magnitude = sqrt(x * x + y * y + z * z)
        if (!canTrigger(magnitude, rotationThreshold, timestampMillis, lastRotationAt)) return false
        lastRotationAt = timestampMillis
        return true
    }

    private fun canTrigger(
        magnitude: Float,
        threshold: Float,
        timestampMillis: Long,
        lastTriggeredAt: Long?
    ): Boolean {
        if (magnitude < threshold) return false
        if (lastTriggeredAt == null) return true
        return timestampMillis >= lastTriggeredAt &&
            timestampMillis - lastTriggeredAt >= cooldownMillis
    }
}
