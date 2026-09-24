package fr.albin.flipword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Activity
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.LevelStats
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.ui.components.ProgressRing
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.theme.levelColor
import java.time.LocalTime

@Composable
fun HomeScreen(
    s: AppState,
    deck: Deck,
    today: Long,
    onStart: () -> Unit,
    onMore: () -> Unit,
    onTest: () -> Unit,
    onOpenBox: (Boolean) -> Unit,
) {
    val fc = Flip.colors
    val stats = LevelStats.of(deck, s.progress, s.level)
    val answered = s.answeredOn(today)
    val streak = Activity.streak(s.activity, s.goal, today)
    val due = s.progress.values.count { it.due <= today && it.lastDay != today }
    val newLeft = (SessionBuilder.newCap(s.goal) - SessionBuilder.newIntroducedOn(s.progress, today)).coerceAtLeast(0)
        .coerceAtMost(SessionBuilder.unseen(deck, s.progress, s.level).size)
    val toLearn = s.progress.values.count { !it.known }
    val known = s.progress.values.count { it.known }
    val missedYesterday = s.totalAnswers > 0 && s.answeredOn(today - 1) == 0 && answered == 0

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (missedYesterday) "Welcome back! Let's pick up where you left off." else "Ready for a few words?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                Modifier.clip(CircleShape).background(if (streak > 0) fc.streak.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .semantics { contentDescription = "$streak day streak" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = if (streak > 0) fc.streak else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text("$streak", style = MaterialTheme.typography.titleMedium, color = if (streak > 0) fc.streak else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(20.dp))
        LevelBlock(stats)
        Spacer(Modifier.height(14.dp))
        TodayCard(answered, s.goal, due, newLeft, onStart, onMore)
        if (stats.readyForTest && s.testCooldownOver(today)) {
            Spacer(Modifier.height(14.dp))
            TestInvite(stats, onTest)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BoxTile("To learn", toLearn, "Words you said \"not yet\" to", fc.notYetContainer, fc.onNotYetContainer, Modifier.weight(1f)) { onOpenBox(false) }
            BoxTile("Known", known, "Words you know", fc.knowContainer, fc.onKnowContainer, Modifier.weight(1f)) { onOpenBox(true) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

/** The hero: a solid block in the level's colour, with the path to the level-up test. */
@Composable
private fun LevelBlock(stats: LevelStats) {
    val c = levelColor(stats.level)
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(c).padding(24.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("YOUR LEVEL", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Text(stats.level.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            Text(stats.level.name, style = MaterialTheme.typography.displayLarge, color = Color.White)
        }
        Spacer(Modifier.height(18.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp)) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
            Box(Modifier.fillMaxWidth(stats.learnedRatio.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(Color.White))
            // Marker where the level-up test opens
            Box(Modifier.offset(x = maxWidth * LevelStats.TEST_AT - 1.dp).width(3.dp).fillMaxHeight().background(c.copy(alpha = 0.9f)))
        }
        Spacer(Modifier.height(10.dp))
        Row {
            Text("${stats.learned} of ${stats.total} words learned", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(1f))
            Text("Test at 80%", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun TodayCard(answered: Int, goal: Int, due: Int, newLeft: Int, onStart: () -> Unit, onMore: () -> Unit) {
    val fc = Flip.colors
    val done = answered >= goal
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                ProgressRing(answered.toFloat() / goal, Modifier.fillMaxSize(), stroke = 9.dp, color = if (done) fc.know else MaterialTheme.colorScheme.primary, track = MaterialTheme.colorScheme.surfaceContainerHighest)
                Text("$answered", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(if (done) "Today's goal: done!" else "Today's cards", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (done) "$answered of $goal cards. Extra practice is a bonus."
                    else "${goal - answered} to go · $due to review · $newLeft new",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        if (!done) {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = CircleShape) {
                Text(if (answered == 0) "Start" else "Continue", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
            }
        } else {
            FilledTonalButton(onClick = onMore, modifier = Modifier.fillMaxWidth().height(58.dp), shape = CircleShape) {
                Text("Keep going · 10 more", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
internal fun TestInvite(stats: LevelStats, onTest: () -> Unit) {
    val next = stats.level.next
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.primaryContainer).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.MilitaryTech, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(36.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (next != null) "Ready for ${next.name}?" else "Ready to prove C2?",
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                "You learned ${(stats.learnedRatio * 100).toInt()}% of ${stats.level.name}. Pass the test to unlock new words.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.width(10.dp))
        Button(onClick = onTest, colors = ButtonDefaults.buttonColors(), shape = CircleShape) { Text("Test") }
    }
}

@Composable
private fun BoxTile(title: String, count: Int, caption: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(MaterialTheme.shapes.extraLarge).background(bg).clickable(onClick = onClick).padding(20.dp)) {
        Text("$count", style = MaterialTheme.typography.displaySmall, color = fg)
        Text(title, style = MaterialTheme.typography.titleMedium, color = fg)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.8f))
    }
}
