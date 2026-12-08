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
    }

    @Test fun `after the goal, extra rounds have the same size`() {
        assertEquals(20, SessionBuilder.roundLeft(0, 20))
        assertEquals(12, SessionBuilder.roundLeft(8, 20))
        assertEquals(0, SessionBuilder.roundLeft(20, 20))
        assertEquals(15, SessionBuilder.roundLeft(25, 20))
        assertEquals(0, SessionBuilder.roundLeft(40, 20))
    }

    @Test fun `a day is exactly the goal, all different words, reviews first`() {
        val d = deck()
        val due = d.byLevel[Level.A2]!!.take(5).associate { it.id to WordProgress(it.id, 1, true, day, day - 1, day - 5, 2, 0) }
        val q = SessionBuilder.build(d, due, Level.B1, day, size = 20)
        assertEquals(20, q.size)
        assertEquals(20, q.map { it.id }.toSet().size)
        assertEquals(5, q.count { it.level == Level.A2 })
        assertEquals(5 to 15, SessionBuilder.plan(d, due, Level.B1, day, 20))
        assertEquals(0 to 0, SessionBuilder.plan(d, due, Level.B1, day, 0))
    }

    @Test fun `a big treasure backlog still leaves room for new words`() {
        val d = deck()
        val due = d.byLevel[Level.A2]!!.take(25).associate { it.id to WordProgress(it.id, 3, true, day, day - 7, day - 20, 3, 0) }
        val q = SessionBuilder.build(d, due, Level.B1, day, size = 20, maxNew = 12)
        assertEquals(20, q.size)
        assertEquals(8, q.count { it.level == Level.B1 })
        assertEquals(12, q.count { it.level == Level.A2 })
        assertEquals(12 to 8, SessionBuilder.plan(d, due, Level.B1, day, 20))
    }

    @Test fun `a session mixes map, treasure and new words`() {
        val d = deck()
        val map = d.byLevel[Level.A1]!!.take(5).associate { it.id to WordProgress(it.id, 0, false, day, day - 1, day - 3, 2, 1) }
        val treasure = d.byLevel[Level.A2]!!.take(25).associate { it.id to WordProgress(it.id, 3, true, day, day - 7, day - 20, 3, 0) }
        val q = SessionBuilder.build(d, map + treasure, Level.B1, day, size = 20)
        assertEquals(20, q.size)
        assertEquals(5, q.count { it.level == Level.A1 })
        assertEquals(7, q.count { it.level == Level.A2 })
        assertEquals(8, q.count { it.level == Level.B1 })
    }

    @Test fun `the mix slows new words when the map is full and fills empty pools`() {
        // Small map: 40 % new words. Half a session on the map: 30 %. A whole session: 20 %.
        assertEquals(SessionBuilder.Mix(map = 5, treasure = 7, fresh = 8), SessionBuilder.mix(5, 50, 50, 20))
        assertEquals(SessionBuilder.Mix(map = 8, treasure = 6, fresh = 6), SessionBuilder.mix(10, 50, 50, 20))
        assertEquals(SessionBuilder.Mix(map = 10, treasure = 6, fresh = 4), SessionBuilder.mix(50, 50, 50, 20))
        // Empty pools leave their places to the others.
        assertEquals(SessionBuilder.Mix(map = 20, treasure = 0, fresh = 0), SessionBuilder.mix(30, 0, 0, 20))
        assertEquals(SessionBuilder.Mix(map = 0, treasure = 0, fresh = 20), SessionBuilder.mix(0, 0, 50, 20))
        assertEquals(SessionBuilder.Mix(map = 2, treasure = 3, fresh = 5), SessionBuilder.mix(2, 3, 50, 10))
        assertEquals(SessionBuilder.Mix(map = 0, treasure = 0, fresh = 0), SessionBuilder.mix(5, 5, 5, 0))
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
