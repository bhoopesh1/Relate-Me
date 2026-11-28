package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = HeritageNavy,
    onPrimary = CrispWhite,
    primaryContainer = HeritageNavyContainer,
    onPrimaryContainer = OnHeritageNavyContainer,
    secondary = SageTeal,
    onSecondary = CrispWhite,
    secondaryContainer = SageTealSoft,
    onSecondaryContainer = OnSageTealSoft,
    tertiary = WarmGold,
    onTertiary = CrispWhite,
    tertiaryContainer = WarmGoldSoft,
    onTertiaryContainer = OnWarmGoldSoft,
    error = RoseCoral,
    onError = CrispWhite,
    errorContainer = RoseCoralSoft,
    background = AlabasterBg,
    onBackground = InkDark,
    surface = CrispWhite,
    onSurface = InkDark,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = InkMuted,
    outline = SlateBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = SteelBlueLight,
    onPrimary = HeritageNavy,
    primaryContainer = MidnightSurfaceElevated,
    onPrimaryContainer = IvoryText,
    secondary = TealBright,
    onSecondary = MidnightSlateBg,
    secondaryContainer = Color(0xFF0E3B39),
    onSecondaryContainer = SageTealSoft,
    tertiary = WarmAmberLight,
    onTertiary = MidnightSlateBg,
    tertiaryContainer = Color(0xFF472C04),
    onTertiaryContainer = WarmGoldSoft,
    error = Color(0xFFFB7185),
    onError = MidnightSlateBg,
    background = MidnightSlateBg,
    onBackground = IvoryText,
    surface = MidnightSurface,
    onSurface = IvoryText,
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = SlateTextMuted,
    outline = MidnightBorder
)

private val RelateYouShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun RelateYouTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    forceRtl: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val layoutDirection = if (forceRtl) LayoutDirection.Rtl else LocalLayoutDirection.current

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RelateYouTypography,
            shapes = RelateYouShapes,
            content = content
        )
    }
}
