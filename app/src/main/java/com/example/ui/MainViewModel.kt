package com.example.ui

import android.app.Application
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiPrivacyAdvisor
import com.example.data.AiPrivacyProfileRecommendation
import com.example.data.PrivacyConfig
import com.example.data.PrivacyFilterStatus
import com.example.data.PrivacyMaskMode
import com.example.data.PrivacyPreferencesRepository
import com.example.service.PrivacyOverlayService
import com.example.service.PrivacyStateHolder
import com.example.service.TiltPrivacySensorManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

sealed interface AiAdvisorUiState {
    data object Idle : AiAdvisorUiState
    data object Loading : AiAdvisorUiState
    data class Success(val recommendation: AiPrivacyProfileRecommendation) : AiAdvisorUiState
    data class Error(val message: String) : AiAdvisorUiState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PrivacyPreferencesRepository(application)
    private val aiAdvisor = AiPrivacyAdvisor()
    private val previewSensorManager = TiltPrivacySensorManager(application)

    val config: StateFlow<PrivacyConfig> = PrivacyStateHolder.config
    val status: StateFlow<PrivacyFilterStatus> = PrivacyStateHolder.status
    val simulatedTiltDeg: StateFlow<Float?> = PrivacyStateHolder.simulatedTiltDeg

    private val _aiState = MutableStateFlow<AiAdvisorUiState>(AiAdvisorUiState.Idle)
    val aiState: StateFlow<AiAdvisorUiState> = _aiState.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(checkOverlayPermission())
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = prefsRepo.configFlow.first()
            PrivacyStateHolder.setConfig(saved)
        }

        // Keep live tilt telemetry active in the dashboard even when the background service is off
        previewSensorManager.start()
        viewModelScope.launch {
            previewSensorManager.reading.collect { reading ->
                if (!PrivacyStateHolder.status.value.isServiceRunning) {
                    PrivacyStateHolder.updateTiltReading(reading)
                }
            }
        }
    }

    fun refreshPermissions() {
        _hasOverlayPermission.value = checkOverlayPermission()
    }

    private fun checkOverlayPermission(): Boolean {
        val ctx = getApplication<Application>()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(ctx)
        } else {
            true
        }
    }

    fun startOverlayShield() {
        refreshPermissions()
        if (!_hasOverlayPermission.value) return
        PrivacyStateHolder.updateConfig { it.copy(isPaused = false) }
        PrivacyOverlayService.start(getApplication())
    }

    fun stopOverlayShield() {
        PrivacyOverlayService.stop(getApplication())
    }

    fun togglePause() {
        updateConfig { it.copy(isPaused = !it.isPaused) }
    }

    fun toggleManualBlackout() {
        updateConfig { it.copy(manualBlackoutActive = !it.manualBlackoutActive, isPaused = false) }
    }

    fun calibrateZero() {
        previewSensorManager.calibrateZero()
        PrivacyStateHolder.requestCalibration()
    }

    fun setSimulatedTilt(deg: Float?) {
        PrivacyStateHolder.setSimulatedTiltDeg(deg)
    }

    fun updateTriggerAngle(angle: Float) {
        updateConfig { cfg ->
            val clamped = angle.coerceIn(1.0f, 30.0f)
            val full = maxOf(cfg.fullPrivacyAngleDeg, clamped + 4f)
            val blackout = maxOf(cfg.blackoutAngleDeg, full + 8f)
            cfg.copy(
                triggerAngleDeg = clamped,
                fullPrivacyAngleDeg = full,
                blackoutAngleDeg = blackout,
                activeProfileName = "Personalizado"
            )
        }
    }

    fun updateFullPrivacyAngle(angle: Float) {
        updateConfig { cfg ->
            val clamped = angle.coerceIn(cfg.triggerAngleDeg + 2f, 55.0f)
            val blackout = maxOf(cfg.blackoutAngleDeg, clamped + 6f)
            cfg.copy(
                fullPrivacyAngleDeg = clamped,
                blackoutAngleDeg = blackout,
                activeProfileName = "Personalizado"
            )
        }
    }

    fun updateBlackoutAngle(angle: Float) {
        updateConfig { cfg ->
            val clamped = angle.coerceIn(cfg.fullPrivacyAngleDeg + 4f, 80.0f)
            cfg.copy(
                blackoutAngleDeg = clamped,
                activeProfileName = "Personalizado"
            )
        }
    }

    fun updateMaxOpacity(opacity: Float) {
        updateConfig { it.copy(maxOpacity = opacity.coerceIn(0.35f, 0.98f)) }
    }

    fun updateSideMaskWidth(percent: Int) {
        updateConfig { it.copy(sideMaskWidthPercent = percent.coerceIn(15, 45)) }
    }

    fun selectMaskMode(mode: PrivacyMaskMode) {
        updateConfig { it.copy(maskMode = mode) }
    }

    fun setMicroLouvers(enabled: Boolean) {
        updateConfig { it.copy(microLouversEnabled = enabled) }
    }

    fun setAutoBlackout(enabled: Boolean) {
        updateConfig { it.copy(autoBlackoutOnTilt = enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        updateConfig { it.copy(keepScreenAwake = enabled) }
    }

    fun applyQuickPreset(presetId: String) {
        when (presetId) {
            "youtube_1deg" -> updateConfig {
                it.copy(
                    triggerAngleDeg = 1.0f,
                    fullPrivacyAngleDeg = 12.0f,
                    blackoutAngleDeg = 42.0f,
                    maxOpacity = 0.92f,
                    sideMaskWidthPercent = 36,
                    maskMode = PrivacyMaskMode.LATERAL,
                    microLouversEnabled = true,
                    autoBlackoutOnTilt = true,
                    keepScreenAwake = true,
                    activeProfileName = "YouTube 1° Anti-Espía"
                )
            }
            "audio_blackout" -> updateConfig {
                it.copy(
                    triggerAngleDeg = 1.0f,
                    fullPrivacyAngleDeg = 8.0f,
                    blackoutAngleDeg = 22.0f,
                    maxOpacity = 0.98f,
                    sideMaskWidthPercent = 40,
                    maskMode = PrivacyMaskMode.FULL_DIM,
                    microLouversEnabled = false,
                    autoBlackoutOnTilt = true,
                    keepScreenAwake = true,
                    activeProfileName = "Audio Pantalla Negra"
                )
            }
            "public_transit" -> updateConfig {
                it.copy(
                    triggerAngleDeg = 1.0f,
                    fullPrivacyAngleDeg = 10.0f,
                    blackoutAngleDeg = 35.0f,
                    maxOpacity = 0.95f,
                    sideMaskWidthPercent = 38,
                    maskMode = PrivacyMaskMode.PERIMETER,
                    microLouversEnabled = true,
                    autoBlackoutOnTilt = true,
                    keepScreenAwake = true,
                    activeProfileName = "Transporte Blindado"
                )
            }
        }
    }

    fun askAiForProfile(scenario: String) {
        if (scenario.isBlank()) return
        viewModelScope.launch {
            _aiState.value = AiAdvisorUiState.Loading
            try {
                val recommendation = aiAdvisor.generatePrivacyProfile(scenario.trim())
                _aiState.value = AiAdvisorUiState.Success(recommendation)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI profile generation timed out", e)
                _aiState.value = AiAdvisorUiState.Error(
                    "La consulta de IA tardó demasiado. Inténtalo de nuevo."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI profile generation failed", e)
                _aiState.value = AiAdvisorUiState.Error(
                    e.localizedMessage ?: "Error al generar perfil de privacidad con IA."
                )
            }
        }
    }

    fun applyAiRecommendation(rec: AiPrivacyProfileRecommendation) {
        updateConfig {
            it.copy(
                triggerAngleDeg = rec.triggerAngleDeg,
                fullPrivacyAngleDeg = rec.fullPrivacyAngleDeg,
                blackoutAngleDeg = rec.blackoutAngleDeg,
                maxOpacity = rec.maxOpacity,
                sideMaskWidthPercent = rec.sideMaskWidthPercent,
                maskMode = rec.maskMode,
                microLouversEnabled = rec.microLouversEnabled,
                keepScreenAwake = rec.keepScreenAwake,
                activeProfileName = rec.profileName,
                isPaused = false
            )
        }
    }

    private fun updateConfig(transform: (PrivacyConfig) -> PrivacyConfig) {
        PrivacyStateHolder.updateConfig(transform)
        val latest = PrivacyStateHolder.config.value
        viewModelScope.launch {
            prefsRepo.saveConfig(latest)
        }
    }

    override fun onCleared() {
        previewSensorManager.stop()
        super.onCleared()
    }
}
