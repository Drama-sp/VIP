package com.example

import com.example.data.PrivacyConfig
import com.example.service.PrivacyStateHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyFilterLogicTest {

    @Test
    fun `one degree tilt activates privacy filter immediately`() {
        val config = PrivacyConfig(
            triggerAngleDeg = 1.0f,
            fullPrivacyAngleDeg = 16.0f,
            blackoutAngleDeg = 48.0f
        )

        val (belowIntensity, belowBlackout) = PrivacyStateHolder.computeFilterIntensity(0.4f, config)
        assertEquals(0f, belowIntensity, 0.001f)
        assertFalse(belowBlackout)

        val (oneDegIntensity, oneDegBlackout) = PrivacyStateHolder.computeFilterIntensity(1.0f, config)
        assertTrue(oneDegIntensity > 0.15f)
        assertFalse(oneDegBlackout)
    }

    @Test
    fun `steep tilt triggers full blackout without pausing`() {
        val config = PrivacyConfig(
            triggerAngleDeg = 1.0f,
            fullPrivacyAngleDeg = 15.0f,
            blackoutAngleDeg = 45.0f,
            autoBlackoutOnTilt = true
        )

        val (intensity, blackout) = PrivacyStateHolder.computeFilterIntensity(48.0f, config)
        assertEquals(1.0f, intensity, 0.001f)
        assertTrue(blackout)
    }

    @Test
    fun `paused state disables filter regardless of tilt angle`() {
        val config = PrivacyConfig(
            triggerAngleDeg = 1.0f,
            isPaused = true,
            manualBlackoutActive = true
        )

        val (intensity, blackout) = PrivacyStateHolder.computeFilterIntensity(50.0f, config)
        assertEquals(0f, intensity, 0.001f)
        assertFalse(blackout)
    }
}
