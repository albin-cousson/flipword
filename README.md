# Flipword

A personal Android app that grows your English vocabulary at your real CEFR level (A1 → C2), one swipeable card at a time.

## Overview

Flipword is built for one French-speaking learner who practises in short daily sessions. A placement test measures your level. Each day the app deals a small stack of cards for that level. Each card shows a clue sentence and the word's part of speech, and you swipe right ("I know") or left ("Not yet"). The card then flips to reveal the word, an example sentence and its pronunciation. Words you don't know come back until you have known them on three different days. When 80 % of your level is learned, a level-up test checks that you really progressed, and if you pass, the next level's words open up. Everything runs offline on the phone: no account, no network.

## Features

- **Placement test** (about 3–5 minutes), modelled on the big placement tests. For each level: a yes/no word checklist with invented words to catch guessing, clue → word questions (meaning), and fill-in-the-blank sentences (grammar and words in context). It is adaptive: it starts at A2, goes up after each pass, and down to A1 if needed. A level only counts as passed with a good total **and** 2 of the 3 skills. You can override the result.
- **Swipe cards**: a tinder-like swipe with I KNOW / NOT YET stamps and haptics, then a 3D flip that reveals the word, its French translation (small, under the word), a colour-coded part of speech, a highlighted example and text-to-speech. Buttons and TalkBack actions do everything a swipe does.
- **Hint** button: the first letter and the word's length.
- **Honest self-check**: "Oops, I was thinking of another word" turns an "I know" into "Not yet".
- **Spaced repetition**: "Not yet" → back tomorrow (and once more later in the same session). "I know" → back after 1, 3, 7 days. Known on 3 different days = learned, then long maintenance gaps (21, 60, 150 days). A word known at first sight is checked once more 3 days later.
- **Two boxes**: *To learn* and *Known*, each with search, level filter, part of speech and mastery dots. You can send a known word back to practise.
- **Daily goal** (10/20/30 cards), streak, 7-day chart, optional daily reminder that fires only if the goal isn't reached.
- **Level-up test**: proposed automatically at 80 % learned (and 3 days after a failed try), or available at any time from the Me tab.
- **1,003 hand-written cards** across A1–C2, and 6,797 CEFR-tagged test words.
- **"Night temple" design**: a Maya jungle expedition. Carved jade-stone cards, treasure gold, torch light, fireflies. Your level is a stepped pyramid that lights up as you learn, and the six levels are temples from the *Jungle Edge* (A1) to *The Lost City* (C2). Words go on your **Map** (to find) or into your **Treasure** (found).

## Tech Stack

| Layer | Choice | Why |
|---|---|---|
| App | Kotlin 2.3 + Jetpack Compose (BOM 2026.06), Material 3 | Native Android, same proven toolchain as the sibling Cap app; builds offline on this machine |
| Storage | Jetpack DataStore (Preferences) | Tiny per-word state for about 1,000 words; no database or migrations needed |
| Background | WorkManager | Daily reminder that survives reboots |
| Speech | Android TextToSpeech | Offline pronunciation (en-GB, then en-US) |
| Word data | CEFR-J Wordlist 1.5 + Octanove C1/C2 profile | The only openly licensed lists with CEFR level and part of speech for all six levels |
| Design | "Night temple": jungle green, jade stone, gold, torch orange; Cinzel + Alegreya Sans; textures and Maya motifs drawn in code | An adventure world the user chose so the app doesn't look like every other language app |
| Tests | JUnit 4 + Robolectric (native graphics) | Logic tests plus screenshots of every screen without an emulator |

## Prerequisites

- JDK 17 and the Android SDK (platform 36, build-tools 36). On this machine both are portable installs in `~/Android` (no sudo).
- Python 3 (only to rebuild the card assets after editing `deck/`).
- An Android 8.0+ phone (minSdk 26) with USB debugging, or any other way to copy an APK to it.

## Installation

1. Point the build at the toolchain (see [Configuration](#configuration)):
   ```bash
   export JAVA_HOME=$HOME/Android/jdk PATH=$HOME/Android/jdk/bin:$PATH ANDROID_HOME=$HOME/Android/Sdk
   ```
2. Make sure `local.properties` contains `sdk.dir=/home/<you>/Android/Sdk`.
3. For signed releases, copy `keystore.properties.example` to `keystore.properties` and fill in your keystore.
4. Build the APK:
   ```bash
   ./gradlew assembleRelease
   ```
5. Install it on the phone:
   ```bash
   adb install -r app/build/outputs/apk/release/app-release.apk
   ```

## Usage

1. Open Flipword and tap **Find my level**. Answer the yes/no words honestly (some are invented), then the clue questions.
2. Accept the level shown, or choose another one.
3. On **Learn**, tap **Start**. Read the clue and swipe right if you know the word, left if not yet. The card flips, and you can listen with 🔊. Swipe again or tap **Next card**.
4. Browse your two boxes in **Words**. In **Me**, set the daily goal, the reminder, auto-speak and the theme, take the level test, or retake the placement test.

### Editing the cards

Cards live in `deck/<level>.txt`, one per line:

```
curious|adj|Wanting to know or learn about something.|Children are naturally curious.
```

`pos` is `n`, `v`, `adj` or `adv`. Every word also needs a line `word|traduction` in `deck/fr/<level>.txt`. Test sentences live in `deck/usage.txt` (`level|sentence with ___|answer|wrong|wrong|wrong`). After editing, regenerate the assets:

```bash
python3 tools/build_deck.py
```

It fails if a clue contains the word, if the example doesn't use it, or if a word is duplicated. Rebuild the APK afterwards.

## Configuration

| Variable | Description | Required | Default |
|---|---|---|---|
| `JAVA_HOME` | JDK 17 used by Gradle | yes | — (`$HOME/Android/jdk` here) |
| `ANDROID_HOME` | Android SDK location | yes (or `sdk.dir` in `local.properties`) | — (`$HOME/Android/Sdk` here) |

`keystore.properties` (git-ignored) holds `storeFile`, `storePassword`, `keyAlias` and `keyPassword` for release signing. Without it, release builds use the debug key.

## Project Structure

```
deck/                  hand-written cards per level (source of truth for the content)
data-src/              CEFR-J and Octanove word lists (CSV)
tools/build_deck.py    validates deck/ and writes app/src/main/assets/{cards,testwords}.tsv
app/src/main/java/fr/albin/flipword/
  data/                pure logic: scheduler, session builder, level tests, DataStore store
  ui/                  AppViewModel, root layers, screens/, components/ (swipe card), theme/
  reminder/            WorkManager daily reminder
  speech/              TextToSpeech wrapper
app/src/test/          JUnit + Robolectric tests (render/ = screenshots)
PRODUCT.md             product context
design-system/         design system (ui-ux-pro-max)
```

## Available Scripts

| Command | Description |
|---|---|
| `./gradlew assembleDebug` | Debug APK (`fr.albin.flipword.debug`, installs next to the release) |
| `./gradlew assembleRelease` | Release APK in `app/build/outputs/apk/release/` |
| `./gradlew testDebugUnitTest` | All unit and screenshot tests |
| `./gradlew testDebugUnitTest --tests 'fr.albin.flipword.render.*'` | Screenshots only → `app/build/renders/screen_*.png` |
| `./gradlew lint` | Android lint report |
| `python3 tools/build_deck.py` | Validate cards and regenerate assets |

## Deployment

The app is sideloaded, not on the Play Store. Build `assembleRelease` and install the APK with `adb install -r` (or copy it to the phone). `versionCode` is the build date, so every new build installs over the previous one and keeps your progress, **as long as it is signed with the same key**.

## Testing

```bash
./gradlew testDebugUnitTest
```

- `SchedulerTest`: the spaced-repetition ladder, same-day rules, corrections, encoding.
- `SessionTest`: session building, the new-word cap, streaks, the 80 % test threshold.
- `DeckTest`: the real bundled assets (sizes, uniqueness, pseudowords) and test scoring, including that "yes to everything" never passes.
- `render/ScreenSnapshotTest`: PNG screenshots of every screen, light and dark.

## Troubleshooting

- **"App not installed" when updating**: the new APK is signed with a different key. Android then forces an uninstall, which erases all progress. Always build releases with the same `keystore.properties`.
- **No sound on 🔊**: the phone has no English text-to-speech voice. Install one in Android Settings → Text-to-speech.
- **Gradle runs out of memory on a small machine**: `gradle.properties` already caps heaps. Add `--no-daemon`.

## License

Code is licensed under the MIT License — see [LICENSE](LICENSE). The word lists keep their own terms: CEFR-J (free with citation) and Octanove C1/C2 (CC BY-SA 4.0). Fonts are under the SIL OFL.
