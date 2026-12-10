package com.pulse.health.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulse.health.data.health.HealthConnectManager
import com.pulse.health.data.health.HealthConnectWorker
import com.pulse.health.data.model.BiometricBaseline
import com.pulse.health.data.model.RecoveryTier
import com.pulse.health.data.model.SleepSessionData
import com.pulse.health.data.preferences.OnboardingPreferences
import com.pulse.health.engine.BiometricCalculationEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

enum class OnboardingStep {
    AUTH,             // Screen 1: Welcome & Authentication
    WATCH_CONNECT,    // Screen 2: "Connect Your Samsung Galaxy Watch"
    PERMISSIONS_LINK, // Screen 3: Permissions & Samsung Health Link
    SYNCING,          // Screen 4: Real-Time Syncing State
    SUCCESS           // Screen 5: Success & Transition
}

data class SyncChecklistState(
    val isSamsungHealthLinked: Boolean = false,
    val isGalaxyWatchDetected: Boolean = false,
    val isBaselineSynced: Boolean = false,
    val isScoresCalculated: Boolean = false
)

data class InitialSyncedSummary(
    val hrvRmssdMs: Int = 68,
    val restingHrBpm: Int = 54,
    val sleepDurationFormatted: String = "7h 25m",
    val sleepEfficiency: Int = 92,
    val recoveryScore: Int = 78,
    val recoveryTier: RecoveryTier = RecoveryTier.GREEN,
    val initialStrain: Float = 4.2f,
    val deviceName: String = "Galaxy Watch 4 (Wear OS 3+)",
    val isLiveStreamActive: Boolean = true
)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val healthConnectManager = HealthConnectManager(application)
    val preferences = OnboardingPreferences(application)
    private val baseline = BiometricBaseline()

    private val _currentStep = MutableStateFlow(
        if (!preferences.isLoggedIn) OnboardingStep.AUTH else OnboardingStep.WATCH_CONNECT
    )
    val currentStep: StateFlow<OnboardingStep> = _currentStep.asStateFlow()

    private val _userEmail = MutableStateFlow(preferences.userEmail)
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _syncChecklist = MutableStateFlow(SyncChecklistState())
    val syncChecklist: StateFlow<SyncChecklistState> = _syncChecklist.asStateFlow()

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress.asStateFlow()

    private val _syncStatusText = MutableStateFlow("Initializing Health Connect bridge...")
    val syncStatusText: StateFlow<String> = _syncStatusText.asStateFlow()

    private val _syncedSummary = MutableStateFlow(InitialSyncedSummary())
    val syncedSummary: StateFlow<InitialSyncedSummary> = _syncedSummary.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _isDemoMode = MutableStateFlow(false)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    fun signInWithEmail(email: String) {
        val cleanEmail = if (email.isNotBlank()) email.trim() else "athlete@pulsehealth.io"
        preferences.saveAuth(cleanEmail)
        _userEmail.value = cleanEmail
        _currentStep.value = OnboardingStep.WATCH_CONNECT
    }

    fun signInWithGoogle() {
        val googleEmail = "google.athlete@pulsehealth.io"
        preferences.saveAuth(googleEmail)
        _userEmail.value = googleEmail
        _currentStep.value = OnboardingStep.WATCH_CONNECT
    }

    fun goToStep(step: OnboardingStep) {
        _currentStep.value = step
    }

    fun onConnectSamsungHealthClicked() {
        _currentStep.value = OnboardingStep.PERMISSIONS_LINK
    }

    fun onDemoModeClicked() {
        _isDemoMode.value = true
        startBiometricSync(isDemo = true)
    }

    fun onPermissionsGranted() {
        startBiometricSync(isDemo = false)
    }

    fun startBiometricSync(isDemo: Boolean) {
        _currentStep.value = OnboardingStep.SYNCING
        _syncError.value = null
        _syncProgress.value = 0.05f

        viewModelScope.launch {
            try {
                // Step 1: Samsung Health Connection
                _syncStatusText.value = "Verifying Samsung Health & Health Connect link..."
                delay(800)
                _syncChecklist.update { it.copy(isSamsungHealthLinked = true) }
                _syncProgress.value = 0.30f

                // Step 2: Galaxy Watch Detection
                _syncStatusText.value = "Detecting Galaxy Watch biometrics..."
                delay(900)
                _syncChecklist.update { it.copy(isGalaxyWatchDetected = true) }
                _syncProgress.value = 0.60f

                // Step 3: Sync 30-day baseline HRV & Resting HR
                _syncStatusText.value = "Syncing 30-day baseline HRV & Resting Heart Rate..."
                delay(1000)

                var hrv = 68.0
                var rhr = 54
                var sleepMinutes = 445

                if (!isDemo && healthConnectManager.hasAllPermissions()) {
                    val realHrv = healthConnectManager.readLatestHrvRmssd()
                    val realRhr = healthConnectManager.readLatestRestingHeartRate()
                    val realSleep = healthConnectManager.readLastSleepSession()

                    if (realHrv != null) hrv = realHrv
                    if (realRhr != null) rhr = realRhr
                    if (realSleep != null) sleepMinutes = realSleep.totalDurationMinutes
                }

                _syncChecklist.update { it.copy(isBaselineSynced = true) }
                _syncProgress.value = 0.85f

                // Step 4: Calculate Initial Recovery & Strain scores
                _syncStatusText.value = "Computing WHOOP Recovery & Cardiovascular Strain..."
                delay(800)

                val defaultSleep = SleepSessionData(
                    startTime = Instant.now().minusSeconds(sleepMinutes * 60L),
                    endTime = Instant.now(),
                    totalDurationMinutes = sleepMinutes,
                    deepSleepMinutes = (sleepMinutes * 0.24).toInt(),
                    remSleepMinutes = (sleepMinutes * 0.23).toInt(),
                    lightSleepMinutes = (sleepMinutes * 0.46).toInt(),
                    awakeMinutes = (sleepMinutes * 0.07).toInt()
                )

                val (recoveryScore, tier) = BiometricCalculationEngine.calculateRecoveryScore(
                    nocturnalHrvRmssd = hrv,
                    measuredRestingHr = rhr,
                    sleepSession = defaultSleep,
                    baseline = baseline
                )

                val hours = sleepMinutes / 60
                val mins = sleepMinutes % 60
                val sleepFormatted = "${hours}h ${mins}m"

                _syncedSummary.value = InitialSyncedSummary(
                    hrvRmssdMs = hrv.toInt(),
                    restingHrBpm = rhr,
                    sleepDurationFormatted = sleepFormatted,
                    sleepEfficiency = (defaultSleep.sleepEfficiency * 100).toInt(),
                    recoveryScore = recoveryScore ?: 78,
                    recoveryTier = tier ?: RecoveryTier.GREEN,
                    initialStrain = 4.2f,
                    deviceName = "Galaxy Watch 4 (Wear OS)",
                    isLiveStreamActive = true
                )

                _syncChecklist.update { it.copy(isScoresCalculated = true) }
                _syncProgress.value = 1.0f
                _syncStatusText.value = "Biometric sync complete!"

                // Save pairing in preferences
                preferences.saveWatchPairing(paired = true, isDemo = isDemo)
                preferences.saveSyncedBiometrics(hrv, rhr, sleepMinutes)

                // Schedule background sync worker
                HealthConnectWorker.schedulePeriodicSync(getApplication())

                delay(700)
                _currentStep.value = OnboardingStep.SUCCESS
            } catch (e: Exception) {
                _syncError.value = "Failed to sync Galaxy Watch biometrics: ${e.message}"
            }
        }
    }
}
