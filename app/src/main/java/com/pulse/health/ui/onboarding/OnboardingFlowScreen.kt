package com.pulse.health.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pulse.health.data.health.SamsungHealthSyncHelper

/**
 * OnboardingFlowScreen
 *
 * Coordinates the full WHOOP-style onboarding and Samsung Galaxy Watch pairing journey:
 * 1. Screen 1: Welcome & Authentication
 * 2. Screen 2: "Connect Your Samsung Galaxy Watch"
 * 3. Screen 3: Permissions & Samsung Health Link
 * 4. Screen 4: Real-Time Syncing State
 * 5. Screen 5: Success & Transition
 */
@Composable
fun OnboardingFlowScreen(
    viewModel: OnboardingViewModel,
    isHealthConnectAvailable: Boolean,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onOnboardingComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentStep by viewModel.currentStep.collectAsState()
    val syncChecklist by viewModel.syncChecklist.collectAsState()
    val syncProgress by viewModel.syncProgress.collectAsState()
    val syncStatusText by viewModel.syncStatusText.collectAsState()
    val syncError by viewModel.syncError.collectAsState()
    val syncedSummary by viewModel.syncedSummary.collectAsState()

    AnimatedContent(
        targetState = currentStep,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "onboardingStepTransition",
        modifier = modifier.fillMaxSize()
    ) { step ->
        when (step) {
            OnboardingStep.AUTH -> {
                AuthScreen(
                    onSignInSuccess = { email ->
                        viewModel.signInWithEmail(email)
                    },
                    onGoogleSignInSuccess = {
                        viewModel.signInWithGoogle()
                    }
                )
            }

            OnboardingStep.WATCH_CONNECT -> {
                WatchConnectScreen(
                    onConnectClick = {
                        viewModel.onConnectSamsungHealthClicked()
                    },
                    onDemoModeClick = {
                        viewModel.onDemoModeClicked()
                    }
                )
            }

            OnboardingStep.PERMISSIONS_LINK -> {
                PermissionsLinkScreen(
                    isHealthConnectAvailable = isHealthConnectAvailable,
                    hasPermissions = hasPermissions,
                    onRequestPermissionsClick = onRequestPermissions,
                    onOpenSamsungHealthClick = {
                        SamsungHealthSyncHelper.openSamsungHealthApp(context)
                    },
                    onOpenHealthConnectSettingsClick = {
                        SamsungHealthSyncHelper.openHealthConnectSettings(context)
                    },
                    onInstallHealthConnectClick = {
                        SamsungHealthSyncHelper.openHealthConnectPlayStore(context)
                    },
                    onContinueClick = {
                        viewModel.startBiometricSync(isDemo = false)
                    },
                    onBackClick = {
                        viewModel.goToStep(OnboardingStep.WATCH_CONNECT)
                    }
                )
            }

            OnboardingStep.SYNCING -> {
                SyncingStateScreen(
                    checklist = syncChecklist,
                    syncProgress = syncProgress,
                    statusText = syncStatusText,
                    syncError = syncError,
                    onRetryClick = {
                        viewModel.startBiometricSync(isDemo = false)
                    },
                    onContinueDemoClick = {
                        viewModel.onDemoModeClicked()
                    }
                )
            }

            OnboardingStep.SUCCESS -> {
                SyncSuccessScreen(
                    summary = syncedSummary,
                    onGoToDashboardClick = onOnboardingComplete
                )
            }
        }
    }
}
