package fr.albin.flipword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Activity
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.data.LevelStats
import fr.albin.flipword.ui.SessionUi
import fr.albin.flipword.ui.components.PosChip
import fr.albin.flipword.ui.components.ProgressRing
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.components.carvedFrame
import fr.albin.flipword.ui.components.stoneGrain
import fr.albin.flipword.ui.components.JungleBackdrop

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryScreen(ses: SessionUi, s: AppState, deck: Deck, today: Long, onMore: () -> Unit, onDone: () -> Unit, onTest: () -> Unit) {
    val fc = Flip.colors
    val answered = s.answeredOn(today)
    val goalReached = answered >= s.goal
    val roundLeft = SessionBuilder.roundLeft(answered, s.goal)
    val streak = Activity.streak(s.days, s.goal, today)
    val stats = LevelStats.of(deck, s.progress, s.level)

    Box(Modifier.fillMaxSize()) {
    JungleBackdrop(Modifier.fillMaxSize())
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
            ProgressRing(answered.toFloat() / s.goal, Modifier.fillMaxSize(), stroke = 12.dp, color = fc.gold, track = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$answered", style = MaterialTheme.typography.displayMedium)
                Text("of ${s.goal} today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(if (goalReached) "Expedition complete!" else "Good exploring!", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        if (streak > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = fc.streak)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (streak == 1) "Your torch is lit: day 1" else "Your torch burns: $streak days in a row",
                    style = MaterialTheme.typography.titleMedium,
                    color = fc.streak,
                )
            }
        } else {
            Text("${s.goal - answered} cards left for today's expedition.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CountTile("Treasure found", ses.knownCount, fc.knowContainer, fc.onKnowContainer, Modifier.weight(1f))
            CountTile("Added to map", ses.notYetCount, fc.notYetContainer, fc.onNotYetContainer, Modifier.weight(1f))
        }
        if (ses.learnedNow.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(fc.stone).stoneGrain(seed = 4).carvedFrame(fc.gold).padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = fc.gold)
                    Spacer(Modifier.width(8.dp))
                    val n = ses.learnedNow.size
                    Text(if (n == 1) "1 golden word: learned for good" else "$n golden words: learned for good", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ses.learnedNow.forEach { c ->
                        Row(
                            Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(c.word, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.width(6.dp))
                            PosChip(c.pos)
                        }
                    }
                }
            }
        }
        if (stats.readyForTest) {
            Spacer(Modifier.height(16.dp))
            TestInvite(stats, onTest)
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(28.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(56.dp), shape = MaterialTheme.shapes.medium) {
            Text("Back to camp", style = MaterialTheme.typography.titleMedium)
        }
        // A round cut short continues; a finished round offers a new one of the same size.
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(onClick = onMore, modifier = Modifier.fillMaxWidth().height(56.dp), shape = MaterialTheme.shapes.medium) {
            Text(
                if (roundLeft > 0) "Continue · $roundLeft cards left" else "New expedition · ${s.goal} cards",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
}

@Composable
private fun CountTile(label: String, value: Int, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(MaterialTheme.shapes.large).background(bg).stoneGrain(seed = label.length).padding(20.dp)) {
        Text("$value", style = MaterialTheme.typography.displaySmall, color = fg)
        Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}
