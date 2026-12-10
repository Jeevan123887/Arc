package com.pulse.health.ui.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.health.data.model.RecoveryTier
import com.pulse.health.ui.components.CircularGaugeIndicator
import com.pulse.health.ui.components.HeartRateSparkline
import com.pulse.health.ui.components.MetricSummaryCard
import com.pulse.health.ui.theme.PulseBackground
import com.pulse.health.ui.theme.PulseCardBorder
import com.pulse.health.ui.theme.PulseRecoveryGreen
import com.pulse.health.ui.theme.PulseRecoveryRed
import com.pulse.health.ui.theme.PulseRecoveryYellow
import com.pulse.health.ui.theme.PulseSleepPurple
import com.pulse.health.ui.theme.PulseStrainBlue
import com.pulse.health.ui.theme.PulseSurface
import com.pulse.health.ui.theme.PulseSurfaceVariant
import com.pulse.health.ui.theme.PulseTextPrimary
import com.pulse.health.ui.theme.PulseTextSecondary
import com.pulse.health.ui.theme.PulseTextTertiary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun PulseDashboardScreen(
    viewModel: PulseViewModel,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val metrics by viewModel.metrics.collectAsState()
    val activity by viewModel.activity.collectAsState()
    val hrSamples by viewModel.hrSamples.collectAsState()
    val watchStatus by viewModel.watchStatus.collectAsState()
    val hasPermissions by viewModel.hasPermissions.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var selectedActivityDetail by remember { mutableStateOf<ActivityDetailInfo?>(null) }

    val recoveryColor = when (metrics.recoveryTier) {
        RecoveryTier.GREEN -> PulseRecoveryGreen
        RecoveryTier.YELLOW -> PulseRecoveryYellow
        RecoveryTier.RED -> PulseRecoveryRed
        null -> PulseCardBorder
    }

    selectedActivityDetail?.let { info ->
        ActivityDetailDialog(
            info = info,
            onDismiss = { selectedActivityDetail = null }
        )
    }

    Scaffold(
        containerColor = PulseBackground,
        bottomBar = {
            PulseBottomNavigation(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Header: Avatar, Date Navigator, and Rock-Solid Connected/Disconnected Badge
            DashboardHeader(
                selectedDate = selectedDate,
                watchStatus = watchStatus,
                isSyncing = isSyncing,
                onPreviousDay = { viewModel.selectPreviousDay() },
                onNextDay = { viewModel.selectNextDay() },
                onSyncClick = { viewModel.requestSync() }
            )

            // Dynamic Tab Views
            when (selectedTab) {
                0 -> HomeTabContent(
                    metrics = metrics,
                    activity = activity,
                    hrSamples = hrSamples,
                    watchStatus = watchStatus,
                    hasPermissions = hasPermissions,
                    recoveryColor = recoveryColor,
                    onRequestPermissions = onRequestPermissions,
                    onSelectActivityCard = { selectedActivityDetail = it },
                    onSync = { viewModel.requestSync() }
                )
                1 -> HealthTabScreen(viewModel = viewModel)
                2 -> JournalTabScreen(viewModel = viewModel)
                3 -> MoreTabScreen(
                    viewModel = viewModel,
                    onOpenManualSleep = { /* open manual sleep if needed */ }
                )
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    metrics: com.pulse.health.data.model.CalculatedMetrics,
    activity: com.pulse.health.data.model.DailyActivityData,
    hrSamples: List<com.pulse.health.data.model.HeartRateSample>,
    watchStatus: com.pulse.health.data.model.WatchSyncStatus,
    hasPermissions: Boolean,
    recoveryColor: Color,
    onRequestPermissions: () -> Unit,
    onSelectActivityCard: (ActivityDetailInfo) -> Unit,
    onSync: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        // Samsung Health Connection Banner
        SamsungHealthBridgeBanner(
            hasPermissions = hasPermissions,
            lastSyncFormatted = watchStatus.lastSyncFormatted,
            onConnectClick = {
                if (!hasPermissions) onRequestPermissions() else onSync()
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 1. TOP TRIO GAUGES: SLEEP, RECOVERY, STRAIN
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(PulseSurface)
                .border(1.dp, PulseCardBorder, RoundedCornerShape(20.dp))
                .padding(vertical = 18.dp, horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // SLEEP GAUGE (null if watch unworn)
                CircularGaugeIndicator(
                    progress = metrics.sleepScore?.let { it / 100f },
                    valueText = metrics.sleepScore?.let { "$it%" } ?: "--",
                    labelText = "Sleep",
                    activeColor = PulseSleepPurple,
                    size = 96.dp,
                    statusSubtitle = if (metrics.sleepScore == null) "No Sleep Data" else null
                )

                // RECOVERY GAUGE (null if watch unworn)
                CircularGaugeIndicator(
                    progress = metrics.recoveryScore?.let { it / 100f },
                    valueText = metrics.recoveryScore?.let { "$it%" } ?: "--",
                    labelText = "Recovery",
                    activeColor = recoveryColor,
                    size = 112.dp,
                    strokeWidth = 11.dp,
                    statusSubtitle = metrics.recoveryTier?.label ?: "Wear Tonight"
                )

                // STRAIN GAUGE
                CircularGaugeIndicator(
                    progress = (metrics.dayStrain / 21.0f).coerceIn(0f, 1f),
                    valueText = String.format("%.1f", metrics.dayStrain),
                    labelText = "Strain",
                    activeColor = PulseStrainBlue,
                    size = 96.dp,
                    statusSubtitle = if (metrics.dayStrain < 6.0f) "Light" else "Moderate"
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. BIOMETRICS STRIP
        RecoveryBiometricsStrip(
            hrvRmssd = metrics.currentHrvRmssd,
            restingHr = metrics.restingHr,
            stressScore = metrics.stress.score
        )

        // Empty Sleep & Recovery Guidance Banner (Shown when watch was unworn)
        if (metrics.sleepScore == null) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PulseSurfaceVariant)
                    .border(1.dp, PulseCardBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "No sleep session was recorded by Samsung Health for this night. Wear your Galaxy Watch to sleep tonight to calculate your morning Recovery score.",
                    color = PulseTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. HEART RATE SPARKLINE
        HeartRateSparkline(
            samples = hrSamples,
            currentBpm = metrics.currentBpm,
            lastRecordedBpm = metrics.lastRecordedBpm,
            lastRecordedTime = metrics.lastRecordedBpmTime,
            restingBpm = metrics.restingHr,
            isLive = watchStatus.isConnected && metrics.currentBpm != null
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 4. CLICKABLE ACTIVITY GRID (1:1 with Samsung Health)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ACTIVITY METRICS",
                color = PulseTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = "TAP FOR BREAKDOWN",
                color = PulseStrainBlue,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricSummaryCard(
                title = "Steps",
                value = String.format("%,d", activity.steps),
                unit = "steps",
                deltaPercent = activity.stepsDeltaPercent,
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                iconTint = PulseStrainBlue,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onSelectActivityCard(
                            ActivityDetailInfo(
                                title = "Steps Count",
                                currentValueFormatted = String.format("%,d steps", activity.steps),
                                goalFormatted = "10,000 steps",
                                baselineAverageFormatted = "8,500 steps",
                                deltaPercent = activity.stepsDeltaPercent,
                                progressRatio = (activity.steps / 10000f),
                                description = "De-duplicated step count synchronized strictly from Samsung Health.",
                                color = PulseStrainBlue
                            )
                        )
                    }
            )

            MetricSummaryCard(
                title = "Distance",
                value = String.format("%.1f", activity.distanceMeters / 1000.0),
                unit = "km",
                deltaPercent = activity.distanceDeltaPercent,
                icon = Icons.Default.Route,
                iconTint = PulseStrainBlue,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onSelectActivityCard(
                            ActivityDetailInfo(
                                title = "Total Distance",
                                currentValueFormatted = String.format("%.2f km", activity.distanceMeters / 1000.0),
                                goalFormatted = "8.0 km",
                                baselineAverageFormatted = "6.0 km",
                                deltaPercent = activity.distanceDeltaPercent,
                                progressRatio = ((activity.distanceMeters / 1000.0) / 8.0).toFloat(),
                                description = "Total stride and GPS distance measured by Samsung Health today.",
                                color = PulseStrainBlue
                            )
                        )
                    }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricSummaryCard(
                title = "Calories",
                value = String.format("%,d", activity.totalCaloriesKcal.toInt()),
                unit = "kcal",
                deltaPercent = activity.caloriesDeltaPercent,
                icon = Icons.Default.LocalFireDepartment,
                iconTint = PulseRecoveryYellow,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onSelectActivityCard(
                            ActivityDetailInfo(
                                title = "Caloric Burn",
                                currentValueFormatted = String.format("%,d kcal", activity.totalCaloriesKcal.toInt()),
                                goalFormatted = "2,400 kcal",
                                baselineAverageFormatted = "2,200 kcal",
                                deltaPercent = activity.caloriesDeltaPercent,
                                progressRatio = (activity.totalCaloriesKcal.toFloat() / 2400f),
                                description = "Total energy expenditure (basal metabolic rate + active burn).",
                                color = PulseRecoveryYellow
                            )
                        )
                    }
            )

            MetricSummaryCard(
                title = "Active Time",
                value = "${activity.activeMinutes}",
                unit = "mins",
                deltaPercent = activity.activeMinutesDeltaPercent,
                icon = Icons.Default.Timer,
                iconTint = PulseRecoveryGreen,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onSelectActivityCard(
                            ActivityDetailInfo(
                                title = "Active Duration",
                                currentValueFormatted = "${activity.activeMinutes} mins",
                                goalFormatted = "60 mins",
                                baselineAverageFormatted = "45 mins",
                                deltaPercent = activity.activeMinutesDeltaPercent,
                                progressRatio = (activity.activeMinutes / 60f),
                                description = "Time spent in moderate to vigorous cardiovascular activity zones.",
                                color = PulseRecoveryGreen
                            )
                        )
                    }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DashboardHeader(
    selectedDate: LocalDate,
    watchStatus: com.pulse.health.data.model.WatchSyncStatus,
    isSyncing: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSyncClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val dateFormatted = when {
        selectedDate == LocalDate.now() -> "TODAY"
        selectedDate == LocalDate.now().minusDays(1) -> "YESTERDAY"
        else -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d")).uppercase()
    }

    val isFutureDisabled = selectedDate >= LocalDate.now()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App Avatar
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(PulseSurfaceVariant)
                .border(1.dp, PulseCardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "A",
                color = PulseStrainBlue,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Functional Date Navigator: < YESTERDAY | TODAY >
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(PulseSurfaceVariant)
                .border(1.dp, PulseCardBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous Day",
                    tint = PulseTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = dateFormatted,
                color = PulseTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            IconButton(
                onClick = onNextDay,
                enabled = !isFutureDisabled,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next Day",
                    tint = if (!isFutureDisabled) PulseTextPrimary else PulseTextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Rock-Solid Connection Status Pill: "CONNECTED" or "NOT CONNECTED"
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PulseSurfaceVariant)
                    .border(1.dp, PulseCardBorder, RoundedCornerShape(10.dp))
                    .clickable { onSyncClick() }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (watchStatus.isConnected) PulseRecoveryGreen else PulseRecoveryRed)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (watchStatus.isConnected) "CONNECTED" else "DISCONNECTED",
                        color = if (watchStatus.isConnected) PulseRecoveryGreen else PulseTextTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onSyncClick,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Sync",
                    tint = PulseStrainBlue,
                    modifier = Modifier
                        .size(18.dp)
                        .then(if (isSyncing) Modifier.rotate(rotation) else Modifier)
                )
            }
        }
    }
}

@Composable
private fun SamsungHealthBridgeBanner(
    hasPermissions: Boolean,
    lastSyncFormatted: String,
    onConnectClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PulseSurfaceVariant)
            .border(1.dp, PulseCardBorder, RoundedCornerShape(14.dp))
            .clickable { onConnectClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (hasPermissions) PulseRecoveryGreen else PulseStrainBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (hasPermissions) "Samsung Health Linked" else "Connect Samsung Health",
                        color = PulseTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (hasPermissions) "Last synced: $lastSyncFormatted" else "Tap to grant Health Connect permissions",
                        color = PulseTextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Text(
                text = if (hasPermissions) "SYNC" else "CONNECT",
                color = if (hasPermissions) PulseRecoveryGreen else PulseStrainBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RecoveryBiometricsStrip(
    hrvRmssd: Double?,
    restingHr: Int?,
    stressScore: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PulseSurface)
            .border(1.dp, PulseCardBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hrvRmssd != null) String.format("%.1f ms", hrvRmssd) else "-- ms",
                color = if (hrvRmssd != null) PulseTextPrimary else PulseTextTertiary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "HRV (rMSSD)",
                color = PulseTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(PulseCardBorder)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (restingHr != null) "$restingHr bpm" else "-- bpm",
                color = if (restingHr != null) PulseTextPrimary else PulseTextTertiary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "RESTING HR",
                color = PulseTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(PulseCardBorder)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$stressScore / 100",
                color = PulseRecoveryGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "STRESS INDEX",
                color = PulseTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PulseBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val items = listOf(
        Pair("Home", Icons.Default.Home),
        Pair("Heart & Stress", Icons.Default.Favorite),
        Pair("Journey", Icons.Default.Book),
        Pair("More", Icons.Default.MoreHoriz)
    )

    NavigationBar(
        containerColor = PulseSurface,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PulseCardBorder)
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = selectedTab == index
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(index) },
                icon = {
                    Icon(
                        imageVector = item.second,
                        contentDescription = item.first,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = item.first,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PulseStrainBlue,
                    selectedTextColor = PulseStrainBlue,
                    unselectedIconColor = PulseTextSecondary,
                    unselectedTextColor = PulseTextSecondary,
                    indicatorColor = PulseSurfaceVariant
                )
            )
        }
    }
}
