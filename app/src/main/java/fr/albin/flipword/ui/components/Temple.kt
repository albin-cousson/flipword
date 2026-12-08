package fr.albin.flipword.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.albin.flipword.data.Scheduler
import fr.albin.flipword.ui.theme.Flip
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/*
 * The expedition's hand-made material, all drawn in code: stone grain, carved chiselled frames,
 * the Maya stepped fret, the level pyramid, jungle leaves, fireflies and gems.
 */

/**
 * Speckled stone grain: a fixed scatter of light and dark flecks, rendered ONCE into a bitmap per
 * size (not re-drawn as thousands of circles every frame).
 */
fun Modifier.stoneGrain(seed: Int = 7, density: Float = 1f): Modifier = drawWithCache {
    val w = size.width.toInt().coerceAtLeast(1)
    val h = size.height.toInt().coerceAtLeast(1)
    val bmp = androidx.compose.ui.graphics.ImageBitmap(w, h)
    val canvas = androidx.compose.ui.graphics.Canvas(bmp)
    val paint = androidx.compose.ui.graphics.Paint()
    val rnd = Random(seed)
    val n = (w * h / 900f * density).toInt().coerceAtMost(3000)
    repeat(n) {
        paint.color = if (rnd.nextBoolean()) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.10f)
        canvas.drawCircle(Offset(rnd.nextFloat() * w, rnd.nextFloat() * h), 0.6f + rnd.nextFloat() * 1.6f, paint)
    }
    onDrawWithContent {
        drawContent()
        drawImage(bmp)
    }
}

/** Chiselled double border in gold with small square glyph studs in the corners. */
fun Modifier.carvedFrame(color: Color, cut: Dp = 22.dp, inset: Dp = 7.dp, strong: Boolean = false): Modifier = drawBehind {
    val c = cut.toPx()
    val i = inset.toPx()
    fun chamfer(off: Float, cc: Float) = Path().apply {
        moveTo(off + cc, off); lineTo(size.width - off - cc, off); lineTo(size.width - off, off + cc)
        lineTo(size.width - off, size.height - off - cc); lineTo(size.width - off - cc, size.height - off)
        lineTo(off + cc, size.height - off); lineTo(off, size.height - off - cc); lineTo(off, off + cc); close()
    }
    drawPath(chamfer(1.5f, c), color.copy(alpha = if (strong) 0.95f else 0.55f), style = Stroke(if (strong) 3.dp.toPx() else 1.5.dp.toPx()))
    drawPath(chamfer(i, (c - i * 0.6f).coerceAtLeast(2f)), color.copy(alpha = 0.28f), style = Stroke(1.dp.toPx()))
    val s = 5.dp.toPx()
    listOf(Offset(i + c * 0.55f, i + 2f), Offset(size.width - i - c * 0.55f - s, i + 2f)).forEach {
        drawRect(color.copy(alpha = 0.55f), topLeft = it, size = Size(s, s))
    }
}

/** A band of the Maya stepped fret (xicalcoliuhqui): stepped hooks marching along a line. */
@Composable
fun FretBand(modifier: Modifier, color: Color, unit: Dp = 6.dp) {
    Canvas(modifier.clipToBounds()) {
        val u = unit.toPx()
        val h = size.height
        val period = u * 6
        var x = 0f
        val path = Path()
        while (x < size.width + period) {
            // one motif: a step up, a hook, a step down — drawn as a single stroke
            path.moveTo(x, h - u * 0.5f)
            path.lineTo(x + u, h - u * 0.5f); path.lineTo(x + u, h - u * 1.5f); path.lineTo(x + u * 2, h - u * 1.5f)
            path.lineTo(x + u * 2, h - u * 2.5f); path.lineTo(x + u * 4, h - u * 2.5f); path.lineTo(x + u * 4, h - u * 1.5f)
            path.lineTo(x + u * 3, h - u * 1.5f)
            path.moveTo(x + u * 4, h - u * 0.5f); path.lineTo(x + period, h - u * 0.5f)
            x += period
        }
        drawPath(path, color, style = Stroke(u * 0.45f, cap = StrokeCap.Square))
    }
}

/**
 * The level as a stepped Maya pyramid: [steps] tiers, the learned share lights them in gold from
 * the base up; the temple on top glows once the level test is open ([doorOpen]).
 */
@Composable
fun TemplePyramid(progress: Float, doorOpen: Boolean, modifier: Modifier, steps: Int = 8, testAt: Float = 0.8f) {
    val gold = Flip.colors.gold
    val stone = Color.White.copy(alpha = 0.16f)
    val edge = Color.Black.copy(alpha = 0.25f)
    Canvas(modifier.semantics { contentDescription = "Temple ${(progress * 100).toInt()} percent climbed" }) {
        val w = size.width
        val h = size.height
        val shrineH = h * 0.2f
        val tierH = (h - shrineH) / steps
        val lit = progress / testAt * steps // tiers lit; the top tier completes at the test mark
        for (t in 0 until steps) {
            val inset = (w * 0.34f) * t / steps
            val y = h - (t + 1) * tierH
            val fill = (lit - t).coerceIn(0f, 1f)
            drawRect(stone, Offset(inset, y), Size(w - 2 * inset, tierH - 2f))
            if (fill > 0f) drawRect(gold.copy(alpha = 0.35f + 0.65f * fill), Offset(inset, y), Size((w - 2 * inset) * fill, tierH - 2f))
            drawLine(edge, Offset(inset, y + tierH - 2f), Offset(w - inset, y + tierH - 2f), 2f)
        }
        // central stairway
        val stairW = w * 0.12f
        for (t in 0 until steps) {
            val y = h - (t + 1) * tierH
            drawRect(Color.Black.copy(alpha = 0.18f), Offset(w / 2 - stairW / 2, y), Size(stairW, tierH - 2f))
        }
        // shrine with its door
        val shrineW = w * 0.26f
        val sx = w / 2 - shrineW / 2
        drawRect(if (doorOpen) gold else stone, Offset(sx, 0f), Size(shrineW, shrineH - 2f))
        drawRect(if (doorOpen) Color(0xFF2B1C02) else Color.Black.copy(alpha = 0.45f), Offset(w / 2 - shrineW * 0.18f, shrineH * 0.35f), Size(shrineW * 0.36f, shrineH * 0.65f - 2f))
        if (doorOpen) drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.45f), Color.Transparent), Offset(w / 2, shrineH * 0.5f), shrineW), shrineW, Offset(w / 2, shrineH * 0.5f))
    }
}

/** Monstera and palm-frond silhouettes at the edges of the screen. */
@Composable
fun JungleLeaves(modifier: Modifier, color: Color = Flip.colors.moss) {
    Canvas(modifier) {
        leaf(Offset(-size.width * 0.06f, size.height * 0.02f), size.width * 0.42f, 35f, color)
        leaf(Offset(size.width * 1.04f, size.height * 0.12f), size.width * 0.36f, 200f, color)
        frond(Offset(size.width * 1.02f, size.height * 0.95f), size.width * 0.5f, 235f, color)
        frond(Offset(-size.width * 0.02f, size.height * 0.78f), size.width * 0.4f, -40f, color)
    }
}

private fun DrawScope.leaf(at: Offset, len: Float, angle: Float, color: Color) {
    translate(at.x, at.y) {
        rotate(angle, pivot = Offset.Zero) {
            val p = Path().apply {
                moveTo(0f, 0f)
                cubicTo(len * 0.25f, -len * 0.42f, len * 0.8f, -len * 0.38f, len, 0f)
                cubicTo(len * 0.8f, len * 0.38f, len * 0.25f, len * 0.42f, 0f, 0f)
            }
            drawPath(p, color)
            // monstera slits
            for (k in 1..4) {
                val x = len * k / 5.2f
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(x, 0f), Offset(x + len * 0.12f, -len * 0.26f), len * 0.018f)
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(x, 0f), Offset(x + len * 0.12f, len * 0.26f), len * 0.018f)
            }
            drawLine(Color.Black.copy(alpha = 0.3f), Offset.Zero, Offset(len, 0f), len * 0.012f)
        }
    }
}

private fun DrawScope.frond(at: Offset, len: Float, angle: Float, color: Color) {
    translate(at.x, at.y) {
        rotate(angle, pivot = Offset.Zero) {
            drawLine(color, Offset.Zero, Offset(len, 0f), len * 0.02f)
            for (k in 1..9) {
                val x = len * k / 10f
                val l = len * 0.28f * (1f - k / 12f)
                drawLine(color, Offset(x, 0f), Offset(x + l * 0.5f, -l), len * 0.035f, cap = StrokeCap.Round)
                drawLine(color, Offset(x, 0f), Offset(x + l * 0.5f, l), len * 0.035f, cap = StrokeCap.Round)
            }
        }
    }
}

/** Slow-drifting, softly pulsing fireflies. Static dots when animations are off. */
@Composable
fun Fireflies(modifier: Modifier, count: Int = 14, seed: Int = 3) {
    val reduced = rememberReducedMotion() || StaticMotion.enabled
    val color = Flip.colors.firefly
    val pts = remember(seed, count) { Random(seed).let { r -> List(count) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat() * 6.28f, 0.6f + r.nextFloat()) } } }
    val t by if (reduced) remember { mutableFloatOf(0f) } else rememberInfiniteTransition(label = "fireflies")
        .animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    // Own layer: only the fireflies redraw each frame, not the stone and text around them.
    Canvas(modifier.graphicsLayer()) {
        pts.forEach { (x, y, ph, sp) ->
            val cx = size.width * x + cos(t * sp + ph) * 14.dp.toPx()
            val cy = size.height * y + sin(t * sp * 0.8f + ph) * 10.dp.toPx()
            val a = 0.25f + 0.55f * ((sin(t * 3 * sp + ph) + 1f) / 2f)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = a * 0.5f), Color.Transparent), Offset(cx, cy), 9.dp.toPx()), 9.dp.toPx(), Offset(cx, cy))
            drawCircle(color.copy(alpha = a), 1.6.dp.toPx(), Offset(cx, cy))
        }
    }
}

/** Screenshot tests switch looping ambient motion off so the frame can settle. */
object StaticMotion {
    @Volatile var enabled = false
}

private fun mutableFloatOf(v: Float) = androidx.compose.runtime.mutableFloatStateOf(v)

/** Three cut gems instead of dots: one per "I know" on a different day. */
@Composable
fun GemRow(streak: Int, modifier: Modifier = Modifier, gem: Dp = 11.dp) {
    val filled = streak.coerceIn(0, Scheduler.LEARNED_AT)
    val on = Flip.colors.know
    val off = Color.White.copy(alpha = 0.14f)
    Row(
        modifier.semantics { contentDescription = if (filled >= Scheduler.LEARNED_AT) "Treasure: learned" else "$filled of 3 gems" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(Scheduler.LEARNED_AT) { i ->
            Canvas(Modifier.size(gem)) {
                val s = min(size.width, size.height)
                val p = Path().apply {
                    moveTo(s * 0.5f, 0f); lineTo(s, s * 0.38f); lineTo(s * 0.5f, s); lineTo(0f, s * 0.38f); close()
                }
                drawPath(p, if (i < filled) on else off)
                if (i < filled) drawLine(Color.White.copy(alpha = 0.55f), Offset(s * 0.28f, s * 0.36f), Offset(s * 0.5f, s * 0.14f), s * 0.1f)
            }
        }
    }
}

/** A night-jungle backdrop: leaves in the corners, fireflies, stone grain over everything. */
@Composable
fun JungleBackdrop(modifier: Modifier = Modifier, fireflies: Boolean = true) {
    Box(modifier) {
        JungleLeaves(Modifier.fillMaxSize())
        if (fireflies) Fireflies(Modifier.fillMaxSize())
    }
}

/** Soft torchlight: a warm radial glow, for hero moments. */
fun Modifier.torchGlow(color: Color, center: Offset? = null, radiusFactor: Float = 0.7f): Modifier = drawBehind {
    val c = center ?: Offset(size.width / 2, size.height * 0.3f)
    drawRect(Brush.radialGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), c, size.maxDimension * radiusFactor))
}

@Suppress("unused")
private fun DrawScope.roundRect(color: Color, tl: Offset, sz: Size, r: Float) = drawRoundRect(color, tl, sz, CornerRadius(r, r))
