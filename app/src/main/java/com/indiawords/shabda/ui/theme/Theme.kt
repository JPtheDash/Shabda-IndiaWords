package com.indiawords.shabda.ui.theme

import com.indiawords.shabda.R
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ShAbDaColorScheme = darkColorScheme(
    primary = Color(0xFF5C6BC0),
    onPrimary = Color(0xFFF7F8FD),
    secondary = Color(0xFFFFD54F),
    onSecondary = Color(0xFF221B00),
    background = Color(0xFF0F1115),
    onBackground = Color(0xFFF5F7FB),
    surface = Color(0xFF171B25),
    onSurface = Color(0xFFF5F7FB),
    surfaceVariant = Color(0xFF1D2230),
    onSurfaceVariant = Color(0xFFAEB7C8),
    outline = Color(0xFF30384B),
)

private val ShAbDaLightColorScheme = lightColorScheme(
    primary = Color(0xFFB56A00),
    onPrimary = Color(0xFFFFF8F0),
    secondary = Color(0xFF0A7E74),
    onSecondary = Color(0xFFF2FFFC),
    background = Color(0xFFFFF6E8),
    onBackground = Color(0xFF2F1600),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF2F1600),
    surfaceVariant = Color(0xFFF6E9D0),
    onSurfaceVariant = Color(0xFF714B23),
    outline = Color(0xFFD6B98D),
)

@Immutable
data class ShAbDaSpacing(
    val borderThin: Dp = 1.dp,
    val screenHorizontal: Dp = 24.dp,
    val screenVertical: Dp = 24.dp,
    val cardPadding: Dp = 24.dp,
    val buttonHeight: Dp = 56.dp,
    val tileSize: Dp = 52.dp,
    val tileGap: Dp = 8.dp,
    val space12: Dp = 12.dp,
    val space20: Dp = 20.dp,
    val space14: Dp = 14.dp,
    val space24: Dp = 24.dp,
    val space32: Dp = 32.dp,
)

@Immutable
data class ShAbDaShapes(
    val button: androidx.compose.foundation.shape.RoundedCornerShape =
        androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    val card: androidx.compose.foundation.shape.RoundedCornerShape =
        androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    val tile: androidx.compose.foundation.shape.RoundedCornerShape =
        androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
)

@Immutable
data class ShAbDaElevation(
    val raised: Dp = 6.dp,
    val modal: Dp = 20.dp,
    val tile: Dp = 4.dp,
    val tileSelected: Dp = 10.dp,
)

@Immutable
data class ShAbDaMotion(
    val screenEnterDurationMillis: Int = 520,
    val tileSelectionDurationMillis: Int = 140,
    val tileCompletionDurationMillis: Int = 240,
    val tileFallDurationMillis: Int = 260,
)

@Immutable
data class ShAbDaExtraColors(
    val backgroundAccent: Color = Color(0xFF11141A),
    val cardBorder: Color = Color(0xFF33405A),
    val cardBorderSoft: Color = Color(0x802B3447),
    val primaryButton: Color = Color(0xFFD4B06A),
    val onPrimaryButton: Color = Color(0xFF16120A),
    val tileIdleTop: Color = Color(0xFF273147),
    val tileIdleBottom: Color = Color(0xFF1A2030),
    val tileSelectedTop: Color = Color(0xFFF6D99A),
    val tileSelectedBottom: Color = Color(0xFFD4B06A),
    val tileSelectedText: Color = Color(0xFF16120A),
    val tileCleared: Color = Color(0xFF0E1218),
    val tileClearedBorder: Color = Color(0x1AFFFFFF),
    val tileGlow: Color = Color(0x66F6D99A),
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_bold, FontWeight.Bold),
        ),
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_bold, FontWeight.Bold),
        ),
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_semibold, FontWeight.SemiBold),
        ),
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_semibold, FontWeight.SemiBold),
        ),
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_semibold, FontWeight.SemiBold),
        ),
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_regular, FontWeight.Normal),
        ),
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_regular, FontWeight.Normal),
        ),
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_medium, FontWeight.Medium),
        ),
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily(
            Font(R.font.poppins_semibold, FontWeight.SemiBold),
        ),
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
    ),
)

private val LocalSpacing = staticCompositionLocalOf { ShAbDaSpacing() }
private val LocalShapes = staticCompositionLocalOf { ShAbDaShapes() }
private val LocalElevations = staticCompositionLocalOf { ShAbDaElevation() }
private val LocalMotion = staticCompositionLocalOf { ShAbDaMotion() }
private val LocalExtraColors = staticCompositionLocalOf { ShAbDaExtraColors() }

object IndiaWordsTheme {
    val spacing: ShAbDaSpacing
        @Composable get() = LocalSpacing.current

    val shapes: ShAbDaShapes
        @Composable get() = LocalShapes.current

    val elevations: ShAbDaElevation
        @Composable get() = LocalElevations.current

    val motion: ShAbDaMotion
        @Composable get() = LocalMotion.current

    val extraColors: ShAbDaExtraColors
        @Composable get() = LocalExtraColors.current
}

enum class ThemeMode {
    LIGHT,
    DARK,
}

@Composable
fun IndiaWordsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme = if (darkTheme) ShAbDaColorScheme else ShAbDaLightColorScheme

    androidx.compose.runtime.CompositionLocalProvider(
        LocalSpacing provides ShAbDaSpacing(),
        LocalShapes provides ShAbDaShapes(),
        LocalElevations provides ShAbDaElevation(),
        LocalMotion provides ShAbDaMotion(),
        LocalExtraColors provides ShAbDaExtraColors(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
