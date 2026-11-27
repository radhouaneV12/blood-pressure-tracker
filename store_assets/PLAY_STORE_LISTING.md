# Google Play Console Submission Guide — Blood Pressure Tracker

Everything you need to copy & paste into the **Google Play Console** (`https://play.google.com/console`).

---

## 1. Files Ready to Upload

| Google Play Asset | Local File Path |
| :--- | :--- |
| **Android App Bundle (`.aab`)** | `c:\Users\radho\Desktop\Dev\BP1\BloodPressureTracker-release.aab` |
| **Signed Release APK (for direct testing)** | `c:\Users\radho\Desktop\Dev\BP1\BloodPressureTracker-release.apk` |
| **App Icon (512 × 512 PNG)** | `c:\Users\radho\Desktop\Dev\BP1\store_assets\play_store_icon_512.png` |
| **Feature Graphic (1024 × 500 PNG)** | `c:\Users\radho\Desktop\Dev\BP1\store_assets\feature_graphic_1024x500.png` |
| **Upload Keystore (`.jks` — Keep Safe!)** | `c:\Users\radho\Desktop\Dev\BP1\keystore\bp_tracker_upload_key.jks` |

---

## 2. Store Listing Copy & Paste Text

### App Name (Max 30 characters)
`Blood Pressure Tracker & Log`

### Short Description (Max 80 characters)
`Log blood pressure, pulse & weight. View charts, averages & export doctor PDFs.`

### Full Description (Max 4000 characters)
```text
Blood Pressure Tracker & Log is a fast, private, offline-first companion designed to help you record, monitor, and analyze your blood pressure readings, pulse rate, and body weight over time to support hypertension management.

KEY FEATURES:
• Fast Dual-Mode Logging: Enter Systolic, Diastolic, and Pulse values in seconds using either our Quick Numeric Keypad or interactive Scroll Wheels.
• Body Weight Tracking: Record your weight in kilograms (kg) or pounds (lbs) alongside blood pressure to track the impact of lifestyle changes.
• Multi-Guideline Classifications: Instantly classify readings using AHA/ACC (US), ESC/ESH (European), or WHO/ISH (Global) clinical reference ranges, plus automatic Pulse Pressure (PP) and Mean Arterial Pressure (MAP) calculations.
• Interactive Charts Over Days, Weeks & Months: Visualize your Systolic and Diastolic trends, Morning (AM) vs. Evening (PM) averages, category breakdown percentages, pulse trends, and weight progression across 7 Days, 14 Days, 4 Weeks, 8 Weeks, 3 Months, 6 Months, or 12 Months.
• Context & Medication Tags: Log measurement arm (Left/Right), body posture (Sitting/Lying/Standing), meal context (Fasting/Before/After meal), daily BP medication adherence, and symptom notes.
• Doctor Report (PDF) & CSV Backup: Generate a clean, printable multi-page Physician Summary & Log PDF report to share with your doctor, or export/import CSV spreadsheets.
• Daily Reminders: Schedule customizable morning and evening measurement reminders.
• 100% On-Device Privacy: No account required. All health records are stored locally on your phone and never uploaded to external servers.

MEDICAL DISCLAIMER:
This app does not measure blood pressure by itself; a clinically validated external blood pressure monitor cuff is required. Classifications and statistics are provided for informational and educational tracking only and do not replace professional medical advice, diagnosis, or treatment. Always consult a qualified physician before making any medical decisions or changes to your medication.
```

---

## 3. App Content & Policy Declarations (Play Console -> Policy -> App Content)

1. **Privacy Policy URL:**
   - Paste: `https://github.com/radhouaneV12/blood-pressure-tracker/blob/main/PRIVACY_POLICY.md`
   - *(Or if you enable GitHub Pages on the `docs/` folder: `https://radhouanev12.github.io/blood-pressure-tracker/privacy-policy.html`)*
2. **Data Safety Questionnaire:**
   - *Does your app collect or share any of the required user data types?* $\rightarrow$ **No** (All data stays 100% locally on the user's device; there are no servers, accounts, or analytics SDKs).
3. **Health Apps Declaration:**
   - Select category: **Health and Fitness / Medical Reference, Education, and Personal Health Logging**.
   - State that the app allows users to manually log blood pressure readings from an external blood pressure cuff for personal tracking and physician reporting.
4. **App Access:**
   - Select: **All functionality in my app is available without any access restrictions** (no login wall).
5. **Ads:**
   - Select: **No, my app does not contain ads**.
6. **Target Audience & Content Rating:**
   - Target age group: **18 and over** (or 13+).
   - In the IARC Content Rating questionnaire, select **Utility / Productivity / Health Tracker** with **No** to violence, user interaction, or data sharing.
