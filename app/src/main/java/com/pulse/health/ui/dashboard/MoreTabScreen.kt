package com.pulse.health.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.health.data.health.SamsungHealthSyncHelper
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
fun MoreTabScreen(
    viewModel: PulseViewModel,
    onOpenManualSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val watchStatus by viewModel.watchStatus.collectAsState()

    val connectionLabel = watchStatus.connectionLabel
    val connectionColor = if (watchStatus.isConnected) PulseRecoveryGreen else PulseRecoveryRed

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(
            text = "SETTINGS & DEVICE HUB",
            color = PulseTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 1. WATCH STATUS CARD & WEAR STATE TOGGLE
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
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(PulseStrainBlue.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Watch,
                                contentDescription = "Watch",
                                tint = PulseStrainBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Samsung Galaxy Watch 4",
                                color = PulseTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Wear OS 3+ · Samsung Health Link",
                                color = PulseTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(connectionColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = connectionLabel,
                            color = connectionColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Status: $connectionLabel",
                        color = PulseTextSecondary,
                        fontSize = 12.sp
                    )

                    Button(
                        onClick = { viewModel.requestSync() },
                        colors = ButtonDefaults.buttonColors(containerColor = PulseSurfaceVariant),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Sync Now",
                            color = PulseStrainBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Biometric data flows automatically from Samsung Health via Health Connect.",
                    color = PulseTextTertiary,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. QUICK ACTIONS
        Text(
            text = "DATA & SYNC CONTROLS",
            color = PulseTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )

        // Sync Now
        ActionRow(
            icon = Icons.Default.Refresh,
            iconTint = PulseStrainBlue,
            title = "Force Sync Samsung Health",
            subtitle = "Pull the latest HR, sleep, and activity records now",
            onClick = { viewModel.requestSync() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Log Sleep Manually
        ActionRow(
            icon = Icons.Default.Bedtime,
            iconTint = Color(0xFFB388FF),
            title = "Log Sleep Manually",
            subtitle = "Enter bedtime hours if watch was charging overnight",
            onClick = onOpenManualSleep
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Health Connect Permissions
        ActionRow(
            icon = Icons.Default.Settings,
            iconTint = PulseRecoveryGreen,
            title = "Health Connect Permissions",
            subtitle = "Manage Android Health Connect permissions for Arc",
            onClick = { SamsungHealthSyncHelper.openHealthConnectSettings(context) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 3. SCIENTIFIC ALGORITHMS REFERENCE
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PulseSurface)
                .border(1.dp, PulseCardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PulseTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "WHOOP ALGORITHMIC ENGINE",
                        color = PulseTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "• ANS Recovery: 50% nocturnal rMSSD (Gaussian Z-score vs 30-day baseline) + 30% Resting HR + 20% Sleep Quality.\n" +
                           "• Cardiovascular Day Strain: 0.0 - 21.0 exponential accumulation based on time in Tanaka HRR zones.\n" +
                           "• Autonomic Stress: Instantaneous sympathetic tone evaluated against resting HR baseline.",
                    color = PulseTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PulseSurface)
            .border(1.dp, PulseCardBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = title,
                    color = PulseTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = PulseTextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}
