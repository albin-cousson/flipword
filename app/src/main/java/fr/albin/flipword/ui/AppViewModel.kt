package fr.albin.flipword.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.BlockScore
import fr.albin.flipword.data.Card
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.LevelTests
import fr.albin.flipword.data.Scheduler
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.data.Store
import fr.albin.flipword.data.TestAnswer
import fr.albin.flipword.data.TestItem
import fr.albin.flipword.data.TestKind
import fr.albin.flipword.data.ThemeMode
import fr.albin.flipword.data.WordProgress
import fr.albin.flipword.reminder.Reminders
import fr.albin.flipword.speech.Speaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

enum class Tab { LEARN, WORDS, ME }

/** A study session in progress. Answers are saved the moment they are given. */
data class SessionUi(
    val queue: List<Card>,
    val index: Int = 0,
    val revealed: Boolean = false,
    val lastKnown: Boolean? = null,
    val before: WordProgress? = null,
    val corrected: Boolean = false,
    val finalAnswers: Map<String, Boolean> = emptyMap(),
    val learnedNow: List<Card> = emptyList(),
    val requeued: Set<String> = emptySet(),
    val finished: Boolean = false,
) {
    val card: Card? get() = queue.getOrNull(index)
    val knownCount: Int get() = finalAnswers.count { it.value }
    val notYetCount: Int get() = finalAnswers.count { !it.value }
}

data class TestUi(
    val kind: TestKind,
    val from: Level,
    val level: Level,
    val items: List<TestItem>,
    val index: Int = 0,
    val answers: List<TestAnswer> = emptyList(),
    val scores: List<BlockScore> = emptyList(),
    val blockStart: Int = 0,
) {
    val item: TestItem? get() = items.getOrNull(index)
    val blockProgress: Float get() = (index - blockStart).toFloat() / (items.size - blockStart).coerceAtLeast(1)
}

data class TestResult(val kind: TestKind, val from: Level, val result: Level, val passed: Boolean, val scores: List<BlockScore>)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = Store(app)
    val speaker by lazy { Speaker(app) }

    private val _deck = MutableStateFlow<Deck?>(null)
    val deck: StateFlow<Deck?> = _deck.asStateFlow()

    val state: StateFlow<AppState?> = store.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _today = MutableStateFlow(LocalDate.now().toEpochDay())
    val today: StateFlow<Long> = _today.asStateFlow()

    private val _tab = MutableStateFlow(Tab.LEARN)
    val tab: StateFlow<Tab> = _tab.asStateFlow()

    /** Which box the Words tab opens on (true = Known). */
    private val _wordsKnown = MutableStateFlow(false)
    val wordsKnown: StateFlow<Boolean> = _wordsKnown.asStateFlow()

    private val _session = MutableStateFlow<SessionUi?>(null)
    val session: StateFlow<SessionUi?> = _session.asStateFlow()

    private val _test = MutableStateFlow<TestUi?>(null)
    val test: StateFlow<TestUi?> = _test.asStateFlow()

    private val _testResult = MutableStateFlow<TestResult?>(null)
    val testResult: StateFlow<TestResult?> = _testResult.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    private var usedPseudo = mutableSetOf<String>()
    private var rnd = Random(System.nanoTime())

    init {
        viewModelScope.launch { _deck.value = withContext(Dispatchers.IO) { Deck.load(app) } }
    }

    fun refreshDay() { _today.value = LocalDate.now().toEpochDay() }

    fun selectTab(tab: Tab) { _tab.value = tab }

    fun openBox(known: Boolean) {
        _wordsKnown.value = known
        _tab.value = Tab.WORDS
    }

    fun setWordsKnown(known: Boolean) { _wordsKnown.value = known }

    // ---- Study session -------------------------------------------------------------------------

    /** [extra] = "keep going": 10 more cards after the goal, new words allowed past the daily cap. */
    fun startSession(extra: Boolean = false) {
        val deck = _deck.value ?: return
        val s = state.value ?: return
        refreshDay()
        val today = _today.value
        val remaining = s.goal - s.answeredOn(today)
        val keepGoing = extra || remaining <= 0
        val size = if (keepGoing) 10 else remaining
        val maxNew = if (keepGoing) size else (SessionBuilder.newCap(s.goal) - SessionBuilder.newIntroducedOn(s.progress, today)).coerceAtLeast(0)
        var queue = SessionBuilder.build(deck, s.progress, s.level, today, size, maxNew, seed = System.nanoTime())
        if (queue.isEmpty() && !keepGoing) queue = SessionBuilder.build(deck, s.progress, s.level, today, size, size, seed = System.nanoTime())
        if (queue.isEmpty()) {
            _messages.tryEmit("You've seen every word of ${s.level.name}. Take the level test to unlock new ones!")
            return
        }
        _session.value = SessionUi(queue)
    }

    fun answer(known: Boolean) {
        val ses = _session.value ?: return
        val card = ses.card ?: return
        if (ses.revealed) return
        val s = state.value ?: return
        val today = _today.value
        val before = s.progress[card.id]
        val after = Scheduler.answer(before, card.id, known, today)
        viewModelScope.launch { store.saveAnswer(after, today) }
        val newlyLearned = after.learned && before?.learned != true
        _session.value = ses.copy(
            revealed = true,
            lastKnown = known,
            before = before,
            corrected = false,
            finalAnswers = ses.finalAnswers + (card.id to known),
            learnedNow = if (newlyLearned) ses.learnedNow + card else ses.learnedNow,
        ).let { if (!known) requeue(it, card) else it }
        if (s.autoSpeak) speaker.speak(card.word)
    }

    /** "Oops, I was wrong" after an "I know": the answer becomes "I don't know". */
    fun correct() {
        val ses = _session.value ?: return
        val card = ses.card ?: return
        if (!ses.revealed || ses.lastKnown != true || ses.corrected) return
        val today = _today.value
        val fixed = Scheduler.correct(ses.before, card.id, today)
        viewModelScope.launch { store.saveAnswer(fixed, today, countsAsAnswer = false) }
        _session.value = requeue(
            ses.copy(
                lastKnown = false,
                corrected = true,
                finalAnswers = ses.finalAnswers + (card.id to false),
                learnedNow = ses.learnedNow.filterNot { it.id == card.id },
            ),
            card,
        )
    }

    /** A word you did not know comes back once, a few cards later, in the same session. */
    private fun requeue(ses: SessionUi, card: Card): SessionUi {
        if (card.id in ses.requeued) return ses
        val at = (ses.index + 4).coerceAtMost(ses.queue.size)
        val q = ses.queue.toMutableList().apply { add(at, card) }
        return ses.copy(queue = q, requeued = ses.requeued + card.id)
    }

    fun next() {
        val ses = _session.value ?: return
        if (!ses.revealed) return
        val i = ses.index + 1
        _session.value = if (i >= ses.queue.size) ses.copy(finished = true) else ses.copy(index = i, revealed = false, lastKnown = null, before = null, corrected = false)
    }

    fun closeSession() { _session.value = null }

    fun speak(text: String) = speaker.speak(text)

    // ---- Tests ---------------------------------------------------------------------------------

    fun startPlacement() {
        val deck = _deck.value ?: return
        rnd = Random(System.nanoTime())
        usedPseudo = mutableSetOf()
        val block = LevelTests.placementBlock(deck, Level.A1, rnd, usedPseudo)
        _testResult.value = null
        _test.value = TestUi(TestKind.PLACEMENT, from = state.value?.level ?: Level.A1, level = Level.A1, items = block.items)
    }

    fun startLevelUp() {
        val deck = _deck.value ?: return
        val level = state.value?.level ?: return
        rnd = Random(System.nanoTime())
        val block = LevelTests.levelUpBlock(deck, level, rnd)
        _testResult.value = null
        _test.value = TestUi(TestKind.LEVEL_UP, from = level, level = level, items = block.items)
    }

    fun answerYesNo(yes: Boolean) {
        val t = _test.value ?: return
        val item = t.item as? TestItem.YesNo ?: return
        advance(t, TestAnswer.YesNo(item, yes))
    }

    fun answerChoice(word: String) {
        val t = _test.value ?: return
        val item = t.item as? TestItem.Choice ?: return
        advance(t, TestAnswer.Choice(item, word))
    }

    private fun advance(t: TestUi, a: TestAnswer) {
        val answers = t.answers + a
        val index = t.index + 1
        if (index < t.items.size) {
            _test.value = t.copy(index = index, answers = answers)
            return
        }
        val score = LevelTests.score(t.level, answers)
        val scores = t.scores + score
        val passed = LevelTests.passes(t.kind, score)
        val deck = _deck.value ?: return
        val nextLevel = t.level.next
        if (t.kind == TestKind.PLACEMENT && passed && nextLevel != null) {
            val block = LevelTests.placementBlock(deck, nextLevel, rnd, usedPseudo)
            _test.value = t.copy(level = nextLevel, items = t.items + block.items, index = index, answers = answers, scores = scores, blockStart = index)
            return
        }
        val result = when (t.kind) {
            TestKind.PLACEMENT -> LevelTests.placement(scores)
            TestKind.LEVEL_UP -> if (passed) nextLevel ?: t.level else t.level
        }
        val today = _today.value
        if (t.kind == TestKind.LEVEL_UP) {
            viewModelScope.launch { if (passed) { if (nextLevel != null) store.setLevel(nextLevel, today) } else store.markTestFailed(today) }
        }
        _testResult.value = TestResult(t.kind, t.from, result, passed, scores)
        _test.value = null
    }

    fun cancelTest() { _test.value = null }

    /** Confirms the placement result (or a level picked by hand) and enters the app. */
    fun acceptLevel(level: Level) {
        val today = _today.value
        viewModelScope.launch { store.setLevel(level, today, placement = true) }
        _testResult.value = null
        _tab.value = Tab.LEARN
    }

    fun dismissResult() { _testResult.value = null }

    // ---- Words & settings ----------------------------------------------------------------------

    fun sendBack(card: Card) {
        viewModelScope.launch { store.sendBack(card.id, _today.value) }
        _messages.tryEmit("\"${card.word}\" is back in your To learn box.")
    }

    fun setGoal(goal: Int) = viewModelScope.launch { store.setGoal(goal) }
    fun setAutoSpeak(on: Boolean) = viewModelScope.launch { store.setAutoSpeak(on) }
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { store.setTheme(mode) }

    fun setReminder(on: Boolean, minutes: Int) {
        viewModelScope.launch { store.setReminder(on, minutes) }
        Reminders.schedule(getApplication(), on, minutes)
    }

    fun resetProgress() {
        viewModelScope.launch { store.resetProgress() }
        _session.value = null
        _tab.value = Tab.LEARN
    }

    override fun onCleared() {
        runCatching { speaker.shutdown() }
    }
}
