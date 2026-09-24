package fr.albin.flipword.data

import kotlin.random.Random

/** One question of a test. */
sealed interface TestItem {
    val level: Level

    /** "Do you know this word?" — [real] is false for an invented word. */
    data class YesNo(val word: String, val real: Boolean, override val level: Level) : TestItem

    /** The card's clue, and four words to choose from. */
    data class Choice(val card: Card, val options: List<String>, override val level: Level) : TestItem
}

/** A block of questions for one level; the placement test chains blocks until one fails. */
data class TestBlock(val level: Level, val items: List<TestItem>)

sealed interface TestAnswer {
    data class YesNo(val item: TestItem.YesNo, val saidYes: Boolean) : TestAnswer
    data class Choice(val item: TestItem.Choice, val picked: String) : TestAnswer {
        val correct: Boolean get() = picked == item.card.word
    }
}

enum class TestKind { PLACEMENT, LEVEL_UP }

data class BlockScore(val level: Level, val hitRate: Float, val falseAlarmRate: Float, val choiceRate: Float) {
    /** 60 % vocabulary size (hits minus false alarms, the classic h − f correction) + 40 % meaning. */
    val score: Float get() = 0.6f * (hitRate - falseAlarmRate).coerceAtLeast(0f) + 0.4f * choiceRate
}

/**
 * Vocabulary tests, built on Meara's Yes/No method (as used by X-Lex / LexTALE): real words from the
 * CEFR-J lists mixed with invented words, scored as hits − false alarms, plus a few clue → word
 * questions that check meaning, not just recognition.
 *
 * - Placement: A1 upwards, one short block per level (6 real + 2 invented + 2 clues). The first level
 *   that fails is the starting level; passing all six means C2.
 * - Level-up: one longer block on the current level (12 real + 4 invented + 4 clues). Passing opens
 *   the next level.
 */
object LevelTests {
    const val PLACEMENT_PASS = 0.6f
    const val LEVEL_UP_PASS = 0.7f

    fun placementBlock(deck: Deck, level: Level, rnd: Random, usedPseudo: MutableSet<String>): TestBlock =
        block(deck, level, real = 6, pseudo = 2, choices = 2, rnd = rnd, usedPseudo = usedPseudo)

    fun levelUpBlock(deck: Deck, level: Level, rnd: Random): TestBlock =
        block(deck, level, real = 12, pseudo = 4, choices = 4, rnd = rnd, usedPseudo = mutableSetOf())

    private fun block(deck: Deck, level: Level, real: Int, pseudo: Int, choices: Int, rnd: Random, usedPseudo: MutableSet<String>): TestBlock {
        val words = deck.testWords[level].orEmpty().shuffled(rnd).take(real).map { TestItem.YesNo(it, true, level) }
        val fakes = Pseudowords.all.filter { it !in usedPseudo }.shuffled(rnd).take(pseudo)
        usedPseudo += fakes
        val yesNo = (words + fakes.map { TestItem.YesNo(it, false, level) }).shuffled(rnd)
        val cards = deck.byLevel[level].orEmpty()
        val clueItems = cards.shuffled(rnd).take(choices).map { card ->
            // Same part of speech when the level has enough of them, topped up from the rest otherwise
            val samePos = cards.filter { it.pos == card.pos && it.id != card.id }.shuffled(rnd)
            val others = cards.filter { it.pos != card.pos }.shuffled(rnd)
            val distractors = (samePos + others).take(3).map { it.word }
            TestItem.Choice(card, (distractors + card.word).shuffled(rnd), level)
        }
        return TestBlock(level, yesNo + clueItems)
    }

    /** Score one level's answers; false alarms are counted over every invented word seen so far. */
    fun score(level: Level, answers: List<TestAnswer>): BlockScore {
        val mine = answers.filter {
            when (it) {
                is TestAnswer.YesNo -> it.item.level == level
                is TestAnswer.Choice -> it.item.level == level
            }
        }
        val real = mine.filterIsInstance<TestAnswer.YesNo>().filter { it.item.real }
        val fakes = answers.filterIsInstance<TestAnswer.YesNo>().filter { !it.item.real }
        val choices = mine.filterIsInstance<TestAnswer.Choice>()
        return BlockScore(
            level = level,
            hitRate = if (real.isEmpty()) 0f else real.count { it.saidYes }.toFloat() / real.size,
            falseAlarmRate = if (fakes.isEmpty()) 0f else fakes.count { it.saidYes }.toFloat() / fakes.size,
            choiceRate = if (choices.isEmpty()) 0f else choices.count { it.correct }.toFloat() / choices.size,
        )
    }

    fun passes(kind: TestKind, score: BlockScore): Boolean =
        score.score >= if (kind == TestKind.PLACEMENT) PLACEMENT_PASS else LEVEL_UP_PASS

    /** Placement result from per-level scores in order: the first failed level, or C2. */
    fun placement(scores: List<BlockScore>): Level =
        scores.firstOrNull { !passes(TestKind.PLACEMENT, it) }?.level ?: Level.C2
}
