package com.voxelnova.heicconverter.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Brand = Color(0xFF2F6BFF)
private val BrandDark = Color(0xFFAFC6FF)
private val Accent = Color(0xFFFF8A3D)

// Brand colors from the app icon: blue (HEIC) and green (JPG).
private val Light = lightColorScheme(
    primary = Brand,
    onPrimary = Color.White,
    secondary = Accent,
    secondaryContainer = Color(0xFFDCE6FF),
    onSecondaryContainer = Color(0xFF0B2A6B),
    tertiary = Color(0xFF1FAA4B),
    background = Color(0xFFF6F8FE),
    surface = Color(0xFFF6F8FE),
    surfaceContainerLow = Color(0xFFEFF3FC),
    surfaceContainer = Color(0xFFEAEFFA),
    surfaceContainerHigh = Color(0xFFE4EAF7),
    surfaceContainerHighest = Color(0xFFDEE5F4),
    surfaceVariant = Color(0xFFDEE5F4),
)
private val Dark = darkColorScheme(
    primary = BrandDark,
    onPrimary = Color(0xFF002A78),
    secondary = Color(0xFFFFB68C),
    secondaryContainer = Color(0xFF233A6E),
    onSecondaryContainer = Color(0xFFDCE6FF),
    tertiary = Color(0xFF6FDC8C),
    background = Color(0xFF0E131D),
    surface = Color(0xFF0E131D),
    surfaceContainerLow = Color(0xFF151B27),
    surfaceContainer = Color(0xFF19202D),
    surfaceContainerHigh = Color(0xFF212938),
    surfaceContainerHighest = Color(0xFF2B3444),
    surfaceVariant = Color(0xFF2B3444),
)

@Composable
fun HeicTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
