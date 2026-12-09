package com.example.todolist

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionGestureDetectorTest {
    @Test
    fun shakeRequiresThresholdAndHonorsCooldown() {
        val detector = MotionGestureDetector()

        assertFalse(detector.detectShake(0f, 0f, 16f, 1_000L))
        assertTrue(detector.detectShake(0f, 0f, 17f, 1_001L))
        assertFalse(detector.detectShake(0f, 0f, 18f, 1_500L))
        assertTrue(detector.detectShake(0f, 0f, 18f, 2_001L))
    }

    @Test
    fun rotationHasItsOwnThresholdAndCooldown() {
        val detector = MotionGestureDetector()

        assertFalse(detector.detectRotation(0f, 0f, 2f, 1_000L))
        assertTrue(detector.detectRotation(0f, 0f, 2.5f, 1_001L))
        assertFalse(detector.detectRotation(0f, 0f, 3f, 1_500L))
        assertTrue(detector.detectShake(0f, 0f, 17f, 1_500L))
        assertTrue(detector.detectRotation(0f, 0f, 3f, 2_001L))
    }

    @Test
    fun timestampsMovingBackwardsDoNotRepeatAGesture() {
        val detector = MotionGestureDetector()

        assertTrue(detector.detectShake(17f, 0f, 0f, 2_000L))
        assertFalse(detector.detectShake(17f, 0f, 0f, 1_000L))
    }
}
