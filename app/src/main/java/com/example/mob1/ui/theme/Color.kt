package com.example.mob1.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic design tokens. Screens must read colors from [AppColors]
 * (via `MaterialTheme.app`) instead of hard-coding hex values, so light/dark
 * mode works everywhere.
 */
@Immutable
data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val primaryStrong: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    // Sidebar is dark navy in both themes (trendy "dark rail + light canvas")
    val sidebar: Color,
    val sidebarSurface: Color,
    val sidebarText: Color,
    val sidebarTextMuted: Color,
    val sidebarActive: Color,
    val isDark: Boolean
)

val LightAppColors = AppColors(
    background = Color(0xFFF4F6FB),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF8FAFD),
    border = Color(0xFFE4E9F2),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF55657E),
    textMuted = Color(0xFF8E9BB0),
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primarySoft = Color(0xFFEEF0FF),
    primaryStrong = Color(0xFF3730A3),
    success = Color(0xFF0E9F6E),
    successSoft = Color(0xFFE3F8EF),
    warning = Color(0xFFB45309),
    warningSoft = Color(0xFFFFF4DB),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEE9E9),
    sidebar = Color(0xFF0F1630),
    sidebarSurface = Color(0xFF19224A),
    sidebarText = Color(0xFFF1F4FF),
    sidebarTextMuted = Color(0xFF8D98C4),
    sidebarActive = Color(0xFF4F46E5),
    isDark = false
)

val DarkAppColors = AppColors(
    background = Color(0xFF0A0F1F),
    surface = Color(0xFF121A30),
    surfaceAlt = Color(0xFF172140),
    border = Color(0xFF233052),
    textPrimary = Color(0xFFF1F5FF),
    textSecondary = Color(0xFFA7B3CE),
    textMuted = Color(0xFF6F7D9C),
    primary = Color(0xFF8B93FF),
    onPrimary = Color(0xFF0A0F1F),
    primarySoft = Color(0xFF1E2650),
    primaryStrong = Color(0xFFB4B9FF),
    success = Color(0xFF34D399),
    successSoft = Color(0xFF0F2E2A),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF33290F),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF3A1A22),
    sidebar = Color(0xFF070B18),
    sidebarSurface = Color(0xFF111833),
    sidebarText = Color(0xFFF1F4FF),
    sidebarTextMuted = Color(0xFF7C88B5),
    sidebarActive = Color(0xFF5B63F0),
    isDark = true
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
