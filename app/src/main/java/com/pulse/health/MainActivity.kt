package com.pulse.health

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.health.connect.client.PermissionController
import com.pulse.health.data.health.HealthConnectManager
import com.pulse.health.data.health.HealthConnectWorker
import com.pulse.health.data.preferences.OnboardingPreferences
import com.pulse.health.ui.dashboard.PulseDashboardScreen
import com.pulse.health.ui.dashboard.PulseViewModel
import com.pulse.health.ui.onboarding.OnboardingFlowScreen
import com.pulse.health.ui.onboarding.OnboardingViewModel
import com.pulse.health.ui.theme.PulseTheme

class MainActivity : ComponentActivity() {

    private val pulseViewModel: PulseViewModel by viewModels()
    private val onboardingViewModel: OnboardingViewModel by viewModels()
    private val healthConnectManager by lazy { HealthConnectManager(this) }
    private val preferences by lazy { OnboardingPreferences(this) }

    // Health Connect Permission Launcher using official Jetpack Contract
    private val requestPermissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions: Set<String> ->
        if (grantedPermissions.containsAll(healthConnectManager.permissions)) {
            Toast.makeText(this, "Samsung Health connected successfully!", Toast.LENGTH_SHORT).show()
            onboardingViewModel.onPermissionsGranted()
        } else {
            Toast.makeText(this, "Permissions updated from Health Connect.", Toast.LENGTH_SHORT).show()
        }
        pulseViewModel.checkPermissionsAndLoad()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If watch is already paired from a previous session, schedule background sync
        if (preferences.isSamsungWatchPaired) {
            HealthConnectWorker.schedulePeriodicSync(this)
        }

        setContent {
            PulseTheme {
                val hasPermissions by pulseViewModel.hasPermissions.collectAsState()
                val isHealthConnectAvailable by pulseViewModel.isHealthConnectAvailable.collectAsState()
                var isWatchPaired by remember { mutableStateOf(preferences.isSamsungWatchPaired) }

                AnimatedContent(
                    targetState = isWatchPaired,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "mainScreenTransition"
                ) { paired ->
                    if (paired) {
                        PulseDashboardScreen(
                            viewModel = pulseViewModel,
                            onRequestPermissions = {
                                requestHealthConnectPermissions()
                            }
                        )
                    } else {
                        OnboardingFlowScreen(
                            viewModel = onboardingViewModel,
                            isHealthConnectAvailable = isHealthConnectAvailable,
                            hasPermissions = hasPermissions,
                            onRequestPermissions = {
                                requestHealthConnectPermissions()
                            },
                            onOnboardingComplete = {
                                preferences.isSamsungWatchPaired = true
                                isWatchPaired = true
                                HealthConnectWorker.schedulePeriodicSync(this@MainActivity)
                                pulseViewModel.checkPermissionsAndLoad()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun requestHealthConnectPermissions() {
        if (!healthConnectManager.isHealthConnectAvailable()) {
            Toast.makeText(
                this,
                "Health Connect is not installed or available on this device.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        requestPermissionLauncher.launch(healthConnectManager.permissions)
    }

    override fun onResume() {
        super.onResume()
        pulseViewModel.checkPermissionsAndLoad()
    }
}
