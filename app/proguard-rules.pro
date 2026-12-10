# Pulse - Production R8 / ProGuard Optimization & Obfuscation Rules

# Keep data models and preferences
-keep class com.pulse.health.data.model.** { *; }
-keep class com.pulse.health.data.preferences.** { *; }

# Keep Health Connect Client SDK interfaces and models
-keep class androidx.health.connect.client.** { *; }

# Keep WorkManager worker
-keep class androidx.work.** { *; }
-keep class com.pulse.health.data.health.HealthConnectWorker { *; }

# Enable R8 optimizations
-allowaccessmodification
-repackageclasses 'com.pulse.health.obf'
