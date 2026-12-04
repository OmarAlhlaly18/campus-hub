package com.campushub.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.campushub.CampusHubApp

private val LightColorScheme = lightColorScheme(
    primary = Navy700,
    onPrimary = Color.White,
    primaryContainer = Blue50,
    onPrimaryContainer = Navy900,
    secondary = Blue500,
    onSecondary = Color.White,
    secondaryContainer = Teal50,
    onSecondaryContainer = Teal500,
    tertiary = Teal500,
    onTertiary = Color.White,
    background = Gray50,
    onBackground = Gray900,
    surface = Color.White,
    onSurface = Gray900,
    surfaceVariant = Gray100,
    onSurfaceVariant = Gray600,
    error = ErrorRed,
    onError = Color.White,
    outline = Gray300
)

private val DarkColorScheme = darkColorScheme(
    primary = Blue300,
    onPrimary = Navy900,
    primaryContainer = Navy600,
    onPrimaryContainer = Color.White,
    secondary = Teal300,
    onSecondary = Navy900,
    secondaryContainer = Navy700,
    onSecondaryContainer = Teal300,
    tertiary = Teal400,
    onTertiary = Navy900,
    background = Navy900,
    onBackground = Color.White,
    surface = Navy800,
    onSurface = Color.White,
    surfaceVariant = Navy700,
    onSurfaceVariant = Blue200,
    error = Color(0xFFEF5350),
    onError = Navy900,
    outline = Navy600
)

@Composable
fun CampusHubTheme(
    content: @Composable () -> Unit
) {
    val themePref by CampusHubApp.instance.preferencesManager.themePreference
        .collectAsState(initial = "system")

    val darkTheme = when (themePref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = CampusHubTypography,
        shapes = CampusHubShapes,
        content = content
    )
}
