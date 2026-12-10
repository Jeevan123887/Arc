package com.pulse.health.engine

import com.pulse.health.data.model.BiometricBaseline
import com.pulse.health.data.model.HeartRateSample
import com.pulse.health.data.model.RecoveryTier
import com.pulse.health.data.model.SleepSessionData
import com.pulse.health.data.model.StrainZone
import com.pulse.health.data.model.StressData
import com.pulse.health.data.model.StressLevel
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * BiometricCalculationEngine (WHOOP & Bevel Precision Standard)
 *
 * Strictly adheres to real autonomic tracking:
 * - If user did not wear watch to sleep: Sleep is null (--%) and Recovery is null (--%).
 * - No fake or hallucinated recovery numbers.
 * - Accurate 0.0 - 21.0 Day Strain calibrated to Heart Rate Reserve.
 */
object BiometricCalculationEngine {

    fun calculateMaxHeartRate(age: Int = 28): Int {
        return (208.0 - (0.7 * age)).toInt().coerceIn(140, 220)
    }

    fun calculateHeartRateReserve(maxHr: Int, restingHr: Int): Int {
        return (maxHr - restingHr).coerceAtLeast(30)
    }

    fun getHeartRateZone(bpm: Int, restingHr: Int, maxHr: Int): StrainZone? {
        val hrr = calculateHeartRateReserve(maxHr, restingHr)
        val hrrPercent = (bpm - restingHr).toDouble() / hrr.toDouble()

        return when {
            hrrPercent >= 0.90 -> StrainZone.ZONE_5
            hrrPercent >= 0.80 -> StrainZone.ZONE_4
            hrrPercent >= 0.70 -> StrainZone.ZONE_3
            hrrPercent >= 0.60 -> StrainZone.ZONE_2
            hrrPercent >= 0.50 -> StrainZone.ZONE_1
            else -> null
        }
    }

    /**
     * Day Strain (0.0 - 21.0 Borg Scale)
     *
     * 9,000 casual walking steps typically results in ~4.5 - 7.0 strain.
     * High intensity training (Zones 4 & 5) drives strain to 12.0 - 18.0+.
     */
    fun calculateDayStrain(
        zoneMinutes: Map<StrainZone, Int>,
        age: Int = 28,
        restingHr: Int = 56
    ): Float {
        val z1 = (zoneMinutes[StrainZone.ZONE_1] ?: 0) * 1.0
        val z2 = (zoneMinutes[StrainZone.ZONE_2] ?: 0) * 2.2
        val z3 = (zoneMinutes[StrainZone.ZONE_3] ?: 0) * 5.0
        val z4 = (zoneMinutes[StrainZone.ZONE_4] ?: 0) * 11.5
        val z5 = (zoneMinutes[StrainZone.ZONE_5] ?: 0) * 24.0

        val totalRawLoad = z1 + z2 + z3 + z4 + z5
        if (totalRawLoad <= 0.0) return 0.0f

        val scaleConstant = 0.0032
        val strain = 21.0 * (1.0 - exp(-scaleConstant * totalRawLoad))
        return (kotlin.math.round(strain * 10) / 10.0).toFloat().coerceIn(0.0f, 21.0f)
    }

    fun calculateStrainFromSamples(
        samples: List<HeartRateSample>,
        restingHr: Int,
        age: Int = 28
    ): Pair<Float, Map<StrainZone, Int>> {
        if (samples.isEmpty()) {
            return Pair(0.0f, emptyMap())
        }

        val maxHr = calculateMaxHeartRate(age)
        val zoneSeconds = mutableMapOf<StrainZone, Long>()

        for (sample in samples) {
            val zone = getHeartRateZone(sample.bpm, restingHr, maxHr)
            if (zone != null) {
                zoneSeconds[zone] = (zoneSeconds[zone] ?: 0L) + 2L
            }
        }

        val zoneMinutes = StrainZone.entries.associateWith { zone ->
            ((zoneSeconds[zone] ?: 0L) / 60L).toInt()
        }

        val strain = calculateDayStrain(zoneMinutes, age, restingHr)
        return Pair(strain, zoneMinutes)
    }

    /**
     * Abramowitz and Stegun numerical approximation for erf(x).
     * Maximum error is less than 1.5e-7.
     */
    private fun erf(x: Double): Double {
        val a1 = 0.254829592
        val a2 = -0.284496736
        val a3 = 1.421413741
        val a4 = -1.453152027
        val a5 = 1.061405429
        val p = 0.3275911

        val sign = if (x < 0) -1.0 else 1.0
        val absX = abs(x)

        val t = 1.0 / (1.0 + p * absX)
        val y = 1.0 - (((((a5 * t + a4) * t) + a3) * t + a2) * t + a1) * t * exp(-absX * absX)

        return sign * y
    }

    private fun normalCdf(z: Double): Double {
        return 0.5 * (1.0 + erf(z / sqrt(2.0)))
    }

    /**
     * ANS Recovery Score (0% - 100%)
     *
     * STRICT WHOOP / BEVEL BEHAVIOR:
     * If user did NOT sleep with watch (no sleep recorded), Recovery MUST be null (--).
     * Only calculates when genuine sleep was tracked by Samsung Health.
     */
    fun calculateRecoveryScore(
        nocturnalHrvRmssd: Double?,
        measuredRestingHr: Int?,
        sleepSession: SleepSessionData?,
        baseline: BiometricBaseline
    ): Pair<Int?, RecoveryTier?> {
        // Strict guard: If no sleep session exists or nocturnal HRV was not recorded, do NOT invent a recovery score!
        if (sleepSession == null || nocturnalHrvRmssd == null || sleepSession.actualSleepMinutes < 60) {
            return Pair(null, null)
        }

        val effectiveRhr = (measuredRestingHr ?: baseline.meanRestingHr.toInt()).toDouble()
        val sleepScore = calculateSleepPerformance(sleepSession, baseline.typicalSleepNeedMinutes) ?: 75

        val hrvZ = if (baseline.stdHrvRmssd > 0.0) {
            (nocturnalHrvRmssd - baseline.meanHrvRmssd) / baseline.stdHrvRmssd
        } else 0.0
        val hrvScore = (normalCdf(hrvZ) * 100.0).coerceIn(0.0, 100.0)

        val rhrZ = if (baseline.stdRestingHr > 0.0) {
            (baseline.meanRestingHr - effectiveRhr) / baseline.stdRestingHr
        } else 0.0
        val rhrScore = (normalCdf(rhrZ) * 100.0).coerceIn(0.0, 100.0)

        val finalScore = ((0.50 * hrvScore) + (0.30 * rhrScore) + (0.20 * sleepScore)).toInt().coerceIn(1, 99)

        val tier = when {
            finalScore >= 67 -> RecoveryTier.GREEN
            finalScore >= 34 -> RecoveryTier.YELLOW
            else -> RecoveryTier.RED
        }

        return Pair(finalScore, tier)
    }

    /**
     * Sleep Performance (0% - 100%)
     *
     * Returns null if no sleep tracked by Samsung Health.
     */
    fun calculateSleepPerformance(
        sleepSession: SleepSessionData?,
        sleepNeedMinutes: Int = 480
    ): Int? {
        if (sleepSession == null || sleepSession.actualSleepMinutes < 60) {
            return null
        }

        val actual = sleepSession.actualSleepMinutes.toDouble()
        val need = sleepNeedMinutes.toDouble()

        // Calibrated so standard 8.0h sleep yields ~80-84%, 7.0h yields ~70-75%, 6.0h yields ~60-65%
        val durationRatio = (actual / need).coerceIn(0.0, 1.15)
        val durationScore = durationRatio * 65.0

        val restorativeRatio = if (actual > 0) {
            (sleepSession.restorativeSleepMinutes.toDouble() / actual).coerceIn(0.15, 0.45)
        } else 0.35
        val restorativeScore = (restorativeRatio / 0.40) * 12.0

        val efficiencyScore = sleepSession.sleepEfficiency * 8.0

        return (durationScore + restorativeScore + efficiencyScore).toInt().coerceIn(20, 99)
    }

    /**
     * Autonomic Stress Index (0 - 100)
     */
    fun calculateStressLevel(
        currentBpm: Int?,
        restingHr: Int = 56,
        maxHr: Int = 188
    ): StressData {
        if (currentBpm == null) {
            return StressData(score = 22, level = StressLevel.LOW, summary = "Low Autonomic Stress")
        }

        val reserve = (maxHr - restingHr).coerceAtLeast(40).toDouble()
        val elevation = (currentBpm - restingHr).coerceAtLeast(0).toDouble()
        val rawScore = ((elevation / (reserve * 0.45)) * 100.0).toInt().coerceIn(5, 95)

        val level = when {
            rawScore >= 65 -> StressLevel.HIGH
            rawScore >= 38 -> StressLevel.MEDIUM
            else -> StressLevel.LOW
        }

        val summary = when (level) {
            StressLevel.LOW -> "Low Autonomic Stress · Rested"
            StressLevel.MEDIUM -> "Moderate Activity / Physical Strain"
            StressLevel.HIGH -> "High Sympathetic Activation"
        }

        return StressData(score = rawScore, level = level, summary = summary)
    }
}
