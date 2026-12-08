package fr.albin.flipword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Card
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.Pos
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
    onAdd: (word: String, pos: Pos, clue: String, example: String, french: String, known: Boolean) -> String? = { _, _, _, _, _, _ -> null },
    onRemove: (Card) -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var levelFilter by rememberSaveable { mutableStateOf<Level?>(null) }
    var open by remember { mutableStateOf<Card?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your finds", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { adding = true }, shape = MaterialTheme.shapes.medium) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add a word")
                }
            }
            Spacer(Modifier.height(14.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val toLearn = all.count { !it.second.known }
                val knownN = all.size - toLearn
                SegmentedButton(selected = !known, onClick = { onKnownChange(false); levelFilter = null }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("Map · $toLearn")
                }
                SegmentedButton(selected = known, onClick = { onKnownChange(true); levelFilter = null }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("Treasure · $knownN")
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search your finds") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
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
        ModalBottomSheet(onDismissRequest = { open = null }, containerColor = Flip.colors.stone) {
            WordDetail(card, s.progress[card.id], onSpeak, onSendBack = { onSendBack(card); open = null }, onRemove = { onRemove(card); open = null })
        }
    }

    if (adding) {
        AddWordDialog(known = known, onAdd = onAdd, onDone = { adding = false })
    }
}

/** A word of your own: the word, its type, and at least a clue or the French (the card needs a front). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWordDialog(
    known: Boolean,
    onAdd: (word: String, pos: Pos, clue: String, example: String, french: String, known: Boolean) -> String?,
    onDone: () -> Unit,
) {
    var word by rememberSaveable { mutableStateOf("") }
    var pos by rememberSaveable { mutableStateOf<Pos?>(null) }
    var clue by rememberSaveable { mutableStateOf("") }
    var french by rememberSaveable { mutableStateOf("") }
    var example by rememberSaveable { mutableStateOf("") }
    var inTreasure by rememberSaveable { mutableStateOf(known) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        error = when {
            word.isBlank() -> "Write the word."
            pos == null -> "Choose the type of word."
            clue.isBlank() && french.isBlank() -> "Write a clue or the French, for the front of the card."
            else -> onAdd(word, pos!!, clue, example, french, inTreasure)
        }
        if (error == null) onDone()
    }

    AlertDialog(
        onDismissRequest = onDone,
        containerColor = Flip.colors.stone,
        title = { Text("Add a word") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = word, onValueChange = { word = it; error = null },
                    label = { Text("Word") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Next),
                )
                Text("Type of word", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pos.entries.forEach { p ->
                        FilterChip(selected = pos == p, onClick = { pos = p; error = null }, label = { Text(p.label) })
                    }
                }
                OutlinedTextField(
                    value = clue, onValueChange = { clue = it; error = null },
                    label = { Text("Clue (what it means, in English)") }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = french, onValueChange = { french = it; error = null },
                    label = { Text("In French") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = example, onValueChange = { example = it },
                    label = { Text("Example (optional)") }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = !inTreasure, onClick = { inTreasure = false }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("To learn") }
                    SegmentedButton(selected = inTreasure, onClick = { inTreasure = true }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("I know it") }
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = ::save) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } },
    )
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
private fun WordDetail(card: Card, p: WordProgress?, onSpeak: (String) -> Unit, onSendBack: () -> Unit, onRemove: () -> Unit) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(card.word, style = MaterialTheme.typography.displaySmall, color = Flip.colors.gold, modifier = Modifier.weight(1f, fill = false))
            IconButton(onClick = { onSpeak(card.word) }) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Say it", tint = MaterialTheme.colorScheme.primary) }
        }
        if (card.french.isNotBlank()) fr.albin.flipword.ui.components.FrenchLine(card.french)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosChip(card.pos)
            Spacer(Modifier.width(8.dp))
            LevelTag(card.level)
            Spacer(Modifier.weight(1f))
            if (p != null) MasteryDots(p.streak, dot = 10.dp)
        }
        if (card.clue.isNotBlank()) {
            Spacer(Modifier.height(20.dp))
            Text("Clue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(card.clue, style = MaterialTheme.typography.bodyLarge)
        }
        if (card.example.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text("Example", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(highlight(card.example, card.word, MaterialTheme.colorScheme.primary), style = MaterialTheme.typography.bodyLarge)
        }
        if (p != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                (if (card.mine) "Added by you · " else "") +
                    "Seen ${p.seen} ${if (p.seen == 1) "time" else "times"} · " + if (p.learned) "learned" else "${p.streak.coerceAtMost(3)} of 3 checks",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (p.known) {
                Spacer(Modifier.height(20.dp))
                FilledTonalButton(onClick = onSendBack, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape) {
                    Text("Put it back on my map")
                }
            }
        }
        if (card.mine) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                Text("Remove this word", color = MaterialTheme.colorScheme.error)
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
                known -> "Your treasure chest is empty."
                else -> "Your map is clear."
            },
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        if (!searching) Text(
            if (known) "Swipe right on a card when you know the word: it becomes treasure." else "Words you don't know yet are marked here, and come back until you find them.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}
