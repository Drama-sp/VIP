package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PrivacyConfig
import com.example.data.PrivacyFilterStatus
import com.example.data.PrivacyMaskMode
import com.example.service.PrivacyStateHolder
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrivacyCyan
import com.example.ui.theme.ShieldEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TiltVisualizerCard(
    config: PrivacyConfig,
    status: PrivacyFilterStatus,
    simulatedTiltDeg: Float?,
    onCalibrateClick: () -> Unit,
    onSimulatedTiltChange: (Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTilt = simulatedTiltDeg ?: status.tiltReading.effectiveTiltDeg
    val (intensity, isAutoBlackout) = PrivacyStateHolder.computeFilterIntensity(activeTilt, config)
    val isBlackout = isAutoBlackout || config.manualBlackoutActive

    val statusColor by animateColorAsState(
        targetValue = when {
            config.isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
            isBlackout -> AlertAmber
            intensity > 0.05f -> PrivacyCyan
            else -> ShieldEmerald
        },
        label = "tilt_status_color"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Radar de Inclinación en Vivo",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = status.tiltReading.sensorSourceName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = onCalibrateClick,
                    modifier = Modifier.testTag("calibrate_zero_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Calibrar ángulo cero",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Calibrar 0°",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Tilt Gauge
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 12.dp.toPx()
                        val pad = strokeW / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        val topLeft = Offset(pad, pad)

                        drawArc(
                            color = ObsidianSurfaceHigh,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        val maxScale = 60f
                        val clampedSweep = (activeTilt / maxScale).coerceIn(0f, 1f) * 260f
                        drawArc(
                            color = statusColor,
                            startAngle = 140f,
                            sweepAngle = clampedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        // Trigger threshold tick marker
                        val triggerAngleRad =
                            (140f + (config.triggerAngleDeg / maxScale).coerceIn(0f, 1f) * 260f) *
                                PI.toFloat() / 180f
                        val rInner = arcSize.width / 2f - strokeW * 0.7f
                        val rOuter = arcSize.width / 2f + strokeW * 0.7f
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawLine(
                            color = Color.White,
                            start = Offset(
                                cx + cos(triggerAngleRad) * rInner,
                                cy + sin(triggerAngleRad) * rInner
                            ),
                            end = Offset(
                                cx + cos(triggerAngleRad) * rOuter,
                                cy + sin(triggerAngleRad) * rOuter
                            ),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format("%.1f°", activeTilt),
                            style = MaterialTheme.typography.headlineMedium,
                            color = statusColor
                        )
                        Text(
                            text = when {
                                config.isPaused -> "PAUSADO"
                                isBlackout -> "NEGRO 99%"
                                intensity > 0.05f -> "FILTRO ${(intensity * 100).toInt()}%"
                                else -> "DESPEJADO"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Miniature Live Phone Preview (shows YouTube-like UI behind privacy louvers)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianVoid)
                        .border(1.5.dp, ObsidianOutline, RoundedCornerShape(16.dp))
                ) {
                    // Simulated YouTube / content screen underneath
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1F3B5C), Color(0xFF0F6B7A))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF334155))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF243044))
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(PrivacyCyan.copy(alpha = 0.4f))
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF1E293B))
                            )
                        }
                    }

                    // Live Privacy Filter Overlay Simulation
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (!config.isPaused && (intensity > 0.01f || isBlackout)) {
                            if (isBlackout) {
                                drawRect(Color.Black.copy(alpha = 0.97f))
                            } else {
                                val maxA = (intensity * config.maxOpacity).coerceIn(0f, 0.98f)
                                when (config.maskMode) {
                                    PrivacyMaskMode.LATERAL -> {
                                        val frac = (config.sideMaskWidthPercent / 100f)
                                            .coerceIn(0.15f, 0.45f)
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                0f to Color.Black.copy(alpha = maxA),
                                                frac to Color.Black.copy(alpha = maxA * 0.22f),
                                                1f - frac to Color.Black.copy(alpha = maxA * 0.22f),
                                                1f to Color.Black.copy(alpha = maxA)
                                            )
                                        )
                                    }
                                    PrivacyMaskMode.PERIMETER -> {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                0.22f to Color.Black.copy(alpha = maxA * 0.12f),
                                                0.62f to Color.Black.copy(alpha = maxA * 0.72f),
                                                1f to Color.Black.copy(alpha = maxA)
                                            )
                                        )
                                    }
                                    PrivacyMaskMode.TOP_BOTTOM -> {
                                        val frac = (config.sideMaskWidthPercent / 100f)
                                            .coerceIn(0.15f, 0.45f)
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0f to Color.Black.copy(alpha = maxA),
                                                frac to Color.Black.copy(alpha = maxA * 0.15f),
                                                1f - frac to Color.Black.copy(alpha = maxA * 0.15f),
                                                1f to Color.Black.copy(alpha = maxA)
                                            )
                                        )
                                    }
                                    PrivacyMaskMode.FULL_DIM -> {
                                        drawRect(Color.Black.copy(alpha = maxA))
                                    }
                                }
                                if (config.microLouversEnabled && config.maskMode != PrivacyMaskMode.FULL_DIM) {
                                    val step = 4.dp.toPx()
                                    var x = 0f
                                    val lineColor = Color.Black.copy(alpha = intensity * 0.45f)
                                    while (x < size.width) {
                                        drawLine(
                                            color = lineColor,
                                            start = Offset(x, 0f),
                                            end = Offset(x, size.height),
                                            strokeWidth = 1.5f
                                        )
                                        x += step
                                    }
                                }
                            }
                        }
                    }

                    // Tag label inside preview
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianSurface.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isBlackout) "Sin Bloqueo" else "Vista Previa",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Optional Manual Tilt Simulator for instant testing without turning the phone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = PrivacyCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Simular giro manualmente",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = simulatedTiltDeg != null,
                        onCheckedChange = { enabled ->
                            onSimulatedTiltChange(if (enabled) 5.0f else null)
                        },
                        modifier = Modifier.testTag("manual_tilt_sim_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = PrivacyCyan
                        )
                    )
                }

                if (simulatedTiltDeg != null) {
                    Slider(
                        value = simulatedTiltDeg,
                        onValueChange = { onSimulatedTiltChange(it) },
                        valueRange = 0f..60f,
                        modifier = Modifier.testTag("manual_tilt_sim_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = PrivacyCyan,
                            activeTrackColor = PrivacyCyan
                        )
                    )
                    Text(
                        text = "Ángulo simulado: ${String.format("%.1f°", simulatedTiltDeg)} (desactiva para volver al sensor real)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
