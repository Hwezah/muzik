package com.example.musicclient.ui

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class TonalColors(
    val isDark: Boolean,
    val bgBase: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val trackSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val activePill: Color,
    val activePillContent: Color,
    val switchOff: Color,
    val accent: Color,
    val accentContent: Color
)

val LocalTonalColors = staticCompositionLocalOf {
    buildTonalColors(isDark = true, plain = false, accent = Color(0xFF6B7740))
}

fun buildTonalColors(isDark: Boolean, plain: Boolean, accent: Color): TonalColors {
    val isLightAccent = accent == Color(0xFFE8E8EC) || accent == Color(0xFFB8AE96)
    val accentContent = if (isLightAccent) Color(0xFF0C0C0E) else Color(0xFFF7F7F9)

    return if (isDark) {
        val s1 = Color(0xFF16161A)
        val s2 = if (plain) s1 else Color(0xFF202025)
        TonalColors(
            isDark = true,
            bgBase = Color(0xFF0C0C0E),
            surface1 = s1,
            surface2 = s2,
            surface3 = Color(0xFF2A2A31),
            trackSubtle = Color(0xFF26262D),
            textPrimary = Color(0xFFF4F4F6),
            textSecondary = Color(0xFF8E8E98),
            textTertiary = Color(0xFF63636C),
            activePill = Color(0xFFF4F4F6),
            activePillContent = Color(0xFF0C0C0E),
            switchOff = Color(0xFF323238),
            accent = accent,
            accentContent = accentContent
        )
    } else {
        val s1 = Color(0xFFE6E4DE)
        val s2 = if (plain) s1 else Color(0xFFDAD7CF)
        TonalColors(
            isDark = false,
            bgBase = Color(0xFFF2F1ED),
            surface1 = s1,
            surface2 = s2,
            surface3 = Color(0xFFCECAC0),
            trackSubtle = Color(0xFFD4D1C9),
            textPrimary = Color(0xFF141416),
            textSecondary = Color(0xFF56565E),
            textTertiary = Color(0xFF787882),
            activePill = Color(0xFF141416),
            activePillContent = Color(0xFFF4F4F6),
            switchOff = Color(0xFFC8C5BC),
            accent = accent,
            accentContent = accentContent
        )
    }
}

// Replace with FontFamily(Font(R.font.outfit_regular), Font(R.font.outfit_medium))
// after adding Outfit .ttf files under app/src/main/res/font/
val AppFontFamily: FontFamily = FontFamily.SansSerif

val AppTypography = Typography(
    titleLarge = TextStyle(fontFamily = AppFontFamily, fontSize = 21.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = AppFontFamily, fontSize = 17.5.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontFamily = AppFontFamily, fontSize = 15.5.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontFamily = AppFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Normal)
)
