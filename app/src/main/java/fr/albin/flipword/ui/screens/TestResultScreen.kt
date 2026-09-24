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
import fr.albin.flipword.ui.theme.levelColor

@Composable
fun TestResultScreen(r: TestResult, onAccept: (Level) -> Unit, onDone: () -> Unit, onStudy: () -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    var picked by rememberSaveable { mutableStateOf(r.result) }
    val shown = if (r.kind == TestKind.PLACEMENT) picked else r.result

    val (kicker, title, text) = when {
        r.kind == TestKind.PLACEMENT -> Triple(
            "Your level",
            shown.title,
            if (shown == Level.A1) "Let's build strong foundations: your cards start with everyday A1 words."
            else "You know most words below ${shown.name}. Your cards will start at ${shown.name}.",
        )
        r.passed && r.from == Level.C2 -> Triple("Test passed", "C2 mastered", "You know the rarest words in the lists. Keep reviewing to keep them sharp.")
        r.passed -> Triple("Level up!", "Welcome to ${r.result.name}", "The test proves it: your ${r.from.name} vocabulary is solid. New ${r.result.name} words are waiting.")
        else -> Triple("Not yet — and that's fine", "Stay at ${r.from.name} a bit longer", "Keep reviewing your words. We'll suggest the test again in 3 days, or take it when you like.")
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        Text(kicker.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.size(180.dp).clip(MaterialTheme.shapes.extraLarge).background(levelColor(shown)),
            contentAlignment = Alignment.Center,
        ) {
            Text(shown.name, style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize * 1.35f), color = Color.White)
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp)) {
            r.scores.forEach { ScoreRow(it, r.kind) }
        }
        if (r.kind == TestKind.PLACEMENT && picking) {
            Spacer(Modifier.height(20.dp))
            Text("Choose your starting level", style = MaterialTheme.typography.titleMedium)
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
                Button(onClick = { onAccept(picked) }, modifier = Modifier.fillMaxWidth().height(58.dp), shape = CircleShape) {
                    Text("Start with ${picked.name}", style = MaterialTheme.typography.titleMedium)
                }
                if (!picking) TextButton(onClick = { picking = true }, modifier = Modifier.padding(top = 6.dp)) { Text("Choose another level") }
            }
            r.passed -> {
                Button(onClick = onStudy, modifier = Modifier.fillMaxWidth().height(58.dp), shape = CircleShape) {
                    Text("Learn new words", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = onDone, modifier = Modifier.padding(top = 6.dp)) { Text("Back home") }
            }
            else -> Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(58.dp), shape = CircleShape) {
                Text("Back to my cards", style = MaterialTheme.typography.titleMedium)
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
