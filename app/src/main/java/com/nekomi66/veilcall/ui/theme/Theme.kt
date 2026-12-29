package com.nekomi66.veilcall.ui.theme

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = VeilIndigoDark,
    onPrimary = VeilOnIndigoDark,
    primaryContainer = VeilIndigoContainerDark,
    onPrimaryContainer = VeilOnIndigoContainerDark,
    secondary = VeilTealDark,
    onSecondary = VeilOnTealDark,
    secondaryContainer = VeilTealContainerDark,
    onSecondaryContainer = VeilOnTealContainerDark,
    tertiary = VeilCoralAmberDark,
    onTertiary = VeilOnCoralAmberDark,
    tertiaryContainer = VeilCoralAmberContainerDark,
    onTertiaryContainer = VeilOnCoralAmberContainerDark,
    error = VeilErrorDark,
    onError = VeilOnErrorDark,
    errorContainer = VeilErrorContainerDark,
    onErrorContainer = VeilOnErrorContainerDark,
    background = VeilBackgroundDark,
    onBackground = VeilOnBackgroundDark,
    surface = VeilSurfaceDark,
    onSurface = VeilOnSurfaceDark,
    surfaceVariant = VeilSurfaceVariantDark,
    onSurfaceVariant = VeilOnSurfaceVariantDark,
    outline = VeilOutlineDark,
    outlineVariant = VeilOutlineVariantDark,
    scrim = VeilScrim,
    inverseSurface = VeilInverseSurfaceDark,
    inverseOnSurface = VeilInverseOnSurfaceDark,
    inversePrimary = VeilIndigoLight,
    surfaceDim = VeilSurfaceDimDark,
    surfaceBright = VeilSurfaceBrightDark,
    surfaceContainerLowest = VeilSurfaceContainerLowestDark,
    surfaceContainerLow = VeilSurfaceContainerLowDark,
    surfaceContainer = VeilSurfaceContainerDark,
    surfaceContainerHigh = VeilSurfaceContainerHighDark,
    surfaceContainerHighest = VeilSurfaceContainerHighestDark
)

private val LightColorScheme = lightColorScheme(
    primary = VeilIndigoLight,
    onPrimary = VeilOnIndigoLight,
    primaryContainer = VeilIndigoContainerLight,
    onPrimaryContainer = VeilOnIndigoContainerLight,
    secondary = VeilTealLight,
    onSecondary = VeilOnTealLight,
    secondaryContainer = VeilTealContainerLight,
    onSecondaryContainer = VeilOnTealContainerLight,
    tertiary = VeilCoralAmberLight,
    onTertiary = VeilOnCoralAmberLight,
    tertiaryContainer = VeilCoralAmberContainerLight,
    onTertiaryContainer = VeilOnCoralAmberContainerLight,
    error = VeilErrorLight,
    onError = VeilOnErrorLight,
    errorContainer = VeilErrorContainerLight,
    onErrorContainer = VeilOnErrorContainerLight,
    background = VeilBackgroundLight,
    onBackground = VeilOnBackgroundLight,
    surface = VeilSurfaceLight,
    onSurface = VeilOnSurfaceLight,
    surfaceVariant = VeilSurfaceVariantLight,
    onSurfaceVariant = VeilOnSurfaceVariantLight,
    outline = VeilOutlineLight,
    outlineVariant = VeilOutlineVariantLight,
    scrim = VeilScrim,
    inverseSurface = VeilInverseSurfaceLight,
    inverseOnSurface = VeilInverseOnSurfaceLight,
    inversePrimary = VeilIndigoDark,
    surfaceDim = VeilSurfaceDimLight,
    surfaceBright = VeilSurfaceBrightLight,
    surfaceContainerLowest = VeilSurfaceContainerLowestLight,
    surfaceContainerLow = VeilSurfaceContainerLowLight,
    surfaceContainer = VeilSurfaceContainerLight,
    surfaceContainerHigh = VeilSurfaceContainerHighLight,
    surfaceContainerHighest = VeilSurfaceContainerHighestLight
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun VeilCallTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    FakecallTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        content = content
    )
}

@Composable
fun FakecallTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ExpressiveShapes,
        content = content
    )
}
