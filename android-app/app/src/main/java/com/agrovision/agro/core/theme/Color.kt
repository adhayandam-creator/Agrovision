package com.agrovision.agro.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// AGROVISION Design System — Warm Botanical Earth Palette
// #C0C78C (Sage) | #A6B37D (Olive Leaf) | #FEFAE0 (Cream) | #B99470 (Earth Tan)
// ============================================================================

val AgroSage = Color(0xFFC0C78C)
val AgroSageLight = Color(0xFFEFF1DE)
val AgroSageSoft = Color(0xFFF6F6E4)

val AgroOlive = Color(0xFF707C4A)        // Accessible primary shade of #A6B37D for buttons & icons
val AgroOliveMid = Color(0xFFA6B37D)     // Exact palette Olive Leaf
val AgroOliveDark = Color(0xFF566037)
val AgroOliveDeep = Color(0xFF424A2A)
val AgroOliveLight = Color(0xFFE7EAC9)

val AgroCream = Color(0xFFFEFAE0)        // Exact palette Warm Cream background
val AgroCreamSoft = Color(0xFFF7F3D5)
val AgroCreamSubtle = Color(0xFFECE9CA)

val AgroEarth = Color(0xFFB99470)        // Exact palette Warm Earth Tan
val AgroEarthDark = Color(0xFF83603E)
val AgroEarthLight = Color(0xFFDCC3AA)
val AgroEarthSubtle = Color(0xFFF6ECE1)

val AgroSurface = Color(0xFFFFFDF0)      // Bright ivory lifted above #FEFAE0
val AgroCardWarm = Color(0xFFF5F1D4)
val AgroSubtle = Color(0xFFEBECC9)

val AgroBorderSubtle = Color(0xFFE8E9C9)
val AgroBorderDefault = Color(0xFFD5D8B3)
val AgroBorderStrong = Color(0xFFA6B37D)

val AgroTextPrimary = Color(0xFF282D18)
val AgroTextSecondary = Color(0xFF485032)
val AgroTextMuted = Color(0xFF6B7053)
val AgroTextDim = Color(0xFFA6B37D)

// Semantic status tokens
val StatusGoodBg = Color(0xFFE9ECD1)
val StatusGoodText = Color(0xFF424A2A)
val StatusGoodBorder = Color(0xFFA6B37D)

val StatusWarnBg = Color(0xFFF6ECE1)
val StatusWarnText = Color(0xFF83603E)
val StatusWarnBorder = Color(0xFFB99470)

val StatusDangerBg = Color(0xFFFBECE8)
val StatusDangerText = Color(0xFF96473A)
val StatusDangerBorder = Color(0xFFE7B7AE)

val StatusInfoBg = Color(0xFFEEF0D6)
val StatusInfoText = Color(0xFF424A2A)
val StatusInfoBorder = Color(0xFFC0C78C)

val WhatsAppGreen = Color(0xFF25D366)

// Dark mode harmonized warm botanical palette
val AgroDarkBackground = Color(0xFF0C110E)
val AgroDarkSurface = Color(0xFF151D17)
val AgroDarkCardWarm = Color(0xFF1B251E)
val AgroDarkElevated = Color(0xFF222F25)
val AgroDarkPrimary = Color(0xFF88A76E)
val AgroDarkOnPrimary = Color(0xFF0E1610)
val AgroDarkBorder = Color(0xFF2E3D31)
val AgroDarkTextPrimary = Color(0xFFEDF2E8)
val AgroDarkTextSecondary = Color(0xFFC7D7C5)

@Immutable
data class AgroExtendedColors(
    val sage: Color = AgroSage,
    val olive: Color = AgroOlive,
    val oliveMid: Color = AgroOliveMid,
    val oliveDark: Color = AgroOliveDark,
    val oliveDeep: Color = AgroOliveDeep,
    val cream: Color = AgroCream,
    val earth: Color = AgroEarth,
    val earthDark: Color = AgroEarthDark,
    val cardWarm: Color = AgroCardWarm,
    val subtleSurface: Color = AgroSubtle,
    val borderSubtle: Color = AgroBorderSubtle,
    val borderDefault: Color = AgroBorderDefault,
    val borderStrong: Color = AgroBorderStrong,
    val textPrimary: Color = AgroTextPrimary,
    val textSecondary: Color = AgroTextSecondary,
    val textMuted: Color = AgroTextMuted,
    val statusGoodBg: Color = StatusGoodBg,
    val statusGoodText: Color = StatusGoodText,
    val statusGoodBorder: Color = StatusGoodBorder,
    val statusWarnBg: Color = StatusWarnBg,
    val statusWarnText: Color = StatusWarnText,
    val statusWarnBorder: Color = StatusWarnBorder,
    val statusDangerBg: Color = StatusDangerBg,
    val statusDangerText: Color = StatusDangerText,
    val statusDangerBorder: Color = StatusDangerBorder,
    val statusInfoBg: Color = StatusInfoBg,
    val statusInfoText: Color = StatusInfoText,
    val statusInfoBorder: Color = StatusInfoBorder,
)
