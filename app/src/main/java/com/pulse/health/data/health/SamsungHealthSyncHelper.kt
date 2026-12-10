package com.pulse.health.data.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings

/**
 * SamsungHealthSyncHelper
 *
 * Facilitates the connection bridge between Samsung Galaxy Watch 4, Samsung Health,
 * and the Android Health Connect data repository.
 *
 * Explains and deep-links to Samsung Health's native Health Connect synchronization
 * toggle so Galaxy Watch 4 biometric streams (HR, sleep stages, HRV, steps) flow
 * seamlessly into Pulse.
 */
object SamsungHealthSyncHelper {

    const val SAMSUNG_HEALTH_PACKAGE = "com.sec.android.app.shealth"
    const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

    /**
     * Checks if Samsung Health is installed on the user's smartphone.
     */
    fun isSamsungHealthInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(SAMSUNG_HEALTH_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Opens Samsung Health directly so the user can navigate to Settings -> Health Connect.
     */
    fun openSamsungHealthApp(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SAMSUNG_HEALTH_PACKAGE)
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } else {
            false
        }
    }

    /**
     * Directs the user to Android Health Connect app settings or permissions manager.
     */
    fun openHealthConnectSettings(context: Context) {
        val intent = Intent("androidx.health.connect.client.ACTION_HEALTH_CONNECT_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            // Fallback to app details or play store
            val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(appDetailsIntent)
        }
    }

    /**
     * Directs the user to the Play Store if Health Connect is missing.
     */
    fun openHealthConnectPlayStore(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$HEALTH_CONNECT_PACKAGE")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    }

    /**
     * Clear step-by-step guidance for Galaxy Watch 4 users.
     */
    val syncInstructions = listOf(
        "Open Samsung Health on your phone",
        "Tap the three dots (Menu) -> Settings",
        "Tap 'Health Connect' (or 'Apps and Services')",
        "Enable 'Allow all' for Arc and Samsung Health",
        "Your Galaxy Watch 4 continuous HR, Sleep stages, and HRV will now sync automatically"
    )
}
