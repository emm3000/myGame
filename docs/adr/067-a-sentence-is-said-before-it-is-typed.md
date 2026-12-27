---
status: accepted, option G and *an answer to a question, said as practice* of its *Not decided* taken by ADR 071, on Android, with no judge, and section 6 amended by ADR 071: none of its five questions may be a talk's task 5 or 6, and sections 7 and 8 amended by ADR 066, amendment of 2026-12-27: a recall's rated verdict carries its frame too, and options F and H, the phone's recognizer and a model to talk with, taken by ADR 072 for a call alone, which rates nothing
date: 2026-12-16
---
# A sentence is said before it is typed

## Context

The learner's recorded goal is to speak: functional American English
for work and job interviews, with phrases and phrasal verbs (#1001,
ADR 063, section 1). The app trains reading, listening (ADR 066) and
writing a whole sentence (ADR 065). What the learner says aloud is
recorded at a frame and changes nothing (ADR 060). ADR 063 and ADR 066
left *a review that ends in the learner's voice* undecided. #2719 asks
which speaking practice comes first, how small its first slice can be,
and how the learner would know after a month that it helped. This ADR
writes no code and no content.

The owner accepted this ADR on 2026-12-16. Asked whether a whole
sentence should be said aloud before it is typed, with no recording and
no grade, they answered *vamos*. Two questions of its pull request stay
open with them: whether they review where they can talk aloud, and who
would listen to the check of section 6.

What trunk holds, checked at `9b5200f60`:

- **On the phone, every invitation to speak is read off the page.**
  *Record* is drawn at the word reading (`ReadingWordBlock.kt`) and
  under *Say it* at *Read more* and on a text's screen
  (`TodayKeepGoing.kt`, `SchoolTextScreen.kt`), each with the whole
  sentence in sight. No screen asks the learner to say a sentence they
  have to build.
- **A sentence recall already puts the sentence out of sight.** Its
  *Read* step draws the gloss and the gapped frame. Its *Type* step
  keeps the gloss, takes the gapped frame away and opens the field
  (`SentenceCard.kt`), under one line of fixed copy
  (`review_sentence_write_prompt`).
- **The server compares the typed sentence with the frame.** It rates a
  same one. It marks the words of a different one, and the learner
  grades it (`answerReview`, `gradeSentence`).
- **The phone says the frame after a comparison and not after a same
  sentence.** `SentenceCompared.kt` draws *Listen* over the
  comparison's `frame`, and it stays after the grade. The verdict
  `correct` carries the word, the gloss, the due instant, two counts
  and the retained lesson, and no frame (`ReviewVerdict.ts`). So the
  learner who got the sentence right never hears it.
- **The content is 365 words with 820 frames**, 6.6 words a frame on
  average and 14 at the most.
- **No model may answer a learner yet.** No candidate has cleared
  ADR 062's bar. Added 2026-12-27: one has since, `sentence-feedback-3`
  over `jfleg-v4` (#3385), for the kind alone. Sentence feedback is
  built, not released.

Two facts shape the decision:

- **Speaking without the page is the gap.** Nobody holds up the
  sentence in an interview. A sentence recall goes part of the way: its
  gapped frame was on the screen seconds before, so the learner recalls
  one word from memory and holds the others for a moment. That is more
  than reading aloud and much less than free talk.
- **The learner cannot judge their own English** (ADR 062, Context), so
  the practice may not rest on their verdict.

## Decision

**At a sentence recall on the phone, the learner says the whole
sentence aloud, then types it. One line of copy asks for it. The server
compares the typed sentence, as it does today, and then the phone can
say the sentence right, after a same sentence too. Nobody grades the
voice, and nothing records it.**

It adds no screen, no step, no queue, no count and no reminder.

### 1. What the learner does

1. ***Read*, as today**: the gloss and the gapped frame.
2. ***Type***: the gapped frame is out of sight, as today. The step's
   line now asks the learner to say the whole sentence aloud and then
   write it. The copy review settles the wording.
3. **The server answers the typed sentence**, as today: the same, or
   the comparison with its marks.
4. **The frame is on the page, and *Listen* says it** in the phone's
   voice: at the comparison, as today, and now at the verdict of a same
   sentence, after a hint too. It sounds at the learner's tap, as every
   sound of ADR 060 does, and never before the answer.
5. **After a comparison the learner grades the word**, `close` or
   `missed`, as today.

- **Speaking is never required or tracked.** The field answers at any
  moment, the phone does not ask whether the learner spoke, and the
  server never hears of it.
- **Nothing else moves.** `reviewFormatOf`, `ratingOf`, the sentence
  grade, the review log and ADR 060's *Recording* stay as they are.

### 2. What keeps it honest

- **The server judges the words, through the typing.** The marks show
  what was missing: *do*, *the*, an ending. That is the part the
  learner cannot judge, and nobody asks them to.
- **Nobody judges the sound.** The learner hears the phone's sentence
  after their own. The phone asks no question about it and shows no
  score.
- **The rating means what it meant.** Saying and typing are one
  retrieval, seconds apart, and nothing answers the learner between
  them. Saying it first may turn some `close` sentences into same ones,
  which come back in 46 days and not in 32 (section 5). The answer is
  still the learner's own.
- **What it cannot catch**: a learner who says one sentence and types a
  better one. The marks then describe the typing.

### 3. The voice, and what may be missing

| The question | The answer |
|---|---|
| What the learner's voice is used for | Practice, as they speak. The phone does not listen |
| Where it is kept, and what leaves the phone | Nowhere, and nothing |
| No microphone permission | It changes nothing: a review never asks for the microphone |
| No English voice on the phone | The sentence is said and typed, and the frame stands on the page. *Listen* is unavailable with ADR 060's reason |
| A place where the learner cannot speak | They type. It is the sentence recall of today, with the same rating |

### 4. What the evidence supports, and how far

Read as abstracts unless the row says otherwise. This ADR found no
study of saying a sentence and then typing it.

| The claim | The source | How strong here |
|---|---|---|
| Producing a word from memory teaches more than repeating it after a model, with no loss of pronunciation | Kang, Gollan and Pashler 2013, two experiments, tests at once and 2 days later | Moderate for words, weaker here. Its learners named single objects. Here one word or unit comes from memory, and the rest was read seconds before |
| Practice helps mostly the skill practiced: production for speaking, perception for hearing | Li and DeKeyser 2017, N = 38 | Weak to moderate: Mandarin tone words, three sessions |
| Learners misjudge their own speech: the weakest overrate it, the strongest underrate it | Trofimovich and others 2016, N = 134 | Moderate, and the reason nobody is asked to grade |
| Producing language makes a learner notice what they lack | `research.md`, section 6 | Moderate by that brief's rating, and a hypothesis: it marks the source, Swain 1985, unverified |

**No gain in proficiency is promised.** The most these sources allow is
that saying a sentence from memory may be better practice for saying
sentences than reading one aloud or only typing it. Free talk is
another skill, and this does not train it.

### 5. Worked examples

All instants UTC, every review at its due instant, the terms
`defaultMemoryTerms`, for a learner whose stage reaches every later
frame. Each figure is `reviewMemoryCard`'s and `dueInstantOf`'s, each
format `reviewFormatOf`'s, each rating `ratingOf`'s, each frame
`recallFrameOf`'s and each mark `sentenceComparisonOf`'s, run over
`words.json` at `9b5200f60`.

Each card enters on 2026-12-16 at 09:00. Two recognitions that day and
a recall on 2026-12-18, all Good, leave it at S 10.9710, D 2.1043, due
2026-12-29 at 09:10 as a sentence recall. The learner says each
sentence, then types it.

- ***home*, `lesson-1`.** The page shows *hogar* and `When do you go
  ____?`, then hides the frame. The learner says and types `When you go
  home?`. Not the same: *do* is missed. *Listen* says the frame, with
  the *do*. They had the word: `close`, Hard, S 32.2280, due 2027-01-30
  09:10.
- ***deadline*, `lesson-68`, a work lesson.** `When is the ____ to send
  the report?` The learner says it and types `when is the deadline to
  send the report`. The same: Good, S 46.3169, due 2027-02-13 09:10,
  retained. Today the review ends there in silence. With the frame in
  the verdict, the page shows it and *Listen* says it.
- ***take over*, `lesson-70`, a unit lesson.** `I'm leaving next month,
  so you'll ____ ____ from me.` The learner says and types `I'm leaving
  next month, so you will take over from me.` Not the same: *you'll* is
  missed and *will* is extra. It is right English and still `close`,
  Hard, with the figures of *home*: ADR 065's price of an original as
  the standard. *Listen* then says *you'll*, which is how talk says it.
- **The same three typed in silence.** The same figures, line for line:
  the server reads the typed sentence.

### 6. How the learner would know after a month

**The app cannot tell them, and it does not pretend to.** It shows no
count of sentences said: the phone does not know it, and a count is one
step from a streak (W10). A rise in same sentences would not answer
either, since the words of one month are not the words of the next.

**The check is outside the app, and needs no code**:

1. **Before the first said sentence**, the learner writes five
   interview questions and records one minute of answer to each, with
   the phone's own recorder. Then they put the questions away.
2. **Thirty days later** they answer the same five again, unrehearsed.
3. **Someone else listens**, a person who uses English at work. They
   hear the two answers to each question in a shuffled order, are not
   told which is newer, and say which is easier to understand.

- **Five of five for the newer answers** happens by luck 1 time in 32.
  Four or more happens 6 times in 32, so four of five says nothing yet.
- **It tells whether the speaking changed, never why.** One learner,
  with no comparison, also lived a month of work, lessons and reviews,
  and had answered the five questions once already.
- **It is not the outside measure ADR 063 asks for**, which stays open
  there. This check reads one learner's speaking, once, from the
  learner's own files, which Townword neither makes nor sees.

**When to delete it.** If after the month the learner types in silence
at most sentence recalls, the practice does not fit their day. One line
of copy goes back, and the frame of a same sentence stays, since it
helps alone.

### 7. The first slice

**One row 2 ticket**, on one screen, the reviews. The ticket writer
opens it only after the owner accepts this ADR. It is not split: the
line of copy is too small for a pull request of its own, and it changes
the same screen. Its five criteria:

1. **The verdict `correct` of a sentence recall carries its whole
   frame**, as the content writes it, after a hint too. A recall's and
   a recognition's leave the key out, so their verdicts do not change.
   The rating deletes the pending review that knows the frame, so the
   domain hands it over with the rated review.
2. **The phone draws that frame at the verdict, with *Listen***: never
   before the verdict, unavailable with its reason on a phone with no
   voice, and silent once the next card is dealt. The test *a same
   sentence's verdict says nothing* (`SentenceListenViewModelTest.kt`)
   becomes its opposite. *A recall's verdict says nothing* stays.
3. **The *Type* line asks for the voice**, in both languages of
   `packages/catalog`, and the field answers as it does today.
4. **The documents follow**: the table below.
5. **The gate, the api's and the Android legs green**, and the pull
   request names the phone the voice was heard on, since a screenshot
   shows no sound.

It has no migration. **The build and the deploy may land in either
order**: the phone's generated client ignores a key it does not know,
and with no frame in the verdict the new build draws the verdict of
today. The web never gets a sentence recall's verdict, since it skips
the format.

What the slice edits beside the code; this ADR edits none of them:

| Where | It becomes |
|---|---|
| `CONTEXT.md` | Sentence recall is said aloud and then typed; Phone's voice says the frame after a same sentence too |
| `docs/PRODUCT_REQUIREMENTS.md`, S27 | the learner says the sentence aloud and then types it |
| ADR 065 and ADR 066, their status lines | name this ADR for section 8 |
| ADR 063, *Not decided* | *a sentence said* and *a review that ends in the learner's voice* point here |
| `docs/qa/android.md`, REV-02 | a same sentence's verdict shows its frame, and *Listen* says it |

### 8. What is amended

- **ADR 065, sections 1 and 5**: the *Type* step asks for the voice
  first, and the verdict of a same sentence carries its frame.
- **ADR 066, section 3**: after a same sentence the phone says the
  frame. A recall still says nothing.

What stands unamended: N1, N5, N6, W6 and W10; ADR 036's ratings;
ADR 060, its *Recording* whole; ADR 062; and ADR 065's comparison and
grade.

## Considered options

The minutes are this ADR's estimate and not a measurement. They count
the time added to 10 sentence recalls a day, what a learner reaches
after two months at one lesson a day with every answer right: 5 words
on their day 13 and 5 on their day 59. Saying a sentence is taken as 5
seconds, hearing the phone say it as 5, and playing a take back, or
reading a transcript, as 10 more.

| Option | Added a day | Taken |
|---|---|---|
| A. Do nothing | 0 min | no |
| B. Said, typed, then heard from the phone | under 2 min | **yes** |
| C. The same, with the learner's voice recorded and played back | 3 to 4 min | not now |
| D. Repeat the sentence after the phone's voice | under 2 min | no |
| E. Say it instead of typing it, and grade yourself | less than today | no |
| F. The phone's speech recognizer writes what it heard | 3 to 4 min | not now |
| G. Answer an interview question aloud | 5 to 10 min | not now |
| H. Talk with a model | 10 min or more | no |

- **A. Do nothing.** It leaves the one goal the learner named
  untouched.
- **C. With a recording.** The learner would hear themselves beside the
  phone, and the sound is the one thing typing cannot show. Not now: no
  source cited here shows that playback helps, and Trofimovich and
  others give a reason to doubt it, since the learner would be the
  judge. It costs about 2 minutes a day more and two more tickets: a
  take of its own, so that it never replaces a *Recording* of the same
  frame, and the recorder in the review. It can be added later on top
  of this one.
- **D. Repeat after the voice.** Rejected: it is imitation, which Kang
  and others found weaker than retrieval, and *Listen* and *Record*
  already allow it on three screens.
- **E. Say it, not type it.** The fastest. Rejected: the only judge
  left is the learner, who would mark *When you go home?* as right, and
  a retained word would rest on it.
- **F. The recognizer.** The one outside ear that needs no person. Not
  now: recognition on the device starts at Android's API 31 where the
  client's lowest is 26, and nobody has checked the owner's phone.
  Without it the audio may go to a server. And what it hears is not
  what a person hears: in Inceoglu and others (2023) it tracked native
  listeners' judgments of both words and sentences for one speaker of
  four. It may never rate a card, since a wrong transcript would fail a
  right sentence.
- **G. An interview question.** The closest to the goal. Not now:
  nobody could say what was wrong with the answer, and it needs
  questions written as content and a screen of its own. Section 6 uses
  five of them as a measure.
- **H. A model to talk with.** Rejected while ADR 062's bar stands
  uncleared. It would also send the voice or its transcript off the
  phone, and spend a free tier's day on one talk.

On the details:

- **A step of its own between *Read* and *Type*.** Rejected: one tap
  more at every sentence recall, for a frame that *Type* already hides.
- **The frame kept off the verdict**, so the slice is one line of copy.
  Rejected: the learner would hear the phone only when wrong.
- **The phone says the frame by itself at the verdict.** Not taken:
  every sound of ADR 060 starts at a tap, and ADR 066 left the other
  kind undecided.

## Consequences

- **A sentence recall takes about 10 seconds longer**, by the estimate
  above. A learner in a hurry skips it at no cost.
- **Speaking starts 13 days after a word enters**, at its first
  sentence recall, or sooner after a late recognition (ADR 065). A
  learner with few stable words says few sentences.
- **It trains sentences the app wrote**, one at a time, 14 words at the
  most. It trains no opinion, no story and no answer under pressure.
- **A pronunciation error the learner cannot hear stays.** Nothing here
  finds it. That is option F's case.
- **The app will never show that it worked, or that it was done.** Only
  section 6 can, and only if someone listens.

## Not decided

Each needs its own ADR or amendment before a ticket:

- the learner's voice recorded at a review, and the phone's recognizer
  writing what it heard;
- an outside measure of learning, which ADR 063 left open;
- an own sentence, or an answer to a question, said as practice;
- a recall's verdict that carries its frame: decided by ADR 066,
  amendment of 2026-12-27;
- listening and dictation outside a review.

## References

- #2719, #1001; ADR 036; ADR 060; ADR 062, Context, section 4 and its
  notes; ADR 063, *Not decided*; ADR 065, sections 1 to 5; ADR 066,
  section 3 and *Not decided*; `docs/PRODUCT_REQUIREMENTS.md`, rows N1,
  N5, N6, W6 and W10; `CONTEXT.md`; `docs/qa/android.md`, REV-02;
  `docs/research/english-pivot/research.md`, section 6.
- `packages/domain/src/learning/reviews/`,
  `packages/domain/src/learning/frames/domain/recallFrameOf.ts`,
  `packages/domain/src/memory/domain/`;
  `packages/contracts/src/learning/ReviewVerdict.ts`;
  `apps/api/src/learning/infrastructure/http/presentReviewVerdict.ts`;
  `apps/api/content/lessons/words.json`;
  `apps/web/src/review/useReview.ts`.
- `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/reviews/`
  (`ReviewVoice.kt`, `sentence/SentenceCard.kt`,
  `sentence/SentenceCompared.kt`);
  `apps/android/core/ui/src/main/kotlin/com/emm/mygame/core/ui/voice/`;
  `apps/android/core/network/build.gradle.kts`.
- Learning, read 2026-12-15 as abstracts:
  - Kang, S. H. K., Gollan, T. H., & Pashler, H. (2013). Don't just
    repeat after me: Retrieval practice is better than imitation for
    foreign vocabulary learning. *Psychonomic Bulletin & Review,
    20*(6), 1259–1265. https://doi.org/10.3758/s13423-013-0450-z
  - Li, M., & DeKeyser, R. (2017). Perception practice, production
    practice, and musical ability in L2 Mandarin tone-word learning.
    *Studies in Second Language Acquisition, 39*(4), 593–620.
    https://doi.org/10.1017/S0272263116000358
  - Trofimovich, P., Isaacs, T., Kennedy, S., Saito, K., & Crowther, D.
    (2016). Flawed self-assessment: Investigating self- and
    other-perception of second language speech. *Bilingualism: Language
    and Cognition, 19*(1), 122–140.
    https://doi.org/10.1017/S1366728914000832
  - Inceoglu, S., Chen, W.-H., & Lim, H. (2023). Assessment of L2
    intelligibility: Comparing L1 listeners and automatic speech
    recognition. *ReCALL, 35*(1), 89–104.
    https://doi.org/10.1017/S0958344022000192
- Android Developers, `SpeechRecognizer`, read 2026-12-15:
  https://developer.android.com/reference/android/speech/SpeechRecognizer
