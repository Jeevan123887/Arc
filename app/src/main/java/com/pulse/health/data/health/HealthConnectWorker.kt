package com.pulse.health.data.health

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * HealthConnectWorker
 *
 * Background worker scheduled via WorkManager to periodically fetch fresh
 * biometric readings from Samsung Health / Health Connect and recompute
 * Day Strain, Recovery, and Sleep aggregates.
 */
class HealthConnectWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val healthConnectManager = HealthConnectManager(applicationContext)

        if (!healthConnectManager.isHealthConnectAvailable() || !healthConnectManager.hasAllPermissions()) {
            return@withContext Result.retry()
        }

        try {
            // Fetch latest biometric data points
            val hrSamples = healthConnectManager.readRecentHeartRate(30)
            val hrv = healthConnectManager.readLatestHrvRmssd()
            val rhr = healthConnectManager.readLatestRestingHeartRate()
            val sleep = healthConnectManager.readLastSleepSession()
            val activity = healthConnectManager.readDailyActivity()

            // In production, persist into Room Database and notify listeners
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "PulseHealthConnectPeriodicSync"

        fun schedulePeriodicSync(context: Context) {
            val syncRequest = androidx.work.PeriodicWorkRequestBuilder<HealthConnectWorker>(
                15,
                java.util.concurrent.TimeUnit.MINUTES
            ).setConstraints(
                androidx.work.Constraints.Builder()
                    .setRequiredNetworkType(androidx.work.NetworkType.NOT_REQUIRED)
                    .build()
            ).build()

            androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
        }
    }
}
