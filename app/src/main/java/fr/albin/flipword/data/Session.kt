package fr.albin.flipword.data

import kotlin.random.Random

/**
 * Builds today's cards: exactly the daily goal, all different, mixed from three pools: due Map
 * words (still to learn), due Treasure words (known, checked again so they are not forgotten) and
 * new words. Each pool has its share of the goal (see [mix]), so a big backlog of reviews never
 * stops new words from coming. Reviews left out stay due and come first next time (oldest first).
 */
object SessionBuilder {

    fun build(
        deck: Deck,
        progress: Map<String, WordProgress>,
        level: Level,
        today: Long,
        size: Int,
        maxNew: Int = size,
        seed: Long = today,
        exclude: Set<String> = emptySet(),
    ): List<Card> {
        val rnd = Random(seed)
        val (map, treasure) = dueToday(deck, progress, today, exclude).partition { progress[it.id]?.known != true }
        val unseen = unseen(deck, progress, level, exclude)
        val m = mix(map.size, treasure.size, unseen.size.coerceAtMost(maxNew.coerceAtLeast(0)), size)
        val fresh = unseen.shuffled(rnd).take(m.fresh)
        return (map.take(m.map) + treasure.take(m.treasure) + fresh).shuffled(rnd)
    }

    /** How many cards of each pool go into a session. */
    data class Mix(val map: Int, val treasure: Int, val fresh: Int) {
        val reviews: Int get() = map + treasure
    }

    /**
     * Shares of a session of [size] cards. New words get 40 % of it, 30 % when the Map backlog is
     * half a session, 20 % when it is a whole session (no point adding words faster than they are
     * learned). Treasure gets 30 % so known words keep coming back; the Map gets the rest. A pool
     * with fewer cards than its share leaves its places to the others: Map first, then Treasure,
     * then new words.
     */
    fun mix(mapDue: Int, treasureDue: Int, unseen: Int, size: Int): Mix {
        if (size <= 0) return Mix(0, 0, 0)
        val newShare = when {
            mapDue >= size -> 0.2
            mapDue * 2 >= size -> 0.3
            else -> 0.4
        }
        val freshTarget = Math.round(size * newShare).toInt().coerceAtLeast(1)
        val treasureTarget = Math.round(size * 0.3).toInt()
        var fresh = minOf(freshTarget, unseen)
        var treasure = minOf(treasureTarget, treasureDue)
        var map = minOf((size - freshTarget - treasureTarget).coerceAtLeast(0), mapDue)
        var free = size - fresh - treasure - map
        minOf(free, mapDue - map).let { map += it; free -= it }
        minOf(free, treasureDue - treasure).let { treasure += it; free -= it }
        minOf(free, unseen - fresh).let { fresh += it }
        return Mix(map, treasure, fresh)
    }

    /** Words waiting for a review today, most overdue first. Words already answered today wait for tomorrow. */
    fun dueToday(deck: Deck, progress: Map<String, WordProgress>, today: Long, exclude: Set<String> = emptySet()): List<Card> = progress.values
        .filter { it.due <= today && it.id !in exclude && it.lastDay != today }
        .sortedWith(compareBy<WordProgress> { it.due }.thenByDescending { it.lapses })
        .mapNotNull { deck.byId[it.id] }

    /**
     * Cards left in the current round. The first round is the daily goal; after it, the user can
     * start more rounds of the same size ("New expedition"). 0 = the day's goal is done and no
     * extra round is under way.
     */
    fun roundLeft(answered: Int, goal: Int): Int = when {
        goal <= 0 -> 0
        answered < goal -> goal - answered
        answered % goal == 0 -> 0
        else -> goal - answered % goal
    }

    /** What the next [size] cards will be, as (reviews, new words), for the home screen. */
    fun plan(deck: Deck, progress: Map<String, WordProgress>, level: Level, today: Long, size: Int): Pair<Int, Int> {
        val (map, treasure) = dueToday(deck, progress, today).partition { progress[it.id]?.known != true }
        val m = mix(map.size, treasure.size, unseen(deck, progress, level).size, size)
        return m.reviews to m.fresh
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

/** Per-day counts of different words answered, kept for the last [KEEP] days. */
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

    fun record(map: Map<Long, Int>, today: Long, words: Int): Map<Long, Int> =
        (map + (today to words)).filterKeys { it > today - KEEP }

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
