package com.agrovision.agro.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = AgroOlive,
    onPrimary = AgroCream,
    primaryContainer = AgroSage,
    onPrimaryContainer = AgroTextPrimary,
    secondary = AgroOliveMid,
    onSecondary = AgroTextPrimary,
    secondaryContainer = AgroCreamSubtle,
    onSecondaryContainer = AgroOliveDeep,
    tertiary = AgroEarth,
    onTertiary = AgroCream,
    tertiaryContainer = AgroEarthSubtle,
    onTertiaryContainer = AgroEarthDark,
    background = AgroCream,
    onBackground = AgroTextPrimary,
    surface = AgroSurface,
    onSurface = AgroTextPrimary,
    surfaceVariant = AgroCardWarm,
    onSurfaceVariant = AgroTextSecondary,
    outline = AgroBorderDefault,
    outlineVariant = AgroBorderSubtle,
    error = StatusDangerText,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDangerText,
)

private val DarkColorScheme = darkColorScheme(
    primary = AgroDarkPrimary,
    onPrimary = AgroDarkOnPrimary,
    primaryContainer = AgroDarkElevated,
    onPrimaryContainer = AgroDarkTextPrimary,
    secondary = AgroSage,
    onSecondary = AgroDarkOnPrimary,
    secondaryContainer = AgroDarkElevated,
    onSecondaryContainer = AgroDarkTextPrimary,
    tertiary = AgroEarth,
    onTertiary = AgroDarkOnPrimary,
    tertiaryContainer = Color(0xFF3A2D20),
    onTertiaryContainer = AgroEarthLight,
    background = AgroDarkBackground,
    onBackground = AgroDarkTextPrimary,
    surface = AgroDarkSurface,
    onSurface = AgroDarkTextPrimary,
    surfaceVariant = AgroDarkCardWarm,
    onSurfaceVariant = AgroDarkTextSecondary,
    outline = AgroDarkBorder,
    outlineVariant = Color(0xFF253328),
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF44130D),
    errorContainer = Color(0xFF42211D),
    onErrorContainer = Color(0xFFFCDAD4),
)

private val AgroShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

val LocalAgroColors = staticCompositionLocalOf { AgroExtendedColors() }

object AgroThemeTokens {
    val colors: AgroExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAgroColors.current
}

@Composable
fun AgroTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        AgroExtendedColors(
            cardWarm = AgroDarkCardWarm,
            subtleSurface = Color(0xFF29301F),
            borderSubtle = Color(0xFF2E3524),
            borderDefault = AgroDarkBorder,
            borderStrong = Color(0xFF4B563B),
            textPrimary = AgroDarkTextPrimary,
            textSecondary = AgroDarkTextSecondary,
            textMuted = Color(0xFFA8B096),
            statusGoodBg = Color(0xFF252E1C),
            statusGoodText = AgroCream,
            statusGoodBorder = Color(0xFF4B5B37),
            statusWarnBg = Color(0xFF33291E),
            statusWarnText = AgroEarthLight,
            statusWarnBorder = Color(0xFF6B5237),
            statusDangerBg = Color(0xFF38201D),
            statusDangerText = Color(0xFFF4B6AC),
            statusDangerBorder = Color(0xFF7D3E35),
            statusInfoBg = Color(0xFF232C1E),
            statusInfoText = AgroCream,
            statusInfoBorder = Color(0xFF48573E),
        )
    } else {
        AgroExtendedColors()
    }

    CompositionLocalProvider(LocalAgroColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AgroTypography,
            shapes = AgroShapes,
            content = content,
        )
    }
}
