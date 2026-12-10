package com.pulse.health

import com.pulse.health.data.model.BiometricBaseline
import com.pulse.health.data.model.HeartRateSample
import com.pulse.health.data.model.RecoveryTier
import com.pulse.health.data.model.SleepSessionData
import com.pulse.health.data.model.StrainZone
import com.pulse.health.data.model.StressLevel
import com.pulse.health.engine.BiometricCalculationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class BiometricCalculationEngineTest {

    private val baseline = BiometricBaseline(
        meanHrvRmssd = 65.0,
        stdHrvRmssd = 12.0,
        meanRestingHr = 56.0,
        stdRestingHr = 4.5,
        typicalSleepNeedMinutes = 480
    )

    @Test
    fun testUnwornWatchReturnsNullScores() {
        // Watch not worn for 2 days: null sleep & null nocturnal HRV
        val (recovery, tier) = BiometricCalculationEngine.calculateRecoveryScore(
            nocturnalHrvRmssd = null,
            measuredRestingHr = null,
            sleepSession = null,
            baseline = baseline
        )
        assertNull("Recovery must be null when watch was not worn overnight", recovery)
        assertNull("Tier must be null when watch was not worn overnight", tier)

        val sleepScore = BiometricCalculationEngine.calculateSleepPerformance(null)
        assertNull("Sleep score must be null when no sleep session exists", sleepScore)

        val (strain, zones) = BiometricCalculationEngine.calculateStrainFromSamples(emptyList(), restingHr = 56)
        assertEquals("Strain must be 0.0 when watch is on charger all day", 0.0f, strain, 0.01f)
        assertTrue("Zones must be empty when no samples exist", zones.isEmpty())
    }

    @Test
    fun testMaxHeartRateTanakaFormula() {
        val maxHrAge20 = BiometricCalculationEngine.calculateMaxHeartRate(20)
        assertEquals(194, maxHrAge20)

        val maxHrAge30 = BiometricCalculationEngine.calculateMaxHeartRate(30)
        assertEquals(187, maxHrAge30)
    }

    @Test
    fun testHeartRateZones() {
        val maxHr = 190
        val restHr = 50

        assertEquals(StrainZone.ZONE_1, BiometricCalculationEngine.getHeartRateZone(122, restHr, maxHr))
        assertEquals(StrainZone.ZONE_3, BiometricCalculationEngine.getHeartRateZone(155, restHr, maxHr))
        assertEquals(StrainZone.ZONE_5, BiometricCalculationEngine.getHeartRateZone(180, restHr, maxHr))
    }

    @Test
    fun testStrainScaleBounds() {
        val zeroStrain = BiometricCalculationEngine.calculateDayStrain(emptyMap())
        assertEquals(0.0f, zeroStrain, 0.01f)

        val moderateMinutes = mapOf(
            StrainZone.ZONE_1 to 20,
            StrainZone.ZONE_2 to 30,
            StrainZone.ZONE_3 to 25
        )
        val moderateStrain = BiometricCalculationEngine.calculateDayStrain(moderateMinutes)
        assertTrue("Moderate strain should be between 8.0 and 15.0", moderateStrain in 8.0f..15.0f)

        val extremeMinutes = mapOf(
            StrainZone.ZONE_4 to 120,
            StrainZone.ZONE_5 to 60
        )
        val extremeStrain = BiometricCalculationEngine.calculateDayStrain(extremeMinutes)
        assertTrue("Strain must not exceed Borg maximum 21.0", extremeStrain <= 21.0f)
        assertTrue("Extreme strain should be above 18.0", extremeStrain >= 18.0f)
    }

    @Test
    fun testRecoveryScoreGaussianTiers() {
        val now = Instant.now()
        val optimalSleep = SleepSessionData(
            startTime = now.minusSeconds(28800),
            endTime = now,
            totalDurationMinutes = 480,
            deepSleepMinutes = 110,
            remSleepMinutes = 110,
            lightSleepMinutes = 240,
            awakeMinutes = 20
        )

        val (highRecovery, highTier) = BiometricCalculationEngine.calculateRecoveryScore(
            nocturnalHrvRmssd = 83.0,
            measuredRestingHr = 49,
            sleepSession = optimalSleep,
            baseline = baseline
        )
        assertEquals(RecoveryTier.GREEN, highTier)
        assertTrue("High recovery should be >= 67%", (highRecovery ?: 0) >= 67)

        val (lowRecovery, lowTier) = BiometricCalculationEngine.calculateRecoveryScore(
            nocturnalHrvRmssd = 41.0,
            measuredRestingHr = 65,
            sleepSession = optimalSleep.copy(totalDurationMinutes = 240, awakeMinutes = 60),
            baseline = baseline
        )
        assertEquals(RecoveryTier.RED, lowTier)
        assertTrue("Low recovery should be <= 33%", (lowRecovery ?: 100) <= 33)
    }

    @Test
    fun testSleepPerformance() {
        val now = Instant.now()
        val fullSleep = SleepSessionData(
            startTime = now.minusSeconds(28800),
            endTime = now,
            totalDurationMinutes = 480,
            deepSleepMinutes = 105,
            remSleepMinutes = 110,
            lightSleepMinutes = 240,
            awakeMinutes = 25
        )

        val score = BiometricCalculationEngine.calculateSleepPerformance(fullSleep, sleepNeedMinutes = 480)
        assertTrue("Full restorative sleep score should be between 80% and 100%", (score ?: 0) in 80..100)
    }

    @Test
    fun testCalibratedSleepScoreFormula() {
        val now = Instant.now()
        // 8.0h sleep with typical stages (actual = 455m, sleep need = 480m)
        val standard8hSleep = SleepSessionData(
            startTime = now.minusSeconds(28800),
            endTime = now,
            totalDurationMinutes = 480,
            deepSleepMinutes = 85,
            remSleepMinutes = 95,
            lightSleepMinutes = 275,
            awakeMinutes = 25
        )

        val score = BiometricCalculationEngine.calculateSleepPerformance(standard8hSleep, sleepNeedMinutes = 480)
        assertNotNull("Score should not be null", score)
        assertTrue("Standard 8h sleep must score realistically between 78% and 88%, got $score%", score!! in 78..88)
    }

    @Test
    fun testMissingHrvReturnsNullRecovery() {
        val now = Instant.now()
        val sleep = SleepSessionData(
            startTime = now.minusSeconds(27000),
            endTime = now,
            totalDurationMinutes = 450,
            deepSleepMinutes = 80,
            remSleepMinutes = 90,
            lightSleepMinutes = 250,
            awakeMinutes = 30
        )

        // When nocturnal HRV is unmeasured/null, recovery must strictly be null
        val (recovery, tier) = BiometricCalculationEngine.calculateRecoveryScore(
            nocturnalHrvRmssd = null,
            measuredRestingHr = 54,
            sleepSession = sleep,
            baseline = baseline
        )
        assertNull("Recovery must be null when nocturnal HRV was not recorded", recovery)
        assertNull("Tier must be null when nocturnal HRV was not recorded", tier)
    }

    @Test
    fun testStressLevelCalculation() {
        // Resting / low HR -> Low stress
        val lowStress = BiometricCalculationEngine.calculateStressLevel(currentBpm = 60, restingHr = 56, maxHr = 188)
        assertEquals(StressLevel.LOW, lowStress.level)
        assertTrue("Low stress score should be <= 35", lowStress.score <= 35)

        // Moderate HR elevation -> Medium stress
        val medStress = BiometricCalculationEngine.calculateStressLevel(currentBpm = 85, restingHr = 56, maxHr = 188)
        assertEquals(StressLevel.MEDIUM, medStress.level)
        assertTrue("Medium stress score should be between 36 and 65", medStress.score in 36..65)

        // High HR elevation -> High stress
        val highStress = BiometricCalculationEngine.calculateStressLevel(currentBpm = 120, restingHr = 56, maxHr = 188)
        assertEquals(StressLevel.HIGH, highStress.level)
        assertTrue("High stress score should be >= 66", highStress.score >= 66)
    }
}
