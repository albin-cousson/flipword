package fr.albin.flipword.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.Pos
import fr.albin.flipword.data.ThemeMode

/*
 * "Night temple": a Maya expedition after dark. Jungle-night green ground, carved jade stone for
 * cards and panels, treasure gold for what matters, torch orange for fire and "not yet",
 * a jade glow for "found". Dark only, by the user's choice.
 */

private val Night = darkColorScheme(
    primary = Color(0xFFE5B84B), onPrimary = Color(0xFF2B1C02),              // treasure gold
    primaryContainer = Color(0xFF4A3812), onPrimaryContainer = Color(0xFFF8E3A8),
    secondary = Color(0xFF7FD1B0), onSecondary = Color(0xFF06291C),           // jade
    secondaryContainer = Color(0xFF1C4A39), onSecondaryContainer = Color(0xFFCDF3E2),
    tertiary = Color(0xFFFF9A4D), onTertiary = Color(0xFF3A1600),             // torch
    tertiaryContainer = Color(0xFF5A2A0C), onTertiaryContainer = Color(0xFFFFDCC2),
    error = Color(0xFFFF7A6B), onError = Color(0xFF400A04),
    errorContainer = Color(0xFF6B1E15), onErrorContainer = Color(0xFFFFDAD4),
    background = Color(0xFF09150F), onBackground = Color(0xFFF1E7CC),         // jungle night / bone
    surface = Color(0xFF09150F), onSurface = Color(0xFFF1E7CC),
    surfaceVariant = Color(0xFF1E3229), onSurfaceVariant = Color(0xFFB4B8A0),
    surfaceContainerLowest = Color(0xFF050D09), surfaceContainerLow = Color(0xFF0E1D16),
    surfaceContainer = Color(0xFF13251C), surfaceContainerHigh = Color(0xFF1A2E24),
    surfaceContainerHighest = Color(0xFF22382D),
    outline = Color(0xFF6E7A62), outlineVariant = Color(0xFF2E4336),
    inverseSurface = Color(0xFFF1E7CC), inverseOnSurface = Color(0xFF13251C), inversePrimary = Color(0xFF7A5A12),
    scrim = Color.Black,
)

/** Colours Material has no role for. */
@Immutable
data class FlipColors(
    val know: Color, val onKnow: Color, val knowContainer: Color, val onKnowContainer: Color,
    val notYet: Color, val onNotYet: Color, val notYetContainer: Color, val onNotYetContainer: Color,
    /** Carved jade tablet (cards, panels) and its lighter/darker carving edges. */
    val card: Color, val stone: Color, val stoneLight: Color, val stoneDark: Color,
    val gold: Color, val goldDeep: Color, val moss: Color, val firefly: Color,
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

private val NightFlip = FlipColors(
    know = Color(0xFF3ED598), onKnow = Color(0xFF032416), knowContainer = Color(0xFF123D2C), onKnowContainer = Color(0xFFBFF5DC),
    notYet = Color(0xFFFF9A4D), onNotYet = Color(0xFF3A1600), notYetContainer = Color(0xFF4A2410), onNotYetContainer = Color(0xFFFFD9BC),
    card = Color(0xFF16302A), stone = Color(0xFF1B342C), stoneLight = Color(0xFF2C4B40), stoneDark = Color(0xFF0C1C17),
    gold = Color(0xFFE5B84B), goldDeep = Color(0xFF9C7420), moss = Color(0xFF12281D), firefly = Color(0xFFF6E27A),
    noun = Color(0xFF7FD1C1), verb = Color(0xFFFF9E6B), adjective = Color(0xFFE9C85E), adverb = Color(0xFFC7AEF2),
    streak = Color(0xFFFF9A4D),
)

/** Each CEFR level is a stop on the expedition, with its own stone. Bone text passes 4.5:1 on all. */
fun levelColor(level: Level): Color = when (level) {
    Level.A1 -> Color(0xFF2F6B3F) // jungle edge — leaf green
    Level.A2 -> Color(0xFF1C6770) // river camp — river teal
    Level.B1 -> Color(0xFF6E5418) // stone path — ochre stone
    Level.B2 -> Color(0xFF86361C) // jaguar temple — jaguar rust
    Level.C1 -> Color(0xFF8A5A0E) // temple of the sun — sun bronze
    Level.C2 -> Color(0xFF5A2B66) // lost city — obsidian plum
}

val LocalFlipColors = staticCompositionLocalOf { NightFlip }

object Flip {
    val colors: FlipColors @Composable get() = LocalFlipColors.current
}

/** Chiselled corners for carved stone; pills stay round. */
val FlipShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(8.dp),
    medium = CutCornerShape(12.dp),
    large = CutCornerShape(16.dp),
    extraLarge = CutCornerShape(22.dp),
)

val PillShape = RoundedCornerShape(50)

@Composable
@Suppress("UNUSED_PARAMETER")
fun FlipwordTheme(mode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFlipColors provides NightFlip) {
        MaterialTheme(colorScheme = Night, typography = FlipTypography, shapes = FlipShapes) {
            Surface(color = Night.background, contentColor = Night.onBackground, content = content)
        }
    }
}
