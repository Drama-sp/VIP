package com.example.ai

import android.util.Log
import com.example.data.AiPrivacyProfileRecommendation
import com.example.data.PrivacyMaskMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiPrivacyAdvisor"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiPrivacyAdvisor {

    private val profileSchema = Schema.obj(
        properties = mapOf(
            "profileName" to Schema.string(
                description = "Short descriptive Spanish name for this anti-peep privacy profile (e.g. 'Metro YouTube 1°')"
            ),
            "explanation" to Schema.string(
                description = "Concise 1-2 sentence Spanish explanation of why these angles and mask zone protect the user's Vivo Y28 4G screen in this scenario"
            ),
            "triggerAngleDeg" to Schema.double(
                description = "Tilt angle in degrees where the filter begins activating, from 1.0 to 15.0"
            ),
            "fullPrivacyAngleDeg" to Schema.double(
                description = "Tilt angle in degrees where privacy opacity reaches maximum, from 5.0 to 40.0"
            ),
            "blackoutAngleDeg" to Schema.double(
                description = "Tilt angle in degrees where full screen blackout engages without locking the phone, from 25.0 to 75.0"
            ),
            "maxOpacity" to Schema.double(
                description = "Maximum filter darkness between 0.45 and 0.98"
            ),
            "sideMaskWidthPercent" to Schema.integer(
                description = "Percentage of edge width obscured on each side or top/bottom, from 18 to 44"
            ),
            "maskMode" to Schema.enumeration(
                values = listOf("LATERAL", "PERIMETER", "TOP_BOTTOM", "FULL_DIM"),
                description = "Best privacy mask geometry for this scenario"
            ),
            "microLouversEnabled" to Schema.boolean(
                description = "Whether vertical optical micro-louver lines like iPhone privacy tempered glass should be enabled"
            ),
            "keepScreenAwake" to Schema.boolean(
                description = "Whether screen should stay unlocked and awake while dimmed so apps and audio keep running"
            )
        )
    )

    private val sharedSystemInstruction = content {
        text(
            "Eres un ingeniero experto en privacidad óptica digital para pantallas Android (especialmente Vivo Y28 4G). " +
                "Tu tarea es diseñar configuraciones óptimas de filtro anti-espía por inclinación en grados. " +
                "Recuerda que el usuario quiere proteger contenido en cualquier app (como YouTube, WhatsApp o banca) " +
                "activando el filtro desde tan solo 1° de giro cuando haya riesgo de miradas, y oscureciendo la pantalla " +
                "sin bloquear el teléfono para que el audio y los procesos sigan en marcha. Responde únicamente con el JSON estructurado."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = profileSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generatePrivacyProfile(scenarioPrompt: String): AiPrivacyProfileRecommendation {
        val prompt = """
            Escenario del usuario: "$scenarioPrompt"
            Genera el perfil anti-espía óptimo para usar sobre cualquier app en Vivo Y28 4G.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("El modelo devolvió una respuesta vacía.")
        }

        val json = JSONObject(jsonString)
        val trigger = json.optDouble("triggerAngleDeg", 1.0).toFloat().coerceIn(1.0f, 15.0f)
        val full = json.optDouble("fullPrivacyAngleDeg", 14.0).toFloat().coerceIn(trigger + 2f, 45.0f)
        val blackout = json.optDouble("blackoutAngleDeg", 45.0).toFloat().coerceIn(full + 5f, 80.0f)
        val mode = runCatching {
            PrivacyMaskMode.valueOf(json.optString("maskMode", "LATERAL"))
        }.getOrDefault(PrivacyMaskMode.LATERAL)

        return AiPrivacyProfileRecommendation(
            profileName = json.optString("profileName", "Perfil IA Personalizado"),
            explanation = json.optString(
                "explanation",
                "Configuración optimizada para bloquear miradas laterales desde el primer grado de giro."
            ),
            triggerAngleDeg = trigger,
            fullPrivacyAngleDeg = full,
            blackoutAngleDeg = blackout,
            maxOpacity = json.optDouble("maxOpacity", 0.90).toFloat().coerceIn(0.40f, 0.98f),
            sideMaskWidthPercent = json.optInt("sideMaskWidthPercent", 34).coerceIn(16, 45),
            maskMode = mode,
            microLouversEnabled = json.optBoolean("microLouversEnabled", true),
            keepScreenAwake = json.optBoolean("keepScreenAwake", true)
        )
    }
}
