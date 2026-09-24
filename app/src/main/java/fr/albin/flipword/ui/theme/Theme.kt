package fr.albin.flipword.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.Pos
import fr.albin.flipword.data.ThemeMode

/*
 * "Vibrant & block-based" (ui-ux-pro-max, language-learning palette): learning indigo + progress
 * green, with a warm amber for "not yet" (never red: not knowing a word is not a failure).
 * Each CEFR level owns a deep, white-text-safe hue so the level block reads as a journey.
 */

private val Light = lightColorScheme(
    primary = Color(0xFF4F46E5), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF), onPrimaryContainer = Color(0xFF312E81),
    secondary = Color(0xFF6D63D9), onSecondary = Color.White,
    secondaryContainer = Color(0xFFECEAFE), onSecondaryContainer = Color(0xFF2E2A6B),
    tertiary = Color(0xFF15803D), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7), onTertiaryContainer = Color(0xFF14532D),
    error = Color(0xFFDC2626), onError = Color.White,
    errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF5F6FF), onBackground = Color(0xFF1E1B4B),
    surface = Color(0xFFF5F6FF), onSurface = Color(0xFF1E1B4B),
    surfaceVariant = Color(0xFFE6E9FB), onSurfaceVariant = Color(0xFF55597F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBFBFF),
    surfaceContainer = Color(0xFFEEF0FF), surfaceContainerHigh = Color(0xFFE8EBFD),
    surfaceContainerHighest = Color(0xFFE1E5FA),
    outline = Color(0xFFA5ACD8), outlineVariant = Color(0xFFD9DDF5),
    inverseSurface = Color(0xFF26235A), inverseOnSurface = Color(0xFFEEF0FF), inversePrimary = Color(0xFFA5B4FC),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA5B4FC), onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF3730A3), onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFC4BFFD), onSecondary = Color(0xFF221E5C),
    secondaryContainer = Color(0xFF34307A), onSecondaryContainer = Color(0xFFECEAFE),
    tertiary = Color(0xFF4ADE80), onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF14532D), onTertiaryContainer = Color(0xFFDCFCE7),
    error = Color(0xFFF87171), onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D), onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF0E0D24), onBackground = Color(0xFFE8EAFF),
    surface = Color(0xFF0E0D24), onSurface = Color(0xFFE8EAFF),
    surfaceVariant = Color(0xFF26254F), onSurfaceVariant = Color(0xFFA9ADD6),
    surfaceContainerLowest = Color(0xFF0A091C), surfaceContainerLow = Color(0xFF131230),
    surfaceContainer = Color(0xFF17163A), surfaceContainerHigh = Color(0xFF1E1D47),
    surfaceContainerHighest = Color(0xFF262552),
    outline = Color(0xFF5B5A94), outlineVariant = Color(0xFF34336A),
    inverseSurface = Color(0xFFE8EAFF), inverseOnSurface = Color(0xFF1E1B4B), inversePrimary = Color(0xFF4F46E5),
)

/** Colours Material has no role for. */
@Immutable
data class FlipColors(
    val know: Color, val onKnow: Color, val knowContainer: Color, val onKnowContainer: Color,
    val notYet: Color, val onNotYet: Color, val notYetContainer: Color, val onNotYetContainer: Color,
    val card: Color,
    val noun: Color, val verb: Color, val adjective: Color, val adverb: Color,
    val streak: Color,
) {
    fun pos(p: Pos) = when (p) {
        Pos.NOUN -> noun
        Pos.VERB -> verb
        Pos.ADJECTIVE -> adjective
        Pos.ADVERB -> adverb
    }
}

private val LightFlip = FlipColors(
    know = Color(0xFF16A34A), onKnow = Color.White, knowContainer = Color(0xFFDCFCE7), onKnowContainer = Color(0xFF14532D),
    notYet = Color(0xFFF59E0B), onNotYet = Color(0xFF3B2300), notYetContainer = Color(0xFFFEF3C7), onNotYetContainer = Color(0xFF78350F),
    card = Color.White,
    noun = Color(0xFF2563EB), verb = Color(0xFFDB2777), adjective = Color(0xFF7C3AED), adverb = Color(0xFF0F766E),
    streak = Color(0xFFEA580C),
)

private val DarkFlip = FlipColors(
    know = Color(0xFF22C55E), onKnow = Color(0xFF052E16), knowContainer = Color(0xFF123D25), onKnowContainer = Color(0xFFBBF7D0),
    notYet = Color(0xFFFBBF24), onNotYet = Color(0xFF3B2300), notYetContainer = Color(0xFF3F2A06), onNotYetContainer = Color(0xFFFDE68A),
    card = Color(0xFF1C1B45),
    noun = Color(0xFF93C5FD), verb = Color(0xFFF9A8D4), adjective = Color(0xFFC4B5FD), adverb = Color(0xFF5EEAD4),
    streak = Color(0xFFFB923C),
)

/** Deep level hues; white text passes 4.5:1 on every one. */
fun levelColor(level: Level): Color = when (level) {
    Level.A1 -> Color(0xFF0369A1)
    Level.A2 -> Color(0xFF0F766E)
    Level.B1 -> Color(0xFF4338CA)
    Level.B2 -> Color(0xFF6D28D9)
    Level.C1 -> Color(0xFFBE185D)
    Level.C2 -> Color(0xFFC2410C)
}

val LocalFlipColors = staticCompositionLocalOf { LightFlip }

object Flip {
    val colors: FlipColors @Composable get() = LocalFlipColors.current
}

val FlipShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun FlipwordTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val scheme: ColorScheme = if (dark) Dark else Light
    CompositionLocalProvider(LocalFlipColors provides if (dark) DarkFlip else LightFlip) {
        MaterialTheme(colorScheme = scheme, typography = FlipTypography, shapes = FlipShapes) {
            Surface(color = scheme.background, contentColor = scheme.onBackground, content = content)
        }
    }
}
