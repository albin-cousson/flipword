package fr.albin.flipword

import fr.albin.flipword.data.BlockScore
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.LevelTests
import fr.albin.flipword.data.Pseudowords
import fr.albin.flipword.data.TestAnswer
import fr.albin.flipword.data.TestItem
import fr.albin.flipword.data.TestKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** Checks the real bundled assets, not fixtures. */
class DeckTest {
    private val assets = File("src/main/assets")
    private val deck = Deck(
        Deck.parseCards(File(assets, "cards.tsv").readLines().asSequence()),
        Deck.parseTestWords(File(assets, "testwords.tsv").readLines().asSequence()),
        Deck.parseGaps(File(assets, "usage.tsv").readLines().asSequence()),
    )

    @Test fun `every level has a real deck and test words`() {
        Level.entries.forEach { l ->
            assertTrue("$l deck", deck.size(l) >= 120)
            assertTrue("$l test words", deck.testWords[l].orEmpty().size >= 200)
            assertTrue("$l gap-fill sentences", deck.gaps[l].orEmpty().size >= 5)
        }
    }

    @Test fun `every card has a French translation`() {
        deck.cards.forEach { assertTrue(it.word, it.french.isNotBlank()) }
    }

    @Test fun `gap-fill items have one blank and four distinct options`() {
        deck.gaps.values.flatten().forEach { g ->
            assertEquals(g.sentence, 1, g.sentence.split("___").size - 1)
            assertEquals(g.sentence, 4, (g.wrong + g.answer).toSet().size)
        }
    }

    @Test fun `ids and words are unique`() {
        assertEquals(deck.cards.size, deck.cards.map { it.id }.toSet().size)
        assertEquals(deck.cards.size, deck.cards.map { it.word }.toSet().size)
    }

    @Test fun `every level has enough words per part of speech for four-option questions`() {
        Level.entries.forEach { l ->
            deck.byLevel[l]!!.groupBy { it.pos }.forEach { (pos, cards) -> assertTrue("$l $pos", cards.size >= 4) }
        }
    }

    @Test fun `pseudowords are not real words`() {
        val real = deck.cards.map { it.word }.toSet() + deck.testWords.values.flatten()
        Pseudowords.all.forEach { assertFalse(it, it in real) }
        assertEquals(Pseudowords.all.size, Pseudowords.all.toSet().size)
    }

    @Test fun `placement blocks mix real words, invented words and clue questions`() {
        val used = mutableSetOf<String>()
        val b = LevelTests.placementBlock(deck, Level.B1, Random(1), used)
        val yn = b.items.filterIsInstance<TestItem.YesNo>()
        assertEquals(6, yn.count { it.real }); assertEquals(2, yn.count { !it.real })
        val ch = b.items.filterIsInstance<TestItem.Choice>()
        assertEquals(2, ch.size)
        assertEquals(3, b.items.filterIsInstance<TestItem.Gap>().size)
        ch.forEach { assertEquals(4, it.options.toSet().size); assertTrue(it.card.word in it.options) }
        // Invented words are never repeated in one placement test
        val b2 = LevelTests.placementBlock(deck, Level.B2, Random(2), used)
        val fakes = (b.items + b2.items).filterIsInstance<TestItem.YesNo>().filter { !it.real }.map { it.word }
        assertEquals(fakes.size, fakes.toSet().size)
    }

    @Test fun `saying yes to everything does not pass`() {
        val b = LevelTests.placementBlock(deck, Level.A1, Random(3), mutableSetOf())
        val answers = b.items.map {
            when (it) {
                is TestItem.YesNo -> TestAnswer.YesNo(it, true)
                is TestItem.Choice -> TestAnswer.Choice(it, it.options.first { o -> o != it.card.word })
                is TestItem.Gap -> TestAnswer.Gap(it, it.gap.wrong.first())
            }
        }
        assertFalse(LevelTests.passes(TestKind.PLACEMENT, LevelTests.score(Level.A1, answers)))
    }

    @Test fun `an honest strong answer passes and placement stops at the first failed level`() {
        val b = LevelTests.placementBlock(deck, Level.A1, Random(4), mutableSetOf())
        val answers = b.items.map {
            when (it) {
                is TestItem.YesNo -> TestAnswer.YesNo(it, it.real)
                is TestItem.Choice -> TestAnswer.Choice(it, it.card.word)
                is TestItem.Gap -> TestAnswer.Gap(it, it.gap.answer)
            }
        }
        val s = LevelTests.score(Level.A1, answers)
        assertEquals(1f, s.score, 0.001f)
        assertTrue(LevelTests.passes(TestKind.PLACEMENT, s))
        val pass = { l: Level -> BlockScore(l, 1f, 0f, 1f, 1f) }
        val fail = { l: Level -> BlockScore(l, 0.5f, 0f, 0.5f, 0.3f) }
        // Adaptive order: start at A2, climb on a pass, drop to A1 when the first block fails
        assertEquals(Level.A2, LevelTests.nextPlacementLevel(emptyList()))
        assertEquals(Level.B1, LevelTests.nextPlacementLevel(listOf(pass(Level.A2))))
        assertEquals(null, LevelTests.nextPlacementLevel(listOf(pass(Level.A2), fail(Level.B1))))
        assertEquals(Level.A1, LevelTests.nextPlacementLevel(listOf(fail(Level.A2))))
        assertEquals(null, LevelTests.nextPlacementLevel(listOf(fail(Level.A2), pass(Level.A1))))
        assertEquals(Level.B1, LevelTests.placement(listOf(pass(Level.A2), fail(Level.B1))))
        assertEquals(Level.A2, LevelTests.placement(listOf(fail(Level.A2), pass(Level.A1))))
        assertEquals(Level.A1, LevelTests.placement(listOf(fail(Level.A2), fail(Level.A1))))
        assertEquals(Level.C2, LevelTests.placement(Level.entries.map(pass)))
    }

    @Test fun `strong vocabulary alone cannot pass a level`() {
        // Knows the words but fails meaning and grammar: 0.4 + 0 + 0.35*0.2 < 0.6 and only 1 skill
        assertFalse(LevelTests.passes(TestKind.PLACEMENT, BlockScore(Level.B2, 1f, 0f, 0f, 0.2f)))
        // Good everywhere but vocabulary: still passes on 2 of 3 skills
        assertTrue(LevelTests.passes(TestKind.PLACEMENT, BlockScore(Level.B2, 0.55f, 0f, 1f, 1f)))
    }
}
