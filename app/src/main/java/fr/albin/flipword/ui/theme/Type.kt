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

// Nunito (rounded, friendly display) + DM Sans (clean body), both variable fonts in res/font.
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun dmSans(w: Int) = Font(R.font.dm_sans, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Nunito = FontFamily(nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))
val DmSans = FontFamily(dmSans(400), dmSans(500), dmSans(600), dmSans(700))

private fun display(size: Int, line: Int, w: Int = 900, track: Double = -0.02) =
    TextStyle(fontFamily = Nunito, fontWeight = FontWeight(w), fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.em)

private fun body(size: Int, line: Int, w: Int = 400, track: Double = 0.0) =
    TextStyle(fontFamily = DmSans, fontWeight = FontWeight(w), fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.em)

val FlipTypography = Typography(
    displayLarge = display(72, 76),
    displayMedium = display(52, 58),
    displaySmall = display(42, 48),
    headlineLarge = display(32, 38, 800),
    headlineMedium = display(28, 34, 800),
    headlineSmall = display(24, 31, 700, -0.01),
    titleLarge = display(22, 28, 800, -0.01),
    titleMedium = display(18, 24, 800, 0.0),
    titleSmall = display(15, 20, 800, 0.0),
    bodyLarge = body(17, 26),
    bodyMedium = body(15, 22),
    bodySmall = body(13, 18),
    labelLarge = body(15, 20, 600, 0.01),
    labelMedium = body(13, 16, 600, 0.02),
    labelSmall = body(11, 14, 700, 0.06),
)
