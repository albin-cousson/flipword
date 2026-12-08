package fr.albin.flipword.data

/** CEFR level, in learning order. */
/** CEFR level; on the expedition each one is a stop, from the jungle edge to the lost city. */
enum class Level(val title: String, val temple: String) {
    A1("Beginner", "Jungle Edge"),
    A2("Elementary", "River Camp"),
    B1("Intermediate", "Stone Path"),
    B2("Upper intermediate", "Jaguar Temple"),
    C1("Advanced", "Temple of the Sun"),
    C2("Proficient", "The Lost City");

    val next: Level? get() = entries.getOrNull(ordinal + 1)
    val previous: Level? get() = entries.getOrNull(ordinal - 1)
}

enum class Pos(val label: String) {
    NOUN("noun"),
    VERB("verb"),
    ADJECTIVE("adjective"),
    ADVERB("adverb");

    companion object {
        fun of(label: String): Pos = entries.first { it.label == label }
    }
}

/** One vocabulary card: the clue is on the front, the word and the example on the back. */
data class Card(
    val id: String,
    val word: String,
    val pos: Pos,
    val level: Level,
    val clue: String,
    val example: String,
    /** French translation, shown small on the back after the flip. */
    val french: String = "",
) {
    /** "s _ _ _ _" — the first letter and the length, for the hint button. */
    val pattern: String get() = word.first() + " _".repeat(word.length - 1)

    /** A word the user added by hand (Finds → Add a word), not one from the built-in deck. */
    val mine: Boolean get() = id.startsWith(MINE_PREFIX)

    /** What the front shows: the clue, or the French for a hand-added word that has no clue. */
    val front: String get() = clue.ifBlank { french }

    companion object {
        const val MINE_PREFIX = "my:"
    }
}
