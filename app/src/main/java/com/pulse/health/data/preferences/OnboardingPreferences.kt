package com.pulse.health.data.preferences

import android.content.Context
import android.content.SharedPreferences

/**
 * OnboardingPreferences
 *
 * Persists user authentication state, Samsung Galaxy Watch pairing status,
 * and initial synced biometric baselines.
 */
class OnboardingPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "pulse_user_prefs"
        private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
        private const val KEY_USER_EMAIL = "key_user_email"
        private const val KEY_IS_WATCH_PAIRED = "key_is_samsung_watch_paired"
        private const val KEY_IS_DEMO_MODE = "key_is_demo_mode"
        private const val KEY_SYNCED_HRV = "key_synced_hrv"
        private const val KEY_SYNCED_RHR = "key_synced_rhr"
        private const val KEY_SYNCED_SLEEP_MINUTES = "key_synced_sleep_minutes"
        private const val KEY_PAIRED_DEVICE_NAME = "key_paired_device_name"
    }

    var isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_LOGGED_IN, value).apply()

    var userEmail: String
        get() = prefs.getString(KEY_USER_EMAIL, "athlete@pulsehealth.io") ?: "athlete@pulsehealth.io"
        set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    var isSamsungWatchPaired: Boolean
        get() = prefs.getBoolean(KEY_IS_WATCH_PAIRED, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_WATCH_PAIRED, value).apply()

    var isDemoMode: Boolean
        get() = prefs.getBoolean(KEY_IS_DEMO_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_DEMO_MODE, value).apply()

    var pairedDeviceName: String
        get() = prefs.getString(KEY_PAIRED_DEVICE_NAME, "Galaxy Watch 4 (Wear OS)") ?: "Galaxy Watch 4 (Wear OS)"
        set(value) = prefs.edit().putString(KEY_PAIRED_DEVICE_NAME, value).apply()

    var syncedHrv: Float
        get() = prefs.getFloat(KEY_SYNCED_HRV, 68f)
        set(value) = prefs.edit().putFloat(KEY_SYNCED_HRV, value).apply()

    var syncedRestingHr: Int
        get() = prefs.getInt(KEY_SYNCED_RHR, 54)
        set(value) = prefs.edit().putInt(KEY_SYNCED_RHR, value).apply()

    var syncedSleepMinutes: Int
        get() = prefs.getInt(KEY_SYNCED_SLEEP_MINUTES, 445)
        set(value) = prefs.edit().putInt(KEY_SYNCED_SLEEP_MINUTES, value).apply()

    fun saveAuth(email: String) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_USER_EMAIL, email)
            .apply()
    }

    fun saveWatchPairing(paired: Boolean, isDemo: Boolean = false, deviceName: String = "Galaxy Watch 4 (Wear OS)") {
        prefs.edit()
            .putBoolean(KEY_IS_WATCH_PAIRED, paired)
            .putBoolean(KEY_IS_DEMO_MODE, isDemo)
            .putString(KEY_PAIRED_DEVICE_NAME, deviceName)
            .apply()
    }

    fun saveSyncedBiometrics(hrv: Double, rhr: Int, sleepMinutes: Int) {
        prefs.edit()
            .putFloat(KEY_SYNCED_HRV, hrv.toFloat())
            .putInt(KEY_SYNCED_RHR, rhr)
            .putInt(KEY_SYNCED_SLEEP_MINUTES, sleepMinutes)
            .apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
