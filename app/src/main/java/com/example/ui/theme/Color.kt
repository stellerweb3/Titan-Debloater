package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object ThemeState {
    var isHighContrast by mutableStateOf(false)
}

val BackgroundDark: Color
    get() = if (ThemeState.isHighContrast) Color(0xFF000000) else Color(0xFF09090B)

val SurfaceDark: Color
    get() = if (ThemeState.isHighContrast) Color(0xFF121212) else Color(0xFF18181B)

val SurfaceVariantDark: Color
    get() = if (ThemeState.isHighContrast) Color(0xFF0A0A0A) else Color(0xFF141416)

val PrimaryPurple: Color
    get() = if (ThemeState.isHighContrast) Color(0xFFA5B4FC) else Color(0xFF6366F1) // Indigo accent

val PrimaryVariant: Color
    get() = if (ThemeState.isHighContrast) Color(0xFF4338CA) else Color(0xFF3730A3) // Indigo variant

val TextPrimary: Color
    get() = if (ThemeState.isHighContrast) Color(0xFFFFFFFF) else Color(0xFFF4F4F5)

val TextSecondary: Color
    get() = if (ThemeState.isHighContrast) Color(0xFFA1A1AA) else Color(0xFFA1A1AA)

val BorderDark: Color
    get() = if (ThemeState.isHighContrast) Color(0xFF3F3F46) else Color(0xFF27272A)

val StatusSafe = Color(0xFF4ADE80) // green-400
val StatusSafeBg = Color(0x4D14532D) // green-900 30% alpha
val StatusMedium = Color(0xFFFACC15) // yellow-400
val StatusMediumBg = Color(0x4D713F12) // yellow-900 30% alpha
val StatusHigh = Color(0xFFF87171) // red-400
val StatusHighBg = Color(0x4D7F1D1D) // red-900 30% alpha

val BatHigh = Color(0xFFF87171)
val NetHigh = Color(0xFF60A5FA) // blue-400
val PermsHigh = Color(0xFFFB923C) // orange-400
val GoodIndicator = Color(0xFF4ADE80) // green-400


