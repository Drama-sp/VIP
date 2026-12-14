package com.example.data

enum class PrivacyMaskMode(
    val title: String,
    val subtitle: String
) {
    LATERAL(
        title = "Anti-Miradas Lateral",
        subtitle = "Oscurece los bordes izquierdo y derecho como un cristal templado anti-espía"
    ),
    PERIMETER(
        title = "Viñeta Central",
        subtitle = "Mantiene solo un visor central claro y oculta todo el contorno"
    ),
    TOP_BOTTOM(
        title = "Franjas Sup/Inf",
        subtitle = "Oculta encabezados, chats superiores y barras inferiores al instante"
    ),
    FULL_DIM(
        title = "Oscurecimiento Total",
        subtitle = "Apaga visualmente toda la pantalla sin bloquear YouTube ni audio"
    )
}

data class PrivacyConfig(
    val triggerAngleDeg: Float = 1.0f,
    val fullPrivacyAngleDeg: Float = 16.0f,
    val blackoutAngleDeg: Float = 48.0f,
    val maxOpacity: Float = 0.90f,
    val sideMaskWidthPercent: Int = 34,
    val maskMode: PrivacyMaskMode = PrivacyMaskMode.LATERAL,
    val microLouversEnabled: Boolean = true,
    val autoBlackoutOnTilt: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val manualBlackoutActive: Boolean = false,
    val isPaused: Boolean = false,
    val activeProfileName: String = "Escudo 1° Ultra-Sensible",
    val calibratedPitchDeg: Float = 0f,
    val calibratedRollDeg: Float = 0f
)

data class TiltReading(
    val rawPitchDeg: Float = 0f,
    val rawRollDeg: Float = 0f,
    val deltaPitchDeg: Float = 0f,
    val deltaRollDeg: Float = 0f,
    val effectiveTiltDeg: Float = 0f,
    val directionalBias: Float = 0f, // -1f = tilted left, +1f = tilted right
    val sensorSourceName: String = "Inicializando sensor..."
)

data class PrivacyFilterStatus(
    val isServiceRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isManualBlackout: Boolean = false,
    val currentIntensity: Float = 0f,
    val isAutoBlackoutTriggered: Boolean = false,
    val tiltReading: TiltReading = TiltReading()
)

data class AiPrivacyProfileRecommendation(
    val profileName: String,
    val explanation: String,
    val triggerAngleDeg: Float,
    val fullPrivacyAngleDeg: Float,
    val blackoutAngleDeg: Float,
    val maxOpacity: Float,
    val sideMaskWidthPercent: Int,
    val maskMode: PrivacyMaskMode,
    val microLouversEnabled: Boolean,
    val keepScreenAwake: Boolean
)
