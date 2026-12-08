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
import fr.albin.flipword.ui.components.JungleBackdrop
import fr.albin.flipword.ui.components.carvedFrame
import fr.albin.flipword.ui.components.stoneGrain
import fr.albin.flipword.ui.components.torchGlow
import fr.albin.flipword.ui.theme.levelColor

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    Box(Modifier.fillMaxSize().torchGlow(Flip.colors.streak, radiusFactor = 0.55f)) {
    JungleBackdrop(Modifier.fillMaxSize())
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(36.dp))
        HeroDeck(Modifier.fillMaxWidth().height(250.dp))
        Spacer(Modifier.height(36.dp))
        Text("FLIPWORD", style = MaterialTheme.typography.displayMedium, color = Flip.colors.gold)
        Spacer(Modifier.height(8.dp))
        Text("An expedition into English words.\nCard by card, temple by temple.", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(28.dp))
        Step(Icons.Rounded.Quiz, "Find your starting camp", "A short trial places you, from A1 to C2.")
        Step(Icons.Rounded.Swipe, "Decipher the clue", "Swipe right if you know the word, left if not yet.")
        Step(Icons.Rounded.Repeat, "Collect words as treasure", "Found on 3 different days = golden, yours for good.")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(24.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = MaterialTheme.shapes.medium) {
            Text("Begin the expedition", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(20.dp))
    }
}
}

@Composable
private fun Step(icon: ImageVector, title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(MaterialTheme.shapes.small).background(Flip.colors.stone).carvedFrame(Flip.colors.gold, cut = 8.dp, inset = 4.dp),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Flip.colors.gold) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Three carved tablets fanned out: two sealed stones behind, a deciphered clue in front. */
@Composable
private fun HeroDeck(modifier: Modifier) {
    val fc = Flip.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        listOf(Level.C1 to 14f, Level.B1 to -9f).forEachIndexed { i, (lvl, angle) ->
            Box(
                Modifier
                    .size(200.dp, 236.dp)
                    .offset(x = if (i == 0) 44.dp else (-44).dp, y = 8.dp)
                    .rotate(angle)
                    .shadow(8.dp, MaterialTheme.shapes.extraLarge)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(levelColor(lvl), fc.stoneDark)))
                    .stoneGrain(seed = i + 2)
                    .carvedFrame(fc.gold.copy(alpha = 0.6f)),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(lvl.name, style = MaterialTheme.typography.displaySmall, color = fc.gold.copy(alpha = 0.85f), modifier = Modifier.padding(20.dp))
            }
        }
        Column(
            Modifier
                .size(200.dp, 236.dp)
                .rotate(-2f)
                .shadow(16.dp, MaterialTheme.shapes.extraLarge, spotColor = fc.gold)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(fc.stoneLight, fc.card, fc.stoneDark)))
                .stoneGrain(seed = 1)
                .carvedFrame(fc.gold, strong = true)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            PosChip(Pos.ADJECTIVE)
            Text("Very keen to learn new things.", style = MaterialTheme.typography.headlineSmall)
            Text("c _ _ _ _ _ _", style = MaterialTheme.typography.titleMedium, color = fc.gold)
        }
    }
}
