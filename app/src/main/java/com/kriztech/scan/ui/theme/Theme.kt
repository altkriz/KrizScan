package com.kriztech.scan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kriztech.scan.R

// Signature KrizScan Emerald Teal Palette (Clean Light Mode + Matched Dark Mode)
val KrizTeal = Color(0xFF00A896)
val KrizTealDark = Color(0xFF008778)
val KrizTealBright = Color(0xFF14C8B4)
val KrizMintContainer = Color(0xFFE3F7F4)
val KrizMintSoft = Color(0xFFF0F9F8)
val KrizTileBg = Color(0xFFF1F6F6)
val KrizBorderLight = Color(0xFFE1ECEC)
val KrizInk = Color(0xFF111827)
val KrizSlate = Color(0xFF64748B)
val KrizCanvasLight = Color(0xFFEDF2F3)

val KrizDarkBg = Color(0xFF0E1416)
val KrizDarkSurface = Color(0xFF151E21)
val KrizDarkSurfaceVariant = Color(0xFF1E2A2E)
val KrizDarkContainer = Color(0xFF0F3B36)
val KrizDarkBorder = Color(0xFF28383D)

val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val KrizScanTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val LightColors = lightColorScheme(
    primary = KrizTeal,
    onPrimary = Color.White,
    primaryContainer = KrizMintContainer,
    onPrimaryContainer = Color(0xFF004D45),
    secondary = KrizTealDark,
    onSecondary = Color.White,
    secondaryContainer = KrizMintSoft,
    onSecondaryContainer = Color(0xFF005B52),
    tertiary = Color(0xFF0EA5E9),
    onTertiary = Color.White,
    background = Color(0xFFFAFCFC),
    onBackground = KrizInk,
    surface = Color.White,
    onSurface = KrizInk,
    surfaceVariant = KrizTileBg,
    onSurfaceVariant = KrizSlate,
    outline = KrizBorderLight,
    outlineVariant = Color(0xFFEAF0F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val DarkColors = darkColorScheme(
    primary = KrizTealBright,
    onPrimary = Color(0xFF00332D),
    primaryContainer = KrizDarkContainer,
    onPrimaryContainer = Color(0xFFA7F3EB),
    secondary = KrizTeal,
    onSecondary = Color(0xFF002D28),
    secondaryContainer = Color(0xFF172C2A),
    onSecondaryContainer = Color(0xFFB7F0E9),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF003549),
    background = KrizDarkBg,
    onBackground = Color(0xFFE6EFEF),
    surface = KrizDarkSurface,
    onSurface = Color(0xFFE6EFEF),
    surfaceVariant = KrizDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A7AB),
    outline = KrizDarkBorder,
    outlineVariant = Color(0xFF213034),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

@Composable
fun KrizScanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = KrizScanTypography,
        content = content
    )
}
