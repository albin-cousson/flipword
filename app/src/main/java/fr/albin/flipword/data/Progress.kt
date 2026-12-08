package fr.albin.flipword.data

/**
 * What the app remembers about one word. Days are epoch days (LocalDate.toEpochDay()).
 *
 * `streak` counts "I know" answers given on different days in a row; a word is learned at 3.
 * `known` is the last answer, and decides the box: false → To learn, true → Known.
 */
data class WordProgress(
    val id: String,
    val streak: Int,
    val known: Boolean,
    val due: Long,
    val lastDay: Long,
    val firstDay: Long,
    val seen: Int,
    val lapses: Int,
) {
    val learned: Boolean get() = streak >= Scheduler.LEARNED_AT

    companion object {
        fun encode(map: Map<String, WordProgress>): String =
            map.values.joinToString(";") { p ->
                listOf(p.id, p.streak, if (p.known) 1 else 0, p.due, p.lastDay, p.firstDay, p.seen, p.lapses).joinToString(",")
            }

        fun decode(raw: String?): Map<String, WordProgress> {
            if (raw.isNullOrBlank()) return emptyMap()
            return raw.split(';').mapNotNull { entry ->
                val f = entry.split(',')
                if (f.size != 8) return@mapNotNull null
                runCatching {
                    WordProgress(f[0], f[1].toInt(), f[2] == "1", f[3].toLong(), f[4].toLong(), f[5].toLong(), f[6].toInt(), f[7].toInt())
                }.getOrNull()
            }.associateBy { it.id }
        }
    }
}

/**
 * Spaced repetition on a fixed ladder, tuned for a yes/no signal (Leitner-style, no ease factor).
 *
 * - "I don't know" → To learn box, streak back to 0, back tomorrow.
 * - "I know" on a new day → streak + 1, next gap from [GAPS]: 1, 3, 7 (learned), 21, 60, 150 days.
 * - A word known at first sight starts at streak 2: it only needs one more check, 3 days later.
 * - Several answers on the same day never promote a word (learning needs different days),
 *   but a same-day "I don't know" still demotes it.
 */
object Scheduler {
    const val LEARNED_AT = 3
    private val GAPS = longArrayOf(1, 3, 7, 21, 60, 150)

    fun gapFor(streak: Int): Long = GAPS[(streak - 1).coerceIn(0, GAPS.lastIndex)]

    fun answer(previous: WordProgress?, id: String, known: Boolean, today: Long): WordProgress {
        if (previous == null) {
            val streak = if (known) 2 else 0
            return WordProgress(
                id = id, streak = streak, known = known,
                due = today + if (known) gapFor(streak) else 1,
                lastDay = today, firstDay = today, seen = 1, lapses = if (known) 0 else 1,
            )
        }
        val p = previous.copy(seen = previous.seen + 1)
        return when {
            !known -> p.copy(streak = 0, known = false, due = today + 1, lastDay = today, lapses = p.lapses + 1)
            p.lastDay == today -> p // already answered today: no promotion
            else -> {
                val streak = p.streak + 1
                p.copy(streak = streak, known = true, due = today + gapFor(streak), lastDay = today)
            }
        }
    }

    /**
     * A word the user added by hand: straight on the map (due today) or in the treasure (checked
     * again in 3 days, like a word known at first sight). It was never answered, so it counts
     * neither as a practice day nor as one of today's new words.
     */
    fun added(id: String, known: Boolean, today: Long): WordProgress {
        val streak = if (known) 2 else 0
        return WordProgress(
            id = id, streak = streak, known = known, due = if (known) today + gapFor(streak) else today,
            lastDay = NEVER, firstDay = NEVER, seen = 0, lapses = 0,
        )
    }

    /** The lastDay / firstDay of a word that was never answered. */
    const val NEVER = 0L

    /**
     * "Oops": the user takes back their answer. Replays it the other way from the state before it
     * ("I know" becomes "I don't know" by default, and "not yet" becomes "I know" with known = true).
     */
    fun correct(before: WordProgress?, id: String, today: Long, known: Boolean = false): WordProgress = answer(before, id, known = known, today = today)
}
