package fr.albin.flipword.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import fr.albin.flipword.R

// Cinzel: letterforms from carved inscriptions — titles, temple names, the revealed word.
// Alegreya Sans: a humanist "expedition journal" sans — clues, examples, everything you read.
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun cinzel(w: Int) = Font(R.font.cinzel, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Cinzel = FontFamily(cinzel(500), cinzel(600), cinzel(700), cinzel(800), cinzel(900))
val Journal = FontFamily(
    Font(R.font.alegreya_sans_regular, FontWeight.Normal),
    Font(R.font.alegreya_sans_medium, FontWeight.Medium),
    Font(R.font.alegreya_sans_bold, FontWeight.Bold),
)

private fun carved(size: Int, line: Int, w: Int = 700, track: Double = 0.02) =
    TextStyle(fontFamily = Cinzel, fontWeight = FontWeight(w), fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.em)

private fun journal(size: Int, line: Int, w: FontWeight = FontWeight.Normal, track: Double = 0.0) =
    TextStyle(fontFamily = Journal, fontWeight = w, fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.em)

val FlipTypography = Typography(
    displayLarge = carved(68, 74, 800, 0.0),
    displayMedium = carved(46, 54, 800, 0.01),
    displaySmall = carved(38, 46, 700, 0.01),
    headlineLarge = carved(30, 38, 700),
    headlineMedium = carved(26, 34, 700),
    headlineSmall = journal(24, 31, FontWeight.Medium),     // clues: read, not carved
    titleLarge = carved(20, 26, 700, 0.03),
    titleMedium = carved(16, 22, 700, 0.04),
    titleSmall = carved(14, 18, 700, 0.05),
    bodyLarge = journal(18, 26),
    bodyMedium = journal(16, 22),
    bodySmall = journal(14, 19),
    labelLarge = journal(16, 20, FontWeight.Bold, 0.02),
    labelMedium = journal(14, 18, FontWeight.Bold, 0.03),
    labelSmall = journal(12, 15, FontWeight.Bold, 0.1),
)
