# Arc — WHOOP-Style Health & Recovery Companion

> **Targeted for Samsung Galaxy Watch 4 (Wear OS 3+) & Samsung Health via Android Health Connect**

**Arc** is a production-grade Android application built with **Jetpack Compose**, **Material 3 Dark Theme**, and **Health Connect Client SDK**. It bridges the gap for Samsung Galaxy Watch 4 owners who want the authentic **WHOOP user experience**: real-time cardiovascular strain (0–21 Borg scale), autonomic nervous system (ANS) recovery scores (0–100%), and sleep performance metrics computed from continuous biometric streams.

---

## App UI Preview

| Dashboard Overview | Heart & Stress · Watch Pairing |
| :---: | :---: |
| ![Arc Dashboard](docs/images/arc-dashboard.jpg) | ![Arc Heart & Stress and Onboarding](docs/images/arc-screens.jpg) |

---

## 1. Why Existing GitHub Apps Fail with Samsung Health & How Arc Solves It

Many open-source Wear OS / Whoop clones only work with Google Fit, Fitbit, or Polar because Samsung restricts direct, proprietary third-party SDK access to the Samsung Health backend.

**Arc's Solution:**

Samsung Health natively supports **Android Health Connect** as its primary system sync hub. Your Galaxy Watch 4 measures:

1. **Continuous Heart Rate** (1s–5s intervals)
2. **Nocturnal HRV (rMSSD)** during sleep
3. **Resting Heart Rate (RHR)**
4. **Sleep Stages** (Light, Deep, REM, Awake)
5. **Daily Activity** (Steps, Distance, Active Calories)

Samsung Health writes these directly into Android Health Connect. **Arc reads directly from Health Connect** via `androidx.health.connect.client:health-connect-client`, giving you an instant, native connection without needing proprietary Samsung developer partner keys!

### Quick Connection Steps:

1. Open **Samsung Health** on your phone.
2. Tap the three dots (Menu) → **Settings** → **Health Connect**.
3. Toggle **Allow all** for both Samsung Health and **Arc**.
4. All biometric streams flow in real-time.

---

## 2. Core Algorithmic Architecture

### A. ANS Recovery Score (0% – 100%)

Computed every morning relative to your **30-day baseline distribution** using Gaussian $Z$-score normalization:

$$
Z_{\text{HRV}} = \frac{\text{rMSSD} - \mu_{\text{HRV}}}{\sigma_{\text{HRV}}}
$$

$$
Z_{\text{RHR}} = \frac{\mu_{\text{RHR}} - \text{RHR}}{\sigma_{\text{RHR}}} \quad (\text{inverted: lower RHR indicates higher recovery})
$$

$$
\text{Recovery} = 0.50 \cdot \Phi(Z_{\text{HRV}}) + 0.30 \cdot \Phi(Z_{\text{RHR}}) + 0.20 \cdot \text{SleepQuality}
$$

- **Green Tier (67% – 100%)**: Optimal parasympathetic tone; body primed for heavy training strain.
- **Yellow Tier (34% – 66%)**: Moderate recovery; maintain baseline load.
- **Red Tier (0% – 33%)**: Significant physiological strain or sleep deficit; prioritize recovery.

### B. Cardiovascular Day Strain (0.0 – 21.0 Borg Index)

Calculated from cumulative time spent in **Heart Rate Reserve (HRR)** zones:

- $\text{HR}_{\max} = 208 - (0.7 \times \text{age})$ (Tanaka Formula)
- $\text{HRR} = \text{HR}_{\max} - \text{HR}_{\text{rest}}$
- Zones:
  - **Zone 1 (50%–60% HRR)**: Active Recovery (1.0×)
  - **Zone 2 (60%–70% HRR)**: Aerobic Endurance (2.2×)
  - **Zone 3 (70%–80% HRR)**: Aerobic Power (5.0×)
  - **Zone 4 (80%–90% HRR)**: Threshold (11.5×)
  - **Zone 5 (90%–100% HRR)**: VO₂ Max / Anaerobic (24.0×)

Mapped logarithmically/asymptotically using:

$$
\text{DayStrain} = 21.0 \times \left(1 - e^{-k \cdot \text{AccumulatedLoad}}\right)
$$

### C. Sleep Performance (0% – 100%)

Evaluates actual restorative sleep (Deep + REM) vs. total sleep target and baseline sleep debt:

$$
\text{SleepScore} = 0.60 \cdot \left(\frac{\text{Actual Sleep}}{\text{Sleep Target}}\right) + 0.25 \cdot \left(\frac{\text{Deep} + \text{REM}}{\text{Target Restorative}}\right) + 0.15 \cdot \text{Efficiency}
$$

---

## 3. UI Design Specifications

- **Theme Palette**:
  - Background: `#0F1012`
  - Surface Card: `#1B1D21`
  - Border: `#26282E`
  - Strain Accent: `#00A3FF`
  - Recovery Accent: `#00E676` (Green), `#FFD600` (Yellow), `#FF5252` (Red)
  - Sleep Accent: `#7C4DFF`
- **Dashboard Layout**:
  1. **Header**: User Avatar, Date selector (`< TODAY >`), and Galaxy Watch 4 battery & sync indicator.
  2. **Top Trio Gauges**: Circular radial progress indicators for `SLEEP`, `RECOVERY`, and `STRAIN`.
  3. **Biometrics Strip**: Instantaneous nocturnal rMSSD, Resting HR, and Sleep Debt.
  4. **Heart Rate Sparkline**: Smooth cubic Bézier curve over the last 30 minutes with live pulsing BPM indicator.
  5. **Activity Grid**: 2-column cards for Steps, Distance (km), Calories (kcal), and Active Time (mins) with 30-day baseline percentage deltas.
  6. **Bottom Navigation**: Home, Health, Journal, and More tabs.

---

## 4. Project Structure

```text
Pulse
├── app
│   ├── build.gradle.kts
│   └── src
│       ├── main
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/pulse/health
│       │   │   ├── PulseApp.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── data
│       │   │   │   ├── health
│       │   │   │   │   ├── HealthConnectManager.kt
│       │   │   │   │   ├── HealthConnectWorker.kt
│       │   │   │   │   └── SamsungHealthSyncHelper.kt
│       │   │   │   ├── model
│       │   │   │   │   └── BiometricModels.kt
│       │   │   │   └── preferences
│       │   │   │       └── OnboardingPreferences.kt
│       │   │   ├── engine
│       │   │   │   └── BiometricCalculationEngine.kt
│       │   │   └── ui
│       │   │       ├── components
│       │   │       │   ├── CircularGaugeIndicator.kt
│       │   │       │   ├── HeartRateSparkline.kt
│       │   │       │   └── MetricSummaryCard.kt
│       │   │       ├── dashboard
│       │   │       │   ├── PulseDashboardScreen.kt
│       │   │       │   └── PulseViewModel.kt
│       │   │       ├── onboarding
│       │   │       │   ├── AuthScreen.kt
│       │   │       │   ├── WatchConnectScreen.kt
│       │   │       │   ├── PermissionsLinkScreen.kt
│       │   │       │   ├── SyncingStateScreen.kt
│       │   │       │   ├── SyncSuccessScreen.kt
│       │   │       │   ├── OnboardingFlowScreen.kt
│       │   │       │   └── OnboardingViewModel.kt
│       │   │       └── theme
│       │   │           ├── Color.kt
│       │   │           ├── Theme.kt
│       │   │           └── Type.kt
│       │   └── res/values
│       │       ├── strings.xml
│       │       └── themes.xml
│       └── test/java/com/pulse/health
│           └── BiometricCalculationEngineTest.kt
├── gradle
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```
