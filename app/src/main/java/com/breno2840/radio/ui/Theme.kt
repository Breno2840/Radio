package com.breno2840.radio.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val purpleLight = lightColorScheme(primary = Color(0xFF6750A4), secondary = Color(0xFF625B71), tertiary = Color(0xFF7D5260))
private val purpleDark = darkColorScheme(primary = Color(0xFFD0BCFF), secondary = Color(0xFFCCC2DC), tertiary = Color(0xFFEFB8C8))
private val graphiteLight = lightColorScheme(primary = Color(0xFF46515B), secondary = Color(0xFF59636D), tertiary = Color(0xFF52616B), background = Color(0xFFF4F5F6), surface = Color(0xFFF4F5F6))
private val graphiteDark = darkColorScheme(primary = Color(0xFFB9C7D4), secondary = Color(0xFFC1C9D1), tertiary = Color(0xFFAABCC8), background = Color(0xFF111519), surface = Color(0xFF111519))
private val oceanLight = lightColorScheme(primary = Color(0xFF006A7A), secondary = Color(0xFF42616A), tertiary = Color(0xFF456179))
private val oceanDark = darkColorScheme(primary = Color(0xFF75D7E9), secondary = Color(0xFFB3CBD2), tertiary = Color(0xFFB3CBE8))
private val amberLight = lightColorScheme(primary = Color(0xFF805600), secondary = Color(0xFF6D5D3F), tertiary = Color(0xFF805451))
private val amberDark = darkColorScheme(primary = Color(0xFFFFD080), secondary = Color(0xFFE5CDA8), tertiary = Color(0xFFF2B8A8))

@Composable
fun RadioTheme(theme: String = "dynamic", accessibilityMode: Boolean = false, darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = when (theme) {
        "purple" -> if (darkTheme) purpleDark else purpleLight
        "graphite" -> if (darkTheme) graphiteDark else graphiteLight
        "ocean" -> if (darkTheme) oceanDark else oceanLight
        "amber" -> if (darkTheme) amberDark else amberLight
        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (darkTheme) purpleDark else purpleLight
    }
    val accessibleScheme = if (accessibilityMode) {
        if (darkTheme) scheme.copy(
            onSurface = Color(0xFFFFFFFF),
            onSurfaceVariant = Color(0xFFE0E0E0),
            outline = Color(0xFFBDBDBD),
        ) else scheme.copy(
            onSurface = Color(0xFF111111),
            onSurfaceVariant = Color(0xFF292929),
            outline = Color(0xFF555555),
        )
    } else scheme
    val typography = if (accessibilityMode) {
        val base = Typography()
        fun enlarged(style: androidx.compose.ui.text.TextStyle) = style.copy(
            fontSize = style.fontSize * 1.12f,
            lineHeight = style.lineHeight * 1.08f,
        )
        base.copy(
            displayLarge = enlarged(base.displayLarge),
            displayMedium = enlarged(base.displayMedium),
            displaySmall = enlarged(base.displaySmall),
            headlineLarge = enlarged(base.headlineLarge),
            headlineMedium = enlarged(base.headlineMedium),
            headlineSmall = enlarged(base.headlineSmall),
            titleLarge = enlarged(base.titleLarge),
            titleMedium = enlarged(base.titleMedium),
            titleSmall = enlarged(base.titleSmall),
            bodyLarge = enlarged(base.bodyLarge),
            bodyMedium = enlarged(base.bodyMedium),
            bodySmall = enlarged(base.bodySmall),
            labelLarge = enlarged(base.labelLarge),
            labelMedium = enlarged(base.labelMedium),
            labelSmall = enlarged(base.labelSmall),
        )
    } else Typography()
    MaterialTheme(colorScheme = accessibleScheme, typography = typography, content = content)
}
