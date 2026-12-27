---
status: accepted, sections 4, 5 and 6 amended by ADR 071 for its first version, so Review holds the button of a talk under the reviews, the end of the reviews a last link to it when no word was missed and no review is due, and Settings the line of the finished talks; the web of section 14 moved to Next.js by ADR 070, its shell kept; sections 4 and 6 amended by ADR 072 for its first version, so Review holds the button of a call under a talk's and Settings the line of the finished calls, and *speech recognition, and a conversation with a model* of its *Not decided* taken for a call alone
date: 2026-12-16
---
# The learner walks a path

## Context

ADR 057 gave the signed-in app a navigation bar and a home, Today, for
a game. ADR 063 deletes the game and keeps the bar with three tabs:
Today, Learn and Me. What is left was never designed for a learner. The
audit on #2750, taken on an emulator at `42d8ef2a8`, found it:

- no screen names the words the learner missed;
- the end of the reviews is a dead end;
- a studied lesson cannot be opened again;
- Today says *review* while Learn says *study the next lesson*.

The owner tried a first prototype on 2026-12-16 and asked for a design
that already works elsewhere: *talvez podemos basarnos en un diseño de
algo que ya existe, que esta probado y funciona muy bien?*, then *dale
vamos con speak*. On the second version the owner said: *me gusta
compañero, que sigue?* (#2750). That version is the approved prototype,
*Townword on a path*:
https://claude.ai/artifact/3dRCGnWNUudEBEbi9PDoVy

This ADR turns it into rules and slices. It replaces ADR 057 on
Android. It writes no code and no content. The owner accepted it on
2026-12-16, with its recommendation on each of the six questions of
#2767: *todo*. Each answer stands beside the rule it settles.

**The layout promises no learning gain.** It was read from Speak's help
center and store screenshots. Nobody here used that app, and nobody
measured what its layout does. What this ADR claims about learning is
in section 8, with its sources.

What trunk holds, checked at `ce06f2542`:

- **The next step is the server's.** `learnerNextStepOf` answers
  `reviews` with a `count` and `readFirst`, then `lessonToStudy`, then
  `caughtUp`. `readFirst` lists the lessons that hold a due card never
  reviewed.
- **A lesson's cards enter at the tap on *Study***, before its words
  are read, and are due at once (`StartLesson`, `dueInstantOf`).
- **Any lesson may be started in any order.** `StartLesson` refuses
  only an unknown lesson and one whose every word holds a card, and
  Learn lets the learner pick any unstudied one.
- **The server stores no step of a lesson.** No table knows that a word
  was read or said. No table knows that a text was read.
- **A word's English is sent only between its lesson's start and its
  first review.** `isReadable` in `gatherLearnerLessons.ts` gives
  `reading`, the word and its frame, to a held card with no
  `lastReviewAt`. Every other word of `GET /learner` carries its
  standing and its support, and no English word. So the words of the
  next lesson, and of every list the prototype draws, are not sent
  today. #2750's table says they are; the code says no.
- **A missed word's return is already sent.** Every rated verdict
  carries `word`, `gloss` and `dueAt` (`ReviewVerdict.ts`). #2750's
  table says it is not.
- **The review log is written and never read.** `ReviewLog` has one
  method, `append`. The log holds each rating under the index
  `review_log_player_order`.
- **`cards.retained_at` is the latest proof, not the first.**
  `reviewMemoryCard` sets it to the review's instant or clears it.
- **The end of the reviews replaces itself.** `ReviewViewModel` waits
  for the next due instant and deals the card that comes due.
- **76 lessons, 380 words, 850 frames and 9 texts.** Lessons 68 to 76
  are three rounds of ADR 064. No lesson file holds a topic.

## Decision

### 1. Three tabs: Home, Review, Me

| Tab | What it answers |
|---|---|
| **Home** | Where am I, and what do I do now? |
| **Review** | What is due, and which words are hard for me? |
| **Me** | What do I know? And the door to Settings |

**This departs from ADR 063**, whose section 7 fixes Today, Learn and
Me. Today and Learn both show the next lesson, and they disagree when
reviews are due. One path holds the lessons, so one tab can hold both.
The second tab is free for the part of learning that comes back every
day. ADR 063's tickets still ship Today, Learn and Me first: #2760 is a
deletion, and slice 4 below changes the tabs.

Review carries the count of reviews due, as Learn does today.

### 2. Home

**Home is the path of lessons, with one thing to do now.**

- **Two topics, one path each**: *At work* and *Day to day*. The top of
  Home holds both names and stays in view, with how many lessons of the
  open topic are studied.
- **Home opens on the topic of the next step**, scrolled to it. While
  the placement's offer is drawn, it opens at the top, on the offer.
- **A lesson is a node** in one of three states, each told by its shape:
  *done* has a check, *now* has a ring, *later* has neither.
- **A tap on a node opens its card** in place, one at a time. A lesson's
  card shows its theme, its words, its three parts and one button:
  *Study lesson N*, *Go on* or *Study again*.
- **The card of what is now opens by itself** when Home opens.
- **Any lesson can be opened**, ahead or behind. The next step stays in
  the curriculum's order.
- **The reviews are a node**, drawn before the next lesson while the
  next step is `reviews`.
- **A text is a node** after the lesson it is written for, once it is
  open. It has no check, since nobody stores that it was read.
- **When now is on the other topic**, one outlined button goes there.
- **The placement's offer** is one row above the path while the server
  offers it.

**The server decides what is now.** The client only draws it:

| `nextStep` | Now is |
|---|---|
| `reviews`, `readFirst` holds a lesson | the first of them, its button *Go on* |
| `reviews`, `readFirst` is empty | the reviews' node |
| `lessonToStudy` | that lesson |
| `caughtUp` | nothing. Home says that no lesson is left to study and when the next review is due (`nextDueAt`, sent today), and the newest text is one tap away |

**A topic is derived, and no file gains a key.** A lesson is *At work*
from the first work lesson of the curriculum on, 68 today, and *Day to
day* before it. `isWorkLesson.ts` already tells a work lesson, and ADR
064 appends every later lesson in rounds that hold one. What the rule
loses: eight earlier lessons with a title about work stay under *Day to
day*. They are 3, *A job in spring*, 8, *At the office*, 9, *Work by the
river*, 26, *Even more work*, 41, *An important business*, 42, *Taking
on a new job*, 47, *A new team*, and 53, *A ride to work*. So do 7, 25
and 63, which name a team, a company and an office and are among the 15
titles that change (section 15). A later round about something else
would stand under *At work*. Such a round is the moment to add a key to
the lesson file. The owner accepted this rule on 2026-12-16.

### 3. A lesson

**A lesson is one task screen in three parts**, with a close button and
a bar of three pieces:

1. **Words.** One word at a time: the word, its support, its sentence
   and *Listen*. As today's word reading.
2. **Out loud.** The meaning, and the sentence with the word missing.
   The learner says the whole sentence, taps *I said it. Show it*, and
   then sees it, with *Listen*, *Record* and *Play yours*. A unit
   leaves one gap for each of its words, as a recall does. The own
   sentence of ADR 062 is behind a link here.
3. **Review.** The due reviews of this lesson, and no others.

- **Nothing grades the second part.** It sends nothing but an own
  sentence, and it moves no card.
- **A switch, *I can't talk now***, shows each sentence at once. It
  lasts until the lesson closes.
- **The server's cards say how far a lesson is**, and no step is stored:

  | The cards | The lesson is | Its button |
  |---|---|---|
  | a word has no card, and the lesson is not in `readFirst` | not started, or owes a word | *Study lesson N* |
  | the lesson is in `readFirst` | begun | *Go on*, from its words |
  | every held card was reviewed once | studied | *Study again*: words, then out loud |

  What this loses: a learner who leaves at the second part walks the
  words again, at most four taps of *Next word*. The app also cannot say
  that they were said aloud, so the card lists the parts with no ticks.
  Storing the steps would cost a table and a write for each, to save
  four taps.

**Added 2026-12-27** (#3400): a word's page draws no lesson number, theme
or place in the list, since the bar holds the place. *Say the whole
sentence* is drawn on the first sentence alone.

### 4. Review

- **The reviews due**: *Reviews due: N* and *Start the reviews*. With
  more than five, one line says how many are heard, typed and written
  as whole sentences.
- **With none due**: when the next one is.
- **Words to work on**: the first three, each with how often it was
  missed, and a button that practices all of them, ten at most.
- **The open texts**, newest first.

**A word to work on is one with two misses or more in its last six
reviews**, most misses first, then the latest miss, at most ten. A miss
is a rating of Again. No study gives *two* or *six*: they are numbers
in `curriculum.json`, beside `keepGoing`.

**The practice is the lesson's second part over those words.** It grades
nothing and moves no review.

**A word to work on that section 7 keeps back is counted, and neither
listed nor practiced.** The api leaves it out of `toWorkOn` before it
takes the ten, and sends how many it left out:

| The words to work on | The block on Review |
|---|---|
| some may be shown | the first three of them, the button, and, when some are kept, *N more are close to their review* |
| all are kept | *N words to work on are close to their review* alone, with no word and no button |
| none | no block |

The practice takes its words from a read made as it opens, so a list
left on the screen overnight practices nothing that is kept by then. It
reads them again each time its screen returns from the background, draws
no word until the answer, and goes on where it was left without a word
that is kept by then. A word that comes back to its review returns to
the list after it, while it still has two misses in its last six.

**A practice left open reads them again when a word comes due** (#3232).
It reads the learner with its words, and at `nextDueAt` it reads both
again without a loading screen. A word ahead that is kept by then is
dropped before it is drawn. The word on screen stays, with its sentence
and its recording, until the learner moves on, as the end of the reviews
stays (section 5); with none left ahead, the way on is *Go back*. A read
that fails leaves the practice as it is, and is sent again a minute
later. A hidden practice reads nothing, and one with no word ahead sends
nothing at a due instant. The practice of the missed words does the same.

**A word due between the two answers of an opening is dropped too**
(#3251). The learner and the words are read at once, so a word can fall
due after the words are answered and before the learner is: `nextDueAt`
no longer names it. The learner's answer sends that word with no English
(section 7), so a word ahead that it keeps back is dropped.

### 5. The end of the reviews

**The end names what happened and offers the next thing.** It shows:

- how many words the learner had at the first try, of how many;
- each missed word, with its meaning and when it comes back;
- each word learned in this sitting, as an achievement;
- one way on: practice the missed words, or the next step;
- *Go home*.

**A missed word that is due again is not practiced.** The end reads
`GET /words` as it opens, and the practice reads it again. A missed
word that section 7 keeps back shows its meaning and when it comes back,
without its sentence and, once it is due again or `GET /words` has
answered, without the English word, and stays out of the practice. With
none left to practice, the way on is the next step. When the last word
to practice comes due while the end is open and that step would be *Go
home* alone, with every lesson studied or the learner not read, *Start
the reviews* takes the place of *Work on these words* instead, filled
(#3226). A word the practice was not offering as it came due, because it
was kept back or the last `GET /words` failed, changes no way on.

**The end stays until the learner leaves it.** A word that comes due
meanwhile adds *Start the reviews* as the last button, unless it is
already the way on, and never replaces the screen. Once the way on is
read and the learner has been read, a word that comes due does not move
*Go home*: a missed word's row, the first button's place and the buttons
together never get shorter than they were drawn. It is the only filled
button, since
Home's now is the reviews by then, so *Study lesson N* or, with every
lesson studied, *Go home* turns outlined where it stands; beside *Work
on these words* and *Go on*, which stay filled, it is outlined (#2849,
question 1).

**Added 2026-12-27** (#3399): *A sitting lives in the phone's memory, and
a killed process ends it. The reviews opened again start a new sitting,
whose end counts the words answered since and names those missed or
learned since; no rating is lost.*

### 6. Me and Settings

- **Me shows what the learner knows**: the two words learned most
  recently in their sentences, then *Words to work on*, *Can read*,
  *Can name* and *Learned*, each with its count and its list.
- **Each word stands in one list, by the standing the server sends**:

  | The list | `standing` | What it says of the word |
  |---|---|---|
  | none | `notStarted`, `recognize` | not started, or still in its first reviews |
  | *Can read* | `recall` | past `learning`, under 7 days of stability |
  | *Can name* | `hold` | 7 days of stability or more, not retained |
  | *Learned* | `retained` | retained |

  A list's count is how many words have that standing. This is not how
  a lesson's path counts: there *Can read* holds every word past
  `recognize`, so a retained word counts three times (ADR 042,
  `pathCountsOf`).
- ***Words to work on* cuts across the three**: its count is the words
  listed plus those kept back, and section 4 says how it draws them.
- **A list's row** is the word, its meaning, its sentence and *Listen*.
  The sentence carries no support on its other words.
- **Settings is a door in Me's header.** It holds the email to confirm,
  the reminder, the help language, the theme and the sign-out.
- **The email notice is drawn in Settings alone.** The cost: a learner
  who never opens Settings is never told that a lost password cannot be
  reset until the email is confirmed (ADR 015). The owner accepted it on
  2026-12-16.

### 7. When an English word may be shown outside its review

A recall asks for a word the learner must find. If the page showed it
just before, the Good is not the learner's, and FSRS sends the word
away for too long. ADR 057 kept one day between the two. That line does
not fit here: the words a learner misses come back after one day, so
they would never be shown.

**A word and its sentence are shown outside its review in three cases**:

1. it was never reviewed;
2. its next review is 8 hours away or more;
3. it was missed at its last review, and is not due again yet.

In every other case the api does not send the word in its own row, so no
client can draw it there. The screen says how many words are kept for
their review. The rule stops at that row: the sentences of other words
and an open text are shown whole, a kept word in them included, since
neither can be drawn with a word missing.

- **8 hours is a judgment, not a finding.** No source read here gives
  the number. It keeps a night between an evening's practice and a
  morning's review. It is content's to tune. The owner accepted on
  2026-12-16 that a word this close to its review is neither shown nor
  practiced.
- ***Study again* left open follows the rule too** (#3251). It reads the
  learner with the lesson, and reads both again at `nextDueAt`, as the
  practice does (section 4). A word ahead that is kept by then is
  dropped from the words and counted with those kept, and *Out loud*
  takes none that came due during the words, one already walked
  included. With none left for it, the lesson says that its words are
  close to their review. The word on screen stays until the learner
  moves on, and a read that fails leaves the lesson as it is and is sent
  again a minute later. Hidden, it reads nothing; shown again, it draws
  no word until the answer, then goes on in the part and at the word it
  was left on, with the own sentence being written there. A lesson's
  first study does not read again: its words were never reviewed, so
  case 1 shows them.
- **Case 3 is a small, known price.** The word returns within 10
  minutes, primed. Section 11 gives the figure: a Good there moves its
  stability from 0.61 to 0.66 days, and its next review is a day later.

### 8. What the evidence supports, and how far

| The claim | The source | How strong here |
|---|---|---|
| Recalling a word keeps it longer than reading it again. So the words missed are worth another recall | Rowland 2014, a meta-analysis, g = 0.50; read in full for `research.md`, section 2 | Strong in general. Mostly laboratory studies, few of them on a second language |
| With the spacing controlled, reading again helps too. So *Study again* is not wasted | Soderstrom, Kerr and Bjork 2016, two experiments, the first with 64 students; read as a search summary, not the paper | Moderate, and weaker here |
| A review should not be primed: a word read just before its recall earns a Good that is not the learner's | none; an inference from the row on recall | An inference |
| Producing a word from memory beats repeating it after a voice. So *Out loud* hides the word first | Kang, Gollan and Pashler 2013; read in a secondary summary, not the paper | Moderate for single words. Weak for a sentence that was read a minute before |
| Two misses of six, eight hours, ten words | none | A judgment, each tunable in content |
| The path, the three parts, the bar, the popup | none | No claim |

### 9. What the api must send

**`GET /learner` gains five fields.** It stays one call to the store
over `players`, `cards`, `retained_lessons`, `band_starts` and
`placement_scores`, and it writes nothing.

| Field | From | Slice |
|---|---|---|
| `isReadWord` on each span of a word's `reading` | content, as `KeepGoingSpan` has it | 2 |
| `topic` on a lesson, `work` or `dayToDay` | content, section 2 | 3 |
| `word` on a lesson's word: the English word, or null | content, the cards and the clock, section 7 | 3 |
| `fromLessonId` on a text, and `lessonId`, or null, on the `reviews` step: the lesson that would be next | content; the cards | 3 |
| `formats` on the `reviews` step: how many `recognition`, `recall` and `sentence` | `reviewFormatOf` over the due cards | 4 |

**Two reads are new.** No screen asks for either until it is opened.

| | `GET /lessons/{lessonId}` | `GET /words` |
|---|---|---|
| For | *Study again* | the lists, the practice and the end of the reviews |
| Answers | `lessonId`; `words[]` of `wordId`, `word`, `support` and `frame` as spans with `isReadWord`; `keptCount` | `words[]` of `wordId`, `standing`, `word`, `meaning` and `sentence`, the word's anchor frame whatever the stage, in spans of `text` and `isReadWord`; `toWorkOn[]` of `wordId`, `missed` and `of`, each also in `words[]`; `toWorkOnKeptCount`; `learnedLast[]`, at most two ids, each also in `words[]`; `keptCounts`, one for each of `recall`, `hold` and `retained` |
| Reads | what `GET /learner` reads | `players`, `cards` and `review_log`, the last six ratings of each word |
| Migration | none | none expected: `review_log_player_order` leads by player. The slice adds an index only if its measure asks for one |
| Refuses | `LessonNotFound` | nothing |

How they keep the rules:

- **N1**: the server applies section 7, picks and orders the words to
  work on, and counts what it keeps back. The client only draws, but for
  the counts below. A *learned in this sitting* is a standing that the
  server sent before and after.
- **N2**: each is one call to the store, and neither writes.
- **N3**: not measured, since this ticket has no database. Slices 5 and
  6 owe the figure. Slice 6 owes it over a log of 10 000 reviews.

**The counts the phone computes**, each from what the server sent:

| Where | The count | From |
|---|---|---|
| the end of the reviews | the words had at the first try, of the words answered | the verdicts the phone holds for the sitting; the server stores each rating, not the sitting |
| the reviews | the reviews due, all of them or one lesson's | the cards of `GET /reviews` |
| Home | the lessons studied in a topic, of its lessons | the lessons of `GET /learner` |
| a lesson's card | its words kept back | its words whose `word` is null |
| Me | each list's count | the words sent for the list, plus its kept count |
| the practice of the missed words, all kept by then | the words kept back | the missed words it was opened with |
| *Study again*, left open | its words kept back | the lesson's `keptCount`, plus the words ahead dropped since |
| the placement | the place in the list, *Word 2 of 5* | the list's order and length |
| wherever a lesson is named by its number | the lesson's number | its place among the lessons of `GET /learner` |

**Added 2026-12-27** (#3400): the words of a lesson draw no place in the
list, so *Word 2 of 5* is the placement's alone.

**Why not widen `GET /learner` instead.** Every screen reads it.
Measured on trunk's content for a learner of `es` with 40 lessons, it
is 53 KB of JSON and 5 KB compressed. The `word` field makes it 59 and
7. A sentence for every word would make it 167 and 15. `GET /words` is
92 and 12 KB for all 380 words, and only Review, Me and the end of the
reviews ask for it.

**The order of a deploy.** `app-distribution.yml` builds the phone's
app at the push to trunk and does not wait for `deploy.yml`. A build
that needs a field fails against an api that does not send it. So a
slice with a field is two pull requests, and the api's is deployed
before the phone's is merged. An older build ignores a key it does not
know. A web tab opened before such a deploy refuses the answer until it
reloads, as with ADR 063's.

### 10. The copy

`checkChrome` admits a chrome line only when the chrome lessons teach
its words. Run over the prototype's lines:

- **They pass, and are chrome**: *Home*, *Review*, *Me*, *At work*,
  *Day to day*, *Words to work on*, *Can read*, *Can name*, *Learned*,
  *Study again*, *Go on*, *Work on these words*, *Go home*, *Start the
  reviews* and *N more are close to their review*.
- **They fail, and are fixed copy** in the help language: any line with
  *say*, *loud*, *settings*, *show*, *open*, *text*, *use* or *one*.

### 11. Worked examples

All instants UTC. Each step is `gatherLearnerView`'s, and each figure
`reviewMemoryCard`'s and `dueInstantOf`'s, at `defaultMemoryTerms`.

**Home, for a learner with lessons 1 to 67 studied and none due, on
2026-12-16.**

| When | `nextStep` | Home |
|---|---|---|
| 09:00 | `lessonToStudy`, `lesson-68` | *At work* opens, lesson 68 is now |
| 09:00, after *Study lesson 68* | `reviews`, 5, `readFirst` `lesson-68` | lesson 68 is now, *Go on* |
| 09:05, each word answered once | `lessonToStudy`, `lesson-69` | lesson 68 is done, 69 is now |
| 09:10 | `reviews`, 5, `readFirst` empty | the reviews' node is now |

**The same learner studies lesson 70 first.** At 09:20 the next step is
`lessonToStudy`, `lesson-68`. Lesson 70 is done on the path. The stage
has not moved, so *A Bug Before the Deadline*, written for lesson 72,
stays closed.

**A hard word, every review on time.** It enters on 2026-12-16 at
09:00. The last two columns say until when it may be shown.

| Review | Rating | Misses | Due next | 8 hours | One day |
|---|---|---|---|---|---|
| 12-16 09:00 | Good | 0 of 1 | 12-16 09:10 | never | never |
| 12-16 09:10 | Good | 0 of 2 | 12-18 09:10 | 12-18 01:10 | 12-17 09:10 |
| 12-18 09:10 | Again | 1 of 3 | 12-18 09:20 | until due, case 3 | the same |
| 12-18 09:20 | Good | 1 of 4 | 12-19 09:20 | 12-19 01:20 | never |
| 12-19 09:20 | Again | 2 of 5 | 12-19 09:30 | until due, case 3 | the same |
| 12-19 09:30 | Good | 2 of 6 | 12-20 09:30 | 12-20 01:30 | never |
| 12-20 09:30 | Good | 2 of 6 | 12-21 09:30 | 12-21 01:30 | never |
| 12-21 09:30 | Again | 3 of 6 | 12-21 09:40 | until due, case 3 | the same |
| 12-21 09:40 | Good | 2 of 6 | 12-22 09:40 | 12-22 01:40 | never |
| 12-22 09:40 | Good | 2 of 6 | 12-23 09:40 | 12-23 01:40 | never |
| 12-23 09:40 | Good | 1 of 6 | 12-25 09:40 | 12-25 01:40 | 12-24 09:40 |

From its second miss it is a word to work on for four days. Under one
day's line it would be shown in none of them but the minutes after a
miss.

**The first miss above**: Again leaves the stability at 0.6077 days and
the Good ten minutes later at 0.6598.

### 12. Where this departs from the prototype

| The prototype | This ADR | Why |
|---|---|---|
| ticks the parts of a lesson, and goes back to the part the learner left | no ticks; back to the words | nothing stores a part, section 3 |
| enters the cards after the words | at the tap on *Study*, as trunk | it works today, and a lesson left at its words must wait as *Go on* |
| draws a read text as done | no check on a text | nothing stores it |
| shows any word in any list at any time | section 7 | a primed Good |
| *The newest ones* under *Learned* | learned most recently | `retained_at` is the latest proof |
| *I can't talk now* makes the phone speak | the sentence is shown, and *Listen* speaks at a tap | every sound of ADR 060 has its button |
| no place for the placement's offer | one row on Home | ADR 041 still offers it |
| a word whose lesson just began is in *Can read* | it is in no list until it leaves `recognize` | it was read, and never recognized (ADR 042) |
| the open card is a colored block | it is paper | one color on it, its `go` button |
| Settings hides the bar | the bar stays | Settings is no task |

The prototype's line *Say it out loud first* at a sentence recall is
ADR 067's. Nothing here needs it.

### 13. Every rule of ADR 057, and its fate

No reader needs ADR 057 for Android after this table. It follows ADR
057's order, and its amendments are in it.

| ADR 057 | Fate | On Android now |
|---|---|---|
| **The bar** stands at the foot of every signed-in screen but a task screen, in place of the dock, the pager and the street strip | kept | none of the three comes back |
| Four tabs, three by ADR 063 | changed | Home, Review, Me |
| The open tab is told by shape: a bar on its top edge and a bold label | kept | |
| Learn carries the count of reviews due | changed | Review carries it, from the same `reviews` step |
| No tab is hidden, disabled or reordered | kept | |
| The town's naming comes before the bar; since 2026-12-16 it is the Town tab's root, with the bar | dropped | with the town |
| The ring in the header of a tab's root and of a place's page | dropped | Home's *N of N studied*, Me's counts |
| No status line under a header; a running lesson is a row, its finish Learn's count | kept, the line | the row is dropped: no lesson runs |
| **A task screen** draws no bar: the placement, a lesson's words, the reviews | kept | and the practice. None reads the session on start. The two costs: a revoked session is caught at the next api call, and a help language changed on the web is redrawn at the next `GET /learner`, as Home's, or session read, as Settings' |
| It keeps a back link in its header | changed | a lesson, its reviews and the practice draw a close button and the bar of parts. The placement and the reviews opened from Review keep the link |
| It draws its way on in flow, at the foot of its content | kept | |
| The holdout check is a task screen | dropped | by ADR 063 |
| **Today** holds what the player can do now | changed | Home |
| **Town** holds the stocks and the places | dropped | by ADR 063 |
| **Learn** holds the lessons, the reviews, the texts and the learning card with its counts | changed | the lessons are Home's path, the reviews and the texts are on Review. The card left with the cap (ADR 063) |
| *No screen lists the words held* | changed | Me lists them by standing, under section 7. #2750 found the cost of the old rule: no screen says what the learner knows |
| **Me** holds the settings screen, the reminder's offer and the sign-out | changed | Me holds the words; the three are in Settings, one tap from Me |
| **One back stack**, the home at its base; a tab change cuts the stack to it and adds the tab's root; the open tab's own button returns to its root | kept | Home is the base |
| The system back button shows the home on a tab's root, and leaves the app on the home | kept | |
| A task screen is pushed above what opened it and returns there | kept | |
| The shell draws the bar outside the animated content; the open tab and whether the bar is drawn are read from the stack and never stored | kept | |
| A place page left open is closed by a tab change | kept | true of a text, a list and Settings |
| **Today is the signed-in home**, six sections from top to bottom | changed | Home, section 2 |
| A section is drawn only while it holds something | kept | on Home, Review and Me |
| The first card is the server's next step as sent, with the screen's one filled button at `action` height | changed | the open card of what is now |
| Its eyebrow, *Start here* or *What is next* | dropped | the ring and the open card say it |
| `lessonToStudy`: the card says *Study lesson N* | kept | on that lesson's open card |
| `reviews`: the card says *Review N words*, through the unread words first (ADR 042) | changed | a begun lesson's card, *Go on*; else the reviews' node, *Start the reviews* |
| `caughtUp`: the card says what was done today, the reason, and when the next review is due | changed | Home says that no lesson is left to study, which is the one reason left, and when the next review is due. *What was done today* is dropped: trunk's card does not say it (`TodayFirstCard.kt`) |
| `releasedLesson`, `holdoutCheck` and `lessonRunning`, its first card of 2026-11-26 with *Read the words* among them | dropped | by ADR 063 |
| *What happened* and *While you were away*, titled *Town News* and *What your town earned*, with `seen_at`, `away` and its one hour | dropped | by ADR 063 |
| *In progress*, *You can do now* or *While you wait*, *Locked*, and the goal that leads its section | dropped | nothing runs and nothing is locked |
| The client decides nothing | kept | N1 |
| The placement's offer is a row of Today and of Learn while the server offers it | changed | Home alone |
| Not a list of daily quests: no reward for a row, no reset at midnight, no streak, no count of days away | kept | PRD W10 |
| Never a wall | kept | any lesson opens, and *Study again* does after the last |
| When nothing is left, the screen says when the next review is due | kept | Home at `caughtUp`, and Review whenever none is due |
| ***Keep going***, titled *Read more*, at `caughtUp` and since 2026-12-11 whenever no review is due | dropped | the two rows below |
| It offers the newest open text | changed | a text is a node of the path and a row of Review, with reviews due or not |
| Else it offers the frames of the words held | dropped | not drawn. Me's lists and *Study again* show the anchor frames |
| Its guard: a word is offered once its next review is a day or more away | changed | section 7: 8 hours, or just missed |
| Its guard: no word with no card | changed | a word not started shows its English on its lesson's card |
| It offers the anchor frame and the later frames the stage admits, except the one the next recall shows (ADR 044) | changed | the anchor frame alone (`readingFrameOf`, `GET /words`). A recall takes a later frame the stage admits, and the anchor while it admits none (`recallFrameOf`), so a later frame is first met at a recall, may come back at another, and a recall may show the anchor again |
| Every card-word token of a frame carries its own support (ADR 038) | changed | kept in a lesson and in *Study again*, for every token but the read word's. Dropped in a list and in the practice, whose `sentence` has no support, only the word's `meaning` beside it |
| The read word's own token carries its support too, by its own card's level (2026-11-27) | dropped | the word's support stands beside the sentence in a lesson, and its meaning in a list |
| The unit exception: none of a unit's own tokens carries a support, since the glosses of its single words are not its sense (2026-11-27) | kept | and now no exception: the read word's tokens carry none, a unit's or a word's |
| The content load gives a frame's own tokens the word's id, each word of a unit included, and the domain withholds their support | kept | `readingFrameOf` does it today |
| `isReadWord` marks the read word on the wire, and the client draws the mark only there (2026-11-27) | changed | slice 2 adds the same field to a lesson's `reading`, and `GET /words` carries it. It says where the gap is, one for each word of a unit, and which word to draw at weight 600 |
| The read word is drawn at weight 600, its line dotted with its support beside it and solid with it on tap (2026-11-27) | changed | weight 600 stays. No line: the word has no support to tell |
| The server answers the list on read, from the cards and the clock | kept | section 9 |
| Reading writes no rating, no card and no log row | kept | true of the practice too |
| Its own route, an order fixed by UTC day, and ten words a read | dropped | on Android. `GET /frames` stays for the web. `toWorkOn` has an order and a ten of its own, section 4 |
| In the day before the first recalls *Keep going* is empty | changed | Home is never empty. A list can be, and says why. One emptied between Me's read and its own says *No words here right now.* |
| **Town**'s grid, a place's page, `MyGamePlaceTile`, and the doors to Town News and the region map | dropped | by ADR 063 |
| **The Report** is folded away, and its routes stay | dropped | by ADR 063 |
| The reminder's offer is on Me, and its tap opens Today | changed | in Settings; its tap opens Home |
| **A control is in one of three states.** *Can*: the solid fill or the closed outline, with a label that names the verb | kept | |
| *Working*: three dots that rise in turn, still with reduced motion, and in view what is happening | kept | |
| *Blocked*: the dashed frame, a lock, and in view the reason and what lifts it | kept | |
| A refusal is drawn beside the control whose tap was refused | kept | |
| **A loading screen** draws the three dots at once and speaks the loading line. After 400 ms the skeleton and the line join them, and the blocks hold 250 ms. A faster read shows the dots alone | kept | |
| **ADR 043's tokens and type stand**, and no token enters | kept | |
| `go` means the learner can act now: filled on the first card, an outline elsewhere | kept | filled on the open card of what is now |
| Never `go` for a right answer or a figure | kept | |
| On a tab peach means an achievement and nothing else is a block | changed | on the path peach is *now* and mint is *done*, each told by its ring or its check first. Elsewhere on a tab peach is an achievement |
| An achievement is a block on `block-peach` with `on-block` text, radius `lg`, no frame and no control, opened by a seal: a check cut out of a solid disc | kept | a word learned |
| It is drawn at `caughtUp` and in *What happened*, until the Town News is closed | changed | at the end of the reviews and on Me |
| The first card is paper, `surface-raised`, its one color its `go` button | kept | the open card |
| A task screen keeps ADR 043's blocks for the word and the review | kept | |
| A closed frame means tappable, and a row that only holds a button has none (ADR 050) | kept | a node is tappable, so it may have one |
| A gain laid on its source, and gains above the first card: not adopted | dropped | by ADR 063, no gain is left |
| A title on a tab is chrome and passes check 9 (2026-11-26) | kept | section 10 |
| What it amends in ADR 005, 037, 042, 043, 046, 047, 050 and 051 | kept where its subject stands | section 16 says what changes again. ADR 005's `seen_at` and ADR 037's comparison left with ADR 063 |
| The measure at 360 by 640, font scale 2.0, in both languages: the bar and the home's tallest state | kept | each slice that draws a screen owes it |
| It is judged by walking a new player's first session and second day | kept | Consequences |
| The web takes this shell (2026-12-03) | kept | section 14 |

### 14. The web meanwhile

**The web stays parked and keeps ADR 057's shell, as ADR 061 took it
and #2759 leaves it**: Today, Learn and Me, the ring, *Read more* with
its one-day guard, the email banner on every screen. ADR 057 and ADR
061 still describe it. `GET /frames`, `bandLines` and
`learning.retainedWords` stay on the wire while the web reads them. The
web takes this ADR by a decision of its own, or not at all.

### 15. The slices

Each is a path the learner can use when it ships. **None adds to the
town.** Every slice but the first starts after #2762, so that no screen
moves under it. A slice that edits a package or a Gradle module of
#2763, #2764, #2765 or #2766 does not share its wave. Each runs its
rows of `verification.md` and owes the screenshots and the measure of
its screens, beside the criteria here. A slice that adds a field also
edits `apps/web`'s fixtures of that contract, and no screen of the web.

**1. The end of the reviews names the missed words.** The phone alone:
every value is sent today.

- Modules: `feature:learning`; `packages/catalog`.
- Blocked by #2754. Screen: the end of the reviews.
- **It can safely go before the town's deletion ends.** It edits no
  screen that moves and no module that is renamed. It shares the
  catalog with #2754, #2756, #2758 and #2760, and `feature:learning`
  with #2760, so it takes a wave of its own, best right after #2754.
  The owner accepted that order on 2026-12-16.
- Done when:
  1. a word missed and then had in one sitting is listed once, with its
     meaning and when it comes back;
  2. the end counts the words had at the first try, of all answered;
  3. a word that comes due adds a button, and the end stays on screen;
  4. the four counts of the last lesson are gone from the end.

**2. A lesson is one task in three parts.**

- Modules: `feature:lessons`, `feature:learning`, `app`, `core:model`,
  `core:network`, `core:designsystem`; `packages/domain`,
  `packages/contracts`, `packages/catalog`, `apps/api`.
- Blocked by 1 and #2762. Screens: the lesson, the reviews of a lesson.
- Done when:
  1. the last word leads to *Out loud*, and its sentence lacks the word
     until *I said it. Show it*;
  2. the third part deals only this lesson's reviews, with others due;
  3. no request leaves the phone in the second part but an own
     sentence's;
  4. a lesson closed at any part opens again at its unreviewed words;
  5. with *I can't talk now* on, each sentence is shown at once and
     nothing sounds before a tap.

**3. The path takes the place of Learn's list.**

- Modules: `feature:lessons`, `app`, `core:model`, `core:network`,
  `core:designsystem`; the four packages of slice 2.
- Blocked by 2. Screen: Learn.
- Done when:
  1. what is now on the path is what Today's first card names, in the
     four states of section 11;
  2. lesson 67 is *Day to day* and 68 is *At work*, answered by the api;
  3. a word that section 7 keeps back is null in `GET /learner`;
  4. an open text stands after its lesson, with no check;
  5. a lesson ahead of the next one can be started from its card.

**4. Home, Review and Me.** Today goes, the path becomes Home, and
Review takes the second tab.

- Modules: `app`, `feature:today` (deleted), `feature:lessons`,
  `feature:learning`, `feature:shell`, `feature:placement`,
  `core:model`, `core:network`; the four packages of slice 2.
- Blocked by 3. Screens: Home, Review.
- Done when:
  1. the bar has Home, Review and Me, and Review carries the count;
  2. a back stack saved by the build before opens on Home and does not
     crash;
  3. every open text is reached from Review;
  4. the reminder's tap opens Home;
  5. `rg 'feature:today|RetainedWordsRing' apps/android` prints nothing.

**5. A studied lesson opens again.**

- Modules: `feature:lessons`, `app`, `core:model`, `core:network`; the
  four packages of slice 2.
- Blocked by 4. Screen: the lesson.
- Done when:
  1. *Study again* walks the words, then *Out loud*, and ends on Home;
  2. no card and no log row changes;
  3. a word less than 8 hours from its review is not in the answer, and
     the screen says how many are kept;
  4. the pull request gives the read's time against N3.

**6. Words to work on.**

- Modules: `feature:learning`, `feature:lessons`, `app`, `core:model`,
  `core:network`; the four packages of slice 2.
- Blocked by 5. Screens: Review, the practice.
- Done when:
  1. of two words that section 7 shows, the one with two misses in its
     last six reviews is in `toWorkOn`, and the one with one miss is not;
  2. the hard word of section 11 is in `toWorkOn` and `words` at
     2026-12-20 01:00. At 02:00 it is in neither, `toWorkOnKeptCount` is
     1, and Review draws the line with no word and no button;
  3. the practice sends nothing, and the next reviews do not move;
  4. the pull request gives the read's time against N3 over a log of
     10 000 reviews.

**7. The end of the reviews leads on.**

- Modules: `feature:learning`, `app`; `packages/catalog`.
- Blocked by 6. Screen: the end of the reviews.
- Done when:
  1. a missed word that `GET /words` sends shows its sentence and is
     practiced; one that is due again shows its meaning alone and is not;
  2. a word whose standing became `retained` in the sitting is drawn as
     an achievement, and one that was already retained is not;
  3. with nothing left to practice, the button is the next step's.

**8. Me shows what the learner knows.**

- Modules: `feature:learning`, `feature:account`, `app`;
  `packages/catalog`.
- Blocked by 6. Screens: Me, a list. Settings keeps its screen and
  moves behind Me's door.
- Done when:
  1. for one word in each standing, *Can read*, *Can name* and *Learned*
     each count 1: `recall`, `hold` and `retained`, and no list counts
     `notStarted` or `recognize`;
  2. a list shows its words and says how many are kept for their review;
  3. Settings, with everything it holds, is one tap from Me;
  4. the two words on top are `learnedLast`'s.

**9. The email notice moves into Settings.**

- Modules: `feature:account`, `app`; `packages/catalog`.
- Blocked by 8. Screen: Settings.
- Done when:
  1. an account with no confirmed email sees the notice and its resend
     in Settings, and on no other screen;
  2. a confirmed account sees it nowhere.

**Beside the nine, a content ticket of its own: the 15 titles.** Fifteen
lessons have a title about the game's town, its mayor or its farm: 1, 2,
4, 6, 7, 17, 20, 25, 27, 28, 32, 39, 44, 56 and 63. The owner accepted on
2026-12-16 that they change, the titles only: the words and the
sentences stay. No slice waits for it, and it waits for no slice.

### 16. What is amended

This ADR changes the status lines of these ADRs, and no other file:

| ADR | What changes, on Android |
|---|---|
| 015 | the notice of an unconfirmed email is in Settings, not on every signed-in screen |
| 042 | a word may be read again by section 7; a lesson's four counts are not drawn; its rule on unread words stands |
| 043 | on the path peach and mint say *now* and *done* |
| 046 | the reminder's offer is in Settings, and its tap opens Home |
| 047 | the ring is not drawn |
| 049 | the band line is not drawn; a text is a node of the path and a row of Review |
| 057 | replaced on Android |
| 060 | the voice and the recording are also in *Out loud*, the practice and the lists, and leave with *Read more* |
| 061 | the web does not follow this change of shell, and a new place for the voice may come to the phone alone |
| 062 | the own sentence moves from the word reading to *Out loud* |
| 063 | section 7's three tabs, and *Keep going* |

What each slice rewrites elsewhere. None is edited here:

| Slice | PRD | `CONTEXT.md` |
|---|---|---|
| 1 | N6, the fixed copy | **Sitting** enters: the reviews answered from opening them to their end |
| 2 | S26, N6 | *Word reading*, *Own sentence*, *Phone's voice*, *Recording*; **Out loud** enters |
| 3 | S22, S25 | *School path*, *Lesson path* after #2766; **Path** and **Topic** enter |
| 4 | M1, S22, S25 | *Today*, *Navigation bar*, *Shell*, *Screen frame*, *Ring*, *Next step*, *Study reminder*; **Home** enters |
| 5 | S22, N2, N3 | *Word reading*, *Learner read* |
| 6 | S22, N2, N3 | **Word to work on** and **Practice** enter |
| 7 | S22 | *Sitting* |
| 8 | S22 | *Place*, its *place screen* |
| 9 | S7 | *Verified email* |

**Round** keeps ADR 064's meaning, three lessons appended together. The
reviews answered in one go are a *sitting*.

## Considered options

- **Today, Learn and Me, as ADR 063 leaves them.** No cost. Rejected:
  two tabs would go on naming the next lesson, and no screen would name
  a missed word.
- **The first prototype**, a list of cards:
  https://claude.ai/artifact/4z9HaPWuTzxaxSau9JqBRY. The owner asked
  for a design proven elsewhere.
- **Store each step of a lesson.** Section 3: a table and a write, to
  save four taps.
- **A `topic` key in each lesson file.** Exact, and 76 files to fill
  and to review. Not now: one rule gives the same two groups.
- **Show any word at any time**, as the prototype does. Rejected: the
  learner would read an answer and then be credited for it.
- **Keep one day's line.** Rejected by the hard word of section 11: the
  list of hard words would hide the hard words.
- **Keep *Read more*'s frames.** They are the one place outside a recall
  where a later frame is met. Not kept: the prototype has no place for
  them, and the practice asks for recall where the frames ask for
  reading. Their route stays, so a later decision can bring them back.
  The owner accepted on 2026-12-16 that they leave the phone.
- **One large slice for the new shell.** Rejected: slices 3 and 4 let
  the path be tried before Today goes.
- **Wait for #2762 for slice 1 too.** It keeps one order. Not chosen:
  the learner reviews every day, and this is the change they would feel
  first.

## Consequences

- **Today and Learn are built twice.** ADR 063's tickets leave them in a
  state that slices 3 and 4 replace. Waiting would hold the deletion.
- **A list may be shorter than its count.** It says so in words.
- **A learner can go ahead.** The sentences of a later lesson use words
  of earlier ones. Each carries its support, and no later frame or text
  opens until the lessons between are studied.
- **With practice unscheduled, some Goods will be helped ones.** The 8
  hours limit it and do not end it. The log cannot tell them apart.
- **The design is judged by use**: the owner's first day and second day
  on the phone, not a screenshot.
- **Known gap.** The path shows every title, and 15 of them are about
  the game's town until their content ticket ships (section 15).

## Not decided

Each needs its own decision before a ticket:

- speech recognition, and a conversation with a model;
- the web's turn;
- a next step that follows the topic the learner picks.

## References

- #2750, #2751, #2621, #2754 to #2766; ADR 015, 036, 041 to 043, 046,
  047, 049, 050, 056, 057 and 060 to 066;
  `docs/PRODUCT_REQUIREMENTS.md`; `CONTEXT.md`.
- `apps/api/src/learning/infrastructure/http/gatherLearnerLessons.ts`,
  `gatherLearnerView.ts`;
  `apps/api/src/learning/infrastructure/persistence/learningTables.ts`,
  `DrizzleLearnerReader.ts`, `DrizzleReviewLog.ts`;
  `apps/api/src/content/infrastructure/json/isWorkLesson.ts`;
  `apps/api/src/content/gate/checks/checkChrome.ts`;
  `apps/api/content/lessons/`.
- `packages/domain/src/memory/domain/`;
  `packages/domain/src/learning/`; `packages/contracts/src/learning/`.
- `apps/android/app/src/main/kotlin/com/emm/mygame/navigation/`;
  `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/reviews/ReviewViewModel.kt`;
  `.github/workflows/deploy.yml`, `app-distribution.yml`.
- Learning, read as section 8 says:
  - Rowland, C. A. (2014). The effect of testing versus restudy on
    retention: A meta-analytic review of the testing effect.
    *Psychological Bulletin, 140*(6), 1432–1463.
    https://doi.org/10.1037/a0037559
  - Soderstrom, N. C., Kerr, T. K., & Bjork, R. A. (2016). The critical
    importance of retrieval—and spacing—for learning. *Psychological
    Science, 27*(2), 223–230.
    https://doi.org/10.1177/0956797615617778
  - Kang, S. H. K., Gollan, T. H., & Pashler, H. (2013). Don't just
    repeat after me: Retrieval practice is better than imitation for
    foreign vocabulary learning. *Psychonomic Bulletin & Review, 20*,
    1259–1265. https://doi.org/10.3758/s13423-013-0450-z
