package com.pulse.health.ui.dashboard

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.health.data.model.StrainZone
import com.pulse.health.data.model.StressLevel
import com.pulse.health.ui.components.HeartRateSparkline
import com.pulse.health.ui.theme.PulseCardBorder
import com.pulse.health.ui.theme.PulseRecoveryGreen
import com.pulse.health.ui.theme.PulseRecoveryRed
import com.pulse.health.ui.theme.PulseRecoveryYellow
import com.pulse.health.ui.theme.PulseStrainBlue
import com.pulse.health.ui.theme.PulseSurface
import com.pulse.health.ui.theme.PulseSurfaceVariant
import com.pulse.health.ui.theme.PulseTextPrimary
import com.pulse.health.ui.theme.PulseTextSecondary
import com.pulse.health.ui.theme.PulseTextTertiary

@Composable
fun HealthTabScreen(
    viewModel: PulseViewModel,
    modifier: Modifier = Modifier
) {
    val metrics by viewModel.metrics.collectAsState()
    val hrSamples by viewModel.hrSamples.collectAsState()

    val stressColor = when (metrics.stress.level) {
        StressLevel.LOW -> PulseRecoveryGreen
        StressLevel.MEDIUM -> PulseRecoveryYellow
        StressLevel.HIGH -> PulseRecoveryRed
    }

    val minBpm = hrSamples.minOfOrNull { it.bpm } ?: metrics.restingHr ?: 54
    val maxBpm = hrSamples.maxOfOrNull { it.bpm } ?: (metrics.currentBpm ?: 85)
    val avgBpm = if (hrSamples.isNotEmpty()) hrSamples.map { it.bpm }.average().toInt() else metrics.restingHr ?: 68

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Title
        Text(
            text = "HEART & STRESS MONITOR",
            color = PulseTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 1. AUTONOMIC STRESS MONITOR CARD
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PulseSurface)
                .border(1.dp, PulseCardBorder, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(stressColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Stress",
                                tint = stressColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "STRESS INDEX",
                            color = PulseTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(stressColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = metrics.stress.level.label,
                            color = stressColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${metrics.stress.score}",
                        color = PulseTextPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = " / 100",
                        color = PulseTextTertiary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { (metrics.stress.score / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = stressColor,
                    trackColor = PulseSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = metrics.stress.summary,
                    color = PulseTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. HEART RATE CURVE
        HeartRateSparkline(
            samples = hrSamples,
            currentBpm = metrics.currentBpm,
            lastRecordedBpm = metrics.lastRecordedBpm,
            lastRecordedTime = metrics.lastRecordedBpmTime,
            restingBpm = metrics.restingHr,
            isLive = metrics.currentBpm != null
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3. 4-PANE HR METRIC STRIP (Min, Max, Avg, Resting)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HRStatBox("MIN", "$minBpm", "BPM", PulseStrainBlue, Modifier.weight(1f))
            HRStatBox("AVG", "$avgBpm", "BPM", PulseTextPrimary, Modifier.weight(1f))
            HRStatBox("MAX", "$maxBpm", "BPM", PulseRecoveryRed, Modifier.weight(1f))
            HRStatBox("REST", "${metrics.restingHr ?: "--"}", "BPM", PulseRecoveryGreen, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 4. HEART RATE RESERVE (HRR) ZONES BREAKDOWN
        Text(
            text = "HEART RATE RESERVE ZONES (STRAIN ACCUMULATION)",
            color = PulseTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
        )

        val totalZoneMinutes = metrics.zoneMinutes.values.sum().coerceAtLeast(1)

        StrainZone.values().reversed().forEach { zone ->
            val minutes = metrics.zoneMinutes[zone] ?: 0
            val ratio = minutes.toFloat() / totalZoneMinutes.toFloat()
            val zoneColor = when (zone) {
                StrainZone.ZONE_5 -> PulseRecoveryRed
                StrainZone.ZONE_4 -> Color(0xFFFF9100)
                StrainZone.ZONE_3 -> PulseRecoveryYellow
                StrainZone.ZONE_2 -> PulseStrainBlue
                StrainZone.ZONE_1 -> PulseRecoveryGreen
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PulseSurface)
                    .border(1.dp, PulseCardBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = zone.label,
                            color = PulseTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = zone.rangeLabel,
                            color = PulseTextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(PulseSurfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio.coerceIn(0.05f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(zoneColor)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${minutes}m",
                            color = zoneColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun HRStatBox(
    label: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PulseSurface)
            .border(1.dp, PulseCardBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = PulseTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = color,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = unit,
                color = PulseTextTertiary,
                fontSize = 9.sp
            )
        }
    }
}
