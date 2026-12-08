package fr.albin.flipword.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.TestItem
import fr.albin.flipword.data.TestKind
import fr.albin.flipword.ui.TestUi
import fr.albin.flipword.ui.components.LevelTag
import fr.albin.flipword.ui.components.PosChip
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.components.stoneGrain
import fr.albin.flipword.ui.components.carvedFrame

@Composable
fun TestScreen(
    t: TestUi,
    onYesNo: (Boolean) -> Unit,
    onChoice: (String) -> Unit,
    onGap: (String) -> Unit,
    confirmLeave: Boolean,
    onAskLeave: () -> Unit,
    onLeave: () -> Unit,
    onStay: () -> Unit,
) {
    val item = t.item ?: return
    val progress by animateFloatAsState(t.blockProgress, tween(300), label = "test")
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onAskLeave) { Icon(Icons.Rounded.Close, contentDescription = "Leave the test") }
            Text(
                if (t.kind == TestKind.PLACEMENT) "Finding your camp" else "${t.level.temple} trial",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            LevelTag(t.level, big = true)
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            strokeCap = StrokeCap.Round,
            color = fr.albin.flipword.ui.theme.levelColor(t.level),
            trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.1f),
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        AnimatedContent(
            targetState = t.index,
            transitionSpec = { (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(240))) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.weight(1f),
            label = "item",
        ) { i ->
            when (val it = t.items[i]) {
                is TestItem.YesNo -> YesNo(it, onYesNo)
                is TestItem.Choice -> Choice(it, onChoice)
                is TestItem.Gap -> Gap(it, onGap)
            }
        }
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = onStay,
            title = { Text("Leave the test?") },
            text = { Text("Your answers will not be saved. You can come back to the trial later.") },
            confirmButton = { TextButton(onClick = onLeave) { Text("Leave") } },
            dismissButton = { TextButton(onClick = onStay) { Text("Stay") } },
        )
    }
}

@Composable
private fun YesNo(item: TestItem.YesNo, onAnswer: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Text("Do you know this word?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier.fillMaxWidth().height(180.dp)
                .shadow(10.dp, MaterialTheme.shapes.extraLarge, spotColor = MaterialTheme.colorScheme.primary)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Flip.colors.card).stoneGrain().carvedFrame(Flip.colors.gold),
            contentAlignment = Alignment.Center,
        ) {
            Text(item.word, style = MaterialTheme.typography.displayMedium, color = Flip.colors.gold, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Careful: some words are invented. Only say yes if you could explain it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1.2f))
        Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { onAnswer(false) },
                modifier = Modifier.weight(1f).height(60.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(2.dp, Flip.colors.notYet),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) { Text("No idea", style = MaterialTheme.typography.titleMedium) }
            Button(
                onClick = { onAnswer(true) },
                modifier = Modifier.weight(1f).height(60.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Flip.colors.know, contentColor = Flip.colors.onKnow),
            ) { Text("I know it", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun Gap(item: TestItem.Gap, onPick: (String) -> Unit) {
    val parts = item.gap.sentence.split("___", limit = 2)
    val blank = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(28.dp))
        Text("Complete the sentence", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth()
                .shadow(10.dp, MaterialTheme.shapes.extraLarge, spotColor = MaterialTheme.colorScheme.primary)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Flip.colors.card).stoneGrain().carvedFrame(Flip.colors.gold)
                .padding(24.dp),
        ) {
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    append(parts[0])
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = blank, background = MaterialTheme.colorScheme.primaryContainer))
                    append("\u2009______\u2009")
                    pop()
                    append(parts.getOrElse(1) { "" })
                },
                style = MaterialTheme.typography.headlineSmall,
                modifier = androidx.compose.ui.Modifier.semantics { contentDescription = item.gap.sentence.replace("___", "blank") },
            )
        }
        Spacer(Modifier.weight(1f))
        item.options.forEach { word ->
            OutlinedButton(
                onClick = { onPick(word) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(58.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Flip.colors.stone, contentColor = MaterialTheme.colorScheme.onSurface),
            ) { Text(word, style = MaterialTheme.typography.titleMedium) }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Choice(item: TestItem.Choice, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(28.dp))
        Text("Which word is it?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth()
                .shadow(10.dp, MaterialTheme.shapes.extraLarge, spotColor = MaterialTheme.colorScheme.primary)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Flip.colors.card).stoneGrain().carvedFrame(Flip.colors.gold)
                .padding(24.dp),
        ) {
            PosChip(item.card.pos)
            Spacer(Modifier.height(14.dp))
            Text(item.card.clue, style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.weight(1f))
        item.options.forEach { word ->
            OutlinedButton(
                onClick = { onPick(word) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(58.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Flip.colors.stone, contentColor = MaterialTheme.colorScheme.onSurface),
            ) { Text(word, style = MaterialTheme.typography.titleMedium) }
        }
        Spacer(Modifier.height(20.dp))
    }
}
