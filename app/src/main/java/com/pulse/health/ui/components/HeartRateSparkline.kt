package com.pulse.health.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.health.data.model.HeartRateSample
import com.pulse.health.ui.theme.PulseCardBorder
import com.pulse.health.ui.theme.PulseLiveRed
import com.pulse.health.ui.theme.PulseStrainBlue
import com.pulse.health.ui.theme.PulseSurface
import com.pulse.health.ui.theme.PulseTextPrimary
import com.pulse.health.ui.theme.PulseTextSecondary
import com.pulse.health.ui.theme.PulseTextTertiary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HeartRateSparkline(
    samples: List<HeartRateSample>,
    currentBpm: Int?,
    lastRecordedBpm: Int?,
    lastRecordedTime: Instant?,
    restingBpm: Int?,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())

    val minBpm = samples.minOfOrNull { it.bpm } ?: (restingBpm ?: 60)
    val maxBpm = samples.maxOfOrNull { it.bpm } ?: ((currentBpm ?: lastRecordedBpm ?: 80) + 15)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PulseSurface)
            .border(1.dp, PulseCardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            // Header with Wrist/Charging State & BPM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLive) PulseLiveRed.copy(alpha = pulseAlpha)
                                else PulseTextTertiary
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLive) "LIVE HEART RATE" else "OFF WRIST / CHARGING",
                        color = if (isLive) PulseTextSecondary else PulseTextTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = when {
                            currentBpm != null -> "$currentBpm"
                            lastRecordedBpm != null -> "$lastRecordedBpm"
                            else -> "--"
                        },
                        color = if (isLive) PulseTextPrimary else PulseTextSecondary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BPM",
                        color = PulseTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Graph Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                val width = size.width
                val height = size.height

                if (samples.size < 2) {
                    // Draw a subtle resting horizontal baseline when watch is idle or off wrist
                    val midY = height / 2f
                    drawLine(
                        color = PulseCardBorder,
                        start = androidx.compose.ui.geometry.Offset(0f, midY),
                        end = androidx.compose.ui.geometry.Offset(width, midY),
                        strokeWidth = 2.dp.toPx()
                    )
                    return@Canvas
                }

                val bpmRange = (maxBpm - minBpm).coerceAtLeast(15).toFloat()
                val stepX = width / (samples.size - 1)

                val points = samples.mapIndexed { index, sample ->
                    val normalizedY = 1.0f - ((sample.bpm - minBpm) / bpmRange)
                    val x = index * stepX
                    val y = normalizedY * (height - 20f) + 10f
                    androidx.compose.ui.geometry.Offset(x, y)
                }

                val strokePath = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 0 until points.size - 1) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val controlX = (p0.x + p1.x) / 2f
                        cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, height)
                    lineTo(points.first().x, height)
                    close()
                }

                // Shaded area
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            PulseStrainBlue.copy(alpha = if (isLive) 0.35f else 0.12f),
                            Color.Transparent
                        )
                    )
                )

                // Line
                drawPath(
                    path = strokePath,
                    color = if (isLive) PulseStrainBlue else PulseStrainBlue.copy(alpha = 0.5f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Last point dot
                drawCircle(
                    color = if (isLive) PulseStrainBlue else PulseTextTertiary,
                    radius = 4.dp.toPx(),
                    center = points.last()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (samples.isNotEmpty()) "60m window" else "No readings today",
                    color = PulseTextTertiary,
                    fontSize = 11.sp
                )
                Text(
                    text = if (restingBpm != null) "RHR $restingBpm BPM" else "RHR --",
                    color = PulseTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (lastRecordedTime != null) "Last: ${timeFormatter.format(lastRecordedTime)}" else "Idle",
                    color = PulseTextTertiary,
                    fontSize = 11.sp
                )
            }
        }
    }
}
