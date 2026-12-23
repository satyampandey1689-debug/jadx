package com.jadxmobile.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jadxmobile.app.R

object JadxColors {
    val BgDeep = Color(0xFF14171C)
    val BgPanel = Color(0xFF1B1F27)
    val BgElevated = Color(0xFF232834)
    val BgHover = Color(0xFF2B3140)
    val BgEditor = Color(0xFF101318)
    val BgGutter = Color(0xFF161A21)
    val Border = Color(0xFF2F3646)
    val GutterBorder = Color(0xFF202530)

    val TextPrimary = Color(0xFFE2E8F0)
    val TextDim = Color(0xFF94A3B8)
    val TextGutter = Color(0xFF5C677D)

    val AccentCyan = Color(0xFF38BDF8)
    val AccentCyanOn = Color(0xFF082032)
    val AccentBg = Color(0x2438BDF8)

    val Green = Color(0xFF4ADE80)
    val Yellow = Color(0xFFFACC15)
    val Red = Color(0xFFF87171)
    val Orange = Color(0xFFFB923C)
    val Purple = Color(0xFFC084FC)

    val LineHighlight = Color(0x38FACC15)
    val FindHighlight = Color(0x3338BDF8)

    // Syntax palette
    val TokKeyword = Color(0xFFC792EA)
    val TokType = Color(0xFFFFCB6B)
    val TokString = Color(0xFFC3E88D)
    val TokNumber = Color(0xFFF78C6C)
    val TokComment = Color(0xFF676E95)
    val TokAnnotation = Color(0xFF82AAFF)
    val TokTag = Color(0xFFF07178)
    val TokAttr = Color(0xFFFFCB6B)
}

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

private val DarkColorScheme = darkColorScheme(
    primary = JadxColors.AccentCyan,
    onPrimary = JadxColors.AccentCyanOn,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = JadxColors.Purple,
    onSecondary = Color(0xFF1A0B2E),
    background = JadxColors.BgDeep,
    onBackground = JadxColors.TextPrimary,
    surface = JadxColors.BgPanel,
    onSurface = JadxColors.TextPrimary,
    surfaceVariant = JadxColors.BgElevated,
    onSurfaceVariant = JadxColors.TextDim,
    outline = JadxColors.Border,
    error = JadxColors.Red,
    onError = Color(0xFF2B0A0A)
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun JadxMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
