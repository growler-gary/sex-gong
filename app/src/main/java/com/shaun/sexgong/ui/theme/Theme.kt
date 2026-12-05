package com.shaun.sexgong.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GongGold = Color(0xFFD4A017)
val GongGoldLight = Color(0xFFF5D76E)
val GongRose = Color(0xFFC45C6A)
val GongDeep = Color(0xFF1A0F0A)
val GongSurface = Color(0xFF2A1B14)
val GongOnDeep = Color(0xFFFFF6E8)

private val scheme = darkColorScheme(
    primary = GongGold,
    onPrimary = GongDeep,
    secondary = GongRose,
    onSecondary = GongOnDeep,
    background = GongDeep,
    onBackground = GongOnDeep,
    surface = GongSurface,
    onSurface = GongOnDeep,
    surfaceVariant = Color(0xFF3A281C),
    onSurfaceVariant = Color(0xFFE8D5C0),
    outline = Color(0xFF8A6A40),
)

@Composable
fun SexGongTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        content = content,
    )
}
