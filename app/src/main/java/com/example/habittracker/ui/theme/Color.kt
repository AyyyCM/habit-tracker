package com.example.habittracker.ui.theme

import androidx.compose.ui.graphics.Color

val InkBlack = Color(0xFF111827)

/** Day-cell colors: green = target met, light green = done but under target, red = lapsed. */
val SuccessGreen = Color(0xFF22C55E)
val PartialGreen = Color(0xFFA7F3D0)
val PartialGreenText = Color(0xFF052E16)
val LapseRed = Color(0xFFEF4444)

/** Palette offered when creating/editing a habit. */
val HabitPalette = listOf(
    "#EF4444", "#F97316", "#EAB308", "#22C55E",
    "#14B8A6", "#3B82F6", "#8B5CF6", "#EC4899",
    "#64748B", "#78350F",
)

fun colorFromHex(hex: String): Color = Color(android.graphics.Color.parseColor(hex))
