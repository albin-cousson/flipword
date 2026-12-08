# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

**Flipword** is a personal, sideloaded Android app (Kotlin + Jetpack Compose, single module `:app`, package `fr.albin.flipword`) for learning English vocabulary by CEFR level (A1–C2). A placement test sets the level; daily sessions deal swipeable cards (clue + part of speech on the front, the word + example on the back); spaced repetition decides when words come back; a level-up test moves the user up. One user, no network, no account, all data on-device (DataStore). UI copy is simple English (the user is a French learner, and the English is deliberate); the only French is the translation on the card back, which the user asked for. Product context lives in `PRODUCT.md`, the visual direction below (the first indigo design in `design-system/flipword/MASTER.md` is superseded).

## Toolchain (no system install — everything is in `~/Android`)

```bash
export JAVA_HOME=$HOME/Android/jdk PATH=$HOME/Android/jdk/bin:$PATH   # portable JDK 17
export ANDROID_HOME=$HOME/Android/Sdk                                  # platform 36, build-tools 36
```

~4 GB RAM on this WSL box: `gradle.properties` caps heaps. Long Gradle runs have killed the agent session twice; **run them in the background** and write to a log file (`./gradlew ... > build.log 2>&1`). The versions pinned in `gradle/libs.versions.toml` (AGP 8.13, Kotlin 2.3, Compose BOM 2026.06) match the sibling `~/projects/cap` app, so `--offline` works from the local Gradle cache.

## Commands

```bash
python3 tools/build_deck.py               # validate deck/*.txt → app/src/main/assets/{cards,testwords}.tsv (run after editing any deck file)
./gradlew --offline assembleDebug         # app/build/outputs/apk/debug/app-debug.apk (id fr.albin.flipword.debug)
./gradlew --offline assembleRelease       # app/build/outputs/apk/release/app-release.apk
./gradlew --offline testDebugUnitTest     # all JVM tests, incl. Robolectric screenshots
./gradlew --offline testDebugUnitTest --tests 'fr.albin.flipword.SchedulerTest'          # one class
./gradlew --offline testDebugUnitTest --tests 'fr.albin.flipword.render.*'              # only screenshots → app/build/renders/screen_*.png
adb install -r app/build/outputs/apk/release/app-release.apk
```

No emulator on this machine: `render/ScreenSnapshotTest` (Robolectric, `GraphicsMode.NATIVE`, plain `Application`) is the only way to see the screens. It renders every screen at 1080×2400, light and dark, from a seeded B1 learner.

Release signing reads `keystore.properties` (git-ignored; key at `~/Android/keys/flipword-release.jks`). Without it the release build falls back to the debug key, and **an APK signed with a different key cannot update the installed app** (Android forces an uninstall, which wipes all progress). `versionCode` is the build date (`260924`).

## Content pipeline

- `deck/fr/<level>.txt` — `word|French translation`, shown small under the word on the card back (the build fails if a card has none).
- `deck/usage.txt` — gap-fill test items, `level|sentence with ___|answer|wrong|wrong|wrong`, written to `assets/usage.tsv`.
- `deck/<level>.txt` — hand-written cards, `word|pos|clue|example` (`pos` ∈ n, v, adj, adv). `tools/build_deck.py` fails if a clue contains the word's stem, if an example doesn't use the word, or if a word is duplicated across levels. It warns when CEFR-J puts the word more than one level away.
- `data-src/*.csv` — the CEFR-J Wordlist 1.5 (A1–B2, free with citation) and the Octanove C1/C2 profile (CC BY-SA 4.0). They feed `testwords.tsv` (words for the yes/no tests, deck words excluded). The credits on the Me screen must stay.
- `DeckTest` checks the real assets: ≥120 cards per level, ≥4 words per part of speech per level, unique words, and pseudowords that are not real words.

## Architecture

Pure logic lives in `data/` (unit-tested without Android); Compose UI in `ui/`; one `AppViewModel` connects them.

- `data/Progress.kt` — `WordProgress` (per-word state, epoch days) and `Scheduler`, a fixed-ladder, Leitner-style scheduler for a yes/no signal. "Not yet" → streak 0, due tomorrow, **To learn** box. "I know" on a *new day* → streak+1, gaps 1/3/7/21/60/150 days; learned at streak 3 (three different days). A word known at first sight starts at streak 2 (one more check 3 days later). Same-day answers never promote, but a same-day "not yet" demotes. `known` (the last answer) decides the box; `learned` (streak ≥ 3) drives level progress. `Scheduler.correct` replays an answer as "not yet" from the state before it (kept and tested, but the session no longer has an "Oops" step).
- `data/Session.kt` — `SessionBuilder` builds exactly the daily goal of different words (set in Journal, 5–50): due reviews first, capped at the goal so missed days never pile up; then new words from the current level fill the rest, falling back to unseen lower-level words. A session stopped halfway continues with the cards left. Once the goal is reached, "New expedition" starts an extra round of the same size with words not seen today (`SessionBuilder.roundLeft`); only the goal counts for the streak. `SessionBuilder.plan` gives the home screen the same review/new split. `Activity` is the per-day answer log: streak = consecutive days that reached the goal, and yesterday's run still counts until today ends. `LevelStats` proposes the level-up test at 80 % learned.
- `data/LevelTest.kt` — each level block mixes three item types: a Yes/No checklist (real CEFR-J words + `Pseudowords` as false alarms), clue → word questions, and gap-fill "Use of English" sentences from `deck/usage.txt` (the Cambridge/Oxford/Duolingo core format). The score is `0.4·max(0, hits − falseAlarms) + 0.25·clues + 0.35·gaps`, and a level passes only with the overall bar (0.6 placement / 0.7 level-up) **and** 2 of the 3 skills. Placement is adaptive (`nextPlacementLevel`): it starts at A2, climbs on a pass, and drops to A1 if the first block fails. The result is the lowest failed level. Level-up is one longer block on the current level. A failed level-up hides the automatic proposal for 3 days (`AppState.testCooldownOver`).
- Words added by hand (Finds → Add a word) are `Card`s with the `my:` id prefix, stored in `AppState.mine` (same TSV line format as `cards.tsv`). `Deck.withMine` puts them in `byId` only, so they come back through reviews but never count in `byLevel`, level stats or tests. `Scheduler.added` gives them progress with `lastDay`/`firstDay = NEVER`, so adding a word is not practice. A reset keeps them and puts them back on the map.
- `data/Store.kt` — DataStore Preferences. `AppState` is the whole persisted snapshot; progress/activity/history are compact strings encoded by their own `encode/decode`. `saveAnswer` does a read-modify-write inside one `edit` (atomic), and each answer is saved as it happens.
- `ui/AppViewModel.kt` — holds `SessionUi` / `TestUi` / `TestResult` in memory. `answer` saves and moves to the next card in one step. Each word shows once per session (no re-queue: a "not yet" comes back tomorrow), so the counter never goes past the session size. `ui/FlipwordRoot.kt` picks a layer (welcome → test → result → session → summary → 3-tab main). There is no navigation library, and `BackHandler` closes the top layer.
- `ui/components/WordCard.kt` — the signature interaction, Tinder-style: drag with tilt and FOUND / NOT YET stamps, a threshold with a haptic tick, and past it the card flies off and the answer is saved at once (no answered state, no auto-delay). A tap before answering does a 3D `rotationY` flip to check the word. The front has "Show a hint" (first letter + length) and "In French". The answer buttons throw the card the same way (`fling`), there are TalkBack custom actions, and the system "remove animations" setting skips the animations.
- `reminder/Reminders.kt` — a daily WorkManager job at the chosen time that notifies only when the goal isn't reached. POST_NOTIFICATIONS is requested only when the user turns the reminder on. `speech/Speaker.kt` wraps offline TextToSpeech (en-GB, then en-US).

## Design conventions

The visual world is **"Night temple"**, a Maya jungle expedition after dark, which the user asked for on 2026-09-24 after rejecting the generic language-app look. It is dark-only (the ThemeMode setting is kept in the store, but there is no UI for it). Tokens are in `ui/theme/Theme.kt`: jungle-night ground, jade-stone `Flip.colors.card/stone*`, treasure gold (`primary` / `Flip.colors.gold`), torch orange for "not yet" and the streak, and a jade glow for "found". `levelColor` gives each level its own stone. Shapes are chiselled (`CutCornerShape`). Fonts: Cinzel (carved inscription: titles and the revealed word) + Alegreya Sans (clues and body), in `res/font`.

The theme is also in the words: levels are temples (`Level.temple`: Jungle Edge → The Lost City), To learn = **Map**, Known = **Treasure**, the streak = a torch, the level test = a "trial" that opens the temple door, and the tabs are Expedition / Finds / Journal. Keep the English simple (the user is a learner).

Every drawn material is in `ui/components/Temple.kt`: `stoneGrain` (rendered once into a cached bitmap — never draw per frame), `carvedFrame`, `FretBand` (Maya stepped fret), `TemplePyramid` (the level's progress; its tiers light up and the door opens at 80 %), `JungleLeaves`, `Fireflies` (the only looping animation: it has its own graphics layer and honours "remove animations"; screenshot tests set `StaticMotion.enabled` so frames can settle), and `GemRow` (mastery). The launcher icon is a vector adaptive icon (a gold pyramid whose door is a word card, scaled into the safe zone), including a monochrome layer.
