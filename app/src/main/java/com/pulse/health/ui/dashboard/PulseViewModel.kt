package com.pulse.health.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulse.health.data.health.HealthConnectManager
import com.pulse.health.data.model.BiometricBaseline
import com.pulse.health.data.model.CalculatedMetrics
import com.pulse.health.data.model.DailyActivityData
import com.pulse.health.data.model.HeartRateSample
import com.pulse.health.data.model.JournalEntry
import com.pulse.health.data.model.WatchSyncStatus
import com.pulse.health.engine.BiometricCalculationEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class PulseViewModel(application: Application) : AndroidViewModel(application) {

    private val healthConnectManager = HealthConnectManager(application)
    val baseline = BiometricBaseline()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _metrics = MutableStateFlow(CalculatedMetrics())
    val metrics: StateFlow<CalculatedMetrics> = _metrics.asStateFlow()

    private val _activity = MutableStateFlow(DailyActivityData())
    val activity: StateFlow<DailyActivityData> = _activity.asStateFlow()

    private val _hrSamples = MutableStateFlow<List<HeartRateSample>>(emptyList())
    val hrSamples: StateFlow<List<HeartRateSample>> = _hrSamples.asStateFlow()

    private val _watchStatus = MutableStateFlow(
        WatchSyncStatus(
            isConnected = true,
            deviceName = "Galaxy Watch 4",
            sourceProvider = "Samsung Health",
            lastSyncFormatted = "Just now",
            connectionLabel = "CONNECTED"
        )
    )
    val watchStatus: StateFlow<WatchSyncStatus> = _watchStatus.asStateFlow()

    private val _journalEntries = MutableStateFlow(
        listOf(
            JournalEntry("1", "Morning Caffeine", "Nutrition", false, "+2% HRV"),
            JournalEntry("2", "Strength Workout", "Activity", true, "+8% Recovery"),
            JournalEntry("3", "Hydration (3L+ Water)", "Habit", true, "+4% Sleep Quality"),
            JournalEntry("4", "Late Night Meal (<2h bedtime)", "Nutrition", false, "-12% Recovery"),
            JournalEntry("5", "Screen Time in Bed", "Sleep", false, "-8% REM Sleep"),
            JournalEntry("6", "Breathwork / Meditation", "Recovery", true, "+6% Parasympathetic")
        )
    )
    val journalEntries: StateFlow<List<JournalEntry>> = _journalEntries.asStateFlow()

    private val _isHealthConnectAvailable = MutableStateFlow(healthConnectManager.isHealthConnectAvailable())
    val isHealthConnectAvailable: StateFlow<Boolean> = _isHealthConnectAvailable.asStateFlow()

    private val _hasPermissions = MutableStateFlow(false)
    val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        checkPermissionsAndLoad()
    }

    fun selectPreviousDay() {
        _selectedDate.update { it.minusDays(1) }
        loadDataForDate(_selectedDate.value)
    }

    fun selectNextDay() {
        if (_selectedDate.value.isBefore(LocalDate.now())) {
            _selectedDate.update { it.plusDays(1) }
            loadDataForDate(_selectedDate.value)
        }
    }

    fun toggleJournalEntry(id: String) {
        _journalEntries.update { list ->
            list.map { if (it.id == id) it.copy(isLogged = !it.isLogged) else it }
        }
    }

    fun checkPermissionsAndLoad() {
        viewModelScope.launch {
            val hasPerms = healthConnectManager.hasAllPermissions()
            _hasPermissions.value = hasPerms
            loadDataForDate(_selectedDate.value)
        }
    }

    fun requestSync() {
        viewModelScope.launch {
            _isSyncing.value = true
            loadDataForDate(_selectedDate.value)
            _isSyncing.value = false
        }
    }

    private fun loadDataForDate(date: LocalDate) {
        viewModelScope.launch {
            val now = Instant.now()
            val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())

            val samples = healthConnectManager.readHeartRateForDate(date)
            val hrv = healthConnectManager.readHrvRmssdForDate(date)
            val rhr = healthConnectManager.readRestingHeartRateForDate(date)
            val sleep = healthConnectManager.readSleepSessionForDate(date)
            val activityData = healthConnectManager.readDailyActivityForDate(date)

            _hrSamples.value = samples

            val latestSample = samples.maxByOrNull { it.timestamp }

            // Sleep: NULL if not worn (authentic WHOOP / Bevel standard)
            val sleepScore = BiometricCalculationEngine.calculateSleepPerformance(
                sleepSession = sleep,
                sleepNeedMinutes = baseline.typicalSleepNeedMinutes
            )

            // Recovery: NULL if not worn to bed (no fake 65%!)
            val (recoveryScore, tier) = BiometricCalculationEngine.calculateRecoveryScore(
                nocturnalHrvRmssd = hrv,
                measuredRestingHr = rhr,
                sleepSession = sleep,
                baseline = baseline
            )

            // Day Strain: based on HRR zones from today's real HR readings
            val (strain, zones) = BiometricCalculationEngine.calculateStrainFromSamples(
                samples = samples,
                restingHr = rhr ?: baseline.meanRestingHr.toInt()
            )

            // Stress Score
            val currentBpm = latestSample?.bpm ?: rhr
            val stress = BiometricCalculationEngine.calculateStressLevel(
                currentBpm = currentBpm,
                restingHr = rhr ?: baseline.meanRestingHr.toInt()
            )

            val sleepDebt = if (sleep != null) {
                (baseline.typicalSleepNeedMinutes - sleep.actualSleepMinutes).coerceAtLeast(0)
            } else null

            _metrics.value = CalculatedMetrics(
                recoveryScore = recoveryScore,
                recoveryTier = tier,
                dayStrain = strain,
                sleepScore = sleepScore,
                stress = stress,
                currentBpm = currentBpm,
                lastRecordedBpm = latestSample?.bpm ?: rhr,
                lastRecordedBpmTime = latestSample?.timestamp,
                currentHrvRmssd = hrv,
                restingHr = rhr,
                sleepDebtMinutes = sleepDebt,
                restorativeMinutes = sleep?.restorativeSleepMinutes,
                totalSleepMinutes = sleep?.totalDurationMinutes,
                zoneMinutes = zones
            )

            _activity.value = activityData

            val isConnected = healthConnectManager.isHealthConnectAvailable() && _hasPermissions.value
            _watchStatus.update {
                it.copy(
                    isConnected = isConnected,
                    connectionLabel = if (isConnected) "CONNECTED" else "NOT CONNECTED",
                    lastSyncFormatted = timeFormatter.format(now)
                )
            }
        }
    }
}
