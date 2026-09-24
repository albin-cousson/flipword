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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.Pos
import fr.albin.flipword.ui.components.PosChip
import fr.albin.flipword.ui.theme.Flip
import fr.albin.flipword.ui.theme.levelColor

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(36.dp))
        HeroDeck(Modifier.fillMaxWidth().height(250.dp))
        Spacer(Modifier.height(36.dp))
        Text("Flipword", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("English words at your level,\none card at a time.", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(28.dp))
        Step(Icons.Rounded.Quiz, "A quick test finds your level", "From A1 to C2, about 3 minutes.")
        Step(Icons.Rounded.Swipe, "Read the clue, find the word", "Swipe right if you know it, left if not yet.")
        Step(Icons.Rounded.Repeat, "Words come back until they stick", "Known 3 days in a row = learned for good.")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(24.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = CircleShape) {
            Text("Find my level", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Step(icon: ImageVector, title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Three cards fanned out: the level colours behind, a real card in front. */
@Composable
private fun HeroDeck(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        listOf(Level.C1 to 14f, Level.B1 to -9f).forEachIndexed { i, (lvl, angle) ->
            Box(
                Modifier
                    .size(200.dp, 236.dp)
                    .offset(x = if (i == 0) 44.dp else (-44).dp, y = 8.dp)
                    .rotate(angle)
                    .shadow(8.dp, MaterialTheme.shapes.extraLarge)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(levelColor(lvl)),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(lvl.name, style = MaterialTheme.typography.displaySmall, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(18.dp))
            }
        }
        Column(
            Modifier
                .size(200.dp, 236.dp)
                .rotate(-2f)
                .shadow(16.dp, MaterialTheme.shapes.extraLarge, spotColor = MaterialTheme.colorScheme.primary)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Flip.colors.card)
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            PosChip(Pos.ADJECTIVE)
            Text("Very keen to learn new things.", style = MaterialTheme.typography.titleLarge)
            Text("c _ _ _ _ _ _", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
