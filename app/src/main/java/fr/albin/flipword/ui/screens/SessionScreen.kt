package fr.albin.flipword.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.AppState
import fr.albin.flipword.ui.SessionUi
import fr.albin.flipword.ui.components.CardDeck
import fr.albin.flipword.ui.theme.Flip

@Composable
fun SessionScreen(
    ses: SessionUi,
    s: AppState,
    onAnswer: (Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    onClose: () -> Unit,
    onPeek: () -> Unit = {},
) {
    val card = ses.card ?: return
    // An answer button throws the current card; a new card starts at rest.
    var fling by remember(ses.index) { mutableIntStateOf(0) }
    val progress by animateFloatAsState(ses.index.toFloat() / ses.queue.size, tween(400), label = "progress")
    val streak = s.progress[card.id]?.streak ?: 0

    Box(Modifier.fillMaxSize()) {
    fr.albin.flipword.ui.components.JungleLeaves(Modifier.fillMaxSize())
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Stop the session") }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).height(10.dp),
                strokeCap = StrokeCap.Round,
                trackColor = Color.White.copy(alpha = 0.1f),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Spacer(Modifier.width(14.dp))
            Text("${ses.index + 1}/${ses.queue.size}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(20.dp))
        CardDeck(
            card = card,
            cardKey = ses.index,
            behind = ses.queue.size - ses.index - 1,
            revealed = ses.revealed,
            streak = streak,
            onAnswer = onAnswer,
            onSpeak = onSpeak,
            fling = fling,
            onPeek = onPeek,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 20.dp),
        )
        Row(
            Modifier.fillMaxWidth().height(132.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnswerButton("Not yet", Icons.Rounded.Close, Flip.colors.notYet, filled = false) { if (fling == 0) fling = -1 }
            AnswerButton("I know", Icons.Rounded.Check, Flip.colors.know, filled = true) { if (fling == 0) fling = 1 }
        }
    }
}
}

@Composable
private fun AnswerButton(label: String, icon: ImageVector, color: Color, filled: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (filled) {
            Button(
                onClick = onClick,
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Flip.colors.onKnow),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) { Icon(icon, contentDescription = label, modifier = Modifier.size(38.dp)) }
        } else {
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                border = BorderStroke(3.dp, color),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) { Icon(icon, contentDescription = label, modifier = Modifier.size(38.dp)) }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
