package com.example.bptracker.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.bptracker.domain.model.BpCategory

val primaryLight = Color(0xFF0B57D0)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFD3E3FD)
val onPrimaryContainerLight = Color(0xFF041E49)

val secondaryLight = Color(0xFF006A6A)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFF9CF1F0)
val onSecondaryContainerLight = Color(0xFF002020)

val tertiaryLight = Color(0xFF7B4E7D)
val backgroundLight = Color(0xFFF7F9FC)
val surfaceLight = Color(0xFFFFFFFF)
val surfaceVariantLight = Color(0xFFEEF2F8)

val primaryDark = Color(0xFFA8C7FA)
val onPrimaryDark = Color(0xFF062E6F)
val primaryContainerDark = Color(0xFF0842A0)
val onPrimaryContainerDark = Color(0xFFD3E3FD)

val secondaryDark = Color(0xFF80D5D4)
val onSecondaryDark = Color(0xFF003737)
val secondaryContainerDark = Color(0xFF004F50)
val onSecondaryContainerDark = Color(0xFF9CF1F0)

val tertiaryDark = Color(0xFFEBB5EB)
val backgroundDark = Color(0xFF0F141C)
val surfaceDark = Color(0xFF171D26)
val surfaceVariantDark = Color(0xFF232B38)

// Semantic Blood Pressure Classification Colors
val BpHypotensionColor = Color(0xFF1E88E5)
val BpHypotensionBg = Color(0xFFE3F2FD)

val BpNormalColor = Color(0xFF2E7D32)
val BpNormalBg = Color(0xFFE8F5E9)

val BpElevatedColor = Color(0xFFE68A00)
val BpElevatedBg = Color(0xFFFFF8E1)

val BpStage1Color = Color(0xFFEF6C00)
val BpStage1Bg = Color(0xFFFFF3E0)

val BpStage2Color = Color(0xFFD32F2F)
val BpStage2Bg = Color(0xFFFFEBEE)

val BpCrisisColor = Color(0xFF880E4F)
val BpCrisisBg = Color(0xFFFCE4EC)

// Chart series colors
val SystolicLineColor = Color(0xFFD32F2F)
val DiastolicLineColor = Color(0xFF1976D2)
val PulseLineColor = Color(0xFF8E24AA)
val WeightLineColor = Color(0xFF00897B)

fun BpCategory.accentColor(): Color = when (this) {
    BpCategory.HYPOTENSION -> BpHypotensionColor
    BpCategory.NORMAL -> BpNormalColor
    BpCategory.ELEVATED -> BpElevatedColor
    BpCategory.STAGE_1 -> BpStage1Color
    BpCategory.STAGE_2 -> BpStage2Color
    BpCategory.CRISIS -> BpCrisisColor
}

fun BpCategory.containerColor(): Color = when (this) {
    BpCategory.HYPOTENSION -> BpHypotensionBg
    BpCategory.NORMAL -> BpNormalBg
    BpCategory.ELEVATED -> BpElevatedBg
    BpCategory.STAGE_1 -> BpStage1Bg
    BpCategory.STAGE_2 -> BpStage2Bg
    BpCategory.CRISIS -> BpCrisisBg
}
