package com.pulse.health.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.health.ui.theme.PulseCardBorder
import com.pulse.health.ui.theme.PulseTextPrimary
import com.pulse.health.ui.theme.PulseTextSecondary
import com.pulse.health.ui.theme.PulseTextTertiary

@Composable
fun CircularGaugeIndicator(
    progress: Float?, // null if unmeasured / not worn
    valueText: String,
    labelText: String,
    activeColor: Color,
    secondaryColor: Color = activeColor.copy(alpha = 0.7f),
    size: Dp = 100.dp,
    strokeWidth: Dp = 9.dp,
    unitText: String? = null,
    statusSubtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(progress) {
        if (progress != null) {
            animatedProgress.animateTo(
                targetValue = progress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
            )
        } else {
            animatedProgress.snapTo(0f)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.size(size)) {
                val strokePx = strokeWidth.toPx()
                val radius = (this.size.minDimension - strokePx) / 2f
                val centerOffset = this.center

                // Background track
                drawCircle(
                    color = PulseCardBorder.copy(alpha = 0.7f),
                    radius = radius,
                    center = centerOffset,
                    style = Stroke(width = strokePx)
                )

                // Active arc (only if progress is valid)
                if (progress != null && animatedProgress.value > 0f) {
                    val sweepAngle = animatedProgress.value * 360f
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(secondaryColor, activeColor, secondaryColor)
                        ),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round
                        )
                    )
                }
            }

            // Central Value Display
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = valueText,
                    color = if (progress != null) PulseTextPrimary else PulseTextTertiary,
                    fontSize = if (size < 100.dp) 18.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                if (unitText != null) {
                    Text(
                        text = unitText,
                        color = PulseTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = labelText.uppercase(),
            color = PulseTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        if (statusSubtitle != null) {
            Text(
                text = statusSubtitle,
                color = PulseTextTertiary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
