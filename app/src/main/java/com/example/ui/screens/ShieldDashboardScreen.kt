package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PrivacyConfig
import com.example.data.PrivacyFilterStatus
import com.example.ui.components.TiltVisualizerCard
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrivacyCyan
import com.example.ui.theme.ShieldEmerald
import kotlin.math.roundToInt

@Composable
fun ShieldDashboardScreen(
    config: PrivacyConfig,
    status: PrivacyFilterStatus,
    hasOverlayPermission: Boolean,
    simulatedTiltDeg: Float?,
    onRequestOverlayPermission: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleBlackout: () -> Unit,
    onCalibrateZero: () -> Unit,
    onSimulatedTiltChange: (Float?) -> Unit,
    onApplyPreset: (String) -> Unit,
    onTriggerAngleChange: (Float) -> Unit,
    onMaxOpacityChange: (Float) -> Unit,
    onBlackoutAngleChange: (Float) -> Unit,
    onAutoBlackoutChange: (Boolean) -> Unit,
    onKeepAwakeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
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
            // Hero Banner & Primary Floating Service Launch Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_privacy_hero_1797248173962),
                                contentDescription = stringResource(R.string.hero_banner_description),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                ObsidianVoid.copy(alpha = 0.25f),
                                                ObsidianSurfaceElevated.copy(alpha = 0.95f)
                                            )
                                        )
                                    )
                            )

                            // Status pill
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ObsidianVoid.copy(alpha = 0.80f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (status.isServiceRunning) ShieldEmerald else AlertAmber
                                        )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (status.isServiceRunning) {
                                        "ACTIVO SOBRE OTRAS APPS"
                                    } else {
                                        "LISTO PARA SEGUNDO PLANO"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Escudo Anti-Espía Sin Bloqueo",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Perfil: ${config.activeProfileName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PrivacyCyan
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!hasOverlayPermission) {
                                Text(
                                    text = "Para dibujar el filtro anti-miradas y controles flotantes sobre YouTube u otras apps, habilita \"Mostrar sobre otras apps\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onRequestOverlayPermission,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("grant_overlay_permission_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AlertAmber,
                                        contentColor = ObsidianVoid
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Permitir Superposición Sobre Apps",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!status.isServiceRunning) {
                                        Button(
                                            onClick = onStartOverlay,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .testTag("start_shield_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PrivacyCyan,
                                                contentColor = ObsidianVoid
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shield,
                                                contentDescription = null
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Activar Escudo Flotante",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = onTogglePause,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("pause_resume_shield_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (config.isPaused) ShieldEmerald else ObsidianSurface,
                                                contentColor = if (config.isPaused) ObsidianVoid else MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            Icon(
                                                imageVector = if (config.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                                contentDescription = null
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (config.isPaused) "Reanudar" else "Pausar",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onStopOverlay,
                                            modifier = Modifier
                                                .height(50.dp)
                                                .testTag("stop_shield_button"),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = AlertCoral
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Stop,
                                                contentDescription = "Detener escudo"
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Detener")
                                        }
                                    }
                                }

                                // Instant Blackout Without Locking button
                                OutlinedButton(
                                    onClick = {
                                        if (!status.isServiceRunning) {
                                            onStartOverlay()
                                        }
                                        onToggleBlackout()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("instant_blackout_button"),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (config.manualBlackoutActive) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            Color.Transparent
                                        },
                                        contentColor = if (config.manualBlackoutActive) {
                                            AlertAmber
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Brightness2,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (config.manualBlackoutActive) {
                                            "Desactivar Pantalla Negra (Audio Activo)"
                                        } else {
                                            "Modo Pantalla Negra Sin Bloqueo"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Mode Presets
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = config.activeProfileName == "YouTube 1° Anti-Espía",
                            onClick = { onApplyPreset("youtube_1deg") },
                            label = { Text("YouTube 1° Anti-Espía") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("preset_youtube_1deg"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = PrivacyCyan
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = config.activeProfileName == "Audio Pantalla Negra",
                            onClick = { onApplyPreset("audio_blackout") },
                            label = { Text("Audio Pantalla Negra") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Brightness2,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("preset_audio_blackout"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = PrivacyCyan
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = config.activeProfileName == "Transporte Blindado",
                            onClick = { onApplyPreset("public_transit") },
                            label = { Text("Transporte Blindado") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("preset_public_transit"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = PrivacyCyan
                            )
                        )
                    }
                }
            }

            // Live Tilt Radar & Simulator
            item {
                TiltVisualizerCard(
                    config = config,
                    status = status,
                    simulatedTiltDeg = simulatedTiltDeg,
                    onCalibrateClick = onCalibrateZero,
                    onSimulatedTiltChange = onSimulatedTiltChange
                )
            }

            // Precision Angle & Screen-Awake Controls
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Sensibilidad de Giro y Sin Bloqueo",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // 1-degree trigger slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ángulo mínimo de activación",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format("%.1f°", config.triggerAngleDeg),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrivacyCyan
                                )
                            }
                            Slider(
                                value = config.triggerAngleDeg,
                                onValueChange = { raw ->
                                    val snapped = (raw * 2f).roundToInt() / 2f
                                    onTriggerAngleChange(snapped)
                                },
                                valueRange = 1.0f..25.0f,
                                modifier = Modifier.testTag("trigger_angle_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = PrivacyCyan,
                                    activeTrackColor = PrivacyCyan
                                )
                            )
                            Text(
                                text = "En 1.0° el filtro reacciona apenas inclines el móvil aunque sea un grado.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Max opacity slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Intensidad de oscurecimiento",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(config.maxOpacity * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrivacyCyan
                                )
                            }
                            Slider(
                                value = config.maxOpacity,
                                onValueChange = onMaxOpacityChange,
                                valueRange = 0.40f..0.98f,
                                modifier = Modifier.testTag("max_opacity_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = PrivacyCyan,
                                    activeTrackColor = PrivacyCyan
                                )
                            )
                        }

                        // Auto Blackout on stronger tilt
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Oscurecimiento total al girar más",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Gira a ${config.blackoutAngleDeg.toInt()}° para apagar visualmente la pantalla sin pausar YouTube",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.autoBlackoutOnTilt,
                                onCheckedChange = onAutoBlackoutChange,
                                modifier = Modifier.testTag("auto_blackout_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = ShieldEmerald
                                )
                            )
                        }

                        if (config.autoBlackoutOnTilt) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Ángulo de pantalla negra total",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${config.blackoutAngleDeg.toInt()}°",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AlertAmber
                                    )
                                }
                                Slider(
                                    value = config.blackoutAngleDeg,
                                    onValueChange = { onBlackoutAngleChange(it.roundToInt().toFloat()) },
                                    valueRange = 20f..75f,
                                    modifier = Modifier.testTag("blackout_angle_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = AlertAmber,
                                        activeTrackColor = AlertAmber
                                    )
                                )
                            }
                        }

                        // Keep Screen Unlocked & Awake
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mantener procesos activos sin bloquear",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Evita que el teléfono se suspenda o corte el audio mientras la pantalla está oscurecida",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.keepScreenAwake,
                                onCheckedChange = onKeepAwakeChange,
                                modifier = Modifier.testTag("keep_awake_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = PrivacyCyan
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
