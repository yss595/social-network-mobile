package com.socialnetwork.nativeapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
  primary = Color(0xFF2563EB),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFFDBEAFE),
  onPrimaryContainer = Color(0xFF0B1F52),
  secondary = Color(0xFF10B981),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFD1FAE5),
  onSecondaryContainer = Color(0xFF064E3B),
  background = Color(0xFFF8FAFC),
  onBackground = Color(0xFF0F172A),
  surface = Color(0xFFFFFFFF),
  onSurface = Color(0xFF0F172A),
  surfaceVariant = Color(0xFFF1F5F9),
  onSurfaceVariant = Color(0xFF334155),
  outline = Color(0xFFE2E8F0),
  error = Color(0xFFDC2626),
  onError = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
  primary = Color(0xFF60A5FA),
  onPrimary = Color(0xFF0B1220),
  primaryContainer = Color(0xFF1D4ED8),
  onPrimaryContainer = Color(0xFFEAF2FF),
  secondary = Color(0xFF34D399),
  onSecondary = Color(0xFF042F2E),
  secondaryContainer = Color(0xFF065F46),
  onSecondaryContainer = Color(0xFFD1FAE5),
  background = Color(0xFF0B1020),
  onBackground = Color(0xFFE2E8F0),
  surface = Color(0xFF0F172A),
  onSurface = Color(0xFFE2E8F0),
  surfaceVariant = Color(0xFF111C33),
  onSurfaceVariant = Color(0xFFCBD5E1),
  outline = Color(0xFF22304C),
  error = Color(0xFFEF4444),
  onError = Color(0xFF0B1020)
)

private val AppTypography = Typography(
  headlineSmall = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 22.sp,
    lineHeight = 28.sp
  ),
  titleLarge = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp
  ),
  titleMedium = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp
  ),
  titleSmall = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp
  ),
  bodyLarge = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp
  ),
  bodyMedium = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp
  ),
  bodySmall = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
  )
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
  val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
  MaterialTheme(
    colorScheme = colors,
    typography = AppTypography,
    content = content
  )
}
