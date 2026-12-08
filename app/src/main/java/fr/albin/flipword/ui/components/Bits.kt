package fr.albin.flipword.ui.components

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.Pos
import fr.albin.flipword.data.Scheduler
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.theme.levelColor

/** Part of speech, colour-coded: a dot and the label on a soft tint of the same hue. */
@Composable
fun PosChip(pos: Pos, modifier: Modifier = Modifier) {
    val c = Flip.colors.pos(pos)
    Row(
        modifier
            .clip(CircleShape)
            .background(c.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(pos.label, style = MaterialTheme.typography.labelMedium, color = c)
    }
}

/** The French translation: small, quiet, marked "FR" so it reads as a help, not the answer. */
@Composable
fun FrenchLine(french: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            "FR",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            french,
            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Small solid block with the CEFR code. */
@Composable
fun LevelTag(level: Level, modifier: Modifier = Modifier, big: Boolean = false) {
    Box(
        modifier
            .clip(androidx.compose.foundation.shape.CutCornerShape(if (big) 6.dp else 4.dp))
            .background(levelColor(level))
            .padding(horizontal = if (big) 10.dp else 7.dp, vertical = if (big) 4.dp else 2.dp),
    ) {
        Text(level.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = if (big) MaterialTheme.typography.titleSmall.fontSize else MaterialTheme.typography.labelSmall.fontSize), color = MaterialTheme.colorScheme.onBackground)
    }
}

/** Mastery as three cut gems: one per "I know" on a different day; all three = treasure. */
@Composable
fun MasteryDots(streak: Int, modifier: Modifier = Modifier, dot: Dp = 11.dp) = GemRow(streak, modifier, gem = dot + 3.dp)

/** Circular progress with rounded ends. */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, stroke: Dp = 10.dp, color: Color, track: Color) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "ring")
    Canvas(modifier) {
        val sw = stroke.toPx()
        val d = size.minDimension - sw
        val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
        drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
        if (p > 0f) drawArc(color, -90f, 360f * p, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/** The example sentence with every form of the word (walk, walked, walking…) in bold. */
fun highlight(sentence: String, word: String, color: Color): AnnotatedString {
    val stem = word.lowercase().let { w -> if (w.length > 4) w.dropLast(if (w.endsWith("y") || w.endsWith("e")) 1 else 0) else w }
    val regex = Regex("\\b${Regex.escape(stem.take(maxOf(3, stem.length - 1)))}[a-z]*", RegexOption.IGNORE_CASE)
    return buildAnnotatedString {
        var last = 0
        regex.findAll(sentence).forEach { m ->
            append(sentence.substring(last, m.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) { append(m.value) }
            last = m.range.last + 1
        }
        append(sentence.substring(last))
    }
}

/** True when the user switched animations off in the system settings. */
@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}
