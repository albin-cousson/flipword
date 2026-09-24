package fr.albin.flipword

import fr.albin.flipword.data.Scheduler
import fr.albin.flipword.data.WordProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulerTest {
    private val day = 20_000L

    @Test fun `unknown word goes to the box and comes back tomorrow`() {
        val p = Scheduler.answer(null, "w", known = false, today = day)
        assertFalse(p.known)
        assertEquals(0, p.streak)
        assertEquals(day + 1, p.due)
    }

    @Test fun `three known answers on different days make a word learned`() {
        var p = Scheduler.answer(null, "w", false, day)
        p = Scheduler.answer(p, "w", true, day + 1)
        assertEquals(1, p.streak); assertEquals(day + 2, p.due); assertFalse(p.learned)
        p = Scheduler.answer(p, "w", true, day + 2)
        assertEquals(2, p.streak); assertEquals(day + 5, p.due); assertFalse(p.learned)
        p = Scheduler.answer(p, "w", true, day + 5)
        assertEquals(3, p.streak); assertEquals(day + 12, p.due); assertTrue(p.learned)
    }

    @Test fun `known at first sight needs one more check three days later`() {
        var p = Scheduler.answer(null, "w", true, day)
        assertEquals(2, p.streak); assertEquals(day + 3, p.due); assertTrue(p.known); assertFalse(p.learned)
        p = Scheduler.answer(p, "w", true, day + 3)
        assertTrue(p.learned)
    }

    @Test fun `answers on the same day never promote`() {
        val p = Scheduler.answer(null, "w", false, day)
        val again = Scheduler.answer(p, "w", true, day)
        assertEquals(0, again.streak)
        assertFalse(again.known)
        assertEquals(2, again.seen)
    }

    @Test fun `forgetting a learned word resets it`() {
        var p = WordProgress("w", streak = 4, known = true, due = day, lastDay = day - 21, firstDay = day - 40, seen = 5, lapses = 0)
        p = Scheduler.answer(p, "w", false, day)
        assertEquals(0, p.streak); assertFalse(p.known); assertEquals(1, p.lapses); assertEquals(day + 1, p.due)
    }

    @Test fun `correction replays the answer as not known from the previous state`() {
        val before = Scheduler.answer(null, "w", false, day - 1)
        val fixed = Scheduler.correct(before, "w", day)
        assertFalse(fixed.known); assertEquals(0, fixed.streak); assertEquals(day + 1, fixed.due)
        assertEquals(2, fixed.seen)
        val firstSeen = Scheduler.correct(null, "x", day)
        assertFalse(firstSeen.known); assertEquals(day, firstSeen.firstDay)
    }

    @Test fun `progress survives encode and decode`() {
        val map = listOf(
            WordProgress("a1_apple", 2, true, day + 3, day, day, 1, 0),
            WordProgress("b2_cope", 0, false, day + 1, day, day - 3, 4, 2),
        ).associateBy { it.id }
        assertEquals(map, WordProgress.decode(WordProgress.encode(map)))
        assertEquals(emptyMap<String, WordProgress>(), WordProgress.decode("garbage;;1,2"))
    }
}
