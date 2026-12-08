package fr.albin.flipword.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "flipword")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** A level change, for the history on the Me screen. */
data class LevelEvent(val day: Long, val level: Level)

/** Everything persisted, as one immutable snapshot. */
data class AppState(
    val placementDone: Boolean = false,
    val level: Level = Level.A1,
    val progress: Map<String, WordProgress> = emptyMap(),
    val activity: Map<Long, Int> = emptyMap(),
    val goal: Int = 20,
    val reminderOn: Boolean = false,
    val reminderMinutes: Int = 19 * 60,
    val autoSpeak: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val lastTestFailDay: Long = Long.MIN_VALUE,
    val history: List<LevelEvent> = emptyList(),
    val totalAnswers: Int = 0,
    /** Words the user added by hand; their progress is in [progress] like any other word. */
    val mine: List<Card> = emptyList(),
) {
    /**
     * Different words answered per day: a card shown twice (a "not yet" coming back) counts once.
     * The last practice day is read from the words themselves (no word can have moved past it), which
     * also fixes counts saved by older versions that counted every answer.
     */
    val days: Map<Long, Int> by lazy {
        val last = progress.values.maxOfOrNull { it.lastDay } ?: return@lazy activity
        activity + (last to progress.values.count { it.lastDay == last })
    }

    fun answeredOn(day: Long): Int = days[day] ?: 0

    /** The automatic level-test proposal waits a few days after a failed attempt. */
    fun testCooldownOver(today: Long): Boolean = today - lastTestFailDay >= TEST_COOLDOWN_DAYS

    companion object {
        const val TEST_COOLDOWN_DAYS = 3
    }
}

class Store(private val context: Context) {

    private object K {
        val placementDone = booleanPreferencesKey("placement_done")
        val level = stringPreferencesKey("level")
        val progress = stringPreferencesKey("progress")
        val activity = stringPreferencesKey("activity")
        val goal = intPreferencesKey("goal")
        val reminderOn = booleanPreferencesKey("reminder_on")
        val reminderMinutes = intPreferencesKey("reminder_minutes")
        val autoSpeak = booleanPreferencesKey("auto_speak")
        val theme = stringPreferencesKey("theme")
        val lastTestFail = longPreferencesKey("last_test_fail")
        val history = stringPreferencesKey("history")
        val totalAnswers = intPreferencesKey("total_answers")
        val mine = stringPreferencesKey("mine")
    }

    val state: Flow<AppState> = context.dataStore.data.map { it.toState() }

    suspend fun current(): AppState = state.first()

    private fun Preferences.toState() = AppState(
        placementDone = this[K.placementDone] ?: false,
        level = this[K.level]?.let { runCatching { Level.valueOf(it) }.getOrNull() } ?: Level.A1,
        progress = WordProgress.decode(this[K.progress]),
        activity = Activity.decode(this[K.activity]),
        goal = this[K.goal] ?: 20,
        reminderOn = this[K.reminderOn] ?: false,
        reminderMinutes = this[K.reminderMinutes] ?: (19 * 60),
        autoSpeak = this[K.autoSpeak] ?: false,
        theme = this[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        lastTestFailDay = this[K.lastTestFail] ?: Long.MIN_VALUE,
        history = decodeHistory(this[K.history]),
        totalAnswers = this[K.totalAnswers] ?: 0,
        mine = decodeMine(this[K.mine]),
    )

    /** Stores one answer (and its day in the activity log) in a single atomic edit. */
    suspend fun saveAnswer(p: WordProgress, today: Long, countsAsAnswer: Boolean = true) {
        context.dataStore.edit { prefs ->
            val map = WordProgress.decode(prefs[K.progress]) + (p.id to p)
            prefs[K.progress] = WordProgress.encode(map)
            prefs[K.activity] = Activity.encode(Activity.record(Activity.decode(prefs[K.activity]), today, map.values.count { it.lastDay == today }))
            if (countsAsAnswer) prefs[K.totalAnswers] = (prefs[K.totalAnswers] ?: 0) + 1
        }
    }

    /** Puts a word back in the To learn box, due today. */
    suspend fun sendBack(id: String, today: Long) {
        context.dataStore.edit { prefs ->
            val map = WordProgress.decode(prefs[K.progress])
            val p = map[id] ?: return@edit
            prefs[K.progress] = WordProgress.encode(map + (id to p.copy(streak = 0, known = false, due = today)))
        }
    }

    /** Saves a hand-added word (null for a deck word) and puts it in its box, in one edit. */
    suspend fun addWord(card: Card?, p: WordProgress) {
        context.dataStore.edit { prefs ->
            if (card != null) prefs[K.mine] = Deck.encodeCards(decodeMine(prefs[K.mine]).filterNot { it.id == card.id } + card)
            prefs[K.progress] = WordProgress.encode(WordProgress.decode(prefs[K.progress]) + (p.id to p))
        }
    }

    suspend fun removeWord(id: String) {
        context.dataStore.edit { prefs ->
            prefs[K.mine] = Deck.encodeCards(decodeMine(prefs[K.mine]).filterNot { it.id == id })
            prefs[K.progress] = WordProgress.encode(WordProgress.decode(prefs[K.progress]) - id)
        }
    }

    suspend fun setLevel(level: Level, today: Long, placement: Boolean = false) {
        context.dataStore.edit { prefs ->
            prefs[K.level] = level.name
            if (placement) prefs[K.placementDone] = true
            prefs[K.history] = encodeHistory(decodeHistory(prefs[K.history]) + LevelEvent(today, level))
        }
    }

    suspend fun markTestFailed(today: Long) = edit { it[K.lastTestFail] = today }
    suspend fun setGoal(goal: Int) = edit { it[K.goal] = goal }
    suspend fun setReminder(on: Boolean, minutes: Int) = edit { it[K.reminderOn] = on; it[K.reminderMinutes] = minutes }
    suspend fun setAutoSpeak(on: Boolean) = edit { it[K.autoSpeak] = on }
    suspend fun setTheme(mode: ThemeMode) = edit { it[K.theme] = mode.name }

    /** Wipes progress and level; keeps the settings, and puts the hand-added words back on the map. */
    suspend fun resetProgress(today: Long) = edit {
        it.remove(K.activity); it.remove(K.level); it.remove(K.placementDone)
        it.remove(K.history); it.remove(K.lastTestFail); it.remove(K.totalAnswers)
        it[K.progress] = WordProgress.encode(decodeMine(it[K.mine]).associate { c -> c.id to Scheduler.added(c.id, known = false, today = today) })
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }

    companion object {
        fun decodeMine(raw: String?): List<Card> =
            if (raw.isNullOrBlank()) emptyList() else runCatching { Deck.parseCards(raw.lineSequence()) }.getOrDefault(emptyList())

        fun encodeHistory(list: List<LevelEvent>) = list.joinToString(",") { "${it.day}:${it.level.name}" }

        fun decodeHistory(raw: String?): List<LevelEvent> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(',').mapNotNull { e ->
                val f = e.split(':')
                if (f.size != 2) null else f[0].toLongOrNull()?.let { d -> runCatching { LevelEvent(d, Level.valueOf(f[1])) }.getOrNull() }
            }
        }
    }
}
