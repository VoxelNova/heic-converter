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

private val Light = lightColorScheme(
    primary = Brand,
    secondary = Accent,
    tertiary = Color(0xFF00A88A),
)
private val Dark = darkColorScheme(
    primary = BrandDark,
    secondary = Color(0xFFFFB68C),
    tertiary = Color(0xFF5FDBBE),
)

@Composable
fun HeicTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
