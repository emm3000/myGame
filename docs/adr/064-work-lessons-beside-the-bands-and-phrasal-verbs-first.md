---
status: proposed, section 1 amended 2026-12-24 to admit *stuck*, a form of *stick*, as a work word, and section 6 amended the same day, so a shipped frame that is wrong is replaced
date: 2026-12-11
---
# Work lessons beside the bands, and phrasal verbs first

## Context

ADR 063 makes Townword a trainer of *the American English its learner
uses every day: work talk, messages, phrasal verbs and speaking*, and
leaves the new content to its own ADR. On 2026-12-11 the owner put it
first (#2624): the vocabulary of their work and of their messages, and
phrasal verbs, drafted in agent sessions and reviewed by the owner. The
owner is the only learner.

This ADR decides how a work word enters the curriculum, where its
lessons sit beside the NGSL's order, how the phrasal verbs past the
first 27 enter, who drafts and who signs, and what becomes of the
frames and the lessons the game left. It writes no code and no content.

What trunk holds, checked at `35ba8935a`:

- **335 lexicon entries in 67 lessons, with 750 frames and 8 texts**
  (`apps/api/content/lessons/`). 290 entries are single words, 27 are
  phrasal verbs (`source: phave`) and 18 are phrases (`source: phrase`).
  The 16 chrome lessons teach 80 words, 42 band lessons teach 210, and
  9 unit lessons, at positions 27, 32 and every fifth up to 67, teach
  the 45 units, 3 phrasal verbs and 2 phrases each.
- **No entry is off-list.** No entry of `words.json` carries
  `isOffList`, and none carries `acceptedForms`. ADR 037 admitted *the
  few words outside the list that the chrome needs*; `docs/setting/chrome.md`
  then closed the chrome's list on 80 NGSL headwords, so the path has
  never held a word.
- **The work words the owner named are not in the list.** *deadline*,
  *bug* and *deploy* are in neither `ngsl-1.2.csv` nor
  `ngsl-1.2-lemmatized-for-teaching.csv`; nor are *merge*, *feedback*,
  *app*, *login*, *laptop* and *download*. *meeting* is no headword
  either, but the teaching file lists it as a form of *meet* (135),
  which `lesson-29` teaches, so a frame already reads it.
- **The gate refuses an off-list word after the chrome lessons.**
  `checkLexicon.ts` fails a single word that is *neither an NGSL
  headword nor marked off-list*, and one that *names a unit list*.
  `checkOrder.ts` fails a marked word in any lesson past
  `chromeLessonCount`: *is off-list, which only a chrome lesson
  teaches*. A lesson there whose words are not all units is a band
  lesson: it holds the head of its band's window and draws only from
  that window's 30 words.
- **A lesson of off-list words alone stops the api.** `lessonBandsOf.ts`
  gives every lesson past the chrome lessons that is no unit lesson the
  band of its lowest-ranked word, and throws *teaches no word of the
  list* when no word of it has a rank. A lesson with one ranked word
  takes that word's band, and its first start by a learner stores that
  band's start (`StartSchoolLesson`).
- **The band order keeps the listed work words far away.** Band 1 holds
  941 card words; 276 are taught and 665 are not, 133 band lessons of
  5. The window's head today is *real* (spoken rank 259). *project*
  (518) stands at place 218 of the 665 in the order `checkOrder` reads
  from lesson 48, so 188 words leave before it enters a window: 38 band
  lessons at the least. *manager* (661) stands at place 422, 79 band
  lessons. *email* (1169), *schedule* (1240), *software* (1091) and
  *update* (1933) are band 2, and *server* (2762) and *database* (2145)
  band 3: no band lesson holds one before the 665 are taught.
- **An off-list word's forms are its typed answers.** `readingOf.ts`
  reads a token as a card word through the NGSL teaching file or
  through `offListForms`, which `readingTermsOf.ts` fills with an
  off-list entry's lemma and its `acceptedForms` alone. So *bugs* or
  *deployed* in another word's frame is read only when listed there,
  and `lessonShelfOf.ts` hands the same list to the recall as answers
  it accepts. `checkGlosses.ts` looks for a word's own forms in its
  definition through the teaching file alone, so it would miss
  *deadline* in the definition of *deadline*.
- **The stage is a prefix, and it counts every lesson that is no unit
  lesson** (`stageOf.ts`). A lesson put before one the learner has
  studied would cut the stage back and hide the later frames and texts
  past it.
- **Of PHaVE's 150 phrasal verbs, 27 are taught and at most 78 more
  can be taken today.** The list's ranking, read on 2026-12-11 from its
  authors' page outside the repository (ADR 044), holds the 27 at ranks
  1 to 34. Of the 123 others, 80 are ready by the gate's rule, every
  word a frame word or a taught card word, and 43 are not.
  - **ADR 044's reasons leave 2 of the 80 out**, as
    `docs/setting/lessons.md` records at lesson 67: *go down* (26) is
    already taught by *down*'s anchor frame, *Go down the hill to the
    river.*, and *take off* (28) waits for a word for clothes that no
    lesson teaches. The other 78 start with 32 different verbs, *put*
    7 of them.
  - **12 of the 78 already stand in a shipped frame or text**, read in
    every form the teaching file lists, and whether that teaches them
    is the content review's to judge when their turn comes. 7 stand
    with their two words together: *go up* (33), in later frames of
    *hill* and of *number*, the second in its sense of 'increase',
    *The number of people in the town will go up.*; *look around*
    (52); *go in* (54); *clean up* (65); *go through* (76), in
    *through*'s anchor frame and in `text-1`; *come over* (89); and
    *turn off* (106). 5 stand around an object, as in *I'll bring it
    back tomorrow.*: *put up* (43), *bring back* (44), *put back* (96),
    *write down* (119) and *give back* (128). The other 66 stand in
    none of the 750 frames and 8 texts.
  - **Whether a verb's first sense needs an untaught word is the
    review's too**, and no file on trunk says it for any verb but
    *take off*.
  - **The 43 wait on 27 words**: 18 of band 1 (*hold*, *break*,
    *stand*, *check*, *figure*) and 9 of band 2 (*hang*, *shut*, *lay*,
    *wake*, *slow*, *wind*, *blow*, *sum*, *settle*), which block 13
    verbs, *wake up* (35) and *shut down* (66) among them.
- **At trunk's pace the 78 take 130 lessons.** 3 phrasal verbs a unit
  lesson is 26 unit lessons, and `checkOrder.ts` asks at least 4
  lessons between two (`unitLessonSpacing`).
- **93 frames name the town** (ADR 063): *The mayor will read the
  report today.*, *Send the truck to the farm.*, *We live in the same
  town.* A frame's text names its take on the phone
  (`MediaPhoneRecorder.kt`, `takes/<sha256 of the frame>.m4a`).
- **The AI lane drafts nothing.** ADR 059's amendment of 2026-12-03
  lets `apps/ai` draft later frames alone, never an anchor frame, a
  gloss, a definition, a lesson or a unit, and only behind a judge that
  cleared its bar. The owner read that bar on 2026-12-11 (#2383): not
  cleared, 5 false keeps against a threshold of 1.
- **No list of work English fits.** The NGSL project's Business Service
  List 1.2 is *1700 words* from *a carefully constructed 64
  million-word corpus of business English texts*, under CC BY-SA 4.0,
  the licence of the lessons' directory; the project publishes ten
  lists and none for technology (its pages, read on 2026-12-11). Its
  statistics file did not download that day, so this ADR checked no
  word against it.

## Decision

Work words enter as a fourth kind of lesson, appended in rounds with
the band and unit lessons. Unit lessons come twice as often and teach
phrasal verbs first. A session drafts, the gate and the content review
check, and the owner signs each work word and each unit.

### The words

- **Work word**: a card word the learner's work or messages need,
  taught outside the NGSL's order. It is an off-list word, or an NGSL
  headword no lesson has taught yet, of any band. Its entry says
  `source: work`.
- **Work lesson**: a lesson of five work words.
- **Round**: three lessons appended together, a work lesson, a band
  lesson and a unit lesson, in that order.
- **Sign-off**: the owner's yes to a work word or a unit, given by
  merging its pull request.

*Band lesson*, *unit lesson*, *chrome lesson*, *ready* and *stage* keep
ADR 037's and ADR 044's meaning.

### 1. A work word

- **The owner's work names it, and no list does.** A work word is one
  the owner reads, hears or writes at work or in a message, in the
  sense its gloss names: *bug* is the fault in a program. The evidence
  that it is worth a card is the owner's sign-off (section 5), as the
  PHaVE List's rank is a phrasal verb's.
- **It is a lexicon entry like any other** (ADR 037): an id `word-<n>`
  that never changes, a part of speech, one to three frames, an `es`
  gloss and a definition in ADR 037's defining vocabulary, frame words
  and band 1 words. It adds `source: work`. `source` now says what
  names an entry outside the NGSL's order, for a single word too: the
  learner's work, or a unit's list.
- **An off-list work word keeps `isOffList: true`.** The mark says the
  drafter knows the lemma is no NGSL headword, so a misspelt headword
  still fails check 1. Only a work word carries it: the chrome's path
  for an off-list word goes, since the chrome's list is closed.
- **An off-list word lists its inflected forms in `inflectedForms`**,
  the forms the teaching file would hold had it a row for the word:
  *bugs*; *deploys*, *deployed*, *deploying*. The gate and the frame
  reading resolve them to the word, and check 6 admits each ending as
  it does a headword's. They are never typed answers: `acceptedForms`
  stays what ADR 036's rule 4 made it. Only an off-list entry carries
  the field.
- **An adjective the list holds only as a form of a headword may be a
  work word of its own** (the owner, 2026-12-24): *stuck*, in *I'm
  stuck*, which the NGSL files under *stick*. *stick* cannot teach it,
  since a frame holds its lemma uninflected. The entry is off-list,
  `isOffList: true` and `source: work`, and carries
  `homographs: {"stuck": "stuck"}`, so its frames read as *stuck* and
  not as *stick*. *stuck* is the only one: another needs the owner's
  yes.
- **An NGSL work word stays a word of its band.** It counts in that
  band's progress and placement may sample it, as `bandLinesOf.ts` and
  the placement already count a headword by its rank whatever lesson
  taught it. No band lesson teaches it again: a window holds untaught
  words only. An off-list word counts in no band (ADR 037).
- **A work word is never a frame word and never a chrome word.**

### 2. A work lesson

- **It teaches exactly 5 work words** under one theme, never a semantic
  set (ADR 037). It holds no unit and no word without that source: an
  NGSL headword in it is a work word, taken from its band. A lesson
  whose every word names `work` is a work lesson, and no field marks
  it, as none marks a unit lesson.
- **It has no head and no window.** Which five words, and in what
  order, is the ticket's proposal and the owner's sign-off.
- **It belongs to no band**, like a chrome lesson and a unit lesson:
  `bandOfLesson` answers nothing for it, so it starts no band and is
  never placed out.
- **The stage counts it**, since it teaches tokens a later frame or a
  text may hold. A later frame and a text may name it as the lesson
  they are written for.
- **Its frames follow ADR 037's frame rule at its position**, unchanged:
  the lemma once, every other token a frame word admitted by then or a
  card word of an earlier lesson. They are work talk: something said to
  someone at work or written to them in a message, which the content
  review's *Not speech* already asks for.

### 3. Lessons are appended, in rounds of three

- **The curriculum only grows at its end.** No lesson moves and none is
  put before another: the stage is a prefix, `checkOrder.ts` reads the
  spoken order from position 48, and a lesson's skill follows its
  position while skills last.
- **From position 68 the curriculum grows by rounds**: a work lesson, a
  band lesson, a unit lesson. The band lesson follows ADR 037 as it
  stands: the head of its band's window, four more from the window's
  30, in the spoken order.
- **A kind that has run out gives its place to a band lesson**: no five
  signed work words, or no five ready units that a unit lesson may hold.
- **The gate asks at least 2 lessons between two unit lessons**, where
  it asked 4. It still checks the lower bound alone, since no inventory
  ships (ADR 044); the round is the ticket's to keep.
- **A text closes every second round**, written for its band lesson. It
  holds every word of the two work lessons and the two band lessons
  before it, as `checkTextWords.ts` already asks of the last four
  lessons that are no unit lesson. ADR 049's other rules for a text
  stand.

One lesson in three is a band lesson because frequent spoken words are
still what most frames are made of, and because the 18 band 1 words
that block 30 phrasal verbs arrive only through the windows.

### 4. Phrasal verbs past the 27

- **The PHaVE List stays the source**, one sense a verb, the list's
  most frequent (ADR 044). No file, rank, definition or example of it
  enters the repository.
- **ADR 044's reasons to leave a ready verb out come before the
  pick**: a verb a word's frame already teaches, and one whose most
  frequent sense needs a word no lesson teaches yet. So does ADR 037's
  rule against a semantic set, which keeps a pair of opposites out of
  one lesson. `docs/setting/lessons.md` records each verb left out,
  with its reason, at the unit lesson that passed it over.
- **A unit lesson teaches phrasal verbs alone while it can.** Of the
  ready verbs those reasons leave, it takes the 5 most frequent that
  share no verb. The PHRASE List's units come back, in ADR 044's
  amended order, when fewer than 5 such verbs remain.
- **Its size, its readiness rule and its shared-verb rule are kept.**
  The gate still accepts 5 to 9 units, every word of each a frame word
  admitted or a card word taught before, and no two phrasal verbs of
  one verb.
- **A work unit may take one of the five.** A unit the PHaVE List does
  not hold, a phrasal verb such as *log in* or a compound such as *pull
  request*, names `source: work` when the owner signs it. Every word of
  it is still an NGSL headword or a frame word, and it is ready by the
  same rule. The shared-verb rule reads every unit whose part of speech
  is `verb`, whatever list names it.
- **A blocked verb waits for its word.** The 18 band 1 words come with
  the band lessons. One of the 9 band 2 words may come sooner as a work
  word when the owner signs it as one: *shut* and *slow* are a team's
  words. Otherwise its verbs wait for band 2.
- **The lists' licence falls due at the fifteenth round.** ADR 044 left
  to the owner whether a lexicon may hold most of a list, *before the
  unit lessons pass a list's first hundred units*. 14 rounds bring the
  phrasal verbs to 27 + 70 = 97, and the fifteenth to 102.

At 5 a unit lesson the 78 are 16 unit lessons, the last one filled by
a verb the band lessons make ready on the way, and 14 if the review
leaves all 12 out. 16 rounds are positions 68 to 115: 48 lessons, where
trunk's pace asks 130.

### 5. The lane

One part is one round and one pull request: 15 new cards, one later
frame for each entry of the part before (ADR 049), and a text in every
second part. Parts run one at a time (ADR 049).

1. **The ticket names the round**: its five work words, each with its
   sense in a few words, its band lesson's head, and its five units.
   A word the owner asked for by name comes first.
2. **A Claude Code authoring session drafts it** (ADR 037, Generation),
   reading the PHaVE List outside the repository, and names its model
   in the pull request.
3. **The gate is green**: `pnpm gate`.
4. **A fresh subagent marks the worksheet**, every row `ok` or blocked
   on one of the five causes with a rewrite, and the drafter fixes each
   blocked row (`docs/agents/peer.md`, Content).
5. **The delegated reviewer reads every row** (ADR 037, check 7; ADR
   049, *Who validates a batch*). Natural American English, one sense
   across frame, gloss and definition, and each unit against its list
   stay the reviewer's, since the learner cannot judge the English they
   are learning.
6. **The owner signs the work words and the units.** The pull request
   body carries a sign-off table, one row for each of the 10: lemma,
   part of speech, source, `es` gloss, definition and anchor frame. The
   owner answers what only the owner knows: that they meet this word at
   work or in messages, and that the gloss says its sense in their
   Spanish. A row the owner strikes is replaced or dropped, its changed
   rows go through steps 3 to 5 again, and the owner reads those rows
   alone.
7. **The owner's merge is the sign-off.** Every session writes with
   the owner's GitHub identity, so no comment, label or approval on a
   pull request can be told from an agent's. The owner merges the pull
   request, or tells the orchestrator in its session to merge it, and
   the orchestrator's note on the pull request says so. The delegation
   of 2026-11-05 does not cover a part with a work word or a unit, and
   silence signs nothing.

No drafting run of `apps/ai` writes any of it. A later frame owed to a
work word or a unit is the session's too, until a judge clears ADR
059's bar.

### 6. What the game left

- **Content under this ADR only appends**: a new entry, a later frame
  at the end of a word's `frames`, a lesson at the end of the
  curriculum. No word id is removed and no shipped frame is changed
  (ADR 063).
- **The 93 frames that name the town stay as they are.** Each is an
  everyday sentence about a town and what is in it, and each may name
  a take. Rewriting one would cost the learner a recording to change
  nothing they are taught.
- **No new frame or text is written for the game's town**: its mayor,
  its trucks, its storage, its waste. *town* as anyone's town is
  everyday English. The first part with a text adds the workplace its
  voices speak from to `docs/setting/`, by role and naming no one
  (ADR 049), as a proposal until the owner accepts it
  (`docs/setting/README.md`).
- **The 16 chrome lessons stay first, stay 16 and keep their 80
  words.** `chromeLessonCount` and the chrome phase read them as ADR
  063 has it.

### 7. What the gate changes

| Where | Today | After |
|---|---|---|
| `packages/contracts/src/content/LexiconContent.ts` | `source` is `phave` or `phrase` | `work` too; an entry may hold `inflectedForms` |
| `checkLexicon.ts`, a single word | a `source` fails it: *names a unit list* | it may name `work`, never a unit list |
| `checkLexicon.ts`, an off-list word | marked, anywhere | marked, and names `work`; `inflectedForms` on an off-list entry alone |
| `checkLexicon.ts`, a unit | names a list, is never off-list, holds NGSL headwords and frame words | unchanged; it may name `work` |
| `checkOrder.ts`, a lesson past the chrome lessons | a unit lesson or a band lesson | a lesson whose every word names `work` is a work lesson: exactly 5 single words; one that mixes work words with the order's words fails |
| `checkOrder.ts`, an off-list word | *only a chrome lesson teaches* it | only a work lesson teaches it |
| `checkOrder.ts`, a chrome lesson | teaches no unit | and no work word |
| `checkOrder.ts`, a band lesson | head, window of 30, 5 words | unchanged |
| `checkOrder.ts`, a unit lesson | 5 to 9 ready units; phrasal verbs of `phave` share no verb | the same; every unit that is a `verb` shares none |
| `checkOrder.ts`, `unitLessonSpacing` | 4 | 2 |
| `checkGlosses.ts`, a word's own forms in its definition | read from the teaching file | and from an off-list entry's lemma and `inflectedForms` |
| `readingTermsOf.ts` | an off-list token is its lemma or an `acceptedForms` entry | the same, or an `inflectedForms` entry |
| `lessonBandsOf.ts` | every lesson past the chrome lessons that is no unit lesson has a band, or the api throws | a work lesson has none |

### Worked examples

Each checked against trunk's files and the checks above, and the unit
lesson's against what `docs/setting/lessons.md` records of the verbs
lessons 62 and 67 passed over and against every shipped frame and
text.

| Case | Today | This ADR |
|---|---|---|
| *deadline* in a lesson at position 68 | unmarked: *neither an NGSL headword nor marked off-list*; marked: *is off-list, which only a chrome lesson teaches* | a work word: `isOffList`, `source: work` |
| *email* (1169) in that lesson | *is not among the 30 lowest-ranked untaught card words of band 1* | a work word; it counts in band 2 |
| a lesson of *deadline*, *bug*, *deploy*, *email*, *schedule* | fails as above; and the api takes it for a band 2 lesson | a work lesson, in no band |
| *The deadline is tomorrow.* | *deadline* unread | passes check 3: *the* and *be* are frame words, `lesson-10` teaches *tomorrow* |
| *We deploy every week.* | *deploy* unread | passes: `lesson-39` teaches *every*, `lesson-34` *week* |
| *They deployed it this morning.*, a later frame of another word | read only if *deployed* is an accepted answer of *deploy* | read through `inflectedForms`; typing *deployed* for *deploy* stays wrong |
| the band lesson of the first round | *real* heads the window at position 68 | holds *real*, at position 69 |
| the unit lesson of the first round | 3 phrasal verbs, 2 phrases | *take over* (37), *turn around* (40), *look down* (42), *bring up* (45), *open up* (48), the five most frequent that stand in no shipped frame or text and share no verb, unless the review leaves one out. Passed over: *go down* (26) and *take off* (28), out for ADR 044's reasons; *go up* (33), *put up* (43) and *bring back* (44), each in a shipped frame, the review's to judge first; *take up* (41), *look out* (46) and *bring in* (47), each sharing a verb with one taken |

The five work words above show the rule and sign nothing: the first
round's words are the owner's at its pull request.

## Considered options

- **Work words in the band order, by a rank of their own.** The
  Business Service List could ship beside the NGSL under the same
  licence and give a window to check. Rejected for now: it counts
  business texts, the owner's work is a software team's talk, this ADR
  could not read which words it holds, and no list for technology
  exists to stand beside it. A later amendment may admit it as one more
  `source`.
- **A shipped list of the owner's work words**, checked by the gate as
  an inventory. It would let the gate hold the order. Rejected: it is a
  second pull request to sign for each round, and the sign-off on the
  lesson already says what the list would.
- **Off-list words in new chrome lessons.** The gate allows it today.
  Rejected: a seventeenth chrome lesson moves every lesson after it,
  `docs/setting/chrome.md` closes the list, and the chrome phase would
  wait on words no screen shows.
- **Work words mixed into band lessons.** Rejected for ADR 044's reason
  against mixed unit lessons: it breaks check 2's count of a band's
  words, and a lesson is one thing.
- **Work lessons inserted before lesson 17**, so a new learner meets
  them first. Rejected: an inserted lesson cuts the stage of everyone
  past it, and their frames could use 80 words where position 68 gives
  them 290.
- **Every work word first, the bands after.** Rejected: the phrasal
  verbs wait on band 1 verbs, and frames need the frequent words.
- **One work lesson in five, the unit cadence kept.** Rejected: the
  owner put work words and phrasal verbs first, and at that pace the 78
  verbs that can be taken need 130 lessons.
- **A unit lesson after every lesson.** Rejected: nothing would feed
  readiness, and the gate would have no spacing to check.
- **Inflected forms kept in `acceptedForms`.** No new field. Rejected:
  a recall of *deploy* would take *deployed* as right.
- **A stemmer for off-list forms.** Rejected for the reason ADR 037
  refused a lemmatiser: its errors become gate failures, and five forms
  a word are cheap to write.
- **A word taken ahead of its band counts in no band.** Simpler to
  say. Rejected: the band's total would have to drop it too, and
  `bandLinesOf.ts` already counts it right.
- **The owner signs every row, frames included.** Rejected: the owner
  is the learner of that English, and check 7 was delegated twice for
  that reason.
- **The owner signs the words on the ticket, before drafting.** It
  saves a redraft when a word is struck. Rejected as the signature,
  since a ticket's label is an agent's to move; step 1 still shows the
  words there, and the owner may strike one early.
- **Rewrite the 93 town frames into work talk.** Rejected: each
  rewrite orphans a take and breaks no rule the learner meets.
- **Keep 3 phrasal verbs and 2 phrases a unit lesson.** Rejected while
  78 verbs wait; the phrases return when they run short.

## Consequences

- One code ticket comes before any content: the contract's `source`
  and `inflectedForms`, the rows of section 7 with a test for each
  rule, and `lessonBandsOf.ts`. It owes the `packages/contracts` and
  `apps/api` rows of `.claude/rules/verification.md`. #2644 is then
  cut into parts of one round each.
- Until ADR 063's steps reach them, a work lesson is a lesson to the
  town's code: its file holds what `LessonContentSchema` asks, it takes
  the lesson slot and earns its skill by its position, `checkWordNeed`
  counts none of its words, as it counts none of a unit lesson's, and a
  held-out word of it enters no card.
- Band 1 slows. Its 133 band lessons come one a round, 399 lessons
  where four in five gave some 166, less what the work lessons take from its
  windows. Placement, which waits for band 1 (ADR 041), waits longer;
  the one learner has no use for it.
- The owner reads 10 rows a part and merges it. A part no longer
  merges on the delegated review alone.
- A recall of a work unit and of an off-list word grades as ADR 036 and
  ADR 044 have it: the near-miss still reads NGSL headwords alone.
- Amended, each in its status line: ADR 037 (a work word and its
  lesson in the order; checks 1, 2 and 5; the off-list word leaves the
  chrome), ADR 044 (`source: work`; phrasal verbs first; 2 lessons
  between unit lessons; the shared verb read by part of speech) and
  ADR 049 (a part is a round; a text every second round; the owner's
  sign-off beside the delegated review).
- `CONTEXT.md` gains Work word and Work lesson, *not built yet*. Four
  places still describe trunk's cadence, a unit lesson and a text
  after every four band lessons, and each stands until the ticket that
  changes the gate rewrites it: PRD rows S23 and S25, `CONTEXT.md`'s
  Unit lesson entry, and *Unit lessons* and *Texts* in
  `docs/setting/lessons.md`.
- `docs/setting/lessons.md` records each work lesson with its words'
  source, as it records a unit lesson.

## Not decided

- **What the trainer's chrome needs of the 16 chrome lessons.** Until
  ADR 063's step 3 deletes the town's copy there is no trainer's chrome
  to read: check 9 keeps passing while messages only leave. The ticket
  that writes the trainer's screens measures which of the 80 words its
  copy still uses, and whether the chrome phase should wait on fewer
  lessons is decided then, by an amendment of ADR 038.
- **A unit that holds an off-list word** (*sync up*). The unit's
  component rule stands, so it stays out.
- **A second sense of a phrasal verb**, the work one where the list's
  first is not it. ADR 044 leaves it to a later entry with its own id.
- **The Business Service List as a second source**, once its file is
  read.
- **Sentence output and audio-first review**: ADR 065 and ADR 066
  (#2625, #2626).

## Amendment (2026-12-24): a wrong frame is replaced

On 2026-12-24 the owner decided that a shipped frame may be replaced
when it is verified wrong. Section 6 said that no shipped frame is
changed and that the frames naming the town stay as they are. Where
they differ, this amendment wins.

- **A shipped frame changes only when it teaches something false or
  fails a right answer**, and no gloss, definition or `noCardSense`
  mark settles it. A frame that is only less natural than another
  stays.
- **The new sentence takes the old one's place**: the same position in
  `frames` and the same `fromLessonId`. An anchor's replacement is the
  anchor.
- **The learner's recording of the old sentence is no longer shown.** A
  recording is a file named by its frame (ADR 063), and no migration
  reaches it. The learner can record the new sentence.
- **A due review that stored the old sentence shows a current one at
  the next read** (#3300).
- **A row the owner signed needs the owner's signature again** when its
  gloss, its definition or its anchor changes (section 5).

The first twelve frames replaced belong to nine words of lessons 3 to
76: *full*, *station* (three), *try*, *well*, *down*, *off*,
*something*, *turn out* (two) and *go in*, whose new anchor the owner
signed on 2026-12-24.

## References

- #2624, #2644, #2621, #1001, #2383; ADR 036, rule 4; ADR 037, *Bands
  and kinds of word*, *Lessons and their order*, checks 1, 2, 3, 5 and
  7, and Generation; ADR 038; ADR 044, *Unit lessons and their order*
  and *The inventory*; ADR 049, *Who validates a batch* and its
  amendment of 2026-11-25; ADR 059, amendment of 2026-12-03, B1 and B3;
  ADR 060; ADR 063, sections 4 and 6 and *Not decided*.
- `apps/api/content/lessons/` (`words.json`, `curriculum.json`,
  `grammar.json`, `texts.json`, `ngsl-1.2.csv`,
  `ngsl-1.2-lemmatized-for-teaching.csv`, `ngsl-spoken-1.2.csv`,
  `LICENSE.md`).
- `apps/api/src/content/gate/checks/` (`checkLexicon.ts`,
  `checkOrder.ts`, `checkGlosses.ts`, `checkTextWords.ts`,
  `checkChrome.ts`, `checkWordNeed.ts`);
  `apps/api/src/content/gate/readGateContent.ts`;
  `apps/api/src/content/infrastructure/json/` (`lessonBandsOf.ts`,
  `lessonShelfOf.ts`, `readingOf.ts`, `readingTermsOf.ts`).
- `packages/contracts/src/content/LexiconContent.ts` and
  `LessonContent.ts`;
  `packages/domain/src/learning/curriculum/domain/` (`stageOf.ts`,
  `bandLinesOf.ts`, `isLessonPlacedOut.ts`);
  `packages/domain/src/town/school/application/StartSchoolLesson.ts`.
- `apps/android/app/src/main/kotlin/com/emm/mygame/voice/MediaPhoneRecorder.kt`.
- `docs/agents/peer.md`, Content; `docs/agents/multi-session.md`;
  `docs/setting/README.md`, `docs/setting/chrome.md`,
  `docs/setting/lessons.md`; `docs/research/multi-word-units.md`.
- Garnier, M., and Schmitt, N. (2015). The PHaVE List. *Language
  Teaching Research*, 19(6), 645–666; its ranking read on 2026-12-11
  from https://www.norbertschmitt.co.uk/vocabulary-resources, which
  states no licence for it.
- Business Service List 1.2, Browne and Culligan, CC BY-SA 4.0:
  https://www.newgeneralservicelist.com/business-service-list, read on
  2026-12-11.
