---
status: proposed
date: 2026-12-11
---
# Townword drops the game and becomes an English trainer

## Context

ADR 035 made Townword a game that teaches: *the goal is learning
English; the strategy game is how*. On 2026-12-11 the owner decided
that the game goes away (#2621). Townword becomes a trainer of the
American English the owner uses every day, work talk, messages, phrasal
verbs and speaking, and every hour of work goes to that. The owner is
the only player, and their recorded goal is to come out able to use
English, with phrases, phrasal verbs and usage examples (#1001).

This ADR says what the product is now, deletes the game in three
ordered steps, names what replaces each part learning reads, and names
what survives. It writes no code and no content.

What trunk holds, checked at `1bb0548e9`:

- **The content is 335 words in 67 lessons of 5, with 750 frames and 8
  texts** (`apps/api/content/lessons/`: `words.json`, `lesson-1.json`
  to `lesson-67.json`, `texts.json`). 45 of the words are multi-word
  units, in 9 unit lessons.
- **The first 16 lessons, 80 words, are the game's vocabulary.**
  `curriculum.json` counts them as the chrome lessons: the words the
  game's English chrome uses (ADR 037, check 9). By `ngsl-1.2.csv`, 66
  of the 80 rank in the NGSL's first 1 000, 11 in its second and 3 in
  its third: *mayor* (2779), *truck* (2113) and *storage* (2707). 93 of
  the 750 frames name *mayor*, *truck*, *storage*, *waste*, *clean-up*,
  *region*, *site* or *town*.
- **A review is a gloss choice or a typed gap.** `reviewPromptOf`
  answers a recognition, the word in its frame with the glosses of its
  lesson to choose among, while the card's state is `learning`, and a
  recall, the gloss and the gapped frame with the answer typed, after.
  FSRS runs at a desired retention of 0.9 (`defaultMemoryTerms`). No
  review asks for a sentence or a sound.
- **A lesson needs a town.** `StartSchoolLesson`
  (`packages/domain/src/town/school/application/`) resolves the
  player's town, and `admitSchoolLesson` refuses a lesson the player
  holds a card of, a busy lesson slot, a school level under the
  lesson's `requiredSchoolLevel` and a start that would pass the school
  level's `learningCap`. All 67 lessons require level 1. The cap is 15
  at school level 1 and 5 more a level, 60 at level 10
  (`apps/api/content/town/school.json`), and it counts the cards whose
  stability is under 4 days (`isInLearning`, ADR 048).
- **A lesson takes 300 s, and its cards enter when it ends.** Every
  lesson file says `durationSeconds: 300`. `lessonDurationSecondsAt`
  scales it by the school level's `lessonPercent` and the season's
  study percent: 300 s at level 1, 225 s there in winter, 165 s at
  level 10. The start stores a row of `town_lesson_slots`, and the
  cards enter with `enteredAt` at the slot's `finishesAt`, written by
  the next request that passes through `mutateTown`
  (`settleSchoolLesson`). Nothing else enters a card.
- **The slot hangs from the town.** `town_lesson_slots.town_id` is the
  table's primary key and references `towns` on delete cascade, so a
  dropped town takes a started lesson with it.
- **Every review runs inside the town's mutation.** `mutateTown`
  (`packages/domain/src/town/application/`) locks the player, reads the
  town, settles the lesson slot and pins the clock no earlier than the
  town's `storedAt`. It wraps `ServeDueReviews`, `SubmitReviewAnswer`,
  `RequestReviewHint`, the four placement use cases and the holdout
  check's three mutations.
- **A review pays the town.** When an answer leaves every held word of
  a lesson retained, `answerReview` stores a row of `earned_skills`,
  +5 % of money (`curriculum.json`'s `skill`), re-bases the town's
  stocks at that instant and records `skillEarned` in Town News. Its
  verdict carries `earnedSkill` and `openedLevel`, the building level
  the answer's words opened: `openedLevelOf` reads `wordShortfallOf`,
  which reads `levelWordNeedOf`.
- **The chrome phase reads the earned skills.** Under `es`,
  `chromePhaseOf` answers `scaffold` until the player holds a card of
  every chrome lesson, `both` until every chrome lesson has a row of
  `earned_skills`, and `english` after. `DrizzleChromeProgressReader`
  joins `towns` and `town_lesson_slots` to read it.
- **`GET /town` is the learner's read too.** Beside the town,
  `TownOverviewSchema` (`packages/contracts/src/town/TownOverview.ts`)
  carries `lessons`, `releasedLessons`, `texts`, `dueHoldoutChecks`,
  `hasBandStarted`, `bandLines`, `skills`, `lessonSlot`, `learning`
  with the cap, `stableWordCount`, `retainedWordCount`, `nextStep`,
  `chromePhase`, `scaffold`, `scaffoldVersion` and `nextDueAt`. On
  Android `TownSnapshot` is read by `SchoolViewModel.kt` and
  `TodayViewModel.kt`, and by the reviews, the shell's bar and ring and
  the study reminder's sink. `GET /town/texts/{textId}` and
  `GET /town/frames` resolve the town before they read the learner
  (`ResolveTownForReading`).
- **The holdout withholds 1 word in 10.** At a band's first lesson
  `bandStartDrawn` draws ⌊10 %⌋ of the band's card words outside the
  chrome lessons. They are stored in `held_out_words`, enter no card,
  are checked at weeks 8 and 24, and are released after the week-24
  check as lessons of 5 named `released-<band>-<position>`, through the
  lesson slot. Migration `0034`, which created `band_starts`, was
  committed on 2026-11-05, so no check can fall due before 2026-12-31
  and no word can be released before 2027-04-22.
- **A lesson is studied once one card of it is held**
  (`holdsLessonCards`), so a lesson entered without its held-out word
  reads as studied.
- **The feedback budget lives in the town's content.**
  `AskSentenceFeedback` reads `feedbackBudget`, 20 requests a player
  and 30 in all in any 24 hours, from `TownCatalog.townSettings()`,
  which reads `apps/api/content/town/town.json`.
- **A recording is a file named by its frame.** `MediaPhoneRecorder`
  keeps one take a frame at `takes/<sha256 of the frame>.m4a` under the
  app's no-backup files (ADR 060). No table holds it.
- **The deploy migrates before it serves.** In `deploy.yml` the
  `deploy` job needs `migrate`, which runs `db:migrate`, so for a
  moment the api of the commit before answers on the new schema. One
  `db:migrate` applies its pending migrations in one transaction
  (`apps/api/CLAUDE.md`).
- **Sentence feedback answers no player yet.** `sentence-feedback-2`
  did not clear ADR 062's bar (its Note of 2026-12-11).

The audit behind #2621 sorted the town into what learning never reads,
what it reads and the town itself. Four of its leads do not hold on
trunk, and this ADR places them where the code puts them:

- `town/building/domain/levelWordNeedOf.ts` is read by a review, through
  `openedLevelOf` in `AnsweredReview.ts`. It is step 2's to cut off and
  step 3's to delete.
- `packages/domain/src/grid` is read by `FoundTown` alone
  (`lowestFreeCell`). It goes with the town in step 3.
- The web's `town.*` routes are not parked code: `apps/web` was last
  changed on 2026-12-08. Its two map routes go in step 1 and its three
  town routes in step 3, as Android's do.
- `docs/art/` is not the town's alone: by the art bible *One drawing
  per place serves both the town and that word's card*, and
  `apps/web/src/school/wordArtOf.ts` draws from it.

## Decision

Townword is a trainer. The game is deleted in three ordered steps, the
learner's state survives each by migration, and nothing new is built
for the town from today.

### The words

- **Trainer**: what Townword is now. It teaches words and multi-word
  units by lessons, reviews, readings and the learner's own sentences.
  It holds no resource, no building, no wait and no reward.
- **Learner**: a player as learning reads them, their cards, the bands
  they placed out of and their scaffold, as `Learner`, `LearnerStores`
  and `readLearner` already say. The account stays a **player**:
  `players`, `PlayerId` and every identifier keep their names.
- **Learner read**: the one read that answers what a learner studies
  next. It replaces `GET /town`.
- **Retained lesson**: a lesson at the review after which every word of
  it the learner holds a card for, and at least one, is retained
  (`isLessonRetained`). It is stored once with that instant and never
  taken back. It is what ADR 036's rule 7 called a skill, without the
  resource.
- **Owed word**: a word with no card in a lesson the learner holds
  another card of. It is how a held-out word comes back.

### 1. What Townword is now

- **Townword trains the American English its learner uses every day**:
  work talk, messages, phrasal verbs and speaking. The name stays, and
  the repo, the packages and every identifier keep `myGame`.
- **Nothing is produced, built, waited for or earned.** A lesson, a
  review, a reading and an own sentence are the whole loop. Every
  mechanic that only carried OGame's loop goes.
- **What ADR 035 decided for learning stands**: American English, FSRS
  lazily evaluated (ADR 036), content drafted offline behind the
  content gate (ADR 037), the scaffold language (ADR 038), and *absence
  never costs*, with ADR 028's refused hooks and PRD row W10.
- **What the architecture decided stands**: the server is the only
  source of truth (N1), state is derived on read and no process
  advances it (ADR 005 for the principle, ADR 036 for memory), the
  domain is pure (ADR 004), and the clients are the web and Android
  (ADR 034).
- **No change adds to the town.** From this ADR's acceptance a ticket
  on the town deletes, or fixes what a step needs to delete safely.

### 2. The order, and the four rules that bind every step

The game goes in three steps, each in as many slices as its tickets
need. A step starts when the one before it is merged and deployed.

1. **Deleted, never adapted.** No flag, no hidden screen and no field
   kept for an old client: a route, its contract, its use case, its
   table and its screens on both clients go together, and what replaces
   a part is built new under `learning` (`CLAUDE.md`, *Rebuild, never
   adapt*).
2. **Code first, table second.** The deploy that stops reading and
   writing a table comes before the deploy whose migration drops it,
   because `migrate` runs before `deploy` and the api of the commit
   before would otherwise answer on a schema it cannot read.
3. **The learner's state survives by migration; the game's state goes
   with its tables.** Section 6 lists both. This is no second reset:
   ADR 035's exception stays spent, nothing is emptied to start again,
   and the owner's decision of 2026-12-11 is what deletes the town.
4. **Between steps the town is poorer, never wrong.** A step may leave
   a building with no effect or a tab with less on it. Every amount the
   server still answers is one its stored state and rates derive.

### 3. Step 1: what learning never reads

No production file of `account`, `holdout`, `learning`, `memory`,
`placement` or `report` under `packages/domain/src` imports any of
this. One test does: `answerReviewSkill.test.ts` builds a `Job`. The
town that stays holds it, though: `Town.ts`, `settleTownTo.ts` and
`derivePeople.ts` import `town/hiring` and `town/jobs`, and both
clients draw it on Today and on the town's screens. So this step edits
what stays as well as deleting what goes.

- **Domain**: `packages/domain/src/town/jobs`, `town/hiring` and
  `town/away`, and in `town/guidance` the goals (`TownGoal.ts`,
  `nextGoalOf.ts`, `GuidanceDismissals.ts`, `DismissGuidance.ts`) and
  the tips (`TipKind.ts`, `tipKinds.ts`, `tipOf.ts`, `SeenTips.ts`,
  `MarkTipSeen.ts`). `NextStep.ts` and `nextStepOf.ts` stay for
  step 2, and `readyMinuteOf.ts` for step 3, since a place's card reads
  it (`apps/web/src/town/placeCardOf.ts`).
- **The Town aggregate**: the files of `town/domain`, `town/building`
  and `town/application` that import the three folders stop. A town
  holds no hire and no job, no hire occupies its people, and
  `settleTownTo` brings no job back.
- **Api**: `apps/api/src/town/jobs` and `apps/api/src/town/hiring`, the
  goal and tip controllers of `apps/api/src/town/guidance`, and their
  adapters under `apps/api/src/town/infrastructure/persistence`.
- **Routes**, 11: `GET /town/map`, `GET /town/map/{area}`,
  `POST /town/jobs`, `POST /town/jobs/quote`,
  `POST /town/jobs/{sentAt}/call-back`, `POST /town/clean-ups`,
  `POST /town/clean-ups/quote`, `POST /town/hiring`,
  `DELETE /town/hiring/{hire}/{startedAt}`, `POST /town/tips/{tip}` and
  `POST /town/guidance/dismissal`. `GET /town` loses `hiring`, `job`,
  `tip`, `away` and the `goal` of its next step.
- **Tables**: `town_jobs`, `site_clean_ups`, `town_hires`,
  `town_hiring_orders` and `player_seen_tips`, and the columns
  `towns.guidance_dismissed_at` and `towns.seen_at`. `town_events`
  types its `hire` column by `town_hires`' enum and names six hiring,
  job and clean-up kinds, so the step's migration deletes those events
  and the enum goes when no column reads it.
- **Contracts**: `packages/contracts/src/town/jobs` and `town/hiring`,
  and `Goal.ts`, `TipKind.ts` and `MarkTipSeen.ts` of `town/guidance`.
- **Android**: the module `feature/jobs`; the packages `hiring` and
  `guidance` of `feature/town`; and `town/jobs`, `town/hiring` and the
  goal and the tip of `town/guidance` under `core/model` and
  `core/network`. What stays stops reading the five fields:
  `TownSnapshot.kt`; in `feature/today`, `TodayScreen.kt`'s `JobOut`,
  `TodayViewModel.kt`'s `TownSnapshot.Away`, `TodayUiState.kt`,
  `TodayUiStateMapping.kt` and `TodayVisit.kt`; in `feature/town`,
  `TownViewModel.kt`, `TownUiState.kt` and `TownUiStateMapping.kt`.
- **Web**: the routes `town.map.index.tsx` and `town.map.$area.tsx`,
  and `apps/web/src/map`; in `apps/web/src/town`, the hiring
  (`HiringSection.tsx`, `HireCard.tsx`, `hireCardOf.ts`,
  `useTownHiring.ts`), the tip and the goal (`TipNote.tsx`,
  `goalLinesOf.ts`, `TownGoal.ts`, `useTownGuidance.ts`),
  `jobNextInstantOf.ts` and `useForgetAwayOnLeavingToday.ts`; and
  Today's `Gained.tsx`. What stays stops reading the five fields:
  `liveTown.ts`, `useTown.ts`, `townRepaintDelayMsOf.ts` and
  `TownGrid.tsx` in `apps/web/src/town`, and `TodayScreen.tsx`,
  `useUnclosedNews.ts` and `nextLevelRowsOf.ts` in
  `apps/web/src/today`.
- **Catalog**: the keys `map.*` and `android.jobs.*`, and the hiring,
  goal and tip keys under `town.*` and `android.town.*`.
- **Content**: the `job`, `waste`, `goals`, `tips` and
  `awayAfterSeconds` entries of `apps/api/content/town/town.json`, and
  the hires of `office.json`. The office stays a building with no
  effect until step 3.
- **Docs**: PRD rows S2 and S10 to S17, `CONTEXT.md`'s *Hires and jobs*,
  and the waste family of `docs/art/catalog.md`.

### 4. Step 2: what learning reads, and what replaces it

After this step no file under `packages/domain/src` outside `town`,
`report` and `season` imports the town, a new account learns without
naming one, and the town still reads the learner's cards where it did.

| Learning reads today | Replaced by |
|---|---|
| `StartSchoolLesson`, `POST /town/lessons` | `StartLesson`, `POST /lessons` |
| `StopSchoolLesson`, `DELETE /town/lessons/{lessonId}` | nothing: a start enters its cards at once |
| The lesson slot, `settleSchoolLesson`, `lessonDurationSecondsAt` | nothing: there is no timer |
| `mutateTown` around the reviews and the placement | `mutateLearner`: the player's lock and one transaction |
| `answerReview`'s skill, its re-base and its Town News line | the retained lesson, stored by the same review |
| `earned_skills` in `chromePhaseOf` | `retained_lessons` |
| `GET /town`, `TownSnapshot` | `GET /learner`, a learner snapshot |
| `GET /town/texts/{textId}`, `GET /town/frames` | `GET /texts/{textId}`, `GET /frames` |
| `nextStepOf` in `town/guidance` | the same rule under `learning`, three kinds |
| The holdout: its draw, its checks and its released lessons | nothing: it ends; `band_starts` stays |
| The learning cap in `school.json`, the feedback budget in `town.json` | `learningCap` and `feedbackBudget` in `curriculum.json` |

**A lesson starts without a town.** `StartLesson`, under `learning`,
takes the player and the lesson. Inside the player's lock it refuses:

- `LessonNotFound`, when the curriculum holds no such lesson;
- `LessonAlreadyStudied`, when the learner holds a card for every word
  of it;
- `LearningCapReached`, when the cards in learning plus the words that
  would enter pass the cap.

Otherwise it enters one card for each word of the lesson the learner
holds no card for, with `enteredAt` at the start, due at once, and
stores the band's start, the band and the instant alone, when the
lesson is the first of a band the learner has not placed out of. It
answers the learner read. `LessonUnderStudy`, `StudySlotBusy`,
`LessonSchoolTooLow` and `LessonStudyNotFound` go, and the lesson files
lose `durationSeconds` and `requiredSchoolLevel`.

With a cap of 15, a learner with 10 cards in learning starts a lesson
of 5, since 10 + 5 does not pass 15, and one with 11 is refused, as
`admitSchoolLesson` refuses today.

**The word reading needs no timer.** A word is read *from its lesson's
start until its first review* (ADR 042), and `readFirstOf` already
names every lesson that holds a due card never reviewed, so both
clients open the lesson's words before its first reviews. With the
cards entered at the start, the reading comes first and the first
recognition waits for the learner, never for 300 s.

**The learner read.** `GET /learner` answers `LearnerOverviewSchema`
(`packages/contracts/src/learning/`): `lessons`, each with its `id`,
`theme`, `isStudied`, `words` and `enteringWordCount`; `texts`;
`hasBandStarted` and `bandLines`; `learning` with `cap`, `inLearning`,
`retainedWords` and `nextInLearningDueAt`; `stableWordCount` and
`retainedWordCount`; `nextStep`; `chromePhase`, `scaffold` and
`scaffoldVersion`; `nextDueAt` and `readAt`. It is one round trip to
the store and it writes nothing: with no slot to settle and no visit to
stamp, ADR 005's *a read that writes nothing* holds again. The lesson's
`skill`, `releasedLessons`, `dueHoldoutChecks`, `skills` and
`lessonSlot` have no successor, and `GET /town` keeps the town's fields
alone until step 3.

**The next step** keeps three kinds: `reviews`, with its count and
`readFirst`; `lessonToStudy`, the first lesson in curriculum order,
outside the bands placed out, that has a word with no card and that the
cap admits; and `caughtUp`, with the reason `learningCap` or
`lessonsDone` and its `text`. `holdoutCheck`, `lessonRunning`
and `releasedLesson` go, with the reason `schoolTooLow`.

**The chrome phase without earned skills.** Under `none` the chrome is
English. Under `es` it is:

1. `scaffold` until the learner holds a card of every chrome lesson, as
   today;
2. `both` until every chrome lesson is a retained lesson;
3. `english` after.

`retained_lessons` holds the player, the lesson and the instant.
`answerReview` writes a row at the review that today earns the skill,
and nothing takes one back, so the chrome *never goes back for a given
scaffold* (ADR 038). The migration that creates the table copies every
row of `earned_skills`, its `player_id`, `lesson_id` and `earned_at`,
so no learner's chrome moves at the cut. The next deploy's migration
copies any row the first one missed, since the api of the commit before
can still earn a skill while the first runs (rule 2).

The phase is stored and not derived from the cards because a retained
word is lost at one wrong recall, and FSRS aims at 9 recalls right in
10. Were each of the 80 chrome words recalled at that 0.9, all 80 would
be right together about 2 times in 10 000, so a derived phase would
turn the chrome back at nearly every round of reviews.

**A review without the town.** `answerReview` keeps the card, the
pending review and the review log as they are. It stops reading
`earned_skills`, the town and Town News. Its verdict keeps
`stableWordCount` and `retainedWordCount`, loses `openedLevel` and
`earnedSkill`, and names the lesson that review retained, if any, with
the words the learner holds of it. `earned_skills` is frozen from here:
the town keeps the rates its rows give until step 3 drops it, so no
stock is re-based.

**The learning cap stays, at 15 for every learner.** With the timer
gone it is the one rule that bounds how many new words a day brings, so
it cannot go with the school. It counts the cards under 4 days of
stability, as ADR 048 has it. 15 is what every town starts with and the
one value a learner holds without building; it is one line of
`curriculum.json`, changed without a migration. A learner whose school
stood above level 1 holds a lower cap after this step and loses no
card: the cap refuses a start and nothing else.

**The 300 s timer goes.** It is OGame's wait. It delays the first
review and teaches nothing the reading does not.

**The holdout ends.** It is a within-player comparison whose analysis
counts *Every player who started the band* (ADR 037). With one learner
it measures that learner once, and it costs them 1 word in 10 of every
band for 24 weeks, words they asked to use. Learning claims rest *on
item-level retention from the review log*, as ADR 035 has them.

**The game-vocabulary lessons stay.** No word leaves `words.json` and
no id changes, in these steps or after: content cannot see who holds a
card, so *every word id that has a card survives* is kept by never
removing one. The 16 lessons keep their place and stay the chrome
lessons through the three steps; check 9 keeps passing, since a deleted
chrome message only takes words out of what it reads. 77 of their 80
words are everyday English from the NGSL's first 2 000. What the
trainer's chrome needs of them, and what becomes of the frames that
name the town, is the content ADR's (see *Not decided*).

**Two settlements come before their tables go.**

- **A started lesson.** It is settled twice, as `retained_lessons` is
  copied twice. The first deploy of this step carries a migration that
  enters the cards of every row of `town_lesson_slots` and deletes the
  row: one card for each word of the row's lesson that the town's
  player holds no card for, in the state `MemoryCard.entered` gives,
  with `entered_at` at the row's `finishes_at`. For a finished row that
  is the instant the next request would have written. A row still
  running gets cards entered ahead of the migration, by 300 s at most,
  the longest a lesson lasts; a card never reviewed is due at its
  `enteredAt` (`dueInstantOf`), so they fall due when the lesson would
  have ended. The api of that deploy ships `StartLesson`, writes no
  slot and reads none.
  The api of the commit before can still write a row between that
  migration and its own last request. Such a row is left unread: its
  learner sees the lesson unstarted and holds no card of it, so if it
  is the last chrome lesson their chrome reads `scaffold` where a
  finished slot reads `both` today (`ReadChromePhase`), until they
  start it again or the next deploy. That deploy's migration settles
  any row left the same way and drops the table.
  The migrations carry the 67 lessons' word ids as values, since SQL
  cannot read `words.json`. A row naming a released lesson finds no
  values and enters nothing; its words are owed words. A migration
  test seeds a running slot, a finished one and one whose cards are
  held, and reads the cards after.
- **A held-out word.** It is released by the rule above, not by a
  write: once `StartLesson` reads no `held_out_words`, a held-out word
  whose lesson the learner has not started enters with that lesson, one
  whose lesson the learner has started is an owed word, so the next
  step offers that lesson again and its start enters the word alone,
  and one no lesson teaches yet has nothing to settle. A unit kept back
  by a held-out word is owed the same way. The next deploy's migration
  drops `held_out_words`, `holdout_check_words` and `holdout_checks`. A
  check's score, were one taken before the drop, goes with it.

Also deleted in this step: `packages/domain/src/town/school` and
`packages/domain/src/holdout`, whose `BandStart` and its repository
move under `learning` without the held-out words and the checks;
`apps/api/src/town/school` and `apps/api/src/holdout`; the four
`/holdout-checks` routes; `packages/contracts/src/holdout` and
`town/school`; Android's `feature/holdout`; the web's
`learn.check.$band.$week.tsx`; the catalog keys `holdoutCheck.*` and
`android.holdout.*`; the content gate's `checkSkill` with
`curriculum.json`'s `skill`; PRD row S9's study percent; and
`CONTEXT.md`'s Lesson slot and Holdout entries.

### 5. Step 3: the town

By now nothing outside the town reads it.

- **Domain**: what is left of `packages/domain/src/town`
  (`application`, with `FoundTown.ts` and `mutateTown.ts`, `building`,
  with `levelWordNeedOf.ts`, `domain`, `guidance`, with
  `readyMinuteOf.ts`, `news`, `resources`, `testing`), and
  `packages/domain/src/grid`, `season` and `report`.
- **Api**: `apps/api/src/town` and `apps/api/src/report`,
  `apps/api/src/content/infrastructure/json/JsonTownCatalog.ts`, the
  content gate's `checkWordNeed`, and `apps/api/content/town/`.
- **Routes**, 7: `GET /town`, `POST /town`, `GET /town/news`,
  `POST /town/work`, `DELETE /town/work/{building}/{level}`,
  `GET /report` and `POST /report/close`.
- **Tables**: `towns`, `town_buildings`, `town_waiting_work`,
  `town_events` and `earned_skills`, the columns
  `players.report_read_at` and `players.report_served_at`, and the
  enums only they read.
- **Contracts**: `packages/contracts/src/town` and `report`, and
  `BuildingContent.ts` and `TownContent.ts` of `content`.
- **Android**: the modules `feature/town` and `feature/report`, the
  town of `core/model` and `core/projection`, and the Town tab.
- **Web**: the routes `town.index.tsx`, `town.$building.tsx` and
  `town.news.tsx`, the folders that draw only them, and the Town tab.
- **Catalog**: the keys `town.*`, `android.town.*`, `report.*`,
  `android.report.*`, `news.*` and `names.*`.
- **Docs**: PRD rows M2 to M8, S3 to S6, S8 and the rest of S9, with
  the rewrites of section 7; `CONTEXT.md`'s *Holdings* but for Player,
  *Resources*, *Buildings*, *The Report and Town News*, the Skill
  entry, and Season and Year under *Time*; `docs/setting/town.md`; the
  town's families of `docs/art/catalog.md`, each drawing kept only
  where a word's card still shows it.

A folder or a key that keeps learning code under the school's name
(`feature/school`, `apps/web/src/school`, `school.*`) is renamed in
this step, when the building it was named for goes.

### 6. What survives, by migration

Eleven of the 25 tables stay, with every row:

- the account: `players`, `sessions` and `account_tokens`;
- memory: `cards`, `pending_reviews` and `review_log`;
- the band starts and the placement: `band_starts`, `placements`,
  `placement_words` and `placement_scores`;
- the own sentences: `sentence_feedback_requests`.

One is added, `retained_lessons`, filled from `earned_skills`. Fourteen
go: five in step 1, four in step 2 and five in step 3.

Every word id in `words.json` stays, with or without a card. A frame's
text is the name of its take on the phone, so these steps change no
frame: a rewritten frame orphans a recording no migration can reach.

What goes with its table is the game's state: stocks, building levels,
work, hires, jobs, clean-ups, Town News, seen tips, and the percent a
skill gave.

### 7. Superseded and amended

- **Superseded by this ADR**, each whole, at the step that deletes its
  subject:
  - **007**, people and food; **011**, the build queue;
  - **012**, the lesson slot and skills as arts;
  - **013**, Town News; **014**, the map;
  - **016**, **017** and **022**, seasons;
  - **018**, **019** and **021**, hiring, jobs and trucks;
  - **039**, the skill curve; **040**, the town rebuild.
- **ADR 035**: its game premise is superseded, *the strategy game is
  how*, the town as the setting, the table of names, skills that
  multiply a rate, and the holdout. Section 1 lists what stands.
- **Amended by this ADR**:
  - **005**: resources go; state derived on read stays, for memory;
  - **008**: the building files go; content as JSON behind a port
    stays, for the lessons;
  - **027**: the one live read is the learner's; the Report, the goal
    and the tips go;
  - **028**: the store sizing goes; the refused hooks stay;
  - **036**: rule 1's transaction holds the player's lock and no town;
    rule 6 has no slot and no timer, a start enters the cards; rule 7
    stores a retained lesson and pays nothing;
  - **037**: the holdout ends, check 10 goes, and no word id is ever
    removed;
  - **038**: the chrome's third phase reads retained lessons;
  - **041**: its town waves are done or deleted; placement still waits
    for band 1's lessons;
  - **042**: a lesson has no minutes; the next step keeps three kinds;
    food and the goal go;
  - **043**: places and resources go; the tokens and the type stay;
  - **044**: its holdout clauses go; a unit kept back is an owed word;
  - **045**: the words a building level needs go; the stable word and
    the retained word stay as it defines them, the learner's two
    counts;
  - **046**: the reminder reads the learner read, and fires for no
    lesson finishing and no holdout check;
  - **047**: the town home and its places go; the accent stays;
  - **048**: the cap is the curriculum's, 15, not the school level's;
  - **049**: a text opens on the learner read, at
    `GET /texts/{textId}`;
  - **057** and **061**: the bar has three tabs, Today, Learn and Me;
    *What happened* and *While you were away* go;
  - **062**: the feedback budget is the curriculum's.
- **Unchanged**: 001, 002, 004, 006, 009, 015, 031, 034, 050, 051, 058,
  059 and 060. ADR 052, 054, 055 and 056 keep their rules and lose the
  town's features from their tables.
- **PRD**, each row rewritten by the step that deletes what it
  describes; until then it describes the code:
  - superseded: M2 to M8, S2 to S6, S8 to S17, the parts ADR 035
    re-cut into W1 and W4, and W9, whose subject goes with ADR 007;
  - amended: the opening sentence; S1, lessons started with no town
    and retained with no pay; S22, the learner read; S23, no holdout;
    S25, texts on the learner read; S26, the budget's home; N1 to N4,
    the learner read and the learner's mutations for the town's; N5,
    learning content alone; N6, the third phase by retained lessons;
    N7, an illustration of a word for one of the town;
  - the acceptance criterion, written by step 3: *A new learner signs
    up, starts lesson 1 with no town, reads its five words, answers
    their first reviews, closes the app, returns when the next reviews
    are due, and finds each one waiting at the instant ADR 036
    predicts, on a server that made zero requests to itself while the
    app was closed.*

## Considered options

- **Keep the town and stop working on it.** It costs no step, but every
  lesson would still need a town, a school level and a 300 s wait, and
  every review would still lock and settle one. Rejected: the game
  stays in the path of every request it no longer serves.
- **A new repo for the trainer.** A clean tree, but the cards, the
  review log and the accounts would cross by an import, and FSRS, the
  content gate and both clients would be rebuilt. Rejected: what works
  is learning, and it is already here.
- **One step.** One large change deletes everything at once. Rejected:
  it would write the replacements and drop the tables in the same
  deploy, against rule 2, with no deploy at which a started lesson or a
  held-out word is settled.
- **The town first, learning's ties after.** Rejected: `StartSchoolLesson`
  and `mutateTown` read the town, so learning stops the day it goes.
- **Keep the lesson timer as reading time.** ADR 042 gave a lesson's
  minutes to its words. Rejected: the same ADR lets the reading outlive
  the timer, and the timer finishes *read or not*.
- **Drop the learning cap with the school.** Rejected: with no timer,
  nothing else bounds new words, and ADR 040 set the cap to bound the
  review load they bring.
- **Carry each learner's cap from their school level.** It keeps what a
  town built, in a column nothing could change again. Rejected for one
  number in content.
- **Keep the holdout, or keep its list without the checks.** Rejected:
  a withheld word costs the one learner, and a list no check reads
  measures nothing.
- **Derive the chrome phase from the cards alone.** No table and no
  write. Rejected: the chrome would go back at nearly every round of
  reviews (section 4).
- **Keep `earned_skills` under its name.** Rejected: its `resource` and
  `rate_percent` are the town's, and a table named for a reward nobody
  earns is the shim *rebuild, never adapt* refuses.
- **Delete the 16 game-vocabulary lessons with the town.** Rejected: 77
  of the 80 words are everyday English, and a card may hold any of
  them.
- **Enter a held-out word's card in the migration.** Rejected: which
  lesson teaches a headword is the lemmatization's answer, not SQL's,
  and the owed word needs no write.
- **Drop the started lessons unsettled.** The learner would start again
  with one tap and lose no card. Rejected: a started lesson is the
  learner's state, and a migration is how it survives.

## Consequences

- Three steps of deletion come before any new content or review
  format. Sections 3 to 5 are the ticket writer's map; each slice owes
  the rows of `.claude/rules/verification.md` for what it touches.
- A phone build older than a step calls routes that step removed, so
  the owner installs the new build with each step.
- Between step 2 and step 3 the town still answers, with a school and
  an office that do nothing and skills that no longer grow.
- A learner whose school stood above level 1 starts fewer lessons at
  once than before, until the cap's number is revisited.
- A learner with held-out words finds their lessons offered again, each
  for the words it owes, before any new lesson.
- The api's composition, `TownStores` and `DrizzleTownReader`'s one
  round trip are replaced by a learner's stores and one learner read.
  N3's 100 ms is measured on it.
- `CLAUDE.md`, `CONTEXT.md` and the status lines of the ADRs above
  follow this ADR in its own pull request. `CONTEXT.md` keeps the
  town's terms until the step that deletes each one's code.
- No claim of a gain in proficiency is made: the holdout was the only
  comparison, and the review log shows retention item by item.

## Not decided

Each needs its own ADR before a ticket:

- **New content**: what the learner's daily English adds to the 335
  words, in what order beside the NGSL's, what the trainer's chrome
  needs of the 16 chrome lessons, and what becomes of the 93 frames
  that name the town, each one a take's name.
- **Sentence output**: whether a sentence the learner writes or says
  becomes a review, and what grades it while ADR 062's bar stands
  uncleared.
- **Audio-first review**: a review that starts from the sound or ends
  in the learner's voice, with the phone's voice and the takes of
  ADR 060.
- **An outside measure of learning**, now that the holdout is gone.

## References

- #2621, #1001; ADR 005, ADR 028, ADR 035, ADR 036, rules 1, 6 and 7,
  ADR 037, *The holdout* and checks 9 and 10, ADR 038, *The chrome and
  the copy that never fades*, ADR 040, ADR 042, *A lesson's minutes
  teach its words*, ADR 045, ADR 048, ADR 057, ADR 060, ADR 062 and its
  Note of 2026-12-11; `docs/PRODUCT_REQUIREMENTS.md`; `CONTEXT.md`.
- `packages/domain/src/town/school/application/`
  (`StartSchoolLesson.ts`, `settleSchoolLesson.ts`) and
  `town/school/domain/` (`admitSchoolLesson.ts`,
  `lessonDurationSecondsAt.ts`, `settledLessonSlot.ts`);
  `packages/domain/src/town/application/mutateTown.ts` and
  `FoundTown.ts`;
  `packages/domain/src/town/building/domain/` (`openedLevelOf.ts`,
  `wordShortfallOf.ts`, `levelWordNeedOf.ts`);
  `packages/domain/src/town/guidance/domain/nextStepOf.ts`.
- `packages/domain/src/learning/reviews/application/answerReview.ts`
  and `reviews/domain/` (`reviewPromptOf.ts`, `readFirstOf.ts`,
  `AnsweredReview.ts`);
  `packages/domain/src/learning/scaffold/domain/chromePhaseOf.ts`;
  `packages/domain/src/learning/retention/domain/` (`isInLearning.ts`,
  `isLessonRetained.ts`, `isWordRetained.ts`);
  `packages/domain/src/learning/domain/holdsLessonCards.ts`;
  `packages/domain/src/learning/feedback/application/AskSentenceFeedback.ts`;
  `packages/domain/src/memory/domain/MemoryTerms.ts`;
  `packages/domain/src/holdout/domain/` (`bandStartDrawn.ts`,
  `heldOutCountOf.ts`, `holdoutCheckWeeks.ts`, `releasedLessonsOf.ts`).
- `apps/api/openapi.json`; `apps/api/src/app.ts`;
  `apps/api/src/account/infrastructure/persistence/DrizzleChromeProgressReader.ts`;
  `apps/api/src/town/infrastructure/persistence/` (`townTables.ts`,
  `schoolTables.ts`, `jobsTables.ts`, `hiringTables.ts`,
  `guidanceTables.ts`, `newsTables.ts`);
  `apps/api/src/holdout/infrastructure/persistence/holdoutTables.ts`;
  `apps/api/src/learning/infrastructure/persistence/`
  (`learningTables.ts`, `feedbackTables.ts`);
  `apps/api/migrations/0034_band_starts.sql`;
  `apps/api/content/lessons/` (`curriculum.json`, `words.json`,
  `ngsl-1.2.csv`); `apps/api/content/town/` (`town.json`,
  `school.json`); `apps/api/src/content/gate/checks/`
  (`checkChrome.ts`, `checkSkill.ts`, `checkWordNeed.ts`).
- `packages/contracts/src/town/TownOverview.ts`,
  `town/guidance/NextStep.ts` and `learning/ReviewVerdict.ts`;
  `packages/catalog/en.json`.
- `apps/android/core/model/src/main/kotlin/com/emm/mygame/core/model/town/TownSnapshot.kt`;
  `apps/android/feature/school/src/main/kotlin/com/emm/mygame/feature/school/SchoolViewModel.kt`;
  `apps/android/feature/today/src/main/kotlin/com/emm/mygame/feature/today/TodayViewModel.kt`;
  `apps/android/app/src/main/kotlin/com/emm/mygame/voice/MediaPhoneRecorder.kt`;
  `apps/web/src/routes/_signedIn/`.
- `.github/workflows/deploy.yml`; `apps/api/CLAUDE.md`;
  `docs/art/art-bible.md`; `docs/setting/town.md`.
