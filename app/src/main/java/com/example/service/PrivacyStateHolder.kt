package com.example.service

import com.example.data.PrivacyConfig
import com.example.data.PrivacyFilterStatus
import com.example.data.TiltReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

object PrivacyStateHolder {

    private val _config = MutableStateFlow(PrivacyConfig())
    val config: StateFlow<PrivacyConfig> = _config.asStateFlow()

    private val _status = MutableStateFlow(PrivacyFilterStatus())
    val status: StateFlow<PrivacyFilterStatus> = _status.asStateFlow()

    private val _calibrateTriggerCount = MutableStateFlow(0)
    val calibrateTriggerCount: StateFlow<Int> = _calibrateTriggerCount.asStateFlow()

    private val _simulatedTiltDeg = MutableStateFlow<Float?>(null)
    val simulatedTiltDeg: StateFlow<Float?> = _simulatedTiltDeg.asStateFlow()

    fun updateConfig(transform: (PrivacyConfig) -> PrivacyConfig) {
        _config.update(transform)
        recomputeIntensity()
    }

    fun setConfig(newConfig: PrivacyConfig) {
        _config.value = newConfig
        recomputeIntensity()
    }

    fun setServiceRunning(running: Boolean) {
        _status.update { it.copy(isServiceRunning = running) }
    }

    fun updateTiltReading(reading: TiltReading) {
        _status.update { it.copy(tiltReading = reading) }
        recomputeIntensity()
    }

    fun setSimulatedTiltDeg(deg: Float?) {
        _simulatedTiltDeg.value = deg
        recomputeIntensity()
    }

    fun requestCalibration() {
        _calibrateTriggerCount.update { it + 1 }
    }

    fun computeFilterIntensity(
        effectiveTiltDeg: Float,
        config: PrivacyConfig
    ): Pair<Float, Boolean> {
        if (config.isPaused) return 0f to false
        if (config.manualBlackoutActive) return 1.0f to true

        val trigger = config.triggerAngleDeg.coerceAtLeast(0.5f)
        val full = config.fullPrivacyAngleDeg.coerceAtLeast(trigger + 2f)
        val blackout = config.blackoutAngleDeg.coerceAtLeast(full + 5f)

        if (config.autoBlackoutOnTilt && effectiveTiltDeg >= blackout) {
            return 1.0f to true
        }

        if (effectiveTiltDeg < trigger) {
            return 0f to false
        }

        val normalized = ((effectiveTiltDeg - trigger) / (full - trigger)).coerceIn(0f, 1f)
        // Smooth ease-out curve so even 1° tilt gives crisp visible privacy protection immediately
        val eased = 1f - (1f - normalized) * (1f - normalized)
        val intensity = (0.18f + eased * 0.82f).coerceIn(0f, 1f)
        return intensity to false
    }

    private fun recomputeIntensity() {
        val cfg = _config.value
        val sim = _simulatedTiltDeg.value
        val tilt = sim ?: abs(_status.value.tiltReading.effectiveTiltDeg)
        val (intensity, autoBlackout) = computeFilterIntensity(tilt, cfg)
        _status.update {
            it.copy(
                isPaused = cfg.isPaused,
                isManualBlackout = cfg.manualBlackoutActive,
                currentIntensity = intensity,
                isAutoBlackoutTriggered = autoBlackout
            )
        }
    }
}
