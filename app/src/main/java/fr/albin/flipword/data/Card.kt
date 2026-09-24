package fr.albin.flipword.data

/** CEFR level, in learning order. */
enum class Level(val title: String) {
    A1("Beginner"),
    A2("Elementary"),
    B1("Intermediate"),
    B2("Upper intermediate"),
    C1("Advanced"),
    C2("Proficient");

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
) {
    /** "s _ _ _ _" — the first letter and the length, for the hint button. */
    val pattern: String get() = word.first() + " _".repeat(word.length - 1)
}
