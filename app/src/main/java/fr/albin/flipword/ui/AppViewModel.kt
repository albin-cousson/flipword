package fr.albin.flipword.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.BlockScore
import fr.albin.flipword.data.Card
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.Pos
import fr.albin.flipword.data.LevelTests
import fr.albin.flipword.data.Scheduler
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.data.Store
import fr.albin.flipword.data.TestAnswer
import fr.albin.flipword.data.TestItem
import fr.albin.flipword.data.TestKind
import fr.albin.flipword.data.ThemeMode
import fr.albin.flipword.reminder.Reminders
import fr.albin.flipword.speech.Speaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

enum class Tab { LEARN, WORDS, ME }

/**
 * A study session in progress. Answers are saved the moment they are given. Each word shows up
 * once: a "not yet" comes back on a later day, not later in the same session.
 */
data class SessionUi(
    val queue: List<Card>,
    val index: Int = 0,
    val revealed: Boolean = false,
    val finalAnswers: Map<String, Boolean> = emptyMap(),
    val learnedNow: List<Card> = emptyList(),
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

    private val baseDeck = MutableStateFlow<Deck?>(null)

    val state: StateFlow<AppState?> = store.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The built-in deck plus the words added by hand. */
    val deck: StateFlow<Deck?> = combine(baseDeck, state.map { it?.mine }.distinctUntilChanged()) { d, mine -> d?.withMine(mine.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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
        viewModelScope.launch { baseDeck.value = withContext(Dispatchers.IO) { Deck.load(app) } }
    }

    fun refreshDay() { _today.value = LocalDate.now().toEpochDay() }

    fun selectTab(tab: Tab) { _tab.value = tab }

    fun openBox(known: Boolean) {
        _wordsKnown.value = known
        _tab.value = Tab.WORDS
    }

    fun setWordsKnown(known: Boolean) { _wordsKnown.value = known }

    // ---- Study session -------------------------------------------------------------------------

    /**
     * Today's cards: the daily goal, all different words. A session stopped halfway goes on later
     * with the cards that are left. Once the goal is done, each call starts a new round of the same
     * size, with words not seen today.
     */
    fun startSession() {
        val deck = this.deck.value ?: return
        val s = state.value ?: return
        refreshDay()
        val today = _today.value
        val remaining = SessionBuilder.roundLeft(s.answeredOn(today), s.goal).takeIf { it > 0 } ?: s.goal
        val queue = SessionBuilder.build(deck, s.progress, s.level, today, remaining, seed = System.nanoTime())
        if (queue.isEmpty()) {
            _messages.tryEmit("You've seen every word of ${s.level.name}. Take the level test to unlock new ones!")
            return
        }
        _session.value = SessionUi(queue)
    }

    /** Swipe or button: the answer is saved and the next card comes up at once (Tinder-style). */
    fun answer(known: Boolean) {
        val ses = _session.value ?: return
        val card = ses.card ?: return
        val s = state.value ?: return
        val today = _today.value
        val before = s.progress[card.id]
        val after = Scheduler.answer(before, card.id, known, today)
        viewModelScope.launch { store.saveAnswer(after, today) }
        val newlyLearned = after.learned && before?.learned != true
        val i = ses.index + 1
        _session.value = ses.copy(
            index = i,
            revealed = false,
            finished = i >= ses.queue.size,
            finalAnswers = ses.finalAnswers + (card.id to known),
            learnedNow = if (newlyLearned) ses.learnedNow + card else ses.learnedNow,
        )
        if (s.autoSpeak && !ses.revealed) speaker.speak(card.word)
    }

    /** A tap on the card: flip it to see the word before answering. */
    fun peek() {
        val ses = _session.value ?: return
        val card = ses.card ?: return
        if (ses.revealed) return
        _session.value = ses.copy(revealed = true)
        if (state.value?.autoSpeak == true) speaker.speak(card.word)
    }

    fun closeSession() { _session.value = null }

    fun speak(text: String) = speaker.speak(text)

    // ---- Tests ---------------------------------------------------------------------------------

    fun startPlacement() {
        val deck = this.deck.value ?: return
        rnd = Random(System.nanoTime())
        usedPseudo = mutableSetOf()
        val start = LevelTests.PLACEMENT_START
        val block = LevelTests.placementBlock(deck, start, rnd, usedPseudo)
        _testResult.value = null
        _test.value = TestUi(TestKind.PLACEMENT, from = state.value?.level ?: Level.A1, level = start, items = block.items)
    }

    fun startLevelUp() {
        val deck = this.deck.value ?: return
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

    fun answerGap(word: String) {
        val t = _test.value ?: return
        val item = t.item as? TestItem.Gap ?: return
        advance(t, TestAnswer.Gap(item, word))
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
        val deck = this.deck.value ?: return
        val nextLevel = t.level.next
        if (t.kind == TestKind.PLACEMENT) {
            val following = LevelTests.nextPlacementLevel(scores)
            if (following != null) {
                val block = LevelTests.placementBlock(deck, following, rnd, usedPseudo)
                _test.value = t.copy(level = following, items = t.items + block.items, index = index, answers = answers, scores = scores, blockStart = index)
                return
            }
        }
        val result = when (t.kind) {
            TestKind.PLACEMENT -> LevelTests.placement(scores)
            TestKind.LEVEL_UP -> if (passed) nextLevel ?: t.level else t.level
        }
        val today = _today.value
        if (t.kind == TestKind.LEVEL_UP) {
            viewModelScope.launch { if (passed) { if (nextLevel != null) store.setLevel(nextLevel, today) } else store.markTestFailed(today) }
        }
        _testResult.value = TestResult(t.kind, t.from, result, passed, scores.sortedBy { it.level })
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

    /**
     * Adds a word by hand from Finds, into the Map ([known] = false) or the Treasure. A word that
     * is already in the deck but not seen yet goes in the box as it is. Returns the problem to show
     * in the dialog, or null once the word is saved.
     */
    fun addWord(word: String, pos: Pos, clue: String, example: String, french: String, known: Boolean): String? {
        val deck = this.deck.value ?: return "The deck is still loading. Try again in a second."
        val s = state.value ?: return "The deck is still loading. Try again in a second."
        val w = word.trim()
        val today = _today.value
        val existing = deck.find(w)
        val saved: String
        if (existing != null) {
            if (existing.id in s.progress) return "\"${existing.word}\" is already in your finds."
            viewModelScope.launch { store.addWord(null, Scheduler.added(existing.id, known, today)) }
            saved = existing.word
        } else {
            val card = Card(
                id = Card.MINE_PREFIX + w.lowercase(), word = w, pos = pos, level = s.level,
                clue = clue.trim(), example = example.trim(), french = french.trim(),
            )
            viewModelScope.launch { store.addWord(card, Scheduler.added(card.id, known, today)) }
            saved = w
        }
        _wordsKnown.value = known
        _messages.tryEmit(if (known) "\"$saved\" is in your treasure." else "\"$saved\" is on your map. It comes in your next session.")
        return null
    }

    fun removeWord(card: Card) {
        viewModelScope.launch { store.removeWord(card.id) }
        _messages.tryEmit("\"${card.word}\" is removed.")
    }

    fun setGoal(goal: Int) = viewModelScope.launch { store.setGoal(goal.coerceIn(5, 50)) }
    fun setAutoSpeak(on: Boolean) = viewModelScope.launch { store.setAutoSpeak(on) }
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { store.setTheme(mode) }

    fun setReminder(on: Boolean, minutes: Int) {
        viewModelScope.launch { store.setReminder(on, minutes) }
        Reminders.schedule(getApplication(), on, minutes)
    }

    fun resetProgress() {
        refreshDay()
        viewModelScope.launch { store.resetProgress(_today.value) }
        _session.value = null
        _tab.value = Tab.LEARN
    }

    override fun onCleared() {
        runCatching { speaker.shutdown() }
    }
}
