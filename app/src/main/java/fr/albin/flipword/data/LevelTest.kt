package fr.albin.flipword.data

import kotlin.random.Random

/** One question of a test. */
sealed interface TestItem {
    val level: Level

    /** "Do you know this word?" — [real] is false for an invented word. */
    data class YesNo(val word: String, val real: Boolean, override val level: Level) : TestItem

    /** The card's clue, and four words to choose from (meaning, not just recognition). */
    data class Choice(val card: Card, val options: List<String>, override val level: Level) : TestItem

    /** A sentence with a blank, four options (grammar and vocabulary in context). */
    data class Gap(val gap: GapItem, val options: List<String>, override val level: Level) : TestItem
}

/** A block of questions for one level; the placement test chains blocks. */
data class TestBlock(val level: Level, val items: List<TestItem>)

sealed interface TestAnswer {
    val item: TestItem

    data class YesNo(override val item: TestItem.YesNo, val saidYes: Boolean) : TestAnswer
    data class Choice(override val item: TestItem.Choice, val picked: String) : TestAnswer {
        val correct: Boolean get() = picked == item.card.word
    }
    data class Gap(override val item: TestItem.Gap, val picked: String) : TestAnswer {
        val correct: Boolean get() = picked == item.gap.answer
    }
}

enum class TestKind { PLACEMENT, LEVEL_UP }

/**
 * Three kinds of evidence per level, like the big placement tests combine them:
 * vocabulary size (yes/no, hits − false alarms), word meaning (clue → word) and use of English
 * (gap-fill sentences, the Cambridge / Oxford / Duolingo core format).
 */
data class BlockScore(val level: Level, val hitRate: Float, val falseAlarmRate: Float, val choiceRate: Float, val gapRate: Float) {
    val vocab: Float get() = (hitRate - falseAlarmRate).coerceAtLeast(0f)
    val score: Float get() = 0.4f * vocab + 0.25f * choiceRate + 0.35f * gapRate

    /** How many of the three skills reach their bar on their own. */
    val skillsPassed: Int get() = listOf(vocab >= 0.6f, choiceRate >= 0.5f, gapRate >= 0.6f).count { it }
}

/**
 * Level tests. Each block mixes a Yes/No checklist (real CEFR-J words + invented words, as in
 * DIALANG / LexTALE / Duolingo), clue → word questions (meaning, like Nation's Vocabulary Size
 * Test) and gap-fill sentences (Use of English, like Cambridge / Oxford placement).
 * A level passes only with a good overall score AND at least 2 of the 3 skills, so one strong
 * area can't carry a weak one.
 *
 * - Placement: adaptive. Starts at A2 (8 yes/no + 2 clues + 3 gaps ≈ 13 questions per level); a
 *   pass climbs one level, a first-block fail drops to A1. The result is the lowest level failed
 *   (you learn where you are not yet solid), or C2 if everything passes.
 * - Level-up: one longer block on the current level with fresh words (12 + 4 + 4 clues + 5 gaps).
 */
object LevelTests {
    const val PLACEMENT_PASS = 0.6f
    const val LEVEL_UP_PASS = 0.7f
    val PLACEMENT_START = Level.A2

    fun placementBlock(deck: Deck, level: Level, rnd: Random, usedPseudo: MutableSet<String>): TestBlock =
        block(deck, level, real = 6, pseudo = 2, choices = 2, gaps = 3, rnd = rnd, usedPseudo = usedPseudo)

    fun levelUpBlock(deck: Deck, level: Level, rnd: Random): TestBlock =
        block(deck, level, real = 12, pseudo = 4, choices = 4, gaps = 5, rnd = rnd, usedPseudo = mutableSetOf())

    private fun block(deck: Deck, level: Level, real: Int, pseudo: Int, choices: Int, gaps: Int, rnd: Random, usedPseudo: MutableSet<String>): TestBlock {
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
        val gapItems = deck.gaps[level].orEmpty().shuffled(rnd).take(gaps).map { g ->
            TestItem.Gap(g, (g.wrong + g.answer).shuffled(rnd), level)
        }
        // Easy-to-hard feel: quick yes/no first, then meaning, then sentences
        return TestBlock(level, yesNo + clueItems + gapItems)
    }

    /** Score one level's answers; false alarms are counted over every invented word seen so far. */
    fun score(level: Level, answers: List<TestAnswer>): BlockScore {
        val mine = answers.filter { it.item.level == level }
        val real = mine.filterIsInstance<TestAnswer.YesNo>().filter { it.item.real }
        val fakes = answers.filterIsInstance<TestAnswer.YesNo>().filter { !it.item.real }
        val choices = mine.filterIsInstance<TestAnswer.Choice>()
        val gaps = mine.filterIsInstance<TestAnswer.Gap>()
        fun rate(n: Int, of: Int) = if (of == 0) 0f else n.toFloat() / of
        return BlockScore(
            level = level,
            hitRate = rate(real.count { it.saidYes }, real.size),
            falseAlarmRate = rate(fakes.count { it.saidYes }, fakes.size),
            choiceRate = rate(choices.count { it.correct }, choices.size),
            gapRate = rate(gaps.count { it.correct }, gaps.size),
        )
    }

    fun passes(kind: TestKind, score: BlockScore): Boolean =
        score.score >= (if (kind == TestKind.PLACEMENT) PLACEMENT_PASS else LEVEL_UP_PASS) && score.skillsPassed >= 2

    /** Which level to test next during placement, or null when the result is known. */
    fun nextPlacementLevel(scores: List<BlockScore>): Level? {
        val last = scores.lastOrNull() ?: return PLACEMENT_START
        val passed = passes(TestKind.PLACEMENT, last)
        return when {
            passed && scores.any { !passes(TestKind.PLACEMENT, it) } -> null // came down and passed: done
            passed -> last.level.next // climbing (null after C2)
            scores.size == 1 && last.level > Level.A1 -> last.level.previous // first block failed: check below
            else -> null
        }
    }

    /** Placement result: the lowest level not yet mastered, or C2 if every block passed. */
    fun placement(scores: List<BlockScore>): Level =
        scores.filter { !passes(TestKind.PLACEMENT, it) }.minOfOrNull { it.level } ?: Level.C2
}
