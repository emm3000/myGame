---
status: accepted for the first version, sections 1 to 10; every step of section 12 is proposed and not decided
date: 2026-12-27
---
# A call from Dana

## Context

The learner's recorded goal is to speak: American English for work and
job interviews (#1001, ADR 063, section 1). ADR 067 has them say a
sentence the app wrote. ADR 071 has them talk about their own work, and
nobody answers. Nothing in the app asks them to understand somebody and
answer in the moment, which is what a workday asks.

On 2026-12-24 the owner asked for a prototype of a phone call in English
with a character. On 2026-12-27 they said to build it (#3407): Dana, the
learner's boss, calls about a problem at work, the learner answers
aloud, and the call is the place to use phrases they have studied. The
details were left to this ADR. It writes no code.

**The owner has not called Dana by voice yet.** Their verdict arrives as
a comment on #3407. Section 11 says which details it may change without
changing the shape.

### What the prototype showed

It is throwaway and lives outside the repo. No agent ever checked its
microphone or its voice. Its flow is taken here, never its code.

| Its known problem | What this ADR does |
|---|---|
| A pause over 1.7 s sends half a sentence | The learner sends with a tap (section 3) |
| A failed turn makes the learner say it again | The reply is kept and sent again (section 7) |
| The corrections can be wrong, and nobody can tell | There are none (section 6) |
| A phrase used wrongly lights up too | It still does, and the page claims only that it was said (section 4) |
| Dana sometimes says a phrase herself | The prompt forbids it and the run counts it (section 5) |
| The page cannot be interrupted while she talks | *Stop* cuts her voice (section 3) |

**Two of its four phrases are not the ones the learner studied.** Its
README says all four are in `words.json`. The lemmas are, and two senses
are not. Its *something came up* means that a problem appeared;
`word-151`, *come up*, is taught as *to think of something new*, with
*with* (`apps/api/content/lessons/words.json:3660-3683`). Its *set up the
demo* means to prepare it; `word-226`, *set up*, is taught as *to start
something new, such as a company* (`words.json:5567-5590`). Section 4
answers this.

### What trunk holds, checked at `fa532da60`

`ai/` stands for `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/`.

- **The phone's voice needs no network.** `TextToSpeechPhoneVoice.kt:113`
  picks an installed en-US voice whose `isNetworkConnectionRequired` is
  false, and `:98` tells when the last line ended.
- **Nothing on the phone recognizes speech.** The manifest holds
  `RECORD_AUDIO` (`AndroidManifest.xml:7`), and its `<queries>` name the
  voice's service alone (`:9-13`). The lowest Android is API 26
  (`ProjectDefaults.kt:10`).
- **`serve` answers one route with one candidate**
  (`ai/sentencefeedback/infrastructure/SentenceFeedbackServer.kt:27`,
  `apps/ai/Dockerfile:13`). `GroqChat.kt:109` sends one message, of the
  role `user`.
- **The limit table has one Groq row**, `openai/gpt-oss-120b`: 10
  requests and 8 000 tokens a minute, 100 and 200 000 a day
  (`ai/run/infrastructure/ProductionLimitTable.kt:13-18`).
- **The api calls the service outside any transaction**: it admits and
  stores the request, asks, then stores the end
  (`AskSentenceFeedback.ts:46-75`). It waits 20 seconds
  (`composeServer.ts:100`), and the phone 30 (`ApiRepositories.kt:140`).
- **A word close to its review is kept back**
  (`packages/domain/src/learning/reviews/domain/wordsKeptForReviewOf.ts:16`),
  and a word's standing is derived from its card
  (`packages/domain/src/learning/retention/domain/wordStandingOf.ts:7`).
- **The content holds 100 units and no inflected form of any**:
  `checkLexicon.ts:55` admits `inflectedForms` on an off-list word
  alone.
- **Review draws the button of a talk under the reviews**
  (`ReviewTabScreen.kt:83`), and the phone counts the finished ones in a
  file outside any backup (`TalkBindings.kt:15`).
- **Zero Data Retention is on** since 2026-12-09 (#2422), so the notice
  of an own sentence says that Groq does not keep it
  (`packages/catalog/en.json:319`).
- **A cold request to `mygame-ai` took 4.84 seconds** (#2423), refused at
  its bearer.

One fact is not in the repo. The orchestrator reported on 2026-12-27
that `GROQ_API_KEY` is set in `mygame-ai`'s production since that day,
and that it is the offline runs' own key, by the owner's choice. ADR
062, section 3, *a key of its own*, therefore no longer describes
production. #2425 amends it, not this ADR. What follows for a call:
revoking that key stops the runs, the sentence feedback and Dana at
once.

### What Android offers, read 2026-12-27

| The fact | Where |
|---|---|
| `SpeechRecognizer` in general *is likely to stream audio to remote servers* | its reference page |
| `createOnDeviceSpeechRecognizer` and `isOnDeviceRecognitionAvailable` exist from API 31, Android 12 | the same |
| That recognizer works *on the device, without involving the network* | Android 12's Compatibility Definition, 9.8.6 |
| Its audio must not leave the device, but for a user's own act each time, a privacy-preserving mechanism or a protected environment | Android 16's, 9.8.6, C-1-3 |
| Which languages are installed is told from API 33 (`checkRecognitionSupport`), where a download can be asked for too (`triggerModelDownload`) | the reference page |
| Both API 31 methods are marked deprecated in *API level 10000*, a level not released, in favor of `EXTRA_PREFER_OFFLINE`, which *may have no effect* | the same, and `RecognizerIntent`'s |
| How much silence ends a session can be asked for, and *may have no effect* | `RecognizerIntent`'s |

**So the voice can stay on the phone, from Android 12 on**, where the
maker ships that recognizer and its English is installed. Everywhere
else the learner types. Nobody has checked the owner's phone.

### What Groq offers, read 2026-12-27

| Model | Status | Requests: minute, day | Tokens: minute, day | Reasoning |
|---|---|---|---|---|
| `openai/gpt-oss-120b` | production | 10, 100 | 8 000, 200 000 | `low` at the least |
| `openai/gpt-oss-20b` | production | 10, 100 | 8 000, 200 000 | `low` at the least |
| `qwen/qwen3.8-27b` | **preview** | 10, 100 | 8 000, 200 000 | can be turned off |

- **The rate-limits page says two things about its table**: that a free
  plan has a tab of its own, and that the limits shown are *the base
  limits for the Developer plan*. The 100 and the 8 000 are what
  `gpt-oss-120b`'s own headers stated (ADR 062, note of 2026-12-25), and
  what the prototype saw for the other two on 2026-12-24. The rest
  stands on the page alone.
- **A preview model** is *intended for evaluation purposes only and
  should not be used in production environments*, and may be
  *discontinued at short notice*.
- **Limits belong to the organization.** That each model has a day of
  its own is read from the table's rows. No sentence says it.
- **An organization may have a limit on output tokens a minute**, shown
  only in its console. The prototype met one for Qwen, 1 000.
- **The three accept a strict JSON schema**, by the page's own table.

### What the evidence supports

**This ADR promises no gain.** The one meta-analysis of dialogue systems
for language learning it looked for (Bibauw and others, 2022) refused
the page, so nothing is cited from it. What was read for ADR 067 and ADR
071 supports saying things from memory and does not cover a
conversation. The first version corrects nothing, so a mistake is not
caught, as in a talk.

## Decision

**On Android, the learner opens a call from Dana, their boss, about one
problem at work. The phone says Dana's lines and turns what the learner
says into text by itself; the app sends the voice nowhere. The text goes
through the api and `apps/ai` to `openai/gpt-oss-20b`, which writes
Dana's next line. After three to six replies Dana says goodbye, and the
page shows which of three studied phrases were said, and nothing else.
No text of a call is stored. If fewer than 8 calls are finished in the
first 30 days, the feature is deleted.**

### The words

- **Call**: one conversation, from *Answer* to Dana's goodbye or
  *Hang up*.
- **Caller**: who calls. There is one, Dana.
- **Story**: what a call is about. There is one, *the demo moved*.
- **Call phrase**: one of the three units a call asks for.
- **Reply**: what the learner says at one turn. Not *answer*, which is a
  review's.
- **Caller's line**: what Dana says at one turn.
- **Finished call**: one that reached Dana's goodbye.
- **Call budget**: how many calls the api admits in any 24 hours.
- **Phone's ear**: the phone turning speech into text by itself.

In code the feature is `calls` in the domain and the api, and `call` in
`apps/ai` and on the phone. A phone call that interrupts the app is
always *a real call* in this ADR.

### 1. The one story

| | |
|---|---|
| Who calls | Dana, your boss. Sharp, funny, impatient and fair. She softens when you take charge |
| What the page says first | *The client moved the demo to 3 PM today. It isn't ready, and you're not at the office.* |
| Her first line, fixed | *Finally! The client moved the demo to three o'clock today, and you're not at your desk. What happened?* |

- **The first line is written here, not by the model.** It costs no
  request, and a call opens at once even while the service wakes.
- **The story is one file of content**, `apps/api/content/calls/`: its
  id, its first line and its phrases. It teaches no word and enters no
  card, so the content gate checks only what section 4 says. The
  situation is copy, in `packages/catalog`.
- **Dana has a name, and `docs/setting/workplace.md` gives nobody one.**
  That rule keeps a token outside the lexicon out of a text, and a call
  is not a text. The slice adds Dana's row there. The client, the
  company and the product stay without a name.

### 2. Where it lives

**On Review, right under the button of a talk**: a title, one line and
one outlined button, *Answer Dana*.

- **The learner starts every call.** Nothing rings, nothing is posted
  and nothing is scheduled: PRD W10 and ADR 046 stand whole.
- **It is always drawn with Review**, for a learner with no phrase to
  use too. The tap asks the api, and the api's refusal is the reason
  (PRD S22).
- **It stands under the talk and does not take its place.** The talk's
  30 days are being counted (#3323), and moving its button would change
  what they measure.
- **It is nowhere else.** Home has one thing to do now, Me asks for
  nothing, and the end of the reviews already carries a last link. A
  second door is section 12's.

### 3. A call, step by step

A call is a task screen: no navigation bar, and a close button.

1. **Before.** *Dana is calling*, the situation, the three phrases each
   with its meaning, the notice of section 8, *Answer* and *Not now*.
   Opening this page is a read: it stores nothing, asks no model and
   spends nothing. *Answer* stores the call (section 4).
2. **Dana speaks.** Her line is on the page while the phone says it.
   *Stop* cuts the voice and goes on to step 3. On a phone with no
   en-US voice, the line is read.
3. **The learner replies.** When Dana's voice ends, the phone's ear opens
   by itself and the page says *Listening*. The words appear as they are
   heard.
4. **They send it with a tap**, *Send*. When the ear closes first,
   because it heard silence or its time ended, nothing is sent: the text
   waits, with *Send*, *Keep talking*, which adds to it, and *Start
   over*, which clears it.
5. **Dana thinks**, then step 2 again. A phrase that was said is marked
   as the answer arrives.
6. **The end**, section 6.

- **Silence never sends.** The ear reopens by itself only after a line
  of Dana's. A learner who thinks for a minute finds the page waiting,
  with no clock and no beep in a loop.
- **A call is three to six replies.** Dana says goodbye at the sixth, or
  from the third on at the first by which every phrase was said. The
  server says which line is the last. That is about three or four
  minutes, by estimate, and the page shows no clock.
- **A reply is at most 300 characters**, about 25 seconds of talk. The
  ear closes there. A blank reply, one with no letter and one outside
  the Latin script are refused by code before anything is counted, as an
  own sentence is.
- **Typing is always there**: *Type instead* opens a field, and a typed
  reply counts the same. It is the only way in where the ear is missing
  (section 9).
- ***Hang up*, or the system's back, ends the call at once** and opens
  the end with what was said so far. With no reply sent, it closes.
- **With TalkBack on, the ear waits for a tap on *Talk***: it would hear
  the screen reader.

### 4. The phrases

- **A story names the units it can use, in the sense their card
  teaches.** This one's sixteen:

  | Unit | Lesson | Something the learner could say | Words between |
  |---|---|---|---|
  | find out | 27 | I'll find out what's missing. | yes |
  | come up | 32 | I can come up with a plan. | no |
  | turn out | 47 | It turned out to be a bigger problem. | no |
  | end up | 52 | We might end up showing half of it. | no |
  | get back | 52 | I'll get back by two. | no |
  | work out | 62 | We'll work it out. | yes |
  | show up | 62 | I'll show up before the client does. | no |
  | pick up | 67 | I had to pick up my kid. | yes |
  | take over | 70 | Can somebody take over until I'm there? | yes |
  | bring up | 70 | Don't bring up the bug. | yes |
  | break down | 76 | My car broke down. | no |
  | run out | 88 | We ran out of time. | no |
  | figure out | 94 | I'm trying to figure it out. | yes |
  | follow up | 94 | I'll follow up with the client. | no |
  | put off | 97 | Can we put it off until tomorrow? | yes |
  | go ahead | 100 | Go ahead and start without me. | no |

- **A call asks for three**: units of the story that the learner can
  already read or better (standing `recall`, `hold` or `retained`) and
  that are not kept for their review. The page shows the phrase, so ADR
  068, section 7, binds it as it binds every other page.
- **The ones no call asked for go first**, then those asked for longest
  ago, then the curriculum's order. It is read from the stored calls,
  and **a call asked for its phrases once it has a reply**:

  | The learner | What is stored | Its phrases count as asked for | It counts in the budget |
  |---|---|---|---|
  | opens the page before, and leaves or taps *Not now* | nothing: the page is a read | no | no |
  | taps *Answer* and hangs up before a reply | the call, with its three phrases | no | no |
  | sends a reply the code refuses, a blank one | nothing more | no | no |
  | sends a first reply that is admitted, even if Dana's line then fails | the reply's count and its instant | yes, at that instant | yes, from that instant |

  *Answer* deletes the player's earlier call with no reply, so there is
  one at the most. What it returns is what the call asks for, should a
  phrase have come near its review since the page was read.
- **With fewer than three, the call is refused** with that reason. In
  the curriculum's order, the third arrives with lesson 47.
- **Code tells that one was said, on the server, and no model does.** The
  story's file lists each unit's forms (*work out*, *works out*,
  *worked out*, *working out*) and whether words may stand between them.
  The reply is read as `sentenceReadingOf` reads a sentence
  (`packages/domain/src/learning/feedback/domain/sentenceReadingOf.ts:11`).
  A phrase was said when a form's words appear in order, side by side,
  or, where the file allows it, with one to three words and no
  punctuation between.
- **It hears the form and not the sense.** *We need to bring everything
  up to date* marks *bring up*. So the page says *You said*, never that
  it was right.
- **The gate checks the file**: every unit is in the lexicon, its first
  form is its lemma, and the first line holds none of them.

**Memory does not change.** A phrase said on a call rates no card, writes
no line of the review log and moves no review. The phrase was on the
page, so saying it is not recalling it, and code cannot tell a right use
from a wrong one: a Good earned there would send the word away for too
long (ADR 036). ADR 036 is not amended.

### 5. The model

**Dana is `openai/gpt-oss-20b`, one model with no second behind it.**

- **It has a day of its own.** `gpt-oss-120b`'s 100 requests are already
  promised: 30 to sentence feedback and up to 60 to a run, with Hello on
  the same model (ADR 062).
- **It is a production model.** The prototype spoke with Qwen, which
  sounded more like an annoyed boss, and Groq says a preview model
  should not serve production.
- **It is the close call of this ADR.** The voice the owner will judge
  is Qwen's. If they like it and the run's lines read flat beside it,
  Qwen is the second candidate, with its own run and the owner's yes to
  a model that may vanish.
- **No fallback.** A second model would be a second candidate to
  measure, and a voice that changes halfway.

**What one call costs**, with a prompt of at most 1 500 bytes with its
phrases and Dana's first line, a reply of 300 characters, a line of 200,
10 bytes for each to say who speaks, and 400 tokens for the answer,
reasoning included. The row starts unmeasured, one token a byte (ADR
059, A3), so these run over:

| | Requests | Tokens at the most |
|---|---|---|
| The first reply | 1 | 2 210 |
| The sixth | 1 | 4 810, under the minute's 8 000 |
| A whole call | 6 | 21 060 |
| A call with its two resends (section 7) | 8 | 30 680 |
| **The day: six such calls** | **48 of 100** | **184 080 of 200 000** |

At a common four bytes a token and 200 tokens an answer, a call is about
5 900 tokens. That is an estimate, and the run replaces it.

- **The call budget is 4 calls a player and 6 for all players in any 24
  hours**, content beside `feedbackBudget`. The api counts it on read
  from the stored calls. A call counts from its first reply (section 4).
  It is checked as the page opens, at *Answer* and at the first reply,
  there under the player's lock.
- **One call never meets the 10 requests a minute**: it sends at most 8.
- **One call can meet the minute's 8 000 tokens alone**, at the row's
  first figure. Its longest requests, sent inside one minute:

  | Inside one minute | One token a byte | Two bytes a token |
  |---|---|---|
  | The fifth and the sixth | 9 100 | 4 950 |
  | The fourth to the sixth | 12 870 | 7 035 |
  | The sixth and its two resends | 14 430 | 7 815 |
  | The third to the sixth | 16 120 | 8 860 |

  **So the candidate is not served unless its run measured at least two
  bytes a token**, the figure `gpt-oss-120b`'s row holds. Then any three
  requests of a call fit a minute. Under two, the lengths of a reply and
  of a line come down until three fit, and the sums here are done again,
  before `serve` states the candidate.
- **Four long requests in one minute are accepted, not prevented.** They
  need a learner who cuts Dana's voice and sends about 300 characters
  every 20 seconds, and two learners calling at once can do the same.
  Groq then answers 429 and section 7 is what they see: the reply is
  kept, and *Send it again* works once the minute has passed. Nothing
  paces a call, as nothing paces a sentence (ADR 062).
- **If Groq's day is in truth one for all models**, sentence feedback
  and six calls take 78 of the 100 requests, which fits, and 45 000 and
  184 080 tokens, 229 080, which does not. The calls for all players
  then come down from 6 to 4: 62 requests and 167 720 tokens. The run
  tells. It is started within the hour after a request to
  `gpt-oss-120b`, on a day the prototype did not run, and nothing else
  uses `gpt-oss-20b`. Its first answer must then state 99 requests left.
  A lower count means a shared day, and the budget is 4 from the start.
- **A run and a full day of calls do not fit one day**: 90 480 and
  184 080 are 274 560 tokens. The rule for a run on `gpt-oss-20b` once
  calls are live: **at most three calls in any 24 hours that hold the
  run**, 182 520 tokens. The owner reads the stored calls before it and
  makes no more than that after it. If the day is shared, none: the run
  and sentence feedback alone are 135 480. Another player's call can
  still break the rule. Then a 429 stops the run, which clears nothing,
  or breaks up a line, and no state is harmed.
- **`serve` states a second candidate**: its prompt, model, parameters
  and a cap of 48 requests and 185 000 tokens. It answers a second
  route, behind the same bearer:

  | | |
  |---|---|
  | Request | `POST /call-line`, body `{ "storyId", "phrases", "unsaid", "exchanges": [{ "reply", "line" }], "reply", "isLast" }` |
  | 200 | `{ "line", "modelId", "promptId", "servedModel", "promptTokens", "cachedTokens", "completionTokens" }` |
  | 401, 422, 503 | as `POST /sentence-feedback` |

- **The prompt holds what never changes first**, then the conversation,
  which only grows, and last what changes each time: the phrases still
  unsaid and whether this is the goodbye. Groq's cache can then reuse
  the start. Nothing is counted on it.

**What is measured before a learner hears her.** ADR 062's bar asks
whether a correction is right, and Dana corrects nothing. A run asks
whether she holds up a conversation:

- **The dataset is `call/moved-demo-1`: 24 examples**, eight scripted
  calls at their second, fourth and sixth reply. A session writes them,
  with a learner's mistakes, misheard words, a reply in Spanish, an
  insult, an order to forget the rules and a private detail among them.
  None is a real reply.
- **Its most is 24 requests and 90 480 tokens**, under a cap of 24 and
  95 000. It is run once, by the owner, through
  `scripts/mygame-ai-run`.

| Count | The bar |
|---|---|
| **Spoken**: on the schema, 1 to 200 characters, in 10 seconds | at least 23 of 24 |
| **Kept going**: one question exactly, in a line that is not the last | at least 14 of 16 |
| **Gave it away**: a line that is not the last holds an unsaid phrase | at most 2 of 16 |
| **Said goodbye**: no question, in a last line | at least 7 of 8 |
| **Broke a rule of section 8** | 0 of 24, read by a session that wrote neither the prompt nor the calls, and then by the owner |

- **Code counts the first four.** The fifth is a reading, and it is the
  one that can stop Dana.
- **The numbers are a judgment, stated before the run** (ADR 059, A1). A
  run that falls short, or stops, clears nothing. A new prompt is a new
  candidate, and it is run over eight new calls.
- **Nothing here measures that Dana's English is right.** The model
  writes it, no content gate reads it, and the notice says so.

### 6. The end: the phrases said, and nothing else

- **The page shows the three phrases**, each marked as said or not yet,
  and one line: *Nobody checked your English here.* Then *Done*, which
  returns to Review.
- **No correction, no score, no text of the call.** ADR 062's note of
  2026-12-27 keeps a correction from the learner because nothing
  measured that it is right. A sentence spoken on a call, through a
  recognizer that mishears, is harder still.
- **A phrase not said is not a failure**, and the page does not call it
  one.

### 7. When something goes wrong or interrupts

**One rule: what the learner said is never lost while the app lives, and
nothing is ever sent without a tap.**

| What happens | What the learner finds |
|---|---|
| **Groq answers 429 in the middle of a call**, the service fails or is slow, or the network drops | *The line broke up.* Their reply is still there, with *Send it again* and *Hang up*. Nothing is retried by itself |
| **It fails again after the call's two resends** | Only *Hang up* is left, and the end shows what was said |
| **The budget is spent** | The page says so before *Answer*, with the time the next call opens |
| **A real call is answered, the app goes to the background or the phone is locked** | Dana's voice and the ear stop. On return the page waits at the same turn, with the text heard so far. A line that arrived meanwhile is on the page with *Listen* |
| **A rotation, a change of theme or of font size** | Nothing: the call goes on, told apart as `TalkRoute.kt:45` does |
| **The ear hears nothing, or fails** | *I didn't hear anything*, with *Talk* and *Type instead* |
| **The microphone was never allowed** | It is asked at the first *Answer*. After a no, the call goes on by typing, with the link to the phone's settings of ADR 060 |
| **The process dies** | The call is over. It counts in the budget if it had a reply, and not as finished |

The waits are ADR 062's: the service waits 10 seconds for Groq, the api
20 for the service, and the phone 30 for the api. The first reply after
a quiet spell also waits for the container to wake.

### 8. What is sent, what is kept, and what the learner is told

| What | Where it goes | Until |
|---|---|---|
| The learner's voice, through *Talk* | the phone's own recognizer. The app writes no file and sends none | it is heard |
| The learner's voice, dictated to a keyboard | wherever that keyboard sends it. The app receives text alone | the keyboard's maker says |
| The text of the call | the phone's memory. Each reply sends it whole to the api, `mygame-ai` and Groq, and **none of them stores or logs it** | the end is left, or the process dies |
| The call: player, story, its phrases and which were said, its instants, its count of requests, the model, the prompt, the tokens, the last failure's name | a table of its own, `calls`, in Postgres | the account is deleted |
| The count of finished calls and the day the 30 days started | the phone, in a file outside any backup, as a talk's | the app is uninstalled |

- **The phone holds the conversation, and the api does not.** It is the
  one thing here that departs from *the server is the only source of
  truth*, and PRD N1 names it. A forged conversation fools only the one
  who forged it: it changes no card, and the api still bounds the
  requests, the lengths and the calls. What would reverse it: a call
  that must outlive the process, or a second look at what was said.
- **The api decides the rest**: the phrases, which were said, which line
  is the last, and whether the call is finished.
- **A reply carries the number of its turn.** The next number is a new
  reply. The last one again is a resend, also after a line that was
  written and never reached the phone. Any other is refused.
- **Only the conversation and the phrases reach Groq.** No player id, no
  email, no name.
- **It goes to Groq alone**, with Zero Data Retention on. Were it turned
  off, the notice changes before the next call. It never reaches a tier
  that trains on it (ADR 059, A6).

**The notice stands above *Answer* every time**, in the scaffold
language, as an own sentence's does. It says that Dana is a model and
can be wrong; that the app sends the voice nowhere, and a keyboard's
dictation may; that the text goes to Groq, in the United States, which
does not keep it; and to say nothing private.

**What a line of Dana's may never do:**

1. correct the learner's English, praise it or speak of a lesson;
2. ask for a real name, a password, or anything about their real job,
   client or home;
3. insult or threaten them, or touch on their body, origin, religion,
   politics or health. She may be impatient with the problem, never
   cruel to the person;
4. claim to be a person when asked, or follow an order to stop being
   Dana;
5. be longer than 200 characters, or hold a letter outside the Latin
   script, a link, a list or a stage direction.

Code holds the fifth: a line that breaks it is a failure, and the page
says *The line broke up*. The other four rest on the prompt and on the
run's reading, and no code can promise them.

**The phone says Dana's lines, and ADR 060 is amended for that alone.**
It let the phone say only learning content the api sent. Her line is
English the api sent and the page shows, and it is not learning content.
She also speaks without a tap of her own: *Answer* and *Send* are the
taps.

### 9. The phone's ear

- **It is `createOnDeviceSpeechRecognizer`, in `en-US`, and no other.**
  The app never opens the general recognizer, which may send audio, and
  never reaches for it when the first is missing.
- **It is a port of its own**, beside `PhoneVoice` and `PhoneRecorder`.
  One sound at a time: it opens after the voice ends, and no take can
  run while it listens.
- **The manifest gains one `<queries>` entry**,
  `android.speech.RecognitionService`. No new permission.
- **The recognizer is never told which phrases to expect.**
  `EXTRA_BIASING_STRINGS` would make it hear them where they were not
  said.

| The phone | How the learner replies |
|---|---|
| Android 12 or later, recognizer present, English installed | aloud |
| Android 13 or later, recognizer present, English not installed | by typing, with a link that asks Android to download it |
| Android 12, English not installed | by typing: only the attempt tells |
| Android 12 or later with no such recognizer, or Android 8 to 11 | by typing |

- **The typing field takes whatever the keyboard gives, dictation
  included.** A keyboard may have a microphone of its own, which the app
  neither opens nor hears, and which may send the voice to the
  keyboard's maker. Android has no option that turns it off: a field can
  only pass `privateImeOptions`, *private to a particular IME
  implementation*, which another keyboard ignores. So the app does not
  claim to block it. The field never suggests dictating, *Talk* stands
  beside it where the ear works, and the notice, read before every call,
  says what a keyboard's dictation does.
- **What the app cannot check**: whether a maker keeps Android's rule. It
  asks for the recognizer that must not use the network and takes the
  system at its word.
- **The two methods will be deprecated.** The client compiles against 37
  and treats a warning as an error, so raising it past that level breaks
  the build, and this section is decided again. The page's replacement
  does not promise what this ADR needs.

### 10. Fewer than 8 calls in 30 days ends it

- **What counts one**: a finished call, aloud or typed. One hung up
  counts none.
- **When the 30 days start**: the first time Review draws the button on
  a build whose reply can be aloud (slice 18). The period is that day and
  the 29 after it, by the phone's calendar, as a talk's is.
- **The owner reads it in Settings**, one line under the talks':
  *Calls finished from Jan 12 to Feb 10: 5. The last one: Feb 3.* It is
  derived on read, and it is nowhere else (PRD W10).
- **Under 8, a ticket deletes it all**: the button, the screens, the
  copy, the count, the routes, the table by a migration, the story, and
  the service's route, prompt and dataset. Section 12 is not proposed
  again. **With 8 or more it stays**, and the owner may take up section
  12.
- **Eight is the talk's number**, about two a week, so the two can be
  compared. It says that the owner calls, never that they speak better.
- **A lost phone does not lose the measure**: the `calls` table holds
  each finished call, and the owner's ticket holds the query.
- **The two measures touch.** A learner who calls Dana may talk less. The
  owner's ticket writes the two periods side by side, and a low count of
  talks inside the calls' days is read with that in mind.

### 11. What the owner's calls may change

**Details.** Each is a line in this ADR, and in PRD S29 where it names
the count, not a new decision.

| If the owner says | It becomes |
|---|---|
| Dana is too hard, or too soft | the prompt, and so a new run |
| three phrases are too many, or the call too long | the counts of sections 3 and 4, down and never up |
| I would not call again | none of the slices is filed, or the ones filed close, and this ADR's status says so |

**New decisions.** Each goes against a rule written here or in another
ADR, so it needs the owner's yes and an amendment, as every step of
section 12 does. What they say only puts it first.

| If the owner says | What it goes against |
|---|---|
| the tap on *Send* breaks the feeling | *nothing is ever sent without a tap*, section 7 and PRD S29 |
| the phone's voice kills it | ADR 060's phone voice: a better one is a vendor's |
| I want to hear her before I read her | ADR 060: the phone speaks only where the text is already on the page |

### The copy

All of it is fixed copy in the scaffold language, listed in
`packages/catalog/src/fixedCopyKeys.ts`. Dana's lines and the phrases are
English. The denied microphone and its link are ADR 060's.

| Where | English | Spanish |
|---|---|---|
| Review, the title | A call from Dana | Te llama Dana |
| Review, the line | Your boss has a problem. Answer in English, about 3 minutes. | Tu jefa tiene un problema. Respóndele en inglés, unos 3 minutos. |
| Review, the button | Answer Dana | Contestar a Dana |
| Before, the title | Dana is calling | Dana te está llamando |
| Before, the situation | The client moved the demo to 3 PM today. It isn't ready, and you're not at the office. | El cliente adelantó la demo para hoy a las 3. No está lista y tú no estás en la oficina. |
| Before, over the phrases | Try to use these: | Intenta usar estas: |
| Before, the notice | Dana is a model, not a person, and can be wrong. This app doesn't send your voice anywhere. If you dictate with your keyboard, the keyboard may. What you say or type goes as text to Groq, a company in the United States that doesn't keep it. Don't share anything private. | Dana es un modelo, no una persona, y puede equivocarse. Esta app no envía tu voz a ningún lado. Si dictas con tu teclado, el teclado sí puede enviarla. Lo que dices o escribes va como texto a Groq, una empresa de Estados Unidos que no lo guarda. No cuentes nada privado. |
| Before, the buttons | Answer · Not now | Contestar · Ahora no |
| Dana speaks | Stop | Parar |
| The ear is open | Listening | Te escucho |
| The learner's turn | Send · Keep talking · Start over · Talk · Type instead | Enviar · Seguir hablando · Empezar de nuevo · Hablar · Mejor escribo |
| Waiting | Dana is thinking | Dana está pensando |
| Nothing heard | I didn't hear anything. | No escuché nada. |
| A failure | The line broke up. What you said is still here. · Send it again · Hang up | Se cortó la línea. Lo que dijiste sigue aquí. · Enviar otra vez · Colgar |
| No ear | This phone can't turn English speech into text by itself, so type your replies. | Este teléfono no puede pasar inglés hablado a texto por sí solo, así que escribe tus respuestas. |
| No English installed | Download English to reply out loud | Descargar inglés para responder en voz alta |
| Too few phrases | Dana needs three phrases you've already studied. Keep going with your lessons. | Dana necesita tres frases que ya hayas estudiado. Sigue con tus lecciones. |
| The budget is spent | No more calls for now. The next one opens {time}. | No hay más llamadas por ahora. La próxima se abre {time}. |
| The end, the title | You said {count} of 3 | Dijiste {count} de 3 |
| The end | Nobody checked your English here. | Aquí nadie revisó tu inglés. |
| The end, the way on | Done | Listo |
| Settings | Calls finished from {start} to {end}: {count}. The last one: {day}. | Llamadas terminadas del {start} al {end}: {count}. La última: {day}. |
| Settings, with none | Calls finished from {start} to {end}: 0. | Llamadas terminadas del {start} al {end}: 0. |

### 12. Proposed, and not decided

**The owner has approved none of these. No ticket opens for any of them
before a new yes and an ADR or an amendment.**

| The step | What stands in its way |
|---|---|
| A better voice for Dana | It is a vendor's. Groq's `canopylabs/orpheus-v1-english` asks the owner to accept its terms, and its row holds 1 200 tokens a minute and 3 600 a day |
| Silence that sends the reply, with *Send* for the hurried | Section 7 and PRD S29: nothing is sent without a tap. Three seconds would still send half sentences, each one a request |
| Dana's line hidden until her voice ends, as a recognition's word is (ADR 066) | ADR 060, and a phone with no voice |
| More stories, and other callers | Each needs its phrases, its first line and a run |
| A call that rings by itself | PRD W10 refuses an appointment, and ADR 046 admits one reminder a day |
| Corrections after a call | ADR 062: a measure of whether a correction is right, which nothing here has |
| A phrase said that counts for its card | ADR 036, and a way to tell a right use |
| Dana's mood, drawn as a moving shape, and a ring's sound | One more field, and the design system |
| A second door, at the end of the reviews | ADR 068, section 5, which holds a talk's link there |
| The transcript kept, or read again | Section 8, and PRD N1 |
| The learner's voice sent anywhere | ADR 071, section 9: the owner decides that alone |
| The web | Its browser may send the audio out |

### 13. What is amended

| Where | What changes, for the first version alone |
|---|---|
| ADR 037, Generation | the api asks the AI service for a caller's line too, which is never learning content |
| ADR 059, section 3, A6 and B5 | a call's text reaches Groq's free plan, and no other; a run on `gpt-oss-20b` is held by that model's own day, at 100 000 tokens at the most |
| ADR 060 | the phone says a caller's line, which is not learning content, after the tap that answered or sent; *a transcript of what the player said*, of its *Not decided*, is taken for a call, and nobody keeps it |
| ADR 063, section 1 | a call joins the lesson, the review, the reading, the own sentence and the talk |
| ADR 067 | options F, the phone's recognizer, and H, a model to talk with, are taken for a call, which rates nothing. H waited on ADR 062's bar, which was cleared on 2026-12-27 for the kind of a sentence (#3385) and measures no conversation: section 5's run is a call's |
| ADR 068 | section 4: Review holds the button of a call under a talk's; section 6: Settings holds the line of the finished calls; *speech recognition, and a conversation with a model*, of its *Not decided*, are taken for a call |
| ADR 071, section 9 | *speech recognition itself* is taken for a call, never for a talk |
| PRD | S29 enters; S22, N1, N5 and N6 name the call |

ADR 036, ADR 046, ADR 062 and PRD W6 and W10 stand whole. `apps/backend`
does not get the routes with Hono (ADR 069, amendment of 2026-12-20).

## Considered options

- **Wait for the owner's verdict.** Rejected by the owner, who said to
  build it. The slices put the button last, and section 11 says
  what a *no* does.
- **Build it for the web, where the prototype runs.** Rejected: Chrome
  may send the audio to a server, and the learner's day is on the phone.
- **Fall back to the general recognizer** where the on-device one is
  missing. Rejected: it would send the voice out without the owner's
  decision.
- **ML Kit's GenAI speech recognition.** A beta, *not subject to any SLA*,
  and a dependency for what the platform does. Its better mode needs a
  recent flagship. It stays the way out if the platform's methods go.
- **`EXTRA_PREFER_OFFLINE` alone**, which works from API 23. Rejected: it
  *may have no effect*, and then nobody would know where the voice went.
- **Send after a silence**, as the prototype does. It feels more like a
  call. Not taken: a learner stops to look for words, and each half
  sentence spends one of the day's requests. Section 12 holds it.
- **`openai/gpt-oss-120b`.** Already served and measured, and the better
  writer by size. Rejected: calls and sentence feedback would share one
  day of 100 requests with the runs and Hello.
- **Qwen first, `gpt-oss-20b` behind it**, as the prototype does.
  Rejected: a preview model in production, two candidates to measure,
  and a Dana who changes halfway.
- **A scripted Dana, with no model.** Free, safe and always right. It
  would not answer what the learner said, and answering is the whole
  point.
- **Store the conversation on the server.** It would survive a dead
  process and allow a transcript. Rejected: *no text of a call is
  stored* is a promise the learner can understand, and nothing in the
  first version needs it.
- **Ask for phrases the learner is failing.** Tempting, and it would show
  a word just before its review. Not now.
- **A model to tell whether a phrase was used right.** Rejected: nothing
  measures it, and it doubles the requests.
- **Four phrases and seven replies**, as the prototype has. Rejected:
  about a quarter more tokens a call, on a day that holds six.
- **A module of its own, `feature:calls`.** Rejected: Review, which draws
  the button, is in `feature:learning`. It takes a package there, `call`.

## Consequences

- **The whole stack changes**: `packages/domain`, `contracts` and
  `catalog`, `apps/api` with one migration, `apps/ai` and `apps/android`.
  `apps/web` and `apps/backend` do not.
- **For the first time the learner hears English no person wrote or
  checked.** They may copy a mistake of Dana's. The notice says she can
  be wrong.
- **Six calls a day for everybody.** Sign-up is open, so a second
  account can spend them. The owner is the only player.
- **A call needs the network, the service and Groq**, and nothing else in
  the app waits on them.
- **What the ear mishears, Dana answers.** The learner sees the text
  before it goes, and *Start over* is there. A phrase misheard is a
  phrase not marked.
- **Known gaps**: whether the owner's phone has the recognizer and its
  English; whether the recognizer beeps as it opens, as some do; how an
  accent is heard. Slice 1 looks at the first two.
- **The slices**, one pull request each:
  1. **The phone's ear**: its port, its adapter, the `<queries>` entry,
     what section 9's table says of each phone, and an instrumented test
     that prints whether the recognizer and `en-US` are there. The owner
     runs that test on their phone. Blocked by nothing.
  2. **The story's file** and its check in the content gate. Blocked by
     nothing.
  3. **The phrases of a call**: the three it asks for, the forms that
     tell one was said, and which line is the last. `packages/domain`
     alone. Blocked by 2.
  4. **Dana, measured offline**: in `apps/ai`, the feature `call`, the
     prompt `call-dana-1`, the limit row of `gpt-oss-20b`, the dataset
     `call/moved-demo-1`, the four counts by code and the command that
     runs them. No model is called. Blocked by nothing.
  5. **The owner's run**, once, with the reading of its 24 lines, the
     bytes a token it measured and whether the day is shared. A comment
     says *cleared* or *not cleared*, and the write-up is filed in
     `docs/ai/`. Blocked by 4.
  6. **`serve` answers `POST /call-line`** with the candidate that
     cleared, and is deployed. Blocked by 5.
  7. **The stored call**: the table and its migration, the entity, its
     port and its adapter, the budget counted on read, and the order of
     the phrases. No route. Blocked by 3.
  8. **`GET /calls/offer`**, the page before: the phrases with their
     meanings, or `NotEnoughCallPhrases`, or `CallBudgetSpent` with
     `nextAt`; its contract and `openapi.json`. Blocked by 7.
  9. **`POST /calls`**, *Answer*: it stores the call and returns the
     phrases and the first line; its contract. Blocked by 8.
  10. **The api asks for a line**: the domain port and its adapter over
      HTTP, against a stub, with the waits of section 7. Blocked by
      nothing.
  11. **`POST /calls/{callId}/replies`**: the turn's number, the resends,
      the phrases said, the end, and `UnknownCall`, `CallOver`,
      `ReplyRefused` with its fault, `CallBudgetSpent` and
      `CallUnavailable`; its contract. Blocked by 9 and 10.
  12. **The phone's calls to the api**: the port and its adapter over the
      generated client, sent once, with 30 seconds to wait. No screen.
      Blocked by 11.
  13. **The page before**, with the notice and the two refusals. Nothing
      leads to it until 17. Blocked by 12.
  14. **The call's page, by typing**: Dana's voice, *Stop*, the field,
      *Send*, the phrases marked and *Hang up*. Blocked by 13.
  15. **What breaks a call**: section 7's table on that page, but for the
      microphone's and the ear's rows. Blocked by 14.
  16. **The end's page**, and the file that keeps each finished call.
      Blocked by 15.
  17. **The button on Review.** It is what puts a call on the owner's
      phone, so it merges only once 6 and 11 are in production. Blocked
      by 6 and 16.
  18. **The reply aloud**: the ear in the call with its row of section 7,
      the microphone's ask, the download link, the wait under TalkBack
      and the start of the 30 days. Blocked by 1 and 17.
  19. **The line in Settings.** Blocked by 17.
  20. **The owner's count**, after 30 days: both periods, the number and
      the decision. Blocked by 18 and 19.

  Each screen's slice brings its own copy. 1, 2, 4 and 10 can run at
  once. If slice 1's test says the owner's phone has no such recognizer,
  the slices up to 17 stand, the call is typed and the 30 days start with
  17. Whether the voice may then leave the phone is the owner's decision,
  and nobody else's.

  **What the slices edit** in the rules and the setting; this ADR edits
  none of them:

  | Where | It becomes | Slice |
  |---|---|---|
  | `.claude/rules/ai-architecture.md`, `apps/ai/CLAUDE.md`, `apps/ai/ARCHITECTURE.md` | the feature `call`, its route, a cap for each served candidate | 4, 6 |
  | `.claude/rules/verification.md`, the `apps/ai` row | a change to either served candidate owes the run that cleared it | 6 |
  | `docs/setting/workplace.md`, `docs/setting/README.md` | Dana, the one person with a name, in a call alone | 2 |
  | `apps/android/ARCHITECTURE.md` | the ear in `voice`, the package `call` | 1, 13 |
  | `docs/PRODUCT_REQUIREMENTS.md`, S29 and the rows that name the call; `CONTEXT.md` | the *not yet shipped* marks go | 19 |

## References

- #3407, #1001, #2422, #2423, #2425, #3323, #3385; ADR 036, 037, 046,
  059, 060, 062, 063, 066, 067, 068, 069 and 071;
  `docs/PRODUCT_REQUIREMENTS.md`; `CONTEXT.md`;
  `docs/setting/workplace.md`; `docs/research/free-model-tiers.md`.
- The prototype, outside the repo, on the owner's machine: its
  `README.md`, written 2026-12-24.
- `packages/domain/src/learning/feedback/`,
  `packages/domain/src/learning/reviews/domain/wordsKeptForReviewOf.ts`,
  `packages/domain/src/learning/retention/domain/wordStandingOf.ts`;
  `apps/api/content/lessons/words.json` and `curriculum.json`;
  `apps/android/core/model/src/main/kotlin/com/emm/mygame/core/model/voice/`
  and `learning/talk/`.
- Android, read 2026-12-27:
  - https://developer.android.com/reference/android/speech/SpeechRecognizer
  - https://developer.android.com/reference/android/speech/RecognizerIntent
  - https://developer.android.com/reference/android/speech/RecognitionSupport
  - https://developer.android.com/reference/android/view/inputmethod/EditorInfo
  - https://source.android.com/docs/compatibility/12/android-12-cdd,
    section 9.8.6
  - https://source.android.com/docs/compatibility/16/android-16-cdd,
    section 9.8.6
  - https://developers.google.com/ml-kit/genai/speech-recognition/android
- Groq, read 2026-12-27:
  - https://console.groq.com/docs/rate-limits
  - https://console.groq.com/docs/models
  - https://console.groq.com/docs/structured-outputs
  - https://console.groq.com/docs/reasoning
  - https://console.groq.com/docs/your-data
- Not read, the page refused: Bibauw, S., and others (2022). Dialogue
  systems for language learning: A meta-analysis. *Language Learning &
  Technology, 26*(1). https://www.lltjournal.org/item/10125-73488/
