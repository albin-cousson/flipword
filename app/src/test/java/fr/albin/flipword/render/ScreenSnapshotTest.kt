package fr.albin.flipword.render

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.LevelEvent
import fr.albin.flipword.data.LevelTests
import fr.albin.flipword.data.ThemeMode
import fr.albin.flipword.data.WordProgress
import fr.albin.flipword.ui.AppViewModel
import fr.albin.flipword.ui.SessionUi
import fr.albin.flipword.ui.TestResult
import fr.albin.flipword.ui.TestUi
import fr.albin.flipword.data.TestKind
import fr.albin.flipword.data.BlockScore
import fr.albin.flipword.ui.screens.HomeScreen
import fr.albin.flipword.ui.screens.MeScreen
import fr.albin.flipword.ui.screens.SessionScreen
import fr.albin.flipword.ui.screens.SummaryScreen
import fr.albin.flipword.ui.screens.TestResultScreen
import fr.albin.flipword.ui.screens.TestScreen
import fr.albin.flipword.ui.screens.WelcomeScreen
import fr.albin.flipword.ui.screens.WordsScreen
import fr.albin.flipword.ui.theme.FlipwordTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

/** Screenshots of every screen at phone size → app/build/renders/screen_*.png (no emulator here). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class ScreenSnapshotTest {
    private val out = File("build/renders").apply { mkdirs() }
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val deck by lazy { Deck.load(app) }
    private val today = LocalDate.now().toEpochDay()

    /** A learner at B1 after a few weeks: mixed boxes, a 5-day streak, 8 cards done today. */
    private fun state(theme: ThemeMode = ThemeMode.DARK): AppState {
        val rnd = Random(7)
        val progress = mutableMapOf<String, WordProgress>()
        deck.byLevel[Level.B1]!!.take(150).forEach { c ->
            val streak = listOf(0, 1, 2, 3, 3, 3, 4).random(rnd)
            progress[c.id] = WordProgress(c.id, streak, streak > 0, today + rnd.nextLong(-1, 5), today - 1, today - 20, 3, if (streak == 0) 1 else 0)
        }
        deck.byLevel[Level.A2]!!.take(40).forEach { c -> progress[c.id] = WordProgress(c.id, 4, true, today + 15, today - 6, today - 40, 4, 0) }
        val activity = (1..5).associate { (today - it) to 20 + it } + (today to 8)
        return AppState(
            placementDone = true, level = Level.B1, progress = progress, activity = activity, goal = 20, theme = theme,
            history = listOf(LevelEvent(today - 40, Level.A2), LevelEvent(today - 18, Level.B1)), totalAnswers = 612,
        )
    }

    private fun snap(name: String, theme: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
        fr.albin.flipword.ui.components.StaticMotion.enabled = true
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { FlipwordTheme(theme, content) }
        val looper = shadowOf(Looper.getMainLooper())
        repeat(4) { looper.idle(); Thread.sleep(300) }
        val root = activity.window.decorView
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, 1080, 2400)
        looper.idle()
        val bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File(out, "screen_$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    private fun card(word: String) = deck.cards.first { it.word == word }

    @Test fun launcherIcon() {
        val d = app.getDrawable(fr.albin.flipword.R.mipmap.ic_launcher)!!
        val bmp = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, 432, 432)
        d.draw(Canvas(bmp))
        File(out, "icon.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun welcome() = snap("welcome") { WelcomeScreen(onStart = {}) }

    @Test fun home() {
        val s = state()
        snap("home") { HomeScreen(s, deck, today, {}, {}, {}) }
        snap("home_dark", ThemeMode.DARK) { HomeScreen(s, deck, today, {}, {}, {}) }
    }

    @Test fun session() {
        val s = state()
        val q = listOf(card("curious"), card("afford"), card("rescue"))
        snap("session_front") { SessionScreen(SessionUi(q), s, {}, {}, {}) }
        snap("session_peek") { SessionScreen(SessionUi(q, revealed = true), s, {}, {}, {}) }
        snap("session_peek_dark", ThemeMode.DARK) { SessionScreen(SessionUi(q, 1, revealed = true), s, {}, {}, {}) }
    }

    @Test fun summary() {
        val s = state()
        val ses = SessionUi(listOf(card("curious")), finished = true, finalAnswers = mapOf("a" to true, "b" to true, "c" to false),
            learnedNow = listOf(card("curious"), card("afford"), card("stubborn")))
        snap("summary") { SummaryScreen(ses, s, deck, today, {}, {}, {}) }
    }

    @Test fun words() {
        val s = state()
        snap("words_known") { WordsScreen(s, deck, today, true, {}, {}, {}) }
        snap("words_tolearn") { WordsScreen(s, deck, today, false, {}, {}, {}) }
    }

    @Test fun tests() {
        val block = LevelTests.placementBlock(deck, Level.A2, Random(3), mutableSetOf())
        val yesNo = block.items.indexOfFirst { it is fr.albin.flipword.data.TestItem.YesNo }
        val choice = block.items.indexOfFirst { it is fr.albin.flipword.data.TestItem.Choice }
        snap("test_yesno") { TestScreen(TestUi(TestKind.PLACEMENT, Level.A1, Level.A2, block.items, index = yesNo), {}, {}, {}, false, {}, {}, {}) }
        snap("test_choice") { TestScreen(TestUi(TestKind.PLACEMENT, Level.A1, Level.A2, block.items, index = choice), {}, {}, {}, false, {}, {}, {}) }
        val gap = block.items.indexOfFirst { it is fr.albin.flipword.data.TestItem.Gap }
        snap("test_gap") { TestScreen(TestUi(TestKind.PLACEMENT, Level.A1, Level.A2, block.items, index = gap), {}, {}, {}, false, {}, {}, {}) }
        val scores = listOf(BlockScore(Level.A1, 1f, 0f, 1f, 1f), BlockScore(Level.A2, 0.83f, 0f, 1f, 0.67f), BlockScore(Level.B1, 0.5f, 0.25f, 0.5f, 0.33f))
        snap("result_placement") { TestResultScreen(TestResult(TestKind.PLACEMENT, Level.A1, Level.B1, false, scores), {}, {}, {}) }
        snap("result_levelup") { TestResultScreen(TestResult(TestKind.LEVEL_UP, Level.B1, Level.B2, true, listOf(BlockScore(Level.B1, 0.92f, 0f, 1f, 0.8f))), {}, {}, {}) }
    }

    @Test fun me() {
        val s = state()
        val vm = AppViewModel(app)
        snap("me") { MeScreen(s, deck, today, vm) }
    }
}
