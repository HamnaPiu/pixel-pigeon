package app.pixelpigeon.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pixelpigeon.R

/** Paper, ink and airmail colours. Red carries "send", ink carries "receive", green means verified. */
private val Light = lightColorScheme(
    primary = Color(0xFFBC3A22), onPrimary = Color(0xFFFFFBF4),
    primaryContainer = Color(0xFFF6DDD3), onPrimaryContainer = Color(0xFF5C1A0C),
    secondary = Color(0xFF2C5698), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE5F5), onSecondaryContainer = Color(0xFF102A52),
    tertiary = Color(0xFF226B45), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F1E7), onBackground = Color(0xFF1C2440),
    surface = Color(0xFFF6F1E7), onSurface = Color(0xFF1C2440),
    surfaceVariant = Color(0xFFEDE5D3), onSurfaceVariant = Color(0xFF53596E),
    surfaceContainerLowest = Color(0xFFFFFCF5), surfaceContainerHighest = Color(0xFFEDE5D3),
    outline = Color(0xFF8A8577), outlineVariant = Color(0xFFDDD3BD),
    error = Color(0xFFA3261B), onError = Color(0xFFFFFFFF),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF8A6B), onPrimary = Color(0xFF3D0F05),
    primaryContainer = Color(0xFF5E2517), onPrimaryContainer = Color(0xFFFFDBD1),
    secondary = Color(0xFF9DB9F5), onSecondary = Color(0xFF0E2350),
    secondaryContainer = Color(0xFF263A66), onSecondaryContainer = Color(0xFFDCE5F5),
    tertiary = Color(0xFF79D3A2), onTertiary = Color(0xFF07331D),
    background = Color(0xFF12172A), onBackground = Color(0xFFF1ECDF),
    surface = Color(0xFF12172A), onSurface = Color(0xFFF1ECDF),
    surfaceVariant = Color(0xFF232A45), onSurfaceVariant = Color(0xFFBDC0D0),
    surfaceContainerLowest = Color(0xFF1B2138), surfaceContainerHighest = Color(0xFF2A3150),
    outline = Color(0xFF8C91A8), outlineVariant = Color(0xFF343B5B),
    error = Color(0xFFFFB4A8), onError = Color(0xFF5F120B),
)

@OptIn(ExperimentalTextApi::class)
private fun bricolage(weight: Int, width: Float) = Font(
    R.font.bricolage,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.width(width),
        FontVariation.Setting("opsz", 48f),
    ),
)

internal val Display = FontFamily(bricolage(600, 92f), bricolage(800, 85f))

/** Urdu needs the system Nastaliq font and taller lines; Latin headings use the display face. */
private fun typography(urdu: Boolean): Typography {
    val head = if (urdu) FontFamily.Default else Display
    val line = if (urdu) 1.35f else 1f
    fun style(family: FontFamily, weight: Int, size: Int, height: Int, tracking: Float = 0f) = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = (height * line).sp,
        letterSpacing = if (urdu) 0.sp else tracking.sp,
    )
    return Typography(
        displayMedium = style(head, 800, 46, 48, -0.8f),
        headlineMedium = style(head, 800, 30, 34, -0.4f),
        headlineSmall = style(head, 600, 24, 29, -0.2f),
        titleLarge = style(head, 600, 21, 27),
        titleMedium = style(FontFamily.Default, 600, 16, 22),
        bodyLarge = style(FontFamily.Default, 400, 16, 24),
        bodyMedium = style(FontFamily.Default, 400, 14, 21),
        labelLarge = style(FontFamily.Default, 600, 15, 20),
        labelMedium = style(FontFamily.Default, 500, 13, 18),
    )
}

@Composable
fun PigeonTheme(content: @Composable () -> Unit) {
    val colors: ColorScheme = if (isSystemInDarkTheme()) Dark else Light
    val urdu = LocalConfiguration.current.locales[0].language == "ur"
    MaterialTheme(
        colorScheme = colors,
        typography = typography(urdu),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(14.dp),
        ),
        content = content,
    )
}
