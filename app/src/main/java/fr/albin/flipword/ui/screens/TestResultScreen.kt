package fr.albin.flipword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.BlockScore
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.LevelTests
import fr.albin.flipword.data.TestKind
import fr.albin.flipword.ui.TestResult
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.components.stoneGrain
import fr.albin.flipword.ui.components.carvedFrame
import fr.albin.flipword.ui.theme.levelColor

@Composable
fun TestResultScreen(r: TestResult, onAccept: (Level) -> Unit, onDone: () -> Unit, onStudy: () -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    var picked by rememberSaveable { mutableStateOf(r.result) }
    val shown = if (r.kind == TestKind.PLACEMENT) picked else r.result

    val (kicker, title, text) = when {
        r.kind == TestKind.PLACEMENT -> Triple(
            "Your starting camp",
            shown.temple,
            if (shown == Level.A1) "Every great expedition starts at the jungle edge: your cards begin with everyday A1 words."
            else "You already crossed the land below ${shown.name} (${shown.title}). Your expedition starts here.",
        )
        r.passed && r.from == Level.C2 -> Triple("Trial passed", "You rule the Lost City", "You know the rarest words in the lists. Keep reviewing to keep your treasure shining.")
        r.passed -> Triple("The door opens!", "Welcome to ${r.result.temple}", "The trial proves it: your ${r.from.name} English is solid. New ${r.result.name} words are waiting inside.")
        else -> Triple("The door stays shut — for now", "Explore ${r.from.temple} a bit longer", "Keep finding your words. The door will offer the trial again in 3 days, or try it whenever you like.")
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        Text(kicker.uppercase(), style = MaterialTheme.typography.labelSmall, color = Flip.colors.gold)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.size(200.dp).clip(MaterialTheme.shapes.extraLarge)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(levelColor(shown), Flip.colors.stoneDark)))
                .stoneGrain(seed = 9).carvedFrame(Flip.colors.gold, strong = true),
            contentAlignment = Alignment.Center,
        ) {
            fr.albin.flipword.ui.components.TemplePyramid(
                progress = if (r.kind == TestKind.PLACEMENT) 0.1f else if (r.passed) 1f else 0.7f,
                doorOpen = r.kind != TestKind.PLACEMENT && r.passed,
                modifier = Modifier.size(150.dp, 110.dp).padding(top = 8.dp).align(Alignment.TopCenter),
            )
            Text(shown.name, style = MaterialTheme.typography.displayMedium, color = Flip.colors.gold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Flip.colors.stone).stoneGrain().padding(16.dp)) {
            r.scores.forEach { ScoreRow(it, r.kind) }
        }
        if (r.kind == TestKind.PLACEMENT && picking) {
            Spacer(Modifier.height(20.dp))
            Text("Choose your starting camp", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Level.entries.forEach { l ->
                    FilterChip(selected = picked == l, onClick = { picked = l }, label = { Text(l.name) }, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(28.dp))
        when {
            r.kind == TestKind.PLACEMENT -> {
                Button(onClick = { onAccept(picked) }, modifier = Modifier.fillMaxWidth().height(58.dp), shape = MaterialTheme.shapes.medium) {
                    Text("Set up camp at ${picked.name}", style = MaterialTheme.typography.titleMedium)
                }
                if (!picking) TextButton(onClick = { picking = true }, modifier = Modifier.padding(top = 6.dp)) { Text("Choose another camp") }
            }
            r.passed -> {
                Button(onClick = onStudy, modifier = Modifier.fillMaxWidth().height(58.dp), shape = MaterialTheme.shapes.medium) {
                    Text("Enter the temple", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = onDone, modifier = Modifier.padding(top = 6.dp)) { Text("Back to camp") }
            }
            else -> Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(58.dp), shape = MaterialTheme.shapes.medium) {
                Text("Back to camp", style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ScoreRow(s: BlockScore, kind: TestKind) {
    val pass = LevelTests.passes(kind, s)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(40.dp)) { fr.albin.flipword.ui.components.LevelTag(s.level) }
        Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(s.score.coerceIn(0.02f, 1f)).height(10.dp).clip(CircleShape).background(if (pass) Flip.colors.know else Flip.colors.notYet))
        }
        Spacer(Modifier.width(12.dp))
        Text("${(s.score * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(44.dp))
        Icon(
            if (pass) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = if (pass) "passed" else "not yet",
            tint = if (pass) Flip.colors.know else Flip.colors.notYet,
            modifier = Modifier.size(20.dp),
        )
    }
}
