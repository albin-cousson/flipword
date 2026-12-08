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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Card
import fr.albin.flipword.ui.theme.Flip
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The deck: the current card on top of two blank ones. Like Tinder: swipe right = "I know", left =
 * "Not yet", and the card flies off at once, answered. A tap before that flips it to check the word.
 * The answer buttons below the deck throw the card the same way ([fling]).
 * Every gesture has a button twin (below the deck) and a TalkBack custom action.
 */
private const val STACK_PEEK = 12

@Composable
fun CardDeck(
    card: Card,
    cardKey: Any,
    behind: Int,
    revealed: Boolean,
    streak: Int,
    onAnswer: (Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    /** Set by the answer buttons: +1 throws the card right ("I know"), -1 left ("Not yet"). */
    fling: Int,
    modifier: Modifier = Modifier,
    onPeek: () -> Unit = {},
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
                    .shadow(6.dp, MaterialTheme.shapes.extraLarge)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(if (i == 1) Flip.colors.stoneLight else Flip.colors.stone)
                    .carvedFrame(Flip.colors.gold.copy(alpha = 0.35f)),
            )
        }
        androidx.compose.runtime.key(cardKey) {
            Box(Modifier.fillMaxSize().padding(bottom = (STACK_PEEK * 2).dp)) {
                SwipeableCard(card, widthPx, revealed, streak, reduced, onAnswer, onPeek, onSpeak, fling)
            }
        }
    }
}

@Composable
private fun SwipeableCard(
    card: Card,
    widthPx: Float,
    revealed: Boolean,
    streak: Int,
    reduced: Boolean,
    onAnswer: (Boolean) -> Unit,
    onPeek: () -> Unit,
    onSpeak: (String) -> Unit,
    fling: Int,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val threshold = widthPx * 0.26f
    var armed by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }
    var french by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    // Which face shows. Once revealed, a tap turns the card over and back.
    var showBack by remember(revealed) { mutableStateOf(revealed) }

    val flip by animateFloatAsState(
        targetValue = if (showBack) 180f else 0f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "flip",
    )

    fun settle() = scope.launch {
        launch { offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
        offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }

    /** The answer: the card leaves the way it went, then the next one comes up. */
    fun flyOff(known: Boolean) {
        if (leaving) return
        leaving = true
        scope.launch {
            if (!reduced) offsetX.animateTo((if (known) 1f else -1f) * widthPx * 1.4f, tween(220))
            onAnswer(known)
        }
    }

    LaunchedEffect(fling) { if (fling != 0) flyOff(fling > 0) }

    val know = Flip.colors.know
    val notYet = Flip.colors.notYet
    val x = offsetX.value
    val progress = (x / threshold).coerceIn(-1f, 1f)
    // Drag deltas are applied the moment they arrive, so the card stays glued to the finger.
    fun follow(dx: Float, dy: Float) = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        offsetX.snapTo(offsetX.value + dx)
        offsetY.snapTo(offsetY.value + dy * 0.35f)
    }

    // The gesture area never moves. (It used to sit on the moving card itself: its coordinates
    // shifted with each step of the drag, so the card only followed a fraction of the finger.)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(revealed) {
                detectTapGestures(onTap = { if (!revealed) onPeek() else showBack = !showBack })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        armed = false
                        val dx = offsetX.value
                        if (abs(dx) > threshold) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            flyOff(dx > 0)
                        } else settle()
                    },
                    onDragCancel = { armed = false; settle() },
                ) { change, drag ->
                    change.consume()
                    if (leaving) return@detectDragGestures
                    follow(drag.x, drag.y)
                    val over = abs(offsetX.value + drag.x) > threshold
                    if (over != armed) {
                        armed = over
                        if (over) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            .semantics {
                contentDescription = if (!revealed) "Clue, ${card.pos.label}: ${card.front}. Double tap to flip."
                else "The word is ${card.word}, ${card.pos.label}. In French: ${card.french}. Did you know it?"
                customActions = listOf(
                    CustomAccessibilityAction("I know") { flyOff(true); true },
                    CustomAccessibilityAction("Not yet") { flyOff(false); true },
                )
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .graphicsLayer {
                    rotationZ = offsetX.value / 24f
                    rotationY = flip
                    cameraDistance = 14f * density
                }
                .shadow(if (abs(x) > 1f) 18.dp else 10.dp, MaterialTheme.shapes.extraLarge, ambientColor = MaterialTheme.colorScheme.primary, spotColor = MaterialTheme.colorScheme.primary)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Brush.verticalGradient(listOf(Flip.colors.stoneLight, Flip.colors.card, Flip.colors.stoneDark)))
                .stoneGrain(seed = card.word.length)
                .carvedFrame(Flip.colors.gold),
        ) {
            if (flip <= 90f) {
                CardFront(card, hint, french, onHint = { hint = true }, onFrench = { french = true })
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    CardBack(card, streak, onSpeak)
                }
            }
        }
        // Swipe stamps ride on the card but are never mirrored by the flip.
        Box(
            Modifier.fillMaxSize()
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .graphicsLayer { rotationZ = offsetX.value / 24f },
        ) {
            Stamp("FOUND", know, visible = progress > 0.08f, alpha = progress, left = true)
            Stamp("NOT YET", notYet, visible = progress < -0.08f, alpha = -progress, left = false)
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
private fun CardFront(card: Card, hint: Boolean, french: Boolean, onHint: () -> Unit, onFrench: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosChip(card.pos)
            Spacer(Modifier.weight(1f))
            LevelTag(card.level)
        }
        Spacer(Modifier.weight(1f))
        Text("DECIPHER THE WORD", style = MaterialTheme.typography.labelSmall, color = Flip.colors.gold.copy(alpha = 0.85f))
        Spacer(Modifier.height(10.dp))
        Text(card.front, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.weight(1.3f))
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (hint) {
                    Text(
                        card.pattern,
                        style = MaterialTheme.typography.titleLarge,
                        color = Flip.colors.gold,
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
            // The French is already the front when a hand-added word has no clue.
            if (card.french.isNotBlank() && card.clue.isNotBlank()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (french) {
                        FrenchLine(card.french)
                    } else {
                        TextButton(onClick = onFrench) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("In French")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBack(card: Card, streak: Int, onSpeak: (String) -> Unit) {
    val fc = Flip.colors
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("DID YOU KNOW IT?", style = MaterialTheme.typography.labelSmall, color = fc.gold)
            Spacer(Modifier.weight(1f))
            if (streak > 0) MasteryDots(streak, dot = 9.dp)
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                card.word,
                style = if (card.word.length > 10) MaterialTheme.typography.displaySmall.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize * 0.85f) else MaterialTheme.typography.displayMedium,
                color = Flip.colors.gold,
                textAlign = TextAlign.Center,
            )
            if (card.french.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                FrenchLine(card.french)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PosChip(card.pos)
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = { onSpeak(card.word) },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Flip.colors.gold.copy(alpha = 0.18f), contentColor = Flip.colors.gold),
                ) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Say it") }
            }
        }
        Spacer(Modifier.weight(1f))
        // A hand-added word may have no example or no clue.
        if (card.example.isNotBlank() || card.clue.isNotBlank()) {
            FretBand(Modifier.fillMaxWidth().height(14.dp), Flip.colors.gold.copy(alpha = 0.35f), unit = 3.dp)
            Spacer(Modifier.height(16.dp))
        }
        if (card.example.isNotBlank()) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    highlight(card.example, card.word, Flip.colors.gold),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onSpeak(card.example) }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read the example", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (card.clue.isNotBlank()) {
            Text(card.clue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)
        }
    }
}
