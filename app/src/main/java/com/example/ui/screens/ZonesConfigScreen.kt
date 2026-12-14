package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PrivacyConfig
import com.example.data.PrivacyMaskMode
import com.example.data.TiltReading
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrivacyCyan
import com.example.ui.theme.ShieldEmerald
import kotlin.math.roundToInt

@Composable
fun ZonesConfigScreen(
    config: PrivacyConfig,
    tiltReading: TiltReading,
    onSelectMaskMode: (PrivacyMaskMode) -> Unit,
    onSideMaskWidthChange: (Int) -> Unit,
    onMicroLouversChange: (Boolean) -> Unit,
    onFullPrivacyAngleChange: (Float) -> Unit,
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
            item {
                Text(
                    text = "Zonas y Cristal Anti-Miradas",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Elige qué partes de tu pantalla se ocultan automáticamente sobre cualquier app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrivacyMaskMode.entries.forEach { mode ->
                        val selected = config.maskMode == mode
                        MaskModeOptionCard(
                            mode = mode,
                            selected = selected,
                            onClick = { onSelectMaskMode(mode) }
                        )
                    }
                }
            }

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
                            text = "Óptica de Cristal Templado Digital",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Micro-Láminas Anti-Espía",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Añade un entramado óptico vertical que bloquea la visión desde ángulos laterales",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.microLouversEnabled,
                                onCheckedChange = onMicroLouversChange,
                                modifier = Modifier.testTag("micro_louvers_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = PrivacyCyan
                                )
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Anchura de ocultación lateral / franjas",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${config.sideMaskWidthPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrivacyCyan
                                )
                            }
                            Slider(
                                value = config.sideMaskWidthPercent.toFloat(),
                                onValueChange = { onSideMaskWidthChange(it.roundToInt()) },
                                valueRange = 15f..45f,
                                modifier = Modifier.testTag("side_mask_width_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = PrivacyCyan,
                                    activeTrackColor = PrivacyCyan
                                )
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ángulo de protección completa",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${config.fullPrivacyAngleDeg.toInt()}°",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrivacyCyan
                                )
                            }
                            Slider(
                                value = config.fullPrivacyAngleDeg,
                                onValueChange = { onFullPrivacyAngleChange(it.roundToInt().toFloat()) },
                                valueRange = (config.triggerAngleDeg + 2f)..45f,
                                modifier = Modifier.testTag("full_privacy_angle_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = PrivacyCyan,
                                    activeTrackColor = PrivacyCyan
                                )
                            )
                        }
                    }
                }
            }

            // Vivo Y28 4G / Hardware Sensor Diagnostics Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                tint = ShieldEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Telemetría de Sensor Activo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Fuente: ${tiltReading.sensorSourceName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Δ Pitch: ${String.format("%.1f°", tiltReading.deltaPitchDeg)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrivacyCyan
                            )
                            Text(
                                text = "Δ Roll: ${String.format("%.1f°", tiltReading.deltaRollDeg)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrivacyCyan
                            )
                            Text(
                                text = "3D: ${String.format("%.1f°", tiltReading.effectiveTiltDeg)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ShieldEmerald
                            )
                        }
                        Text(
                            text = "Optimizado con fusión vectorial 3D para funcionar con precisión de 1° tanto en vertical como en horizontal (YouTube a pantalla completa) en Vivo Y28 4G.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaskModeOptionCard(
    mode: PrivacyMaskMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) PrivacyCyan else ObsidianOutline
    val bgColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else ObsidianSurfaceElevated

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(bgColor)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("mask_mode_${mode.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mini visual thumbnail of the mask geometry
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 62.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1F3B5C))
                .border(1.dp, ObsidianOutline, RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (mode) {
                    PrivacyMaskMode.LATERAL -> {
                        drawRect(
                            Brush.horizontalGradient(
                                0f to Color.Black.copy(alpha = 0.95f),
                                0.38f to Color.Transparent,
                                0.62f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    }
                    PrivacyMaskMode.PERIMETER -> {
                        drawRect(
                            Brush.radialGradient(
                                0.2f to Color.Transparent,
                                0.7f to Color.Black.copy(alpha = 0.85f),
                                1f to Color.Black
                            )
                        )
                    }
                    PrivacyMaskMode.TOP_BOTTOM -> {
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.95f),
                                0.35f to Color.Transparent,
                                0.65f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    }
                    PrivacyMaskMode.FULL_DIM -> {
                        drawRect(Color.Black.copy(alpha = 0.85f))
                    }
                }
                if (mode != PrivacyMaskMode.FULL_DIM) {
                    var x = 0f
                    while (x < size.width) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.3f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += 5f
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) PrivacyCyan else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (selected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Seleccionado",
                tint = PrivacyCyan,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
