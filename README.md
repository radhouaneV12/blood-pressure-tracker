# Blood Pressure Tracker (Android)

An offline-first Android application built with **Kotlin** and **Jetpack Compose (Material 3)** to log, monitor, and analyze blood pressure readings, pulse rate, and body weight over time to support hypertension management.

## Features

- **Fast Dual-Mode Blood Pressure Logging:**
  - Record **Systolic (mmHg)**, **Diastolic (mmHg)**, **Pulse Rate (BPM)**, and **Body Weight (`kg` / `lbs`)** using either a **Quick Numeric Keypad** or **Interactive Scroll Wheels** (or both together).
  - Live classification banner computing **Pulse Pressure (PP)** and **Mean Arterial Pressure (MAP)** in real time.
  - Optional context tags: **Arm** (`Left` / `Right`), **Posture** (`Sitting` / `Lying Down` / `Standing`), **Meal Context** (`Fasting` / `Before Meal` / `After Meal`), **Medication Taken**, and **Notes**.
- **Multiple Clinical Classification Guidelines:**
  - **AHA / ACC (US Guideline — Default)**
  - **ESC / ESH (European Guideline)**
  - **WHO / ISH (Global Guideline)**
- **Interactive Charts & Analytics (Days, Weeks, Months):**
  - Analyze trends over **7 Days**, **14 Days**, **4 Weeks**, **8 Weeks**, **3 Months**, **6 Months**, or **12 Months**.
  - Dual Systolic/Diastolic trend chart with pulse-pressure shading, min/max whiskers, guideline threshold lines, and tap-to-inspect data points.
  - **Morning (AM) vs. Evening (PM)** comparison cards to monitor morning hypertension surge.
  - **Range Classification Distribution** breakdown bar and percentages.
  - Dedicated **Pulse Rate** and **Body Weight** trend charts.
- **Doctor Report (PDF) & CSV Backup:**
  - Generate and share a multi-page printable **Physician Clinical Report (PDF)**.
  - Export and import readings via **CSV**.
- **Daily Measurement Reminders:**
  - Configurable morning and evening reminder notifications.

## Tech Stack

- **Kotlin 2.3** + Coroutines & `StateFlow`
- **Jetpack Compose** + **Material Design 3**
- **SQLite** local persistence (`SQLiteOpenHelper`)
- **Android `PdfDocument`** for clinical report generation

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```
