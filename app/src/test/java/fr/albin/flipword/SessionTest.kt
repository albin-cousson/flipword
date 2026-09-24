package fr.albin.flipword

import fr.albin.flipword.data.Activity
import fr.albin.flipword.data.Card
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Level
import fr.albin.flipword.data.LevelStats
import fr.albin.flipword.data.Pos
import fr.albin.flipword.data.SessionBuilder
import fr.albin.flipword.data.WordProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTest {
    private val day = 20_000L

    private fun deck(perLevel: Int = 30) = Deck(
        Level.entries.flatMap { l -> (1..perLevel).map { Card("${l.name}_$it", "word$it", Pos.NOUN, l, "clue", "word$it here") } },
        emptyMap(),
    )

    @Test fun `new words come from the current level and respect the cap`() {
        val d = deck()
        val q = SessionBuilder.build(d, emptyMap(), Level.B1, day, size = 20, maxNew = 12)
        assertEquals(12, q.size)
        assertTrue(q.all { it.level == Level.B1 })
        assertEquals(12, SessionBuilder.newCap(20))
    }

    @Test fun `due reviews come first and fill the session`() {
        val d = deck()
        val due = d.byLevel[Level.A2]!!.take(25).associate { it.id to WordProgress(it.id, 1, true, day, day - 1, day - 5, 2, 0) }
        val q = SessionBuilder.build(d, due, Level.B1, day, size = 20, maxNew = 12)
        assertEquals(20, q.size)
        assertTrue(q.all { it.level == Level.A2 })
    }

    @Test fun `words answered today are not shown again as reviews`() {
        val d = deck()
        val card = d.byLevel[Level.B1]!!.first()
        val p = mapOf(card.id to WordProgress(card.id, 0, false, day, day, day, 1, 1))
        val q = SessionBuilder.build(d, p, Level.B1, day, size = 5, maxNew = 0)
        assertTrue(q.isEmpty())
    }

    @Test fun `an exhausted level falls back to unseen words below it`() {
        val d = deck(perLevel = 3)
        val seen = d.byLevel[Level.B1]!!.associate { it.id to WordProgress(it.id, 3, true, day + 7, day - 1, day - 10, 3, 0) }
        val q = SessionBuilder.build(d, seen, Level.B1, day, size = 5, maxNew = 5)
        assertTrue(q.isNotEmpty())
        assertTrue(q.all { it.level < Level.B1 })
    }

    @Test fun `streak counts goal days and keeps yesterday's run until today is over`() {
        val a = mapOf(day - 3 to 20, day - 2 to 25, day - 1 to 20)
        assertEquals(3, Activity.streak(a, 20, day))
        assertEquals(4, Activity.streak(a + (day to 20), 20, day))
        assertEquals(0, Activity.streak(mapOf(day - 2 to 20), 20, day))
        assertEquals(3, Activity.bestStreak(a + (day - 10 to 20), 20))
        assertEquals(a, Activity.decode(Activity.encode(a)))
    }

    @Test fun `level test is proposed at 80 percent learned`() {
        val d = deck(perLevel = 10)
        val cards = d.byLevel[Level.A1]!!
        val p = cards.take(8).associate { it.id to WordProgress(it.id, 3, true, day + 7, day, day - 9, 3, 0) }
        assertTrue(LevelStats.of(d, p, Level.A1).readyForTest)
        val p7 = cards.take(7).associate { it.id to WordProgress(it.id, 3, true, day + 7, day, day - 9, 3, 0) }
        assertTrue(!LevelStats.of(d, p7, Level.A1).readyForTest)
    }
}
