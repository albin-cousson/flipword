package fr.albin.flipword.render

import android.app.Application
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.test.core.app.ApplicationProvider
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.ui.SessionUi
import fr.albin.flipword.ui.components.StaticMotion
import fr.albin.flipword.ui.screens.SessionScreen
import fr.albin.flipword.ui.theme.FlipwordTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Real touch events on the session screen: a tap flips the card, and a drag past the threshold
 * throws the card and answers once it has flown off. The drag would fail if the card did not follow the finger (the old bug: the gesture
 * listened in the moving card's own coordinates and only saw a fraction of each move).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class GestureTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val looper get() = shadowOf(Looper.getMainLooper())

    private class Log { var peeks = 0; val answers = mutableListOf<Boolean>() }

    private fun screen(): Pair<View, Log> {
        StaticMotion.enabled = true
        val deck = Deck.load(app)
        val log = Log()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            var ses by remember { mutableStateOf(SessionUi(deck.cards.take(3))) }
            FlipwordTheme {
                SessionScreen(
                    ses, AppState(placementDone = true),
                    onAnswer = { k -> log.answers += k; ses = ses.copy(index = ses.index + 1, revealed = false) },
                    onSpeak = {}, onClose = {},
                    onPeek = { log.peeks++; ses = ses.copy(revealed = true) },
                )
            }
        }
        val root = activity.window.decorView
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, 1080, 2400)
        repeat(3) { looper.idle() }
        return root to log
    }

    private fun touch(root: View, action: Int, x: Float, y: Float, down: Long, t: Long) {
        val e = MotionEvent.obtain(down, t, action, x, y, 0)
        root.dispatchTouchEvent(e)
        e.recycle()
        looper.idle()
    }

    /** Lets the fly-off animation (220 ms) run to its end. */
    private fun settle() = repeat(30) { looper.idle(); Thread.sleep(20) }

    // The card's middle, clear of the hint button and the answer buttons.
    private val cx = 540f
    private val cy = 900f

    @Test fun `tapping the card flips it without answering`() {
        val (root, log) = screen()
        val t0 = SystemClock.uptimeMillis()
        touch(root, MotionEvent.ACTION_DOWN, cx, cy, t0, t0)
        touch(root, MotionEvent.ACTION_UP, cx, cy, t0, t0 + 60)
        repeat(3) { looper.idle() }
        assertEquals(1, log.peeks)
        assertTrue(log.answers.isEmpty())
    }

    @Test fun `tapping again flips the card back without answering`() {
        val (root, log) = screen()
        for (n in 0..2) {
            val t = SystemClock.uptimeMillis() + 1000L * n
            touch(root, MotionEvent.ACTION_DOWN, cx, cy, t, t)
            touch(root, MotionEvent.ACTION_UP, cx, cy, t, t + 60)
            repeat(3) { looper.idle() }
        }
        assertEquals(1, log.peeks)
        assertTrue(log.answers.isEmpty())
    }

    @Test fun `dragging right past the threshold answers I know`() {
        val (root, log) = screen()
        val t0 = SystemClock.uptimeMillis()
        touch(root, MotionEvent.ACTION_DOWN, cx, cy, t0, t0)
        // 480 px to the right in 12 steps — well past the 26 % threshold of a ~1000 px card
        for (i in 1..12) touch(root, MotionEvent.ACTION_MOVE, cx + 40f * i, cy, t0, t0 + 16L * i)
        touch(root, MotionEvent.ACTION_UP, cx + 480f, cy, t0, t0 + 16L * 13)
        settle()
        assertEquals(listOf(true), log.answers)
    }

    @Test fun `dragging left answers not yet, a short drag answers nothing`() {
        val (root, log) = screen()
        var t0 = SystemClock.uptimeMillis()
        touch(root, MotionEvent.ACTION_DOWN, cx, cy, t0, t0)
        for (i in 1..4) touch(root, MotionEvent.ACTION_MOVE, cx - 30f * i, cy, t0, t0 + 16L * i)
        touch(root, MotionEvent.ACTION_UP, cx - 120f, cy, t0, t0 + 80)
        settle()
        assertTrue("short drag must not answer", log.answers.isEmpty())
        t0 = SystemClock.uptimeMillis() + 1000
        touch(root, MotionEvent.ACTION_DOWN, cx, cy, t0, t0)
        for (i in 1..12) touch(root, MotionEvent.ACTION_MOVE, cx - 40f * i, cy, t0, t0 + 16L * i)
        touch(root, MotionEvent.ACTION_UP, cx - 480f, cy, t0, t0 + 16L * 13)
        settle()
        assertEquals(listOf(false), log.answers)
    }
}
