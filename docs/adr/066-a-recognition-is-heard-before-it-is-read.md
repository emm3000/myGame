---
status: proposed, section 3 amended by ADR 067, section 8: after a same sentence the phone says its frame, and sections 3 and 8 by the amendment of 2026-12-27: a recall's rated verdict carries its whole frame, which the phone says at a tap
date: 2026-12-11
---
# A recognition is heard before it is read

## Context

ADR 063 made Townword a trainer of the English its learner uses, and
left *Audio-first review* undecided: *a review that starts from the
sound or ends in the learner's voice, with the phone's voice and the
takes of ADR 060*. On 2026-12-11 the owner set it as the third priority
(#2626): listening practice, the learner hearing a frame through the
phone's voice before seeing it, or typing it from its sound. ADR 065,
proposed the same day, left it *the phone's voice at a sentence recall,
and a sentence typed from its sound*. This ADR decides the half that
starts from the sound. It writes no code and no content.

What trunk holds, checked at `509b08697`:

- **A review has two formats, chosen by the card alone.**
  `reviewFormatOf` answers `recognition` while the card's state is
  `learning` and `recall` after. ADR 065 adds a third, `sentence`, for a
  card in `review` at 7 days of stability or more; its slice, #2645, is
  not on trunk.
- **A recognition carries its word and its whole frame.**
  `reviewPromptOf` answers the word's first accepted form, the anchor
  frame as spans (`shownFrameOf`, `anchorFrameOf`) and up to 5 choices,
  each a choice id and a gloss (`recognitionChoicesOf`). The wire sends
  all three before any answer (`DueReview.ts`).
- **A recall carries no word.** It sends the gloss and the gapped
  frame. The word arrives in the rated verdict, with its gloss and
  never with its frame (`ReviewVerdict.ts`).
- **The server grades a recognition from the choice id alone.**
  `answerGradeOf` recomputes the card's choices, answers `correct` or
  `wrong`, and refuses an id the card does not offer (`UnknownChoice`).
  `ratingOf` gives Good or Again: a hint is refused there
  (`HintOnRecognition`) and no near-miss exists.
- **A word is recognized twice, on the day it enters.** The learning
  steps are 60 s and 600 s (`defaultMemoryTerms`). A card answered
  right and on time is a recognition at its entry and 600 s later, then
  leaves `learning` for good: a lapse sends it to `relearning`, which
  is reviewed by recall.
- **A recognition's frame has been read already.** It is the anchor
  frame, the one the word reading shows from the lesson's start
  (`CONTEXT.md`, Frame).
- **The phone's voice is one port.** `PhoneVoice` holds `canSpeak`,
  `isSounding`, `say` and `stop`. `TextToSpeechPhoneVoice` binds one
  engine for the process (`VoiceBindings.kt`) and takes its best voice
  that is en-US, needs no network and is installed. `canSpeak` turns
  false when the engine fails to start, holds no such voice, or has
  not started in 5 s. A `say` asked before the start waits for it.
- **No review says anything.** The voice speaks at the word reading,
  the word and then its frame (`LessonRead.kt`, `SpokenFrame`), at
  *Read more* (`TodayFrames.kt`) and on a text's screen
  (`SchoolTextViewModel.kt`). No file under `feature/learning` names
  it, before a verdict or after, and `apps/web/src/review` names none
  either.
- **The page of a recognition is one block.** `RecognitionCard` draws
  the word and the frame in `ReviewBlock`, above the choices, and keeps
  them there under the verdict.
- **The copy of a voice control exists**: `android.ui.ui_voice_listen`
  and `android.ui.ui_voice_listen_blocked`, both fixed copy
  (`fixedCopyKeys.ts`).
- **The research put listening second**, with *audio-only review cards
  in the next slice* (`decisions.md`, 5.2).

Three facts shape the decision:

- **The sound of a frame gives the form of its word and nothing of its
  meaning.** Heard, *home* is still to be understood. Heard, it is no
  longer to be recalled.
- **A rating is a claim that a word was retrieved.** A retained word
  rests on one that was *produced from its gloss, unaided* (ADR 036,
  rule 7), and ADR 065 keeps Good for what the server can prove.
- **The server cannot know what a learner hears.** It knows no phone's
  voice, volume or room, and its formats are derived from the card
  alone.

## Decision

**A review starts from the sound only where the sound does not hold
its answer. A recognition does: on a phone that can speak, its word
and its frame are out of sight, the learner taps *Listen* to hear them
and chooses the meaning, and one tap puts them on the page. It is the
recognition the server already serves, drawn another way: the server
serves nothing new and grades the choice as it does today. A recall
and a sentence recall stay silent until their whole frame is on the
screen. No review is a dictation: a word or a sentence typed from its
sound proves a spelling, so it rates no card.**

### The words

- **Heard first**: how a phone that can speak draws a recognition, its
  word and its frame said before they are shown. A client's word, as
  *Phone's voice* is. Never a format.
- **Dictation**: a word or a sentence typed from its sound. No review
  is one (section 4).

### 1. Where a review may start from the sound

| The format | It asks for | The sound, before the answer |
|---|---|---|
| `recognition` | the meaning, chosen among glosses | says the word and the frame, and no gloss |
| `recall` | the word, typed | would say the word |
| `sentence` (ADR 065) | the frame's sentence, typed | would say the sentence |

So a recognition is heard first, and the other two are not heard
before their answer at all. The rule reads the format, never the card:
a format added later is heard first when its answer is a meaning.

### 2. A recognition heard first

- **It is a way of drawing, not a format.** `reviewFormatOf`, the
  recognition `GET /reviews` answers, `answerGradeOf`, `ratingOf` and
  the review log's row stay as they are. The phone already holds the
  `word` and the `frame` when the review is read.
- **Out of sight: the word and the frame**, with the supports the
  frame's spans carry. The word goes with the frame because a word
  read is a word answered.
- **In sight: the choices, *Listen*, and a link that shows the
  sentence.** The link's label is fixed copy the slice's copy review
  settles; this ADR calls it *Show*.
- ***Listen* says the word and then the frame**, as the word reading's
  does, each exactly as sent. It starts at the learner's tap, as every
  sound of ADR 060 does, and again at each tap. One sound runs at a
  time, and the button shows its moving mark and stops it.
- **The choices answer at any moment.** Nothing waits for a sound: the
  phone holds no choice back until *Listen* or *Show* is tapped.
- ***Show* puts the page of today on the screen**: the word, the frame
  and its supports, above the choices, with *Listen* kept beside them.
  It stays shown while that review is on the screen. The phone stores
  nothing of it and the server never hears of it.
- **The rated verdict shows the word and the frame**, whether or not
  *Show* was tapped. A verdict is read against the sentence.
- **A sound still running is stopped** when the review is answered or
  left.
- **The rating is the recognition's**: Good for the right meaning,
  Again for another (ADR 036, rule 5). Hearing is no hint and reading
  is none: the answer is one choice id either way.
- **N1 stands.** The phone computes no value. It says English the api
  sent and sends the choice the learner tapped.
- **The second recognition is heard first too**, 600 s after the
  first, and so is the one an Again brings back 60 s later.

### 3. A recall and a sentence recall

- **Neither is heard before its answer.** A recall's word is not on
  the phone, and ADR 065's sentence recall keeps its frame *out of
  sight while the learner types*. Its *Read* and *Type* steps say
  nothing.
- **The phone says a frame once the api has sent it whole and the page
  shows it.** That is a sentence recall's comparison, whose `frame`
  spans join into the frame as written, and the verdict its grade
  gets. A comparison is not a rated verdict, and the sound there can
  change no rating: the typed sentence waits on the server, and
  another answer is refused (ADR 065, *One sentence a review*).
- **Where the phone does not hold the frame it says nothing.** After a
  recall's rated verdict, and after a same sentence's, the phone holds
  the word and the gapped frame. It builds no sentence from them: it
  says English *exactly as sent* (ADR 060). Saying the frame there
  needs a verdict that carries it, which stays the contract change
  ADR 060 left to its own ticket.

### 4. Dictation

**No review is a dictation.** The three questions #2626 asks of it,
and what this ADR answers:

| The question | The answer |
|---|---|
| What the learner types from the sound | Nothing, at any review: not the gap, not the sentence |
| What grades it | Nothing: `gradeTypedAnswer` and ADR 065's comparison read only an answer the sound did not give |
| The rating it gives | None |

- **The gap typed after the sound is a spelling.** `gradeTypedAnswer`
  would call *home* correct for a learner who heard *home* a moment
  before and does not know what it means.
- **The whole sentence typed after the sound is a transcription.**
  ADR 065's comparison would call it the same, and ADR 065 keeps Good
  for a sentence the server proved the same. Here the server would
  prove the ear.
- **Neither rating fits.** The card of *home* at its first sentence
  recall, on 2026-12-27, stands at S 10.9710 (section 6). A Good there
  gives S 46.3169 and sets `retainedAt`: a word retained by ear. A
  Hard gives S 32.2280 and comes back in 32 days, on a word nobody
  asked the learner to recall, and it clears `retainedAt` on a word
  that held it.
- **The sound is no hint either.** No control says the frame before a
  typed answer for the price of a Hard.
- **So listening that is rated lives where its answer is a meaning**,
  which is section 2, and a dictation is practice or it is nothing. As
  practice it has no place in a review: it would be a second step that
  rates nothing. Its place outside one is not decided here (see *Not
  decided*).

### 5. When the sound is missing

| What happens | What the learner meets |
|---|---|
| The phone's voice cannot speak: `canSpeak` is false | The recognition as the page of today, at once. *Listen* is drawn unavailable with its reason, ADR 060's line (`android.ui.ui_voice_listen_blocked`) |
| `canSpeak` turns false while the word and the frame are out of sight | They are shown, as above |
| The engine has not started yet | Heard first. A *Listen* tapped then is said at the start, or the row above applies at 5 s |
| The sound is off, low, or lost in a room | *Listen* is said to no one. *Show* puts the page on the screen: one tap |

- **The phone never asks whether the sound is on.** It cannot know
  what the learner hears, so it reads no volume and no setting. *Show*
  answers every case with one tap.
- **No due review waits for a sound.** Every review can be answered
  with the phone silent, and its rating is the one it gets today.
- **It never falls back to another voice**, a network one or another
  locale's, as ADR 060 has it.

### 6. Worked examples

All instants UTC, the terms `defaultMemoryTerms`. Each figure is
`reviewMemoryCard`'s and `dueInstantOf`'s, and each format is
`reviewFormatOf`'s.

The card of *home* (`lesson-1-1`, gloss *hogar*, anchor frame *This is
my home.*) enters on 2026-12-14 at 09:00, in `learning`, due at once.

- **09:00, heard first.** The page shows the choices, *Listen* and
  *Show*. *Listen* says *home*, then *This is my home.* The learner
  chooses *hogar*. Good: `learning`, step 1, S 2.3065, D 2.1181, due
  09:10. The verdict shows the word and the frame.
- **09:10, heard first again.** Good: `review`, S 2.3065, D 2.1112,
  due 2026-12-16 09:10. No recognition comes after it.
- **2026-12-16, a recall.** Silent. Good: S 10.9710, due 2026-12-27
  09:10. From there the card is at 7 days or more, so under ADR 065
  its reviews of 2026-12-27 and 2027-02-11 are sentence recalls,
  silent until a comparison. Of the word's first five reviews, two
  start from the sound.
- **A wrong meaning at 09:00.** Again: `learning`, step 0, S 0.2120,
  D 6.4133, due 09:01, heard first again. Good there: step 1,
  S 0.2467, due 09:11. Good there: `review`, S 0.2842, due 2026-12-15
  09:11, a day sooner than the card that was never wrong.
- **A wrong meaning at 09:10 instead.** Again: `learning`, step 0,
  S 0.7751, D 7.3945, due 09:11. Good, then Good at 09:21: `review`,
  S 0.8810, due 2026-12-15 09:21.
- **The same answers after *Show*, or on a phone with no voice.** The
  same figures, line for line: the server reads a choice id.

### 7. The first slice

One pull request, on Android alone, from one ticket the ticket writer
opens from this section. It depends on neither #2640 nor #2645: it
changes how a recognition is drawn, which neither does. It shares
files with both, so whichever lands second rebases over the first:
#2640 takes `earnedSkill` and `openedLevel` out of `ReviewViewModel.kt`
and `ReviewUiState.kt`, and #2645 writes in the same directory.

It holds:

- in
  `apps/android/feature/learning/src/test/kotlin/com/emm/mygame/feature/learning/reviews/`,
  red first, one test for each rule of sections 2 and 5: the word and
  the frame out of sight on a phone that can speak; *Listen* saying
  the word and then the frame (`FakePhoneVoice`); a choice answered
  with both out of sight; *Show*; the verdict showing both; the sound
  stopped at the answer; the page at once when `canSpeak` is false,
  and when it turns false; a recall saying nothing;
- in
  `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/reviews/`,
  the recognition drawn heard first in `RecognitionCard.kt`, its state
  in `ReviewUiState.kt` and `ReviewViewModel.kt`, which takes
  `PhoneVoice` as the word reading's view model does, and the *Listen*
  control of
  `apps/android/core/ui/src/main/kotlin/com/emm/mygame/core/ui/voice/`;
- the copy of *Show* in the catalog, as fixed copy
  (`packages/catalog/src/fixedCopyKeys.ts`), with an accessible name
  on each control (`.claude/rules/ui-components.md`). The copy review
  also reads the recognition's prompt,
  `android.learning.review_recognition_prompt`, *What does it mean?*:
  heard first, its *it* has no word on the page.

It changes no file of `packages/domain`, `packages/contracts`,
`apps/api` or `apps/web`, and it needs no deploy: an older phone build
draws the recognition as it does today.

Its evidence is the `apps/android` row of
`.claude/rules/verification.md`, the flow on an emulator, and, as
ADR 060 asks of every slice that sounds, the phone the audio was heard
on.

It leaves out the frame said at a comparison, which waits for #2645,
and the web.

This ADR's own pull request adds **Heard first** to `CONTEXT.md`,
marked not built yet, names itself on the status lines of ADR 060 and
ADR 065, and points ADR 065's first slice and its *Not decided* here.
What the slice edits beside the code:

| Where | It becomes |
|---|---|
| `CONTEXT.md` | Heard first loses *Not built yet*; Phone's voice says a recognition's word and frame before they are shown, and a typed review's frame only once the page shows it whole |
| ADR 063, *Not decided* | *Audio-first review* points here for a review that starts from the sound |

### 8. What is amended

- **ADR 060, *It speaks only where the text is already on the
  screen*.** At a recognition the phone says the word and the frame
  the api sent for that review while one tap would show them. It
  still opens no new place to meet a word: the review is the place.
- **ADR 060, *No review speaks before its rated verdict*.** A
  recognition does. *A recall cannot* stands, and a sentence recall
  joins it. A comparison's frame is said though a comparison rates
  nothing.
- **ADR 060, *Known gap*, *the voice says the word alone there*.**
  No client built it. After a recall's rated verdict the phone says
  nothing (section 3): in a typed review it says the whole frame or
  nothing, and the word alone waits for the verdict that carries its
  frame.
- **ADR 060's amendment of 2026-12-03, *What is said, where, and when
  in a review are one rule for both clients*.** The phone goes ahead
  of the browser here. On the web a recognition is read, until a web
  slice of its own.
- **ADR 065, *What stands unamended*.** It lists ADR 060's rule, which
  now stands for a recall and a sentence recall alone.

What stands unamended: N1, N5 and W6; ADR 036's rules 2, 3 and 5;
ADR 044's frames; ADR 065's formats, its comparison and its rating
map; and of ADR 060, what the phone may say, its one voice, *one sound
at a time* and everything of the recording.

## Considered options

Where it stands:

- **A format the server serves**, `listening` beside `recognition`, or
  a flag on a due review. Rejected: the server would choose it for a
  phone whose voice, volume and room it cannot know, so every phone
  would still need the page as its fallback, and the grade and the
  rating would be the recognition's. It would be a new name for the
  same review.
- **The phone tells the server how a recognition was answered**, by
  ear or from the page. Not taken: no rating reads it, and it is a
  fact the server cannot check. See *Consequences* for what the log
  loses.
- **A recognition for older cards too**, so that more reviews start
  from the sound. Rejected: ADR 036's rule 2 moves a card to recall
  because recognition alone *leaves the learner unable to produce*
  (`decisions.md`, 5.1).

How a recognition is heard first:

- **The word shown and the frame hidden.** Rejected: the question is
  the word's meaning, so the word read answers it and the sound is an
  ornament.
- **The frame said and the word not.** Rejected: the learner would
  first have to find which word is asked. The word reading already
  says the word and then its frame.
- **The choices hidden until *Listen* or *Show*.** Rejected: it adds a
  state that waits on a tap for nothing. A learner who answers blind
  is a learner who answers without reading, which today's page allows
  too.
- **The sound starts by itself when the review is drawn.** Not taken
  now: every sound of ADR 060 starts at a tap, a phone left loud would
  speak in a room, and a silent one would show a hidden sentence with
  nothing said. See *Not decided*.
- **The phone reads its volume and draws the page at zero.** The
  engine speaks on the media stream by default
  (`TextToSpeech.Engine.DEFAULT_STREAM`) and
  `AudioManager.getStreamVolume` reads it. Rejected: zero is one of
  the ways a sound is not heard, beside earphones left on a desk and a
  loud street, and *Show* covers them all.
- **A setting that turns heard first off.** Not taken: *Show* costs
  one tap, and a setting is a second way to say the same thing.

Dictation:

- **A fourth format, a sentence typed from its sound, rated as a
  sentence recall is.** Rejected in section 4: its Good would retain a
  word by ear.
- **The same, never above Hard.** Rejected in section 4: Hard still
  stretches the schedule, 32 days at S 10.9710, and takes `retainedAt`
  from a word that held it.
- **The sound as a second hint at a recall or a sentence recall**,
  asked of the server as the hint is and rated Hard. Rejected: after
  it the typed word proves a spelling, and listening would cost the
  Good, so the learner who practiced it most would retain least.
- **A dictation in place of a recognition**, on the day a word
  enters. Rejected: it asks for a typed sentence of a word read
  minutes before, ten times a lesson, and it would rate the form
  where a recognition rates the meaning.
- **A second step after a rated verdict, typed from the sound.**
  Rejected for ADR 065's reason: the gapped frame and the word were on
  the screen a moment before.
- **A card of its own for listening.** It would be honest: its rating
  would say what was heard. Rejected for ADR 065's reason against a
  card for each sentence: two schedules for one word, and twice the
  reviews.
- **A recall heard with a silence for its gap.** Rejected: the engine
  says sentences, and a frame cut in two is said as two.

## Consequences

- **Listening that is rated lives on the day a word enters.** A lesson
  of 5 brings 10 recognitions heard first, and a word answered right
  and on time is never heard first again.
- **The first sentence a learner hears is one they read minutes
  before**, the anchor frame of the word reading.
- **A recognition is harder by ear.** A meaning missed there costs
  what any Again costs: the word comes back in 60 s, and its first
  recall comes a day sooner (section 6). *Show* is free, and a learner
  may use it every time.
- **The log cannot tell a recognition heard from one read.** Both are
  rows of the format `recognition`. A calibration of that format reads
  them together.
- **A rating can now rest on the engine's pronunciation**, which no
  gate and no content review hears and which differs by phone (ADR
  060, *Known gap*). *Show* is the way around a word the engine says
  badly.
- **A recognition takes one tap more**, *Listen* or *Show*.
- **No change to the api, the contracts, the domain or the database.**
  Leaving heard first deletes it from one client, and no card, log row
  or deploy moves.
- **The two clients differ in a review.** On the web a recognition is
  read.
- **A recall and a same sentence stay silent after their verdict**,
  until a verdict carries the frame.

## Not decided

Each needs its own ADR or amendment before a ticket:

- listening outside a review: a sentence of *Read more* or of a text
  heard before it is shown, and a dictation there as practice, which
  changes no card as a recording changes none;
- a review that ends in the learner's voice, the other half of
  ADR 063's *Audio-first review*;
- a sound that starts by itself;
- the rated verdict that carries its frame, for a recall and for a
  same sentence: decided, by the amendment of 2026-12-27 for a recall
  and by ADR 067 for a same sentence;
- the web's heard first;
- a record of how a recognition was answered, if a calibration asks
  for it.

## Amendment (2026-12-27): a recall ends with its whole sentence

**When a typed recall is rated, right or wrong, its verdict carries the
whole sentence: the phone shows it in place of the one with the gap and
says it at a tap. A near-miss still shows and says nothing, because the
learner has one more try.**

The owner delegated open product decisions, and this one was taken for
them (#3371). It decides the row *the rated verdict that carries its
frame* of *Not decided*, for a recall; ADR 067 decided it for a same
sentence. Nothing here is built.

Added 2026-12-27: it is built since. The three slices of section 7 merged
that day, #3387, #3388 and #3393.

### What trunk holds, checked at `5dfa38360`

- **The wire has the key for a right answer alone.** `correct` holds an
  optional `frame`. `wrong`, `close` and `nearMiss` hold none
  (`ReviewVerdict.ts`), and `presentReviewVerdict` writes it for
  `correct` when the view has one.
- **A recall never fills it.** `recallGradeOf` in `answerGradeOf.ts`
  answers `matchedFrame: null` on every path, and a test pins it, *hands
  over no frame at a right recall, though its review showed one*.
- **The server knows which frame the recall showed.** `showDueReviews`
  stores the gapped text on the pending review, `recallFrameOf` having
  drawn it, and `comparedFrameOf` finds the whole frame from that text.
  The rating deletes the pending review (`rateReview`).
- **Android keeps the gap on the page.** `RecallCard` draws
  `gappedFrame` before and after the verdict, and `ReviewVoice` has
  nothing to say for a `Recall`.
- **The web does the same and has no *Listen* in a review.** Its
  `RecallCard` keeps `gappedFrame`, and its `ReviewVerdict` draws the
  line, the right answer of a wrong one and *Next*.

### 1. What each verdict carries

| The verdict of a recall | When | Its frame |
|---|---|---|
| `correct` | the word typed right, also after a hint or a near-miss | the whole frame |
| `wrong` | another word, or a second near-miss | the whole frame |
| `nearMiss` | a first slip | none: it rates nothing, and the frame holds the word still asked for |
| `close` | never: only a sentence grade gives it (`gatherReviewVerdict`) | none |

- **It is the frame the learner read**, found from the pending review's
  `shownFrame`. It is never drawn again: the stage may have moved since,
  and the verdict would show another sentence.
- **With no shown frame the key is left out**: an answer to a review no
  read showed, or a frame the content no longer holds. The client then
  draws the verdict of today.
- **It is one string, as `correct` already sends it**, exactly as the
  content writes it.
- **A recognition and a sentence grade leave the key out.** Both have the
  whole frame on the page already.
- **Nothing else moves**: `gradeTypedAnswer`, `ratingOf`, the schedule
  and the review log stay as they are.

### 2. What the phone draws, in order

1. The block: the gloss, then the whole frame under *The sentence*
   (`review_comparison_frame`), in place of the gapped one.
2. *Listen*, under the block.
3. The typed word, read-only. Changed 2026-12-27 (#3401): the prompt
   leaves with the rating.
4. The verdict's line, with the right answer of a wrong one, then *Next*.

- **It is the verdict of a same sentence** (`SentenceCard.kt`), so a
  typed review ends one way.
- **The sound starts at the learner's tap alone.** The reason in
  *Considered options* stands: a phone left loud would speak in a room.
  It stops when the next card is dealt.
- ***Listen* says the frame and not the word first.** The frame holds it.
- **With no voice**, *Listen* is unavailable with ADR 060's reason, and
  the frame is still shown.
- **Nothing waits for it, asks for it or counts it.** *Next* answers at
  once, and no line asks the learner to repeat the sentence.
- **The supports leave with the gapped frame.** A string carries none, so
  another word of the sentence no longer opens its gloss at the verdict.

### 3. Older clients, the web and the Java copy

- **An installed phone build draws the verdict of today.** The generated
  client ignores a key it does not know (`ignoreUnknownKeys`), which
  covers `wrong`. It already reads the frame of `correct`, and its
  `RecallCard` draws neither that nor *Listen*. A new build over an older
  api finds no frame and does the same, so the two may land in either
  order.
- **The web draws what it draws today** and ignores the key. Its slice is
  not decided, as its heard first is not.
- **The web must accept the key before the api sends it.** It parses the
  reply with a strict schema (`sendApi.ts`), and today's `wrong` refuses
  a `frame`. `deploy.yml` ships the api before the web, so one deploy of
  both would break even a page loaded between the two. Section 7
  therefore deploys the schema first and fills the key in a later deploy.
- **A page loaded before that first deploy still fails, at every wrong
  recall until it is reloaded.** It says that it could not reach the
  server, though the answer was rated. Sent again within 10 minutes, the
  answer is refused as not due and the page reads the reviews again. Sent
  later, the word is due again and the answer is graded as a new review:
  the same wrong word is a second Again and a second row of the log. This
  is accepted for a page that old, since the owner reviews on the phone.
- **The Java copy owes nothing to any slice.** Its tests replay the
  record as last printed, so they stay green, and Java may lag (ADR 069,
  amendment of 2026-12-20). The first two slices owe it one thing, that
  `backend:print` still compiles. When Java catches up, the record is
  printed again, its recall verdicts gain the key, and `RatedAnswer`,
  `CorrectVerdictResponse` and `WrongVerdictResponse` learn it.

### 4. Worked examples

All instants UTC, every review at its due instant, `defaultMemoryTerms`,
for a learner whose stage reaches every later frame. The figures are
`reviewMemoryCard`'s and `dueInstantOf`'s, the formats
`reviewFormatOf`'s and the frames `recallFrameOf`'s, run over
`words.json` at `5dfa38360`. Each card enters on 2026-12-27 at 09:00 and
is recognized twice that day.

- ***job*, right.** Its recall of 2026-12-29 09:10 shows *You did a good
  \_\_\_\_.* The learner types `job`. The verdict shows *You did a good
  job.*, and *Listen* says it. Good: S 10.9710, due 2027-01-09 09:10 as a
  sentence recall, on *She's looking for a job.* Until a review misses
  it, a word gets this one recall and no other.
- ***deadline*, a slip.** Its recall shows *When is the \_\_\_\_ to send
  the report?* `dedline` is a near-miss: the gap stays, with no *Listen*.
  `deadline` is then right, and the verdict shows and says the sentence.
  Hard: S 7.5174, due 2027-01-06 09:10 as a sentence recall, on this same
  sentence. That is the usual case, and *job* is the other one (section
  5).
- ***deadline*, missed.** `date` is wrong. The verdict gives the right
  answer, as today, and now the sentence too. Again: S 0.6077, due 09:20
  the same day, and that recall shows the same frame. The sentence gave
  nothing away that *The right answer: deadline* had not.
- **After that miss, four more recalls.** 09:20, 2026-12-30, 2027-01-01
  and 2027-01-07, all Good, before the card can reach 7 days. A missed
  word is the one whose sentence is offered most.

### 5. What it costs, and why it is taken

- **For it: the learner wants to speak**, and at a recall they have just
  found the word, or just missed it. Today the sentence they were
  completing stays broken on the page and is never heard. A right word
  waits 11 days for its sentence recall, the next time the phone can say
  one of its sentences in a review.
- **Against it: time.** The frame takes the place of one already read. A
  tap on *Listen* adds about 5 seconds, by ADR 067's estimate. A lesson
  of 5 words brings 5 recalls two days later, so under half a minute if
  all are heard and nothing if none is.
- **Against it: the next review often asks for the same sentence.** With
  every later frame open and each review on time, `recallFrameOf` gives
  406 of the 500 words the same frame at the first recall and at the
  review after it. For 320 it cannot differ, since they have one later
  frame or none. ADR 065 says that a learner *does not know a frame by
  heart, and is not meant to*, and a Good there sets `retainedAt`. It
  does not turn the decision:
  - **The verdict adds no word.** At a right recall the page already
    holds the gapped frame and the word typed into it, and at a wrong one
    the gapped frame and the right answer. What is new is the sentence in
    one piece, and its sound.
  - **The next review gives the rest of the sentence itself.** Its *Read*
    step shows the gapped frame before the learner types, so a frame
    known by heart saves them only the word, which they had at the last
    verdict in any case.
  - **The days are the schedule's.** The sentence recall comes 11 days
    after a right recall and 8 after one with help. After a miss the word
    is back in 10 minutes, as a recall, and a Good so soon retains
    nothing: `reviewMemoryCard` asks for 7 whole days.
  - **The same repeat exists today.** A comparison shows and says its
    whole frame, and the word's next sentence may be that one.
  - **What is conceded**: a sentence heard whole may make its word easier
    to find there than in another sentence, so `retainedAt` may claim a
    little more than it proves. Nothing here measures how much. More
    later frames would lower the 406; a silent verdict would not.
- **Against it: the learner may skip it.** Then a line of the page is
  better than the one it replaces, and nothing else was spent.
- **What is not claimed.** Hearing a sentence is not saying it, and this
  amendment cites no study of a sentence heard after a recall.

### 6. Options refused

- **Leave it silent.** The sentence is on the server and costs one key.
- **`correct` alone**, which needs no change to the wire. Refused: a
  missed word needs its sentence more than a known one.
- **The frame at a near-miss.** Refused: it would answer the try it asks
  for.
- **The phone fills the gap with the word.** Refused: it says English
  exactly as sent (section 3), and the result is wrong for 66 of the
  1,165 frames, such as *Come to my home.*, whose capital the lemma lacks.
- **The frame as spans, with its supports.** Refused: `correct` already
  sends a string, and a second shape for one sentence is not worth a
  gloss the learner could open a moment before.
- **A sound that starts by itself**, and **a line that asks the learner
  to repeat.** Not taken: the first stays under *Not decided*, and the
  second is imitation, which ADR 067 refused as its option D.

### 7. The slices

None is filed here. In this order:

1. **The wire of `POST /reviews/{wordId}/answer`.** `WrongVerdictSchema`
   gains the optional `frame`, `openapi.json` follows, and the api does
   not send it. It owes the Android row of
   `.claude/rules/verification.md`, since the generated client changes.
   **It is in production, the web included, before slice 2 merges.**
2. **The api, the same route.** `recallGradeOf` hands over the shown
   frame for a right and a wrong recall, and `gatherReviewVerdict` and
   `presentReviewVerdict` write it. The route's description follows. The
   test named above becomes its opposite; new ones hold the wrong recall,
   the near-miss with no frame and the answer no read showed.
   `matchedFrame` no longer names what it holds, so the slice renames it.
   No migration.
3. **Android, the recall's verdict**, as section 2 draws it. *A recall's
   verdict says nothing* (`SentenceListenViewModelTest.kt`) becomes its
   opposite, and a recall that waits or slips still says nothing. The
   pull request names the phone the voice was heard on.

The third slice also edits `CONTEXT.md`, *Phone's voice*, and
`docs/PRODUCT_REQUIREMENTS.md`, S24, which lose their marks, and
`docs/qa/android.md`: REV-01 verifies the whole sentence and *Listen* at
steps 6 and 8 and their absence at steps 4 and 7, and RND-02 walks a
recall's verdict. No row there is false before it.

### 8. What this overrides

| Where | The sentence | Read now |
|---|---|---|
| Decision | *A recall and a sentence recall stay silent until their whole frame is on the screen* | stands, and a recall's rated verdict puts it there |
| 3 | *After a recall's rated verdict, and after a same sentence's, the phone holds the word and the gapped frame* | it holds the whole frame after both |
| 8 | *After a recall's rated verdict the phone says nothing* | it says the frame, at a tap |
| Consequences | *A recall and a same sentence stay silent after their verdict* | neither does |
| ADR 060, *Known gap* | *the voice says the word alone there* | the voice says the frame |
| ADR 067, 7 | *A recall's and a recognition's leave the key out*; *A recall's verdict says nothing* stays | a recognition's alone; the test becomes its opposite |
| ADR 067, 8 | *A recall still says nothing* | before its rated verdict alone |
| ADR 065, Context | *A recall changes its frame after every review* | it may: a word with one later frame or none cannot, and the hash can draw one twice (ADR 044) |

Added 2026-12-27, to the row on ADR 065: a word with one later frame or
none cannot *once its later frames are open*. Until its one later frame
opens, a word shows its anchor frame, and then it changes once. The row
also covers *Considered options* of ADR 065, which repeats the claim: *a
recall changes the frame each time*.

**What would reopen it**: *Next* pushed out of reach on a small screen at
font scale 2.0, or the owner finding that the sentence slows a sitting.
Then *Listen* goes and the whole frame stays. And the review log, which
keeps the frame each review showed: if words asked in a repeated sentence
are kept, and then missed once the sentence changes, the objection of
section 5 was right.

Added 2026-12-27: the log cannot show that as written. With every later
frame open, 320 of the 500 words never change sentence, and the log
records neither whether a verdict carried its frame nor a tap on *Listen*. What it
can show is a comparison, on the words whose sentence changes: the reviews
from before slice 3 reached the phone beside those from after it. If a
changed sentence is missed more often after slice 3 than before it, the
objection of section 5 was right. If not, the log gives no reason to
reopen this.

Corrected 2026-12-27 (#3367), in the paragraph above: the log records not
*whether a verdict carried its frame*, where it read *the frame a verdict
carried*, since it keeps `shownFrame`.

## References

- #2626, #2625, #2640, #2645; ADR 036, rules 2, 3, 5 and 7; ADR 042;
  ADR 044; ADR 060 and its amendments of 2026-12-03 and 2026-12-08;
  ADR 061; ADR 063, *Not decided* and the amendment of 2026-12-11;
  ADR 065, sections 1, 3, 5, 7 and 8 and *Not decided*;
  `docs/PRODUCT_REQUIREMENTS.md`, rows N1, N5 and W6; `CONTEXT.md`;
  `docs/research/english-pivot/decisions.md`, 5.1 and 5.2.
- `packages/domain/src/learning/reviews/domain/` (`ReviewFormat.ts`,
  `reviewPromptOf.ts`, `recognitionChoicesOf.ts`, `answerGradeOf.ts`,
  `gradeTypedAnswer.ts`, `ratingOf.ts`, `ReviewLogEntry.ts`);
  `packages/domain/src/learning/reviews/application/requestHint.ts`;
  `packages/domain/src/learning/frames/domain/` (`shownFrameOf.ts`,
  `anchorFrameOf.ts`);
  `packages/domain/src/memory/domain/` (`MemoryTerms.ts`,
  `reviewMemoryCard.ts`, `dueInstantOf.ts`).
- `packages/contracts/src/learning/` (`DueReview.ts`,
  `ReviewVerdict.ts`); `apps/api/content/lessons/words.json`;
  `packages/catalog/en.json`; `packages/catalog/src/fixedCopyKeys.ts`.
- `apps/android/core/model/src/main/kotlin/com/emm/mygame/core/model/voice/PhoneVoice.kt`;
  `apps/android/app/src/main/kotlin/com/emm/mygame/voice/`
  (`TextToSpeechPhoneVoice.kt`, `VoiceBindings.kt`);
  `apps/android/core/ui/src/main/kotlin/com/emm/mygame/core/ui/voice/`
  (`SpokenFrame.kt`, `FrameVoice.kt`, `VoiceControls.kt`);
  `apps/android/core/testing/src/main/kotlin/com/emm/mygame/core/testing/FakePhoneVoice.kt`;
  `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/reviews/`
  (`RecognitionCard.kt`, `ReviewBlock.kt`, `ReviewUiState.kt`,
  `ReviewViewModel.kt`);
  `apps/android/feature/school/src/main/kotlin/com/emm/mygame/feature/school/words/`
  (`LessonRead.kt`, `LessonWordsViewModel.kt`);
  `apps/android/feature/school/src/main/kotlin/com/emm/mygame/feature/school/text/SchoolTextViewModel.kt`;
  `apps/android/feature/today/src/main/kotlin/com/emm/mygame/feature/today/TodayFrames.kt`;
  `apps/web/src/review/`; `.claude/rules/ui-components.md`;
  `.claude/rules/verification.md`.
- Android Developers, read 2026-12-11:
  - `TextToSpeech.Engine` (`DEFAULT_STREAM`):
    https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine
  - `AudioManager` (`getStreamVolume`):
    https://developer.android.com/reference/android/media/AudioManager
