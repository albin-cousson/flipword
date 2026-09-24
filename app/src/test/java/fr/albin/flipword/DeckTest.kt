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
    )

    @Test fun `every level has a real deck and test words`() {
        Level.entries.forEach { l ->
            assertTrue("$l deck", deck.size(l) >= 120)
            assertTrue("$l test words", deck.testWords[l].orEmpty().size >= 200)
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
            }
        }
        val s = LevelTests.score(Level.A1, answers)
        assertEquals(1f, s.score, 0.001f)
        assertTrue(LevelTests.passes(TestKind.PLACEMENT, s))
        val scores = listOf(s, BlockScore(Level.A2, 1f, 0f, 1f), BlockScore(Level.B1, 0.5f, 0f, 0.5f))
        assertEquals(Level.B1, LevelTests.placement(scores))
        assertEquals(Level.C2, LevelTests.placement(Level.entries.map { BlockScore(it, 1f, 0f, 1f) }))
    }
}
