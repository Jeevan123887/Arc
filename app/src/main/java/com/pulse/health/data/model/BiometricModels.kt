package com.pulse.health.data.model

import java.time.Instant

data class HeartRateSample(
    val timestamp: Instant,
    val bpm: Int
)

data class SleepSessionData(
    val startTime: Instant,
    val endTime: Instant,
    val totalDurationMinutes: Int,
    val deepSleepMinutes: Int,
    val remSleepMinutes: Int,
    val lightSleepMinutes: Int,
    val awakeMinutes: Int,
    val isManualEntry: Boolean = false
) {
    val actualSleepMinutes: Int
        get() = (totalDurationMinutes - awakeMinutes).coerceAtLeast(0)

    val restorativeSleepMinutes: Int
        get() = deepSleepMinutes + remSleepMinutes

    val sleepEfficiency: Float
        get() = if (totalDurationMinutes > 0) {
            (actualSleepMinutes.toFloat() / totalDurationMinutes).coerceIn(0f, 1f)
        } else 0f
}

data class DailyActivityData(
    val steps: Long = 0,
    val distanceMeters: Double = 0.0,
    val totalCaloriesKcal: Double = 0.0,
    val activeMinutes: Int = 0,
    val baselineSteps: Long = 8500,
    val baselineDistanceMeters: Double = 6000.0,
    val baselineCaloriesKcal: Double = 2200.0,
    val baselineActiveMinutes: Int = 45
) {
    val stepsDeltaPercent: Int
        get() = calculateDelta(steps.toDouble(), baselineSteps.toDouble())
    val distanceDeltaPercent: Int
        get() = calculateDelta(distanceMeters, baselineDistanceMeters)
    val caloriesDeltaPercent: Int
        get() = calculateDelta(totalCaloriesKcal, baselineCaloriesKcal)
    val activeMinutesDeltaPercent: Int
        get() = calculateDelta(activeMinutes.toDouble(), baselineActiveMinutes.toDouble())

    private fun calculateDelta(current: Double, baseline: Double): Int {
        if (baseline <= 0.0) return 0
        return (((current - baseline) / baseline) * 100).toInt()
    }
}

data class BiometricBaseline(
    val meanHrvRmssd: Double = 65.0,
    val stdHrvRmssd: Double = 12.0,
    val meanRestingHr: Double = 56.0,
    val stdRestingHr: Double = 4.5,
    val typicalSleepNeedMinutes: Int = 480 // 8 hours
)

enum class RecoveryTier(val label: String) {
    GREEN("Optimal"),
    YELLOW("Adequate"),
    RED("Low Recovery")
}

enum class StrainZone(val label: String, val rangeLabel: String, val multiplier: Double) {
    ZONE_1("Zone 1 (50-60%)", "Active Recovery", 1.0),
    ZONE_2("Zone 2 (60-70%)", "Endurance", 1.5),
    ZONE_3("Zone 3 (70-80%)", "Aerobic", 2.5),
    ZONE_4("Zone 4 (80-90%)", "Threshold", 4.0),
    ZONE_5("Zone 5 (90-100%)", "Peak VO2 Max", 6.5)
}

enum class StressLevel(val label: String, val colorHex: Long) {
    LOW("Low Stress", 0xFF00E676),
    MEDIUM("Moderate", 0xFFFFD600),
    HIGH("High Stress", 0xFFFF5252)
}

data class StressData(
    val score: Int = 24,
    val level: StressLevel = StressLevel.LOW,
    val summary: String = "Normal autonomic tone"
)

data class CalculatedMetrics(
    val recoveryScore: Int? = null,             // null if no sleep recorded last night
    val recoveryTier: RecoveryTier? = null,
    val dayStrain: Float = 0.0f,                // 0.0 - 21.0
    val sleepScore: Int? = null,                // null if no sleep recorded
    val stress: StressData = StressData(),
    val currentBpm: Int? = null,
    val lastRecordedBpm: Int? = null,
    val lastRecordedBpmTime: Instant? = null,
    val currentHrvRmssd: Double? = null,
    val restingHr: Int? = null,
    val sleepDebtMinutes: Int? = null,
    val restorativeMinutes: Int? = null,
    val totalSleepMinutes: Int? = null,
    val zoneMinutes: Map<StrainZone, Int> = emptyMap()
)

data class WatchSyncStatus(
    val isConnected: Boolean = true,
    val deviceName: String = "Galaxy Watch 4",
    val sourceProvider: String = "Samsung Health",
    val lastSyncFormatted: String = "Just now",
    val connectionLabel: String = "CONNECTED"
)

data class JournalEntry(
    val id: String,
    val title: String,
    val category: String,
    val isLogged: Boolean,
    val impactLabel: String
)
