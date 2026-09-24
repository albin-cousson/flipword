# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
One person: a French-speaking developer improving their English vocabulary. They open the app for short daily sessions (5–10 minutes, on the bus or in bed), one hand on the phone, and want to feel that the effort is visibly paying off. English is the language being practised, so every screen of the app is written in simple English.

## Product Purpose
Flipword grows the user's English vocabulary at their real CEFR level (A1 → C2). A short placement test sets the starting level; each day the app deals a stack of word cards for that level; the user swipes to say whether they know the word; the app schedules unknown words to come back and confirms known ones over several days. When enough of the level is learned, the app offers a level-up test and, if passed, opens the next level with new words.

Success = the user comes back every day, the "Known" box keeps growing, and the level goes up because a test proved it, not because a counter said so.

## Positioning
A vocabulary deck sized to one learner's measured level, where the *clue comes first*: the card shows a definition sentence and the word's part of speech, the learner has to find the word, and only the flip reveals it. Levels move only through a re-test, so progress is earned, not assumed.

## Operating Context
- Daily ritual: a target of ~20 cards a day (new words + due reviews), a streak, and an optional gentle reminder notification.
- Card flow: front = part of speech + clue sentence. The user swipes right ("I know") or left ("I don't know") — or taps the matching buttons. The card flips and reveals the word, an example sentence and a pronunciation button. If the user said "I know" but the revealed word was not what they had in mind, they can correct it ("I was wrong").
- Two boxes: **To learn** (the "Box": words answered "I don't know", or not yet confirmed) and **Known** (confirmed words). Both are browsable lists showing the part of speech next to each word.
- A word is **learned** after three "I know" answers on three different days, with growing gaps (1 → 3 → 7 days). A word known at first sight still gets checked once more later. Learned words come back rarely (long interval) to catch forgetting.
- Placement test at first launch, and level-up test later: a yes/no vocabulary checklist (real words sampled from each level mixed with invented pseudo-words to detect guessing), then a scored result mapped to a CEFR level.
- Level-up test is proposed automatically when ~80 % of the current level's words are learned; it can also be started manually at any time.

## Capabilities and Constraints
- Native Android (Kotlin + Jetpack Compose), sideloaded APK built on this machine — no Play Store, no account, no network, all data on the phone.
- English only on cards (no French translation, by choice: full immersion).
- Offline pronunciation via Android TextToSpeech (depends on the phone's installed English voice).
- Level/part-of-speech data comes from the CEFR-J Wordlist 1.5 (A1–B2, Tono Laboratory, TUFS — free with citation) and the Octanove Vocabulary Profile C1/C2 (CC BY-SA 4.0); both must be credited in-app. Clue and example sentences are written for this app.
- Open: FSRS-style scheduling instead of the fixed ladder (later), user-added words (not planned).

## Brand Commitments
- Name: Flipword (working name).
- Voice: simple, warm, encouraging English a B1 learner can read without a dictionary. Never guilt-tripping about streaks.

## Evidence on Hand
- `data-src/cefrj-vocabulary-profile-1.5.csv`, `data-src/octanove-vocabulary-profile-c1c2-1.0.csv` — the source word lists.
- No users, testimonials or metrics exist; none should be invented.

## Product Principles
1. The clue comes first — the learner must retrieve the word, not just recognise it.
2. Progress must be earned and honest: "learned" needs several days, levels need a test, and a wrong "I know" is easy to correct.
3. Five minutes is a full session — the app must feel complete and rewarding in one short sitting.
4. Always visible growth: the Known box, the level and the streak show the work paying off.
5. Never punish a missed day; welcome the user back instead.

## Accessibility & Inclusion
Every swipe has an equivalent button (one-handed use, TalkBack). Text respects the system font scale. Card state (front/back) must be announced, not only animated.
