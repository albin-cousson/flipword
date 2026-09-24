# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

**Flipword** is a personal, sideloaded Android app (Kotlin + Jetpack Compose, single module `:app`, package `fr.albin.flipword`) for learning English vocabulary by CEFR level (A1–C2). A placement test sets the level; daily sessions deal swipeable cards (clue + part of speech on the front, the word + example on the back); spaced repetition decides when words come back; a level-up test moves the user up. One user, no network, no account, all data on-device (DataStore). UI copy is simple English (the user is a French learner, and the English is deliberate). Product context lives in `PRODUCT.md`, the visual direction in `design-system/flipword/MASTER.md`.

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

- `deck/<level>.txt` — hand-written cards, `word|pos|clue|example` (`pos` ∈ n, v, adj, adv). `tools/build_deck.py` fails if a clue contains the word's stem, if an example doesn't use the word, or if a word is duplicated across levels. It warns when CEFR-J puts the word more than one level away.
- `data-src/*.csv` — the CEFR-J Wordlist 1.5 (A1–B2, free with citation) and the Octanove C1/C2 profile (CC BY-SA 4.0). They feed `testwords.tsv` (words for the yes/no tests, deck words excluded). The credits on the Me screen must stay.
- `DeckTest` checks the real assets: ≥120 cards per level, ≥4 words per part of speech per level, unique words, and pseudowords that are not real words.

## Architecture

Pure logic lives in `data/` (unit-tested without Android); Compose UI in `ui/`; one `AppViewModel` connects them.

- `data/Progress.kt` — `WordProgress` (per-word state, epoch days) and `Scheduler`, a fixed-ladder, Leitner-style scheduler for a yes/no signal. "Not yet" → streak 0, due tomorrow, **To learn** box. "I know" on a *new day* → streak+1, gaps 1/3/7/21/60/150 days; learned at streak 3 (three different days). A word known at first sight starts at streak 2 (one more check 3 days later). Same-day answers never promote, but a same-day "not yet" demotes. `known` (the last answer) decides the box; `learned` (streak ≥ 3) drives level progress. `Scheduler.correct` replays an answer as "not yet" from the state before it ("Oops, I was thinking of another word").
- `data/Session.kt` — `SessionBuilder` (due reviews first, capped at the session size so missed days never pile up; then new words from the current level, falling back to unseen lower-level words; new words per day capped at 60 % of the goal). `Activity` is the per-day answer log: streak = consecutive days that reached the goal, and yesterday's run still counts until today ends. `LevelStats` proposes the level-up test at 80 % learned.
- `data/LevelTest.kt` — Meara-style Yes/No tests: real CEFR-J words plus `Pseudowords` (false alarms), scored `0.6·max(0, hits − falseAlarms) + 0.4·clueQuestions`. Placement chains short per-level blocks from A1 until one fails (pass ≥ 0.6), and that level is the start. Level-up is one longer block on the current level (pass ≥ 0.7). A failed level-up hides the automatic proposal for 3 days (`AppState.testCooldownOver`).
- `data/Store.kt` — DataStore Preferences. `AppState` is the whole persisted snapshot; progress/activity/history are compact strings encoded by their own `encode/decode`. `saveAnswer` does a read-modify-write inside one `edit` (atomic), and each answer is saved as it happens.
- `ui/AppViewModel.kt` — holds `SessionUi` / `TestUi` / `TestResult` in memory. A "not yet" card is re-queued once, 4 cards later, in the same session. `ui/FlipwordRoot.kt` picks a layer (welcome → test → result → session → summary → 3-tab main). There is no navigation library, and `BackHandler` closes the top layer.
- `ui/components/WordCard.kt` — the signature interaction: drag with tilt and I KNOW / NOT YET stamps, a threshold with a haptic tick, spring-back, then a 3D `rotationY` flip. Once revealed, a swipe sends the card off. Every gesture also has a button and TalkBack custom actions, and the system "remove animations" setting skips the flip animation.
- `reminder/Reminders.kt` — a daily WorkManager job at the chosen time that notifies only when the goal isn't reached. POST_NOTIFICATIONS is requested only when the user turns the reminder on. `speech/Speaker.kt` wraps offline TextToSpeech (en-GB, then en-US).

## Design conventions

Tokens are in `ui/theme/Theme.kt`: learning indigo `#4F46E5` + progress green (`Flip.colors.know`) + warm amber for "not yet" (never red: not knowing a word is not a failure). Parts of speech are colour-coded (`Flip.colors.pos`). Each CEFR level has a deep, white-text-safe hue (`levelColor`). Nunito (display) + DM Sans (body) are variable fonts in `res/font`. Light and dark themes are both first-class (System/Light/Dark on the Me screen). The launcher icon is a vector adaptive icon (`drawable/ic_launcher_*`, including a monochrome layer).
