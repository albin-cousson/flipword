package fr.albin.flipword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Card
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.WordProgress
import fr.albin.flipword.ui.components.LevelTag
import fr.albin.flipword.ui.components.MasteryDots
import fr.albin.flipword.ui.components.PosChip
import fr.albin.flipword.ui.components.highlight
import fr.albin.flipword.ui.theme.Flip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordsScreen(
    s: AppState,
    deck: Deck,
    today: Long,
    known: Boolean,
    onKnownChange: (Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    onSendBack: (Card) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var levelFilter by rememberSaveable { mutableStateOf<Level?>(null) }
    var open by remember { mutableStateOf<Card?>(null) }

    val all = s.progress.values.mapNotNull { p -> deck.byId[p.id]?.let { it to p } }
    val inBox = all.filter { it.second.known == known }
    val levels = inBox.map { it.first.level }.distinct().sorted()
    val shown = inBox
        .filter { levelFilter == null || it.first.level == levelFilter }
        .filter { query.isBlank() || it.first.word.contains(query.trim(), ignoreCase = true) }
        .sortedWith(if (known) compareByDescending<Pair<Card, WordProgress>> { it.second.streak }.thenBy { it.first.word } else compareBy { it.first.word })

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            Text("Your words", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(14.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val toLearn = all.count { !it.second.known }
                val knownN = all.size - toLearn
                SegmentedButton(selected = !known, onClick = { onKnownChange(false); levelFilter = null }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("To learn · $toLearn")
                }
                SegmentedButton(selected = known, onClick = { onKnownChange(true); levelFilter = null }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("Known · $knownN")
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search a word") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = CircleShape,
            )
        }
        if (levels.size > 1) {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = levelFilter == null, onClick = { levelFilter = null }, label = { Text("All") }) }
                items(levels) { l -> FilterChip(selected = levelFilter == l, onClick = { levelFilter = if (levelFilter == l) null else l }, label = { Text(l.name) }) }
            }
        } else Spacer(Modifier.height(8.dp))

        if (shown.isEmpty()) {
            EmptyBox(known, searching = query.isNotBlank())
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
                items(shown, key = { it.first.id }) { (card, p) ->
                    WordRow(card, p, today) { open = card }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }

    open?.let { card ->
        ModalBottomSheet(onDismissRequest = { open = null }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            WordDetail(card, s.progress[card.id], onSpeak, onSendBack = { onSendBack(card); open = null })
        }
    }
}

@Composable
private fun WordRow(card: Card, p: WordProgress, today: Long, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(card.word, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(10.dp))
        PosChip(card.pos)
        Spacer(Modifier.weight(1f))
        if (p.known) MasteryDots(p.streak) else Text(dueLabel(p.due, today), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        LevelTag(card.level)
    }
}

private fun dueLabel(due: Long, today: Long): String = when {
    due <= today -> "today"
    due == today + 1 -> "tomorrow"
    else -> "in ${due - today} days"
}

@Composable
private fun WordDetail(card: Card, p: WordProgress?, onSpeak: (String) -> Unit, onSendBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(card.word, style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f, fill = false))
            IconButton(onClick = { onSpeak(card.word) }) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Say it", tint = MaterialTheme.colorScheme.primary) }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosChip(card.pos)
            Spacer(Modifier.width(8.dp))
            LevelTag(card.level)
            Spacer(Modifier.weight(1f))
            if (p != null) MasteryDots(p.streak, dot = 10.dp)
        }
        Spacer(Modifier.height(20.dp))
        Text("Clue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(card.clue, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(14.dp))
        Text("Example", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(highlight(card.example, card.word, MaterialTheme.colorScheme.primary), style = MaterialTheme.typography.bodyLarge)
        if (p != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                "Seen ${p.seen} ${if (p.seen == 1) "time" else "times"} · " + if (p.learned) "learned" else "${p.streak.coerceAtMost(3)} of 3 checks",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (p.known) {
                Spacer(Modifier.height(20.dp))
                FilledTonalButton(onClick = onSendBack, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape) {
                    Text("I'm not sure any more — practise it again")
                }
            }
        }
    }
}

@Composable
private fun EmptyBox(known: Boolean, searching: Boolean) {
    Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            Modifier.size(72.dp).clip(MaterialTheme.shapes.large).background(if (known) Flip.colors.knowContainer else Flip.colors.notYetContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(if (searching) Icons.Rounded.Search else Icons.Rounded.Inventory2, null, tint = if (known) Flip.colors.onKnowContainer else Flip.colors.onNotYetContainer) }
        Spacer(Modifier.height(16.dp))
        Text(
            when {
                searching -> "No word matches your search."
                known -> "Words you know will land here."
                else -> "Your box is empty."
            },
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        if (!searching) Text(
            if (known) "Swipe right on a card when you know the word." else "Words you don't know yet go here, and come back until they stick.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}
