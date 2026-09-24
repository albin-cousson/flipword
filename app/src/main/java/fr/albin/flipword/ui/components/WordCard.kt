package fr.albin.flipword.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Card
import fr.albin.flipword.ui.theme.Flip
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The deck: the current card on top of two blank ones. Swipe right = "I know", left = "Not yet";
 * the card springs back and flips to show the word. Once revealed, a swipe either way sends it off.
 * Every gesture has a button twin (below the deck) and a TalkBack custom action.
 */
private const val STACK_PEEK = 12

@Composable
fun CardDeck(
    card: Card,
    cardKey: Any,
    behind: Int,
    revealed: Boolean,
    lastKnown: Boolean?,
    streak: Int,
    onAnswer: (Boolean) -> Unit,
    onNext: () -> Unit,
    onSpeak: (String) -> Unit,
    nudge: Int,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    BoxWithConstraints(modifier) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
        // Blank cards peeking out behind: the stack shrinks as the session ends.
        for (i in behind.coerceAtMost(2) downTo 1) {
            Box(
                Modifier
                    .fillMaxSize()
                    // Laid out inside the deck (not translated past it) so nothing gets clipped
                    .padding(start = (14 * i).dp, end = (14 * i).dp, bottom = (STACK_PEEK * (2 - i)).dp)
                    .shadow(4.dp, MaterialTheme.shapes.extraLarge)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(if (i == 1) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        androidx.compose.runtime.key(cardKey) {
            Box(Modifier.fillMaxSize().padding(bottom = (STACK_PEEK * 2).dp)) {
                SwipeableCard(card, widthPx, revealed, lastKnown, streak, reduced, onAnswer, onNext, onSpeak, nudge)
            }
        }
    }
}

@Composable
private fun SwipeableCard(
    card: Card,
    widthPx: Float,
    revealed: Boolean,
    lastKnown: Boolean?,
    streak: Int,
    reduced: Boolean,
    onAnswer: (Boolean) -> Unit,
    onNext: () -> Unit,
    onSpeak: (String) -> Unit,
    nudge: Int,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val threshold = widthPx * 0.26f
    var armed by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }

    // Buttons pass a nudge (+1 / -1) so the card leans the way a swipe would, then comes back.
    LaunchedEffect(nudge) {
        if (nudge != 0 && !reduced) {
            offsetX.animateTo(Math.signum(nudge.toFloat()) * widthPx * 0.12f, tween(110))
            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    val flip by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "flip",
    )

    fun settle() = scope.launch {
        launch { offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
        offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }

    fun flyOff(direction: Float) = scope.launch {
        if (!reduced) offsetX.animateTo(direction * widthPx * 1.4f, tween(220))
        onNext()
    }

    val know = Flip.colors.know
    val notYet = Flip.colors.notYet
    val x = offsetX.value
    val progress = (x / threshold).coerceIn(-1f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(x.roundToInt(), offsetY.value.roundToInt()) }
            .graphicsLayer {
                rotationZ = x / 24f
                rotationY = flip
                cameraDistance = 14f * density
            }
            .shadow(if (abs(x) > 1f) 18.dp else 10.dp, MaterialTheme.shapes.extraLarge, ambientColor = MaterialTheme.colorScheme.primary, spotColor = MaterialTheme.colorScheme.primary)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Flip.colors.card)
            .then(
                if (flip > 90f && lastKnown != null) {
                    Modifier.border(BorderStroke(2.dp, (if (lastKnown) know else notYet).copy(alpha = 0.7f)), MaterialTheme.shapes.extraLarge)
                } else Modifier,
            )
            .pointerInput(revealed) {
                detectDragGestures(
                    onDragEnd = {
                        armed = false
                        val dx = offsetX.value
                        if (abs(dx) > threshold) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (revealed) flyOff(if (dx > 0) 1f else -1f) else { onAnswer(dx > 0); settle() }
                        } else settle()
                    },
                    onDragCancel = { armed = false; settle() },
                ) { change, drag ->
                    change.consume()
                    scope.launch {
                        offsetX.snapTo(offsetX.value + drag.x)
                        offsetY.snapTo(offsetY.value + drag.y * 0.35f)
                    }
                    val over = abs(offsetX.value) > threshold
                    if (over != armed) {
                        armed = over
                        if (over) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            .semantics {
                if (!revealed) {
                    contentDescription = "Clue, ${card.pos.label}: ${card.clue}"
                    customActions = listOf(
                        CustomAccessibilityAction("I know") { onAnswer(true); true },
                        CustomAccessibilityAction("Not yet") { onAnswer(false); true },
                    )
                } else {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = "The word is ${card.word}, ${card.pos.label}. ${card.example}"
                    customActions = listOf(CustomAccessibilityAction("Next card") { onNext(); true })
                }
            },
    ) {
        if (flip <= 90f) {
            CardFront(card, hint, onHint = { hint = true })
            // Swipe stamps
            Stamp("I KNOW", know, visible = progress > 0.08f, alpha = progress, left = true)
            Stamp("NOT YET", notYet, visible = progress < -0.08f, alpha = -progress, left = false)
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                CardBack(card, lastKnown, streak, onSpeak)
            }
        }
    }
}

@Composable
private fun Stamp(text: String, color: Color, visible: Boolean, alpha: Float, left: Boolean) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = if (left) Alignment.TopStart else Alignment.TopEnd) {
        AnimatedVisibility(visible, enter = fadeIn(tween(80)), exit = fadeOut(tween(80))) {
            Text(
                text,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                modifier = Modifier
                    .graphicsLayer { rotationZ = if (left) -14f else 14f; this.alpha = alpha.coerceIn(0.35f, 1f) }
                    .border(3.dp, color, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun CardFront(card: Card, hint: Boolean, onHint: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosChip(card.pos)
            Spacer(Modifier.weight(1f))
            LevelTag(card.level)
        }
        Spacer(Modifier.weight(1f))
        Text("Find the word", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Text(card.clue, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.weight(1.3f))
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterStart) {
            if (hint) {
                Text(
                    card.pattern,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { contentDescription = "Starts with ${card.word.first()}, ${card.word.length} letters" },
                )
            } else {
                TextButton(onClick = onHint) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Show a hint")
                }
            }
        }
    }
}

@Composable
private fun CardBack(card: Card, lastKnown: Boolean?, streak: Int, onSpeak: (String) -> Unit) {
    val fc = Flip.colors
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (lastKnown != null) {
                val bg = if (lastKnown) fc.knowContainer else fc.notYetContainer
                val fg = if (lastKnown) fc.onKnowContainer else fc.onNotYetContainer
                Row(
                    Modifier.clip(CircleShape).background(bg).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (lastKnown) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = fg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (lastKnown) "Known" else "In your box", style = MaterialTheme.typography.labelMedium, color = fg)
                }
            }
            Spacer(Modifier.weight(1f))
            if (lastKnown == true) MasteryDots(streak, dot = 9.dp)
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                card.word,
                style = if (card.word.length > 11) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PosChip(card.pos)
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = { onSpeak(card.word) },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                ) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Say it") }
            }
        }
        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                highlight(card.example, card.word, MaterialTheme.colorScheme.primary),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onSpeak(card.example) }) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read the example", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(card.clue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)
    }
}
