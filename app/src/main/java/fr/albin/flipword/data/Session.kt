package fr.albin.flipword.data

import kotlin.random.Random

/**
 * Builds today's stack: due reviews first (any level, oldest first, never more than the goal so a
 * missed week never turns into a wall of cards), then new words from the current level to fill up
 * to the goal. New words per day are capped so reviews stay manageable tomorrow.
 */
object SessionBuilder {

    fun newCap(goal: Int): Int = (goal * 3 + 4) / 5 // 60 % of the goal: 12 new words for a goal of 20

    fun build(
        deck: Deck,
        progress: Map<String, WordProgress>,
        level: Level,
        today: Long,
        size: Int,
        maxNew: Int,
        seed: Long = today,
        exclude: Set<String> = emptySet(),
    ): List<Card> {
        val rnd = Random(seed)
        val due = progress.values
            .filter { it.due <= today && it.id !in exclude && it.lastDay != today }
            .sortedWith(compareBy<WordProgress> { it.due }.thenByDescending { it.lapses })
            .mapNotNull { deck.byId[it.id] }
            .take(size)
        val newCount = (size - due.size).coerceAtMost(maxNew).coerceAtLeast(0)
        val fresh = unseen(deck, progress, level, exclude).shuffled(rnd).take(newCount)
        return (due + fresh).shuffled(rnd)
    }

    /** Unseen cards of the level; once it is exhausted, unseen cards from the levels below. */
    fun unseen(deck: Deck, progress: Map<String, WordProgress>, level: Level, exclude: Set<String> = emptySet()): List<Card> {
        fun of(l: Level) = deck.byLevel[l].orEmpty().filter { it.id !in progress && it.id !in exclude }
        val own = of(level)
        if (own.isNotEmpty()) return own
        return Level.entries.filter { it < level }.reversed().flatMap { of(it) }
    }

    fun newIntroducedOn(progress: Map<String, WordProgress>, day: Long): Int = progress.values.count { it.firstDay == day }
}

/** Per-day answer counts, kept for the last [KEEP] days. */
object Activity {
    const val KEEP = 120

    fun encode(map: Map<Long, Int>): String = map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    fun decode(raw: String?): Map<Long, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(',').mapNotNull { e ->
            val (d, c) = e.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            d.toLongOrNull()?.let { day -> c.toIntOrNull()?.let { day to it } }
        }.toMap()
    }

    fun record(map: Map<Long, Int>, today: Long): Map<Long, Int> =
        (map + (today to (map[today] ?: 0) + 1)).filterKeys { it > today - KEEP }

    /**
     * Days in a row where the goal was reached. Today counts once reached; before that, the streak
     * still shows yesterday's run (it is not lost until a whole day passes without practice).
     */
    fun streak(map: Map<Long, Int>, goal: Int, today: Long): Int {
        fun ok(d: Long) = (map[d] ?: 0) >= goal
        var day = if (ok(today)) today else today - 1
        var n = 0
        while (ok(day)) { n++; day-- }
        return n
    }

    fun bestStreak(map: Map<Long, Int>, goal: Int): Int {
        var best = 0
        var run = 0
        var prev: Long? = null
        for (d in map.keys.sorted()) {
            if ((map[d] ?: 0) < goal) { run = 0; prev = d; continue }
            run = if (prev == d - 1 && run > 0) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        return best
    }
}

/** Level-wide numbers shown on the home screen and used to propose the level-up test. */
data class LevelStats(val level: Level, val total: Int, val learned: Int, val known: Int, val toLearn: Int, val unseen: Int) {
    val learnedRatio: Float get() = if (total == 0) 0f else learned.toFloat() / total
    val readyForTest: Boolean get() = total > 0 && learnedRatio >= TEST_AT

    companion object {
        const val TEST_AT = 0.8f

        fun of(deck: Deck, progress: Map<String, WordProgress>, level: Level): LevelStats {
            val cards = deck.byLevel[level].orEmpty()
            val ps = cards.mapNotNull { progress[it.id] }
            return LevelStats(
                level = level,
                total = cards.size,
                learned = ps.count { it.learned },
                known = ps.count { it.known },
                toLearn = ps.count { !it.known },
                unseen = cards.size - ps.size,
            )
        }
    }
}
