package com.example.bptracker.domain.usecase

import com.example.bptracker.domain.model.BpCategory
import com.example.bptracker.domain.model.BpGuideline

object BpClassifier {

    /**
     * Classifies a systolic/diastolic blood pressure pair according to the selected clinical guideline.
     * When systolic and diastolic fall into different elevated/hypertensive categories, the higher
     * severity category takes precedence. Hypotension is triggered if either systolic < 90 or diastolic < 60
     * unless the other value is in a hypertensive range.
     */
    fun classify(
        systolic: Int,
        diastolic: Int,
        guideline: BpGuideline = BpGuideline.AHA_ACC
    ): BpCategory {
        return when (guideline) {
            BpGuideline.AHA_ACC -> classifyAhaAcc(systolic, diastolic)
            BpGuideline.ESC_ESH, BpGuideline.WHO_ISH -> classifyEscWho(systolic, diastolic)
        }
    }

    private fun classifyAhaAcc(systolic: Int, diastolic: Int): BpCategory {
        if (systolic > 180 || diastolic > 120) return BpCategory.CRISIS
        if (systolic >= 140 || diastolic >= 90) return BpCategory.STAGE_2
        if (systolic in 130..139 || diastolic in 80..89) return BpCategory.STAGE_1
        if (systolic in 120..129 && diastolic < 80) return BpCategory.ELEVATED
        if (systolic < 90 || diastolic < 60) return BpCategory.HYPOTENSION
        return BpCategory.NORMAL
    }

    private fun classifyEscWho(systolic: Int, diastolic: Int): BpCategory {
        if (systolic >= 180 || diastolic >= 110) return BpCategory.CRISIS
        if (systolic in 160..179 || diastolic in 100..109) return BpCategory.STAGE_2
        if (systolic in 140..159 || diastolic in 90..99) return BpCategory.STAGE_1
        if (systolic in 130..139 || diastolic in 85..89) return BpCategory.ELEVATED
        if (systolic < 90 || diastolic < 60) return BpCategory.HYPOTENSION
        return BpCategory.NORMAL
    }

    /**
     * Validates user input before saving a reading.
     * Returns null if valid, or a human-readable validation error message.
     */
    fun validateInput(
        systolic: Int?,
        diastolic: Int?,
        pulse: Int?,
        weightKg: Float?
    ): String? {
        if (systolic == null || systolic !in 50..300) {
            return "Systolic pressure must be between 50 and 300 mmHg."
        }
        if (diastolic == null || diastolic !in 30..200) {
            return "Diastolic pressure must be between 30 and 200 mmHg."
        }
        if (diastolic >= systolic) {
            return "Systolic pressure ($systolic) must be greater than Diastolic pressure ($diastolic)."
        }
        if (pulse == null || pulse !in 30..240) {
            return "Pulse rate must be between 30 and 240 BPM."
        }
        if (weightKg != null && (weightKg < 20f || weightKg > 350f)) {
            return "Weight must be between 20 kg (44 lbs) and 350 kg (770 lbs)."
        }
        return null
    }
}
