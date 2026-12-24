---
status: proposed, the phone's voice at a sentence recall decided by ADR 066, silent until a comparison, ADR 060's rule that no review speaks before its rated verdict kept for a recall and a sentence recall alone by ADR 066, sections 1 and 5 amended by ADR 067, section 8: the sentence is said aloud before it is typed, and a same sentence's verdict carries its frame
date: 2026-12-11
---
# A stable word is recalled in its whole sentence

## Context

ADR 063 made Townword a trainer of the English its learner uses, and
left *Sentence output* undecided: *whether a sentence the learner
writes or says becomes a review, and what grades it while ADR 062's bar
stands uncleared*. On 2026-12-11 the owner set it as the second
priority (#2625): the learner types the whole frame sentence and grades
it against the original, output practice with no model. This ADR
decides it for a frame's sentence, typed. It writes no code and no
content.

What trunk holds, checked at `35ba8935a`:

- **A review has two formats, chosen by the card alone.**
  `reviewFormatOf` answers `recognition` while the card's state is
  `learning` and `recall` after. `reviewPromptOf` builds a recall from
  the word's gloss and a gapped frame, and the learner types the word.
- **A recall shows the recall frame.** `recallFrameOf` takes, among the
  word's later frames the stage admits, the one with the lowest hash of
  the word, the frame's position and the card's key instant, and the
  anchor frame while the stage admits none. `showDueReviews` stores the
  frame a due review first shows on its pending review, as its gapped
  text, and every later read shows it again (ADR 044).
- **The server grades every answer.** `answerGradeOf` answers
  `correct`, `wrong` or `nearMiss`, and `ratingOf` maps them: Again
  when wrong, Hard when right after a hint or a near-miss, Good when
  right, never Easy. A near-miss rates nothing: it waits on the pending
  review, and the next answer rates.
- **A word is retained by a Good a week on.** `reviewMemoryCard` sets
  `retainedAt` when a card past `learning` is rated Good 7 whole days
  or more after the review before it, and clears it at any other
  review. `isWordRetained` asks for it and for a stability of 7 days or
  more.
- **Seven days of stability is already a line.** A stable word is a
  card at 7 days or more (`stableWordCountOf`), its standing on the
  school path is `hold` or `retained` (`wordStandingOf`), and from
  there its support is shown on tap and no longer beside the word
  (`supportLevelOf`).
- **A word can be stable before it is ever typed.** A second
  recognition answered a day late, Good, leaves the card in `review`
  at S 7.3153; three days late, at S 13.8269.
- **The log holds one row a rating**: the format, the raw answer, the
  near-miss before it, whether a hint was shown, the rating, the frame
  shown and the card before and after (`ReviewLogEntry`). The column
  `review_log.format` is the enum `review_format`, with two values.
- **Three routes serve the reviews**: `GET /reviews`,
  `POST /reviews/{wordId}/hint` and `POST /reviews/{wordId}/answer`. An
  answer is at most 100 characters (`ReviewAnswerRequestSchema`), and
  Android pins the same number (`REVIEW_ANSWER_MAX_LENGTH`).
- **The content is 335 words with 750 frames**, 335 anchor frames and
  415 later ones: 100 words carry one frame, 55 carry two and 180 carry
  three. A frame is 2 to 14 words long, 6.4 on average, and the longest
  is 67 characters. Beside letters and spaces the frames hold six
  marks: `'` `,` `.` `;` `?` `!`. 157 frames hold an apostrophe; none
  holds a digit or a hyphen. In every frame of the 45 units the unit's
  words stand together.
- **No frame has a translation.** A word has a gloss for each scaffold
  language and an English definition; a frame has its text and its
  gapped text.
- **A reading of a sentence exists.** `sentenceReadingOf` reads a
  sentence in lower case as its words and its punctuation marks, a
  typographic quote read as a straight one (ADR 062, section 4).
- **The phone has a field of more than one line**, `MyGameTextArea`.
  The recall's field is a single line with autocorrect and
  auto-capitalization off (`RecallField`, ADR 036, rule 9).
- **The web draws a review by its mode**: `ReviewScreen` draws a
  `recognition` as one and passes every other mode to `RecallCard`,
  whose card is typed as a recall alone.
- **A refusal writes nothing.** A review's read, hint and answer each
  run in `mutateTown`, in one transaction, and
  `DrizzleUnitOfWork.transact` rolls it back when the work answers a
  refusal. A near-miss is a verdict, so its mark is kept. A read
  commits: `showDueReviews` stores a review's first frame there, and
  keeps the frame a pending review already holds. *Amended 2026-12-24
  (#3300):* it keeps that frame only while the word still has it; a
  pending review whose frame the word no longer has is dropped whole,
  and the read stores the frame it shows in its place.

Three facts shape the decision:

- **Nothing in the content says what a whole frame means.** A sentence
  typed from its meaning needs a cue for the meaning, and the only
  ones the content holds are a word's.
- **A learner does not know a frame by heart, and is not meant to.**
  A recall changes its frame after every review, so that the meaning
  carries the retrieval in a new context (ADR 044).
- **The one learner *cannot yet judge English themselves*** (ADR 062,
  Context). A grade that asks whether a different sentence is also
  right asks for what they cannot give.

## Decision

**A card in `review` at 7 days of stability or more is reviewed by a
sentence recall: the learner reads the word's gloss and the gapped
frame a recall would show, puts the frame out of sight, and types the
whole sentence. The server compares it with the frame. The same
sentence is rated as a right recall is. A different one is shown
beside the frame with the differences marked, and the learner grades
it between two choices: *close*, rated Hard, or *missed*, rated Again.
The server grades what it can prove, and the learner grades the
rest.**

### The words

- **Sentence recall**: the third review format, beside recognition and
  recall. Its value is `sentence`.
- **Same**: what a typed sentence is when its reading equals the
  frame's (section 2). Only the server says it.
- **Comparison**: the server's answer to a typed sentence that is not
  the same: the frame and the typed sentence, each with its differing
  words marked. It rates nothing.
- **Sentence grade**: the learner's grade of a comparison, `close` or
  `missed`. Not *verdict*, which stays the server's answer to a review,
  and not *kind*, which is a sentence feedback's.

### 1. What a sentence recall is

- **It is a review format of the card, the third.** `reviewFormatOf`
  answers, from the card alone:

  | The card | The format |
  |---|---|
  | in `learning` | `recognition` |
  | in `review`, at 7 days of stability or more | `sentence` |
  | any other: in `review` under 7 days, or in `relearning` | `recall` |

  It adds no card, no queue and no exercise outside the due reviews:
  only a due card is reviewed, and a sentence recall is that card's
  review (ADR 036).
- **The 7 days are the stable word's.** It is the line where the
  support already leaves the word's side. A card reviewed at its due
  instants crosses it at its first recall, so the word the learner
  types whole is one they have typed alone (section 6). A card whose
  second recognition came a day or more late crosses it there, and
  its first typed review is a sentence recall: the retrieval is the
  recall's own, the same gloss and the same gap, with the hint.
- **It shows what a recall shows**: the word's gloss, in the scaffold
  language, and the gapped form of the recall frame, with the support
  a recall gives each other word. The frame is the one `recallFrameOf`
  chooses, kept on the pending review from the first read. The whole
  frame is never shown before the answer: with the word in sight, a
  rating would say nothing about memory.
- **The frame is out of sight while the learner types.** The screen
  has two steps. *Read* draws the gloss and the gapped frame. *Type*
  keeps the gloss, takes the gapped frame off the screen and opens one
  field of more than one line. The learner may go back to read; what
  they typed stays, and the server never hears of it. The word is the
  one thing no step shows.
- **The hint stays the recall's**: the word's first letter and its
  letter count, by `POST /reviews/{wordId}/hint`, and a same sentence
  after it is Hard.
- **There is no near-miss.** A slip is a difference, and the
  comparison shows it.
- **The field turns autocorrect and auto-capitalization off**, as the
  recall's does (ADR 036, rule 9).

### 2. What the server compares

- **Both sentences are read as ADR 062 reads a sentence**
  (`sentenceReadingOf`), and then every mark but the apostrophe is
  dropped. A typed sentence is **the same** when the two lists are
  equal.
- **So a capital, a comma, a final mark and the spacing never make a
  difference, and an apostrophe does.** The learner says these
  sentences, and a comma is not heard; the field capitalizes nothing
  on its own. An apostrophe is spelling: ADR 036's rule 4 already
  reads it in a typed word, and *its* is not *it's*.

  | The sentence | Compared as |
  |---|---|
  | `When do you go home?` | `when` `do` `you` `go` `home` |
  | `when do you go home` | the same as the row above |
  | `When you go home?` | `when` `you` `go` `home`: another sentence |
  | `Keep it, I don't need it.` | `keep` `it` `i` `don` `'` `t` `need` `it` |
  | `keep it i don’t need it` | the same as the row above |
  | `Keep it, I dont need it.` | `keep` `it` `i` `dont` `need` `it`: another sentence |

- **The frame compared is the one the review showed**, found among
  the word's frames by its gapped text.

### 3. The comparison and the sentence grade

- **A same sentence is rated at once, by `ratingOf` as it stands**:
  Good, or Hard after a hint. Nothing is asked of the learner, since
  there is nothing to compare.
- **A different sentence is not rated.** The server stores it on the
  pending review and answers the comparison: the frame as it is
  written, and the typed sentence as it was typed, each cut into spans.
  The comparison is a verdict, as a near-miss is, so the transaction
  that stored the typed sentence commits.
- **The marking is the server's.** It takes a longest common
  subsequence of the two compared lists. A token of the frame outside
  it is *missed* and a token of the typed sentence outside it is
  *extra*, and a written word is marked when any token of it is. Where
  two subsequences are as long, the slice's test pins the one taken.
  The marking is by word, never by letter.
- **The learner then grades it, between two choices**, drawn as fixed
  copy in the scaffold language:

  | The grade | The learner says | The rating |
  |---|---|---|
  | `close` | I had the word, and the sentence is not the same | Hard |
  | `missed` | I did not have the word | Again |

- **The grade is about the card's word, because the card is the
  word's.** A sentence wrong around a right word is `close`: the word
  comes back sooner, in a sentence again. Only a word the learner did
  not have is `missed`.
- **No grade gives Good.** Good is the server's alone, for a same
  sentence. The learner cannot tell a different sentence that is also
  right from one that is wrong, so the original is the standard.
- **Easy is never given**, as ADR 036's rule 5 has it.
- **The server stores the grade and computes everything from it**
  (N1). The client sends the typed text, and after a comparison one of
  two words. It compares nothing, marks nothing, and computes no
  rating and no due instant.
- **The rating's instant is the grade's.** The answer that got a
  comparison rated nothing, so the card's elapsed days are counted to
  the request that grades.
- **One sentence a review.** While a typed sentence waits for its
  grade, another answer and a hint are refused: the frame is in sight,
  and a second sentence would be a copy.
- **A read shows the wait.** `GET /reviews` answers a sentence recall
  whose typed sentence waits with its comparison, so a phone that lost
  the screen draws the grade and not the field.

The whole map, for a card reviewed by sentence recall:

| The typed sentence | The grade | The rating |
|---|---|---|
| the same, no hint | none asked | Good |
| the same, after a hint | none asked | Hard |
| different | `close` | Hard |
| different | `missed` | Again |

### 4. What is stored

- **The pending review gains the typed sentence**, null until an
  answer gets a comparison: a field of `PendingReview` and a column of
  `pending_reviews`, neither on trunk, the column added by the slice's
  migration (section 7). The rating deletes the pending review, as it
  does today.
- **The review log's row holds the typed sentence as its raw answer**,
  as rule 8 of ADR 036 stores every answer, with `sentence` as its
  format, the gapped frame as the frame shown and the grade in a new
  column, null for a same sentence and on every other format.
  `review_format` gains `sentence`.
- **The comparison is stored nowhere.** It is derived from the typed
  sentence and the frame, on the answer and on each read.
- **A typed sentence is the learner's data**, under ADR 062's section
  6: it enters no dataset, no write-up, no file of this repository and
  no prompt, and it is shown to no one but its writer. It leaves the
  api for no service: nothing here calls a model.
- **A card stores nothing new.** The format is derived from it on
  read, so no card is migrated, and a card already in `review` at 7
  days or more meets a sentence recall at its next due instant.

### 5. The wire

| The request | It answers |
|---|---|
| `GET /reviews` | a due sentence recall as `mode: "sentence"`, with `gloss`, `gappedFrame` and `comparison`, null until a typed sentence waits |
| `POST /reviews/{wordId}/answer`, `{ "answer": "…" }` | the rated verdict `correct` for a same sentence; the verdict `comparison` for a different one |
| `POST /reviews/{wordId}/grade`, `{ "grade": "close" \| "missed" }` | the rated verdict `close`, or `wrong` |

- **A comparison is** `{ "word", "frame": [{ "text", "isMissed" }],
  "typed": [{ "text", "isExtra" }] }`. The spans of each list join
  into the frame as written and the sentence as typed. `word` is the
  card's word, as a rated verdict names it.
- **`close` is a new rated verdict**, with what `wrong` carries. A
  `missed` answers `wrong`.
- **The answer keeps its 100 characters.** The longest frame is 67.
- **Three refusals are new members of `DomainError`**, each answered
  409 as `UnknownChoice` is. None rates and none writes: a refusal
  rolls its transaction back.

  | Member | When |
  |---|---|
  | `SentenceAwaitingGrade` | an answer or a hint for a review whose typed sentence waits for its grade |
  | `NoSentenceToGrade` | a grade for a review with no typed sentence waiting |
  | `FrameNotShown` | a typed sentence for a review whose pending review holds no frame of the word's to compare with. It is the review no read has shown: the next read stores its frame, and the answer after it is compared |

- **A grade runs where an answer runs**: in the same lock and
  transaction, `mutateTown` on trunk and the learner's after ADR 063's
  step 2.

### 6. Worked examples

All instants UTC, every review at its due instant, the terms
`defaultMemoryTerms`. Each figure is `reviewMemoryCard`'s and
`dueInstantOf`'s.

The card of *home* enters on 2026-12-14 at 09:00. Two recognitions,
Good, leave it in `review` at S 2.3065, due 2026-12-16 09:10: under 7
days, so a recall. The word typed there, Good: S 10.9710, D 2.1043,
due 2026-12-27 09:10. The card is in `review` at 7 days or more, so
its next review, 13 days after it entered, is a sentence recall. Say
its recall frame is *When do you go home?*: the learner reads *hogar*
and `When do you go ____?`.

- **Typed `when do you go home`.** The same. Good: S 46.3169,
  D 2.0975, due 2027-02-11 09:10, `retainedAt` 2026-12-27 09:10. The
  word is retained.
- **Typed `When you go home?`.** Not the same: the comparison marks
  *do* in the frame as missed, and nothing in the typed sentence. The
  learner had *home* and grades `close`. Hard: S 32.2280, D 4.7437,
  due 2027-01-28 09:10, no `retainedAt`. The card stays in `review`
  above 7 days, so that review is a sentence recall again. The same
  sentence there, 32 days after the review before it, is Good:
  S 92.8278, due 2027-05-01 09:10, `retainedAt` set.
- **Typed `When do you go house?`.** Not the same: *home* is missed
  and *house* is extra. The learner grades `missed`. Again:
  `relearning`, step 0, S 1.5390, D 7.3900, due 09:20, as a recall. The
  word typed there, Good: `review`, S 1.5718, due 2026-12-29 09:20, a
  recall. Good again: S 4.9348, due 2027-01-03 09:20, a recall. Good
  again: S 12.4106, due 2027-01-15 09:20, and that review, 19 days
  after the miss, is a sentence recall.
- **Typed `when do you go home` after a hint.** The same, helped.
  Hard, with the figures of `close` above.
- **A hint at the first recall instead.** Hard on 2026-12-16: S 7.5174,
  due 2026-12-24 09:10. It is 7 days or more, so that review is a
  sentence recall, and the same sentence there, 8 days after the
  review before it, is Good: S 26.4271, `retainedAt` set.

### 7. The first slice

One pull request, #2645, on Android, after #2640, the ticket of
ADR 063's step 2 that changes a review's verdict and that #2645 names
as its blocker. The api and the phone land together, because a phone
build that does not know `sentence` cannot read a due review of that
mode.

It holds:

- in `packages/domain`, red first, one test for each rule of sections
  1 to 4: the format's three rows, the same sentence over section 2's
  table, the marking, the four rows of the rating map, the one
  sentence a review, the read that shows the wait and the three
  refusals;
- the migration: `review_format`'s new value, the pending review's
  typed sentence, the log's grade with a check that holds it null off
  a sentence recall;
- the route `POST /reviews/{wordId}/grade`, the contracts of section 5
  and `openapi.json`;
- the phone's sentence recall in
  `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/reviews/`:
  the two steps, the field over `MyGameTextArea`, the comparison with
  its marks, never by color alone, and the two choices, with their
  copy in the catalog as fixed copy
  (`packages/catalog/src/fixedCopyKeys.ts`);
- the content gate's check that no frame passes the answer's 100
  characters;
- the web's one forced edit. The web stays parked and gains no
  sentence recall, but `DueReview`'s third member no longer fits
  `RecallCard`, so `pnpm -r typecheck` fails until `ReviewScreen`
  handles the mode. It does the least: one line that sends the learner
  to the phone, and the way on.

It leaves out the phone's voice at a sentence recall, which ADR 066
decides, silent until the comparison, and the web's own screen.

What the slice edits beside the code; this ADR edits none of them:

| Where | It becomes |
|---|---|
| `CONTEXT.md` | the four words above; Review names three formats and the learner's grade; Card's pending review holds the typed sentence; Retained word says what proves a stable word |
| `docs/PRODUCT_REQUIREMENTS.md` | a new S row for the sentence recall; N1 keeps its wording, since the server computes the rating |
| ADR 036, its status line | rules 2, 4, 5, 7 and 8 and the pending review amended by this ADR |
| ADR 044 and ADR 045, their status lines | a sentence recall shows the recall frame; a stable word is retained by its sentence |
| ADR 063, *Not decided* | *Sentence output* points here for a frame's sentence, typed |

### 8. What is amended

- **ADR 036.** Rule 2 gains the third format. Rule 4's near-miss is
  the recall's alone. Rule 5 gains the two rows a grade rates: the
  server still grades everything it can prove, and a different
  sentence is graded by its learner, between Hard and Again.
  Rule 7's proof, for a word in `review` at 7 days or more, is its
  whole sentence, the same and unaided, a week or more after the
  review before it; `reviewMemoryCard` does not change. Rule 8's row
  gains the grade. The pending review gains the typed sentence.
- **ADR 044.** A sentence recall shows the frame a recall would, and
  the log records its gapped text.
- **ADR 045 and ADR 063.** The retained word and the retained lesson
  keep their definitions. What earns the Good they ask for changes
  with the format.
- **ADR 062.** *No review shows it* stands: an own sentence is still
  written at the word reading alone. Its section 6 covers the typed
  sentence.

What stands unamended: N1, N2 and W7; *only a due card is reviewed*;
ADR 060's rule that no review speaks before its rated verdict; ADR
038's support by stability.

## Considered options

What it is:

- **An exercise of its own that changes no card**, as an own sentence
  and a recording are. Rejected: it would have no schedule, ADR 036
  allows no practice outside the due reviews, and a second queue is a
  second thing to keep up with.
- **A card of its own for each sentence.** Rejected: two schedules for
  one word, and twice the reviews.
- **A second step of every recall**, typed after the word's verdict.
  It leaves FSRS alone. Rejected: the gapped frame and the word were
  on the screen a moment before, so the step copies them, and its
  grade would rate nothing.

When:

- **From the first recall.** Rejected for ADR 036's own reason against
  recall from the first review: a word seen twice, at S 2.3065, typed
  inside a sentence mostly fails.
- **Only for a retained word.** Every word would be retained by a
  recall first, as today. Rejected: under the defaults the first
  sentence recall would come 59 days after the lesson, where a stable
  word's comes at 13, and a `close` would clear `retainedAt` and send
  the word back to a recall, so the sentences a learner misses would
  be the ones they type least.
- **Only after a recall has rated the card.** It would keep a word
  made stable by a late recognition out of the format. Rejected: the
  card stores no format, so the rule would read the log, which the
  domain never reads (ADR 036, rule 8).

What it shows:

- **The word's gloss alone.** Rejected: 235 of the 335 words carry two
  or three frames and a recall changes the frame each time, so the
  learner would be asked which sentence, by heart.
- **The whole frame, read and then hidden.** Rejected: the word is in
  sight, so a Good proves nothing, and neither does the `retainedAt`
  it sets.
- **A Spanish line for the whole frame.** It is the cue a typed
  sentence deserves. Not taken now: no frame has one, 750 would be
  drafted and reviewed, and `none` has no such line. See *Not
  decided*.

The grade:

- **Three grades, Good among them**, as a flashcard program asks.
  Rejected: the learner cannot judge a different sentence, and a Good
  they give themselves would be the proof a retained word rests on.
- **The server grades a different sentence too**: Hard when the word
  is in it, Again when not. No tap. Rejected: a slip inside the word,
  or another form of it, would need the near-miss rules rebuilt inside
  a sentence, and the grade is what makes the learner read the
  comparison. Producing language teaches by the gap it makes the
  learner notice (`research.md`, section 6).
- **`missed` for any sentence the learner could not write.** Rejected:
  a lapse sends the word to three recalls before its next sentence
  (section 6), so a sentence failed around a known word would bring
  fewer sentences, not more.
- **A second try after the comparison.** Rejected: the frame is in
  sight.
- **The sentence sent to sentence feedback.** Rejected: ADR 062's bar
  is not cleared, and #2625 asks for no model.

The comparison:

- **Capitals and every mark compared.** Rejected: the field
  capitalizes nothing on its own, and a missing period would send
  every review to a grade.
- **The apostrophe dropped too.** Rejected: rule 4 of ADR 036 reads
  it.
- **The client marks the difference.** Rejected: two clients would
  write one rule twice, and the mark decides what the learner grades.
- **Marks by letter.** Not taken: a word marked is enough to grade by.
- **The typed sentence not stored.** Rejected: the log holds every raw
  answer, and it is how a calibration tells a hard word from a hard
  sentence.

## Consequences

- **A stable word is retained by a whole sentence.** Becoming retained
  is harder than a typed word made it, so a retained lesson, and with
  it the chrome's third phase, comes later.
- **A review takes longer.** The learner types 6.4 words on average
  where a recall takes a word or a unit.
- **A word made stable by a late recognition is typed first in its
  sentence.** A `missed` there sends it to a recall, as any lapse
  does.
- **Hard is more common, so reviews are.** A `close` at S 10.9710
  comes back in 32 days where a Good comes back in 46.
- **A right sentence that is not the frame's is `close`.** *I am* for
  *I'm* costs the Good. It is the price of an original as the
  standard.
- **A learner can grade `close` what they missed.** It moves their own
  schedule and nothing else: no Good, no retained word.
- **FSRS's defaults were fitted on reviews of one format** (ADR 036,
  Consequences). A third format widens that gap; the log's format
  lets a calibration read each apart.
- **The owner installs the slice's build with its deploy**, as with
  each step of ADR 063: an older build cannot read a due sentence
  recall.
- **On the web a stable word waits for the phone.**
- **A learner's writing is stored in a second place**, the review log
  and the pending review, beside the feedback requests.
- **A review shown before the slice's deploy keeps its frame**: a
  recall's pending review holds a gapped text, which is what a
  sentence recall shows.
- **Known gap.** A frame corrected in place while its sentence recall
  waits is no longer found by its gapped text, and the review cannot
  be answered: `FrameNotShown` refuses each answer, a refusal writes
  nothing, and every read keeps the pending frame. No stored
  review can reach it today: ADR 063 changes no frame, and #2644 asks
  the same of the new lessons. The fix waits for the first content
  change that corrects a frame, and it is the read's, since a read
  commits: a pending frame the word no longer has is chosen anew
  there.
- **Leaving the format removes one row of section 1's table.** Every
  card and every log row stays.

## Not decided

Each needs its own ADR or amendment before a ticket:

- the phone's voice at a sentence recall, and a sentence typed from
  its sound: decided by ADR 066, silent until the comparison, and no
  review a dictation;
- a line in the scaffold language for a whole frame, and a sentence
  recall that starts from it;
- an own sentence as a review, which ADR 063's *Sentence output* still
  asks;
- the web's sentence recall;
- a fitting of FSRS by format.

## References

- #2625, #2645, #2640, #2626, #2644; ADR 036, rules 2, 4, 5, 7, 8 and 9;
  ADR 044, *Frames: one anchor and up to two later frames*; ADR 045;
  ADR 060; ADR 062, Context, sections 4 and 6 and the Note of
  2026-12-11; ADR 063, *Not decided*;
  `docs/PRODUCT_REQUIREMENTS.md`, row N1; `CONTEXT.md`;
  `docs/research/english-pivot/research.md`, section 6.
- `packages/domain/src/learning/reviews/domain/` (`ReviewFormat.ts`,
  `reviewPromptOf.ts`, `answerGradeOf.ts`, `gradeTypedAnswer.ts`,
  `ratingOf.ts`, `PendingReview.ts`, `ReviewLogEntry.ts`,
  `reviewLogEntryOf.ts`, `admitDueReview.ts`);
  `packages/domain/src/learning/reviews/application/`
  (`answerReview.ts`, `requestHint.ts`, `showDueReviews.ts`,
  `SubmitReviewAnswer.ts`);
  `packages/domain/src/learning/frames/domain/` (`recallFrameOf.ts`,
  `anchorFrameOf.ts`, `shownFrameOf.ts`);
  `packages/domain/src/learning/feedback/domain/sentenceReadingOf.ts`;
  `packages/domain/src/learning/retention/domain/`
  (`isWordRetained.ts`, `stableWordCountOf.ts`, `wordStandingOf.ts`);
  `packages/domain/src/learning/scaffold/domain/supportLevelOf.ts`;
  `packages/domain/src/memory/domain/` (`MemoryTerms.ts`,
  `reviewMemoryCard.ts`, `nextMemoryOf.ts`, `dueInstantOf.ts`);
  `packages/domain/src/town/application/mutateTown.ts`;
  `packages/domain/src/DomainError.ts`.
- `packages/contracts/src/learning/` (`DueReview.ts`,
  `ReviewAnswerRequest.ts`, `ReviewVerdict.ts`);
  `apps/api/src/learning/infrastructure/http/learningRoutes.ts`;
  `apps/api/src/learning/infrastructure/persistence/learningTables.ts`;
  `apps/api/src/platform/infrastructure/persistence/DrizzleUnitOfWork.ts`;
  `apps/api/openapi.json`; `apps/api/content/lessons/words.json`.
- `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/reviews/`
  (`RecallCard.kt`, `RecallField.kt`, `ReviewUiState.kt`);
  `apps/android/core/designsystem/src/main/kotlin/com/emm/mygame/core/designsystem/field/MyGameTextArea.kt`;
  `apps/android/core/model/src/main/kotlin/com/emm/mygame/core/model/learning/LearningRepository.kt`;
  `apps/web/src/review/` (`ReviewScreen.tsx`, `RecallCard.tsx`).
