package fr.albin.flipword

import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Card
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.LevelStats
import fr.albin.flipword.data.Pos
import fr.albin.flipword.data.Scheduler
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.data.Store
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Words added by hand from Finds. */
class MineTest {
    private val day = 20_000L

    private val base = Deck(listOf(Card("B1_1", "river", Pos.NOUN, Level.B1, "clue", "a river here", "rivière")), emptyMap())
    private val mine = Card(Card.MINE_PREFIX + "gleeful", "gleeful", Pos.ADJECTIVE, Level.B1, "", "", "joyeux")

    @Test fun `hand-added words survive encode and decode, even without clue or example`() {
        val tricky = mine.copy(id = "my:x", word = "x", clue = "has\ta tab\nand a line")
        val back = Store.decodeMine(Deck.encodeCards(listOf(mine, tricky)))
        assertEquals(mine, back[0])
        assertEquals("has a tab and a line", back[1].clue)
        assertTrue(Store.decodeMine(null).isEmpty())
    }

    @Test fun `hand-added words can be found by id but stay out of the level deck`() {
        val d = base.withMine(listOf(mine))
        assertEquals(mine, d.byId[mine.id])
        assertEquals(mine, d.find(" Gleeful "))
        assertEquals(1, d.size(Level.B1))
        assertEquals(1, LevelStats.of(d, emptyMap(), Level.B1).total)
        assertTrue(mine.mine)
        assertEquals("joyeux", mine.front)
        assertFalse(d.cards.first().mine)
    }

    @Test fun `a word added to the map is due today, one added to the treasure in three days`() {
        val map = Scheduler.added(mine.id, known = false, today = day)
        assertFalse(map.known)
        assertEquals(day, map.due)
        val treasure = Scheduler.added(mine.id, known = true, today = day)
        assertTrue(treasure.known)
        assertEquals(day + 3, treasure.due)
    }

    @Test fun `adding a word is not practice and not a new word of the day`() {
        val p = mapOf(mine.id to Scheduler.added(mine.id, known = false, today = day))
        val s = AppState(progress = p)
        assertEquals(0, s.answeredOn(day))
        assertEquals(0, SessionBuilder.newIntroducedOn(p, day))
        val q = SessionBuilder.build(base.withMine(listOf(mine)), p, Level.B1, day, size = 5, maxNew = 0)
        assertEquals(listOf(mine), q)
        assertNull(SessionBuilder.build(base, p, Level.B1, day, size = 5, maxNew = 0).firstOrNull())
    }
}
