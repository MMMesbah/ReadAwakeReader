package com.readawake.reader.engine.tts

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorLogicTest {

    @Test
    fun stationaryGravityDoesNotTriggerShake() {
        val detector = ShakeDetectorLogic()
        assertFalse(detector.onAcceleration(0f, 9.81f, 0f, 1_000L))
        assertFalse(detector.onAcceleration(0.2f, 9.8f, 0.3f, 1_100L))
    }

    @Test
    fun twoShakeHitsWithinWindowTriggerAndRespectDebounceCooldown() {
        val detector = ShakeDetectorLogic(
            shakeThresholdG = 2.25f,
            strongSingleHitG = 3.2f,
            requiredHits = 2,
            hitWindowMs = 500L,
            cooldownMs = 1_500L
        )

        // First shake impulse (~2.5g)
        assertFalse(detector.onAcceleration(24.5f, 0f, 0f, 1_000L))
        // Second impulse within 500ms window -> triggers!
        assertTrue(detector.onAcceleration(-24.5f, 0f, 0f, 1_250L))

        // Immediate follow-up within 1500ms cooldown -> debounced
        assertFalse(detector.onAcceleration(35f, 0f, 0f, 1_600L))
        assertFalse(detector.onAcceleration(35f, 0f, 0f, 2_500L))

        // After cooldown elapses, a new shake triggers again
        assertFalse(detector.onAcceleration(24.5f, 0f, 0f, 3_000L))
        assertTrue(detector.onAcceleration(-24.5f, 0f, 0f, 3_200L))
    }

    @Test
    fun staleSingleHitOutsideWindowExpiresWithoutFalseTrigger() {
        val detector = ShakeDetectorLogic(
            shakeThresholdG = 2.25f,
            strongSingleHitG = 3.2f,
            requiredHits = 2,
            hitWindowMs = 400L,
            cooldownMs = 1_500L
        )

        assertFalse(detector.onAcceleration(24.5f, 0f, 0f, 1_000L))
        // 700ms later (> 400ms window): resets to hit 1 instead of triggering
        assertFalse(detector.onAcceleration(24.5f, 0f, 0f, 1_700L))
        // Quick second hit now triggers
        assertTrue(detector.onAcceleration(24.5f, 0f, 0f, 1_900L))
    }
}
