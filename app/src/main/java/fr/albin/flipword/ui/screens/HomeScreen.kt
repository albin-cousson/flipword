package fr.albin.flipword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Activity
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.LevelStats
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.ui.components.FretBand
import fr.albin.flipword.ui.components.JungleBackdrop
import fr.albin.flipword.ui.components.ProgressRing
import fr.albin.flipword.ui.components.TemplePyramid
import fr.albin.flipword.ui.components.carvedFrame
import fr.albin.flipword.ui.components.stoneGrain
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.theme.PillShape
import fr.albin.flipword.ui.theme.levelColor
import java.time.LocalTime

@Composable
fun HomeScreen(
    s: AppState,
    deck: Deck,
    today: Long,
    onStart: () -> Unit,
    onTest: () -> Unit,
    onOpenBox: (Boolean) -> Unit,
) {
    val fc = Flip.colors
    val stats = LevelStats.of(deck, s.progress, s.level)
    val answered = s.answeredOn(today)
    val streak = Activity.streak(s.days, s.goal, today)
    val (due, newLeft) = SessionBuilder.plan(deck, s.progress, s.level, today, SessionBuilder.roundLeft(answered, s.goal))
    val toLearn = s.progress.values.count { !it.known }
    val known = s.progress.values.count { it.known }
    var howItWorks by remember { mutableStateOf(false) }
    val missedYesterday = s.totalAnswers > 0 && s.answeredOn(today - 1) == 0 && answered == 0

    Box(Modifier.fillMaxSize()) {
        JungleBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting().uppercase(), style = MaterialTheme.typography.labelSmall, color = fc.gold)
                    Text("Explorer", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (missedYesterday) "Welcome back to camp. The jungle waited for you." else "The jungle is quiet. Ready to explore?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Torch(streak)
            }
            Spacer(Modifier.height(20.dp))
            TempleCard(stats)
            Spacer(Modifier.height(14.dp))
            ExpeditionCard(answered, s.goal, due, newLeft, onStart)
            if (stats.readyForTest && s.testCooldownOver(today)) {
                Spacer(Modifier.height(14.dp))
                TestInvite(stats, onTest)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BoxTile("Map", toLearn, "Words still to find", Icons.Rounded.Map, fc.notYet, Modifier.weight(1f)) { onOpenBox(false) }
                BoxTile("Treasure", known, "Words you know", Icons.Rounded.Diamond, fc.know, Modifier.weight(1f)) { onOpenBox(true) }
            }
            TextButton(onClick = { howItWorks = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("How it works")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (howItWorks) HowItWorks(s.goal) { howItWorks = false }
}

/** The whole method on one screen, in simple English. */
@Composable
private fun HowItWorks(goal: Int, onDismiss: () -> Unit) {
    val lines = listOf(
        "Every day" to "You get $goal different cards (change it in Journal): words from your Map, words from your Treasure so you don't forget them, and new words.",
        "Swipe right · I know" to "The word goes in your Treasure.",
        "Swipe left · Not yet" to "The word goes on your Map. It comes back tomorrow.",
        "Coming back" to "A word you know comes back later (after 3, 7, then 21 days) to check you still know it.",
        "Learned" to "Known on 3 different days, a word is learned: it gets its gold.",
        "Next temple" to "When 80% of your level's words are learned, the door opens. Pass the trial to go up a level.",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Flip.colors.stone,
        title = { Text("How it works") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                lines.forEach { (title, body) ->
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = Flip.colors.gold)
                        Text(body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } },
    )
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Morning at camp"
    in 12..17 -> "Afternoon in the jungle"
    else -> "Night expedition"
}

/** The streak as a torch that burns brighter the longer it's kept alight. */
@Composable
private fun Torch(streak: Int) {
    val fc = Flip.colors
    Column(
        Modifier.semantics { contentDescription = "Torch: $streak days in a row" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).clip(PillShape)
                .background(Brush.radialGradient(listOf(if (streak > 0) fc.streak.copy(alpha = 0.45f) else Color.Transparent, Color.Transparent))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = if (streak > 0) fc.streak else MaterialTheme.colorScheme.outline, modifier = Modifier.size(34.dp))
        }
        Text("$streak ${if (streak == 1) "day" else "days"}", style = MaterialTheme.typography.labelMedium, color = if (streak > 0) fc.streak else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The hero: your level as a temple, its pyramid lighting up in gold as you learn. */
@Composable
private fun TempleCard(stats: LevelStats) {
    val fc = Flip.colors
    val c = levelColor(stats.level)
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.verticalGradient(listOf(c, fc.stoneDark)))
            .stoneGrain(seed = 11)
            .carvedFrame(fc.gold)
            .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("YOUR TEMPLE", style = MaterialTheme.typography.labelSmall, color = fc.gold)
                Spacer(Modifier.height(2.dp))
                Text(stats.level.temple, style = MaterialTheme.typography.headlineMedium)
                Text("${stats.level.name} · ${stats.level.title}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text(stats.level.name, style = MaterialTheme.typography.displayLarge, color = fc.gold)
            }
            TemplePyramid(stats.learnedRatio, stats.readyForTest, Modifier.width(148.dp).height(132.dp))
        }
        Spacer(Modifier.height(14.dp))
        FretBand(Modifier.fillMaxWidth().height(16.dp), fc.gold.copy(alpha = 0.45f), unit = 3.5.dp)
        Spacer(Modifier.height(10.dp))
        Row {
            Text("${stats.learned} of ${stats.total} words learned", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text("Door opens at 80%", style = MaterialTheme.typography.labelLarge, color = fc.gold)
        }
    }
}

@Composable
private fun ExpeditionCard(answered: Int, goal: Int, due: Int, newLeft: Int, onStart: () -> Unit) {
    val fc = Flip.colors
    val done = answered >= goal
    val roundLeft = SessionBuilder.roundLeft(answered, goal)
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(fc.stone).stoneGrain(seed = 5)
            .carvedFrame(fc.gold.copy(alpha = 0.5f)).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                ProgressRing(answered.coerceAtMost(goal).toFloat() / goal, Modifier.fillMaxSize(), stroke = 8.dp, color = if (done) fc.know else fc.gold, track = Color.White.copy(alpha = 0.1f))
                Text("$answered", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(if (done) "Expedition done!" else "Today's expedition", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        !done -> "${goal - answered} of $goal cards to go · $due to review · $newLeft new"
                        roundLeft > 0 -> "Goal done! Extra expedition: $roundLeft cards to go."
                        else -> "All $goal cards done. Want to learn more today?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        if (!done || roundLeft > 0) {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = MaterialTheme.shapes.medium) {
                Text(if (answered == 0) "Set off" else "Keep exploring", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
            }
        } else {
            FilledTonalButton(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = MaterialTheme.shapes.medium) {
                Text("New expedition · $goal cards", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
            }
        }
    }
}

@Composable
internal fun TestInvite(stats: fr.albin.flipword.data.LevelStats, onTest: () -> Unit) {
    val fc = Flip.colors
    val next = stats.level.next
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.radialGradient(listOf(fc.gold.copy(alpha = 0.35f), fc.stone), Offset(80f, 60f), 700f))
            .carvedFrame(fc.gold, strong = true)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MeetingRoom, null, tint = fc.gold, modifier = Modifier.size(38.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("The temple door is open", style = MaterialTheme.typography.titleMedium, color = fc.gold)
            Text(
                if (next != null) "You found ${(stats.learnedRatio * 100).toInt()}% of ${stats.level.name}. Pass the trial to reach ${next.temple} (${next.name})."
                else "You found ${(stats.learnedRatio * 100).toInt()}% of the Lost City. Take the final trial.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.width(10.dp))
        Button(onClick = onTest, shape = MaterialTheme.shapes.medium, colors = ButtonDefaults.buttonColors()) { Text("Enter") }
    }
}

@Composable
private fun BoxTile(title: String, count: Int, caption: String, icon: ImageVector, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val fc = Flip.colors
    Column(
        modifier.clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), fc.stone)))
            .stoneGrain(seed = title.length)
            .carvedFrame(accent.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(6.dp))
        Text("$count", style = MaterialTheme.typography.displaySmall, color = accent)
        Text(title.uppercase(), style = MaterialTheme.typography.titleMedium)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
