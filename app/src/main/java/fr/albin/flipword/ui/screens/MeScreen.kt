package fr.albin.flipword.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.albin.flipword.BuildConfig
import fr.albin.flipword.data.Activity
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.LevelStats
import fr.albin.flipword.data.ThemeMode
import fr.albin.flipword.reminder.Reminders
import fr.albin.flipword.ui.AppViewModel
import fr.albin.flipword.ui.components.LevelTag
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.components.stoneGrain
import fr.albin.flipword.ui.theme.levelColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val GOAL_MIN = 5
private const val GOAL_MAX = 50
private const val GOAL_STEP = 5

@Composable
fun MeScreen(s: AppState, deck: Deck, today: Long, vm: AppViewModel) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var confirmPlacement by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setReminder(granted, s.reminderMinutes)
    }
    val stats = LevelStats.of(deck, s.progress, s.level)
    val learned = s.progress.values.count { it.learned }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Explorer's journal", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        // Stats
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("${Activity.streak(s.days, s.goal, today)}", "days of torch", "best ${Activity.bestStreak(s.days, s.goal)}", Modifier.weight(1f), Flip.colors.streak)
            val known = s.progress.values.count { it.known }
            Stat("${s.progress.size}", "words met", "${s.progress.size - known} map · $known treasure", Modifier.weight(1f), MaterialTheme.colorScheme.primary)
            Stat("$learned", "learned", "known on 3 days", Modifier.weight(1f), Flip.colors.know)
        }
        Spacer(Modifier.height(12.dp))
        WeekChart(s, today)

        // Level
        Section("Temples")
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Flip.colors.stone).stoneGrain().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(MaterialTheme.shapes.medium).background(levelColor(s.level)), contentAlignment = Alignment.Center) {
                    Text(s.level.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.level.temple, style = MaterialTheme.typography.titleMedium)
                    Text("${s.level.title} · ${stats.learned} of ${stats.total} words learned", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (s.history.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)
                s.history.takeLast(6).reversed().forEach { e ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        LevelTag(e.level)
                        Spacer(Modifier.width(10.dp))
                        Text("${e.level.temple} · " + LocalDate.ofEpochDay(e.day).format(fmt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = vm::startLevelUp, modifier = Modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.medium) {
                Text(if (s.level.next != null) "Take the ${s.level.name} trial" else "Take the final trial")
            }
            Text(
                "Pass it to reach the next temple. The door opens by itself when you have found 80% of your words.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
            )
        }

        // Settings
        Section("Daily expedition")
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Flip.colors.stone).stoneGrain().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(onClick = { vm.setGoal(s.goal - GOAL_STEP) }, enabled = s.goal > GOAL_MIN) {
                Icon(Icons.Rounded.Remove, contentDescription = "Fewer cards")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${s.goal} cards", style = MaterialTheme.typography.titleLarge)
                Text("different words each day", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalIconButton(onClick = { vm.setGoal(s.goal + GOAL_STEP) }, enabled = s.goal < GOAL_MAX) {
                Icon(Icons.Rounded.Add, contentDescription = "More cards")
            }
        }
        Section("Settings")
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Flip.colors.stone).stoneGrain()) {
            ToggleRow("Daily reminder", if (s.reminderOn) "Every day at ${hhmm(s.reminderMinutes)}, only if the goal isn't reached" else "A gentle nudge once a day", s.reminderOn) { on ->
                if (on && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else vm.setReminder(on, s.reminderMinutes)
            }
            if (s.reminderOn) {
                Row(Modifier.fillMaxWidth().clickable { pickTime = true }.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text("Reminder time", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(hhmm(s.reminderMinutes), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            ToggleRow("Say the word aloud", "Read each word when the card flips", s.autoSpeak) { vm.setAutoSpeak(it) }
        }
        Section("New expedition")
        OutlinedButton(onClick = { confirmPlacement = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.medium) { Text("Find my starting camp again") }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Reset all progress", color = MaterialTheme.colorScheme.error)
        }

        Section("About")
        Text(
            "Flipword ${BuildConfig.VERSION_NAME}. Word levels and parts of speech come from the CEFR-J Wordlist 1.5 " +
                "(Tono Laboratory, Tokyo University of Foreign Studies) and the Octanove Vocabulary Profile C1/C2 " +
                "(Octanove Labs, CC BY-SA 4.0). Clues and examples were written for this app.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all progress?") },
            text = { Text("Your boxes, level and streak will be erased. The words you added stay, back on your map. This can't be undone.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; vm.resetProgress() }) { Text("Reset", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
    if (confirmPlacement) {
        AlertDialog(
            onDismissRequest = { confirmPlacement = false },
            title = { Text("Retake the placement test?") },
            text = { Text("Your words stay in their boxes. Only your level may change.") },
            confirmButton = { TextButton(onClick = { confirmPlacement = false; vm.startPlacement() }) { Text("Start") } },
            dismissButton = { TextButton(onClick = { confirmPlacement = false }) { Text("Cancel") } },
        )
    }
    if (pickTime) TimeDialog(s.reminderMinutes, onDismiss = { pickTime = false }) { m -> pickTime = false; vm.setReminder(true, m) }
}

private fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(28.dp))
    Text(title, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Stat(value: String, label: String, sub: String, modifier: Modifier, accent: Color) {
    Column(modifier.clip(MaterialTheme.shapes.large).background(Flip.colors.stone).stoneGrain().padding(16.dp)) {
        Text(value, style = MaterialTheme.typography.headlineLarge, color = accent)
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Cards answered on each of the last seven days, with the goal as a dashed reference. */
@Composable
private fun WeekChart(s: AppState, today: Long) {
    val days = (6 downTo 0).map { today - it }
    val max = maxOf(s.goal, days.maxOf { s.answeredOn(it) }).toFloat()
    val fmt = DateTimeFormatter.ofPattern("EEEEE", Locale.UK)
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Flip.colors.stone).stoneGrain().padding(16.dp)) {
        Text("Last 7 days", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            days.forEach { d ->
                val n = s.answeredOn(d)
                val reached = n >= s.goal
                Column(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "$n cards" }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight((n / max).coerceIn(0.04f, 1f) * 0.78f)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(if (reached) Flip.colors.know else if (n > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        LocalDate.ofEpochDay(d).format(fmt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (d == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(minutes: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val st = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder time") },
        text = { TimePicker(st) },
        confirmButton = { TextButton(onClick = { onConfirm(st.hour * 60 + st.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
