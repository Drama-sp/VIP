package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiPrivacyProfileRecommendation
import com.example.ui.AiAdvisorUiState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrivacyCyan
import com.example.ui.theme.ShieldEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiShieldScreen(
    aiState: AiAdvisorUiState,
    hasOverlayPermission: Boolean,
    onAskAi: (String) -> Unit,
    onApplyRecommendation: (AiPrivacyProfileRecommendation) -> Unit,
    onApplyAndLaunchOverlay: (AiPrivacyProfileRecommendation) -> Unit,
    modifier: Modifier = Modifier
) {
    var scenarioInput by rememberSaveable {
        mutableStateOf("Voy en el autobús viendo YouTube y quiero ocultar los lados al girar aunque sea 1 grado")
    }
    var appliedProfileName by rememberSaveable { mutableStateOf<String?>(null) }

    val quickScenarios = listOf(
        "Autobús viendo YouTube con gente al lado",
        "Oficina usando WhatsApp y banca móvil",
        "Cama escuchando música con pantalla negra sin bloquear",
        "Cafetería con pantalla en vertical y horizontal"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = PrivacyCyan,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "IA Escudo Inteligente",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Describe dónde estás o qué app vas a usar y la IA calibrará los ángulos, micro-láminas y zonas de ocultación ideales para tu móvil.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = scenarioInput,
                            onValueChange = { scenarioInput = it },
                            label = { Text("Describe tu situación o app") },
                            placeholder = { Text("Ej: Estoy en el metro leyendo chats y viendo vídeos...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_scenario_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickScenarios.forEachIndexed { idx, prompt ->
                                AssistChip(
                                    onClick = { scenarioInput = prompt },
                                    label = { Text(prompt, maxLines = 1) },
                                    modifier = Modifier.testTag("ai_quick_chip_$idx")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                appliedProfileName = null
                                onAskAi(scenarioInput)
                            },
                            enabled = aiState !is AiAdvisorUiState.Loading && scenarioInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_ai_profile_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrivacyCyan,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Calibrar Filtro con IA",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item {
                when (aiState) {
                    is AiAdvisorUiState.Idle -> {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "¿Qué ajusta la IA automáticamente?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "• Ángulo de disparo desde 1.0° según tu postura.\n" +
                                        "• Geometría de máscara (lateral, viñeta, franjas o total).\n" +
                                        "• Nivel de micro-láminas ópticas y ángulo de pantalla negra sin bloquear procesos ni audio.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is AiAdvisorUiState.Loading -> {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = PrivacyCyan,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        text = "Calculando perfil anti-espía...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Optimizando ángulos de inclinación y ocultación óptica",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is AiAdvisorUiState.Error -> {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = AlertCoral
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "No se pudo generar el perfil",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                OutlinedButton(
                                    onClick = { onAskAi(scenarioInput) },
                                    modifier = Modifier.testTag("retry_ai_button")
                                ) {
                                    Text("Reintentar")
                                }
                            }
                        }
                    }

                    is AiAdvisorUiState.Success -> {
                        val rec = aiState.recommendation
                        val isApplied = appliedProfileName == rec.profileName
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = rec.profileName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrivacyCyan
                                )
                                Text(
                                    text = rec.explanation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricPill("Disparo: ${String.format("%.1f°", rec.triggerAngleDeg)}")
                                    MetricPill("Máscara: ${rec.maskMode.title}")
                                    MetricPill("Opacidad: ${(rec.maxOpacity * 100).toInt()}%")
                                    MetricPill("Negro: ${rec.blackoutAngleDeg.toInt()}°")
                                    MetricPill(
                                        if (rec.microLouversEnabled) "Micro-láminas: ON" else "Micro-láminas: OFF"
                                    )
                                }

                                Button(
                                    onClick = {
                                        appliedProfileName = rec.profileName
                                        if (hasOverlayPermission) {
                                            onApplyAndLaunchOverlay(rec)
                                        } else {
                                            onApplyRecommendation(rec)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("apply_ai_profile_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ShieldEmerald,
                                        contentColor = ObsidianVoid
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            isApplied -> "Perfil Aplicado al Escudo"
                                            hasOverlayPermission -> "Aplicar y Activar Escudo Flotante"
                                            else -> "Aplicar Configuración"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
