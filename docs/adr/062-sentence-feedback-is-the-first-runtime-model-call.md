---
status: accepted, the feedback budget's home amended by ADR 063 to the curriculum, the own sentence's move to a lesson's second part decided by ADR 068
date: 2026-12-03
---
# Sentence feedback is the first runtime model call

## Context

The owner wants a model working for them inside the Android app as soon
as possible (2026-12-03, #2415). They are learning to speak American
English for job interviews and daily talk, they are the only player,
and they cannot yet judge English themselves. ADR 059 names this its
phase 3, *the first runtime model call*, holds that *a later ADR amends
PRD row N5 and ADR 037 before it ships*, and lists in its section 9
what that ADR owes. ADR 060 left *feedback on a sentence the player
writes, from a model at runtime* undecided. This is that ADR. It takes
the shortest path that is safe and names what it leaves for later. It
writes no code.

What trunk holds, checked at `ea64d3dd2`:

- **No Android screen takes a sentence.** Every field is
  `MyGameTextField`, whose `BasicTextField` sets `singleLine = true`. A
  recall types one answer of at most 100 characters
  (`REVIEW_ANSWER_MAX_LENGTH`).
- **A lesson's word reading shows one word at a time.**
  `LessonWordsScreen` is a task screen (ADR 057), and its
  `ReadingWordBlock` draws the word with its frame, `ListenButton` and
  `WordTakeControls`, the record and play controls of ADR 060.
  `ReadingWordBlock` is their only caller.
- **A signed-in call of the phone sets no call timeout**
  (`callTimeout = Duration.ZERO` in `ApiRepositories.kt`) and leaves
  OkHttp's connect, read and write timeouts at the library's defaults.
- **The api calls nothing but Postgres and mail.** No file of
  `apps/api/src` fetches another service, and `composeServer` reads
  five variables: `DATABASE_URL`, `SESSION_COOKIE_SECURE`, `SMTP_URL`,
  `MAIL_FROM` and `WEB_URL`.
- **The api counts no requests.** No rate limiter and no count of a
  player's requests exist in `apps/api` or `packages/domain`.
- **No refusal says that an outside service is down or that a day's
  count is spent.** The nearest is `MailNotSent`, a member of `Refusal`
  and not of `DomainError`, answered 503 by `respondRefusal`. One
  refusal sends an instant on the wire, `HiringOrderNotFound` with its
  `startedAt`.
- **The api already defers work past a response.** The port
  `AfterResponse`, implemented by `VercelAfterResponse` over Vercel's
  `waitUntil`, sends the reset mail after the answer.
- **`apps/api/vercel.json` sets no `maxDuration`.**
- **The service holds three commands, `run`, `draft` and `judge`, and
  opens no port.** `AiApplicationTest` pins it: *it starts no web
  server*. Its build names Spring Boot 4.1.3 on a JVM 17 toolchain,
  with `spring-boot`, `spring-web` and `jackson-databind` and no web
  starter.
- **One adapter reaches Groq**: `GroqVerdictModel` posts to
  `https://api.groq.com/openai/v1/chat/completions` with a 60 second
  timeout and a `json_schema` answer, `strict`. It fails an answer that
  names another model (`ServedOtherModel`) and one whose headers state
  other limits than the table's row (`StaleLimits`).
- **Both rows of the limit table are unmeasured**
  (`BytesPerToken.Unmeasured`, one token a byte).
- **The one dataset is `content-review/first-v1.json`**: 20 worksheet
  rows labelled `ok` or with one of check 7's five causes, the shipped
  rows' labels a model's (ADR 059, the Note of 2026-12-03). No run has
  called a model: #2361 is open, and `docs/ai/` does not exist.
- **The key check searches four names**, `GROQ_API_KEY`,
  `GEMINI_API_KEY`, `ANTHROPIC_API_KEY` and `OPENROUTER_API_KEY`, under
  `apps/api`, `apps/web`, `apps/android`, `packages` and `.github`
  (`model_key_named` of `scripts/mygame-structure-check`).
- **A change under `apps/ai/` deploys nothing**: the path is in the
  docs-only rule of `.github/scripts/needs-deploy.sh`. `deploy.yml`
  knows two Vercel projects, each with its own token and project id.

What was measured on 2026-12-03, on the owner's machine, an Apple M1
Max: the service's jar, 14 MB, built at `87a15c717` and started with no
command on Corretto 17.0.21 under `-Xmx256m`, builds its Spring
context, prints its usage and exits in 1.1 seconds, three runs out of
three, with 196 to 212 MB resident at the most. It holds no web server
yet.

What the sources say, read on 2026-12-03; each URL is in References:

- **Vercel's Container runtime is *available in Beta on all plans*.**
  It builds an image from a `Dockerfile` in the project on deploy; no
  page documents a prebuilt image. The container listens on port 80,
  or the `PORT` of the project's settings. *The same limits and Active
  CPU pricing model of Vercel Functions apply*: on Hobby, 2 GB and 1
  vCPU, and 300 seconds as the default and the most with fluid
  compute, a new project's default. A function with no traffic for 5
  minutes in production scales down. No page states a container's cold
  start.
- **Hobby includes 4 CPU-hours of active CPU, 360 GB-hours of
  provisioned memory and 1 000 000 invocations.** Over a limit, *you
  will have to wait until 30 days have passed before you can use the
  feature again*. The registry lists image storage at $0.10 a GB and
  states no Hobby allowance.
- **Vercel *does not recommend using Beta products in a full production
  environment***, and may end a beta *at any time*.
- **Standard Protection *protects all domains except production
  domains***, so a production container answers anyone who has its
  URL.
- **Vercel issues an OIDC token to a function**, on all plans, which
  another service can verify against Vercel's JWKS.
- **Render's free web service** has 0.1 CPU and 512 MB, spins down
  after 15 minutes and takes *about one minute* to spin up. **Cloud
  Run's free tier** needs a billing account. **Koyeb and Fly.io** ask
  for a card.
- **Groq *does not retain customer data for inference requests* by
  default.** It *may temporarily log inputs and outputs only when*
  troubleshooting errors or investigating suspected abuse, and keeps
  those logs up to 30 days, in the United States. Its Services
  Agreement, 4.2, forbids training on inputs or outputs. In 6.2 the
  customer warrants that it *provided all required notices*. *All
  customers may enable Zero Data Retention* by its data page, *eligible
  customers* by the agreement, which does not define them.
- **A Groq project's limits can only be lowered**, and *cached tokens
  do not count towards your rate limits*. The page does not say whether
  a day is a calendar day or 24 rolling hours.
- **Groq caches a prompt's prefix on `openai/gpt-oss-120b`**, with no
  parameter: *cache hits are only possible for exact prefix matches*,
  the least length cached *varies by model, ranging from 128 to 1024
  tokens*, a cached prefix expires *after 2 hours without use*, and
  *cache hits are not guaranteed*. A response reports them in
  `usage.prompt_tokens_details.cached_tokens`. *Cached tokens do not
  count towards your rate limits. However, cached tokens are
  subtracted from your limits after processing*: the page names no
  limit and does not square the two sentences.
- **With Zero Data Retention on, *Groq will not retain customer data
  for system reliability and abuse monitoring***, and the features
  that need retention, batch jobs and fine-tuning among them, are
  turned off.
- **Spring AI reaches Groq through its OpenAI client, and retries by
  default**: `spring.ai.retry.max-attempts` is 10.
- **JFLEG** is sentences written by learners of English for the TOEFL
  exam, each corrected four times for fluency by people in the United
  States, under CC BY-NC-SA 4.0. Its dev split holds 754 and its test
  split 747. Its text is tokenized: a space stands before each
  punctuation mark.
- **Counted in the dev split on 2026-12-03**, each sentence read as
  section 4's grader reads it, in lower case and as words and
  punctuation marks: every annotator changed 523 of the 754 sentences
  and none changed 38. Of those, 509 and all 38 are 200 characters or
  shorter. Read as raw text the counts are 538 and 35, and 524 and 35:
  15 sentences leave the first count and 3 join the second, each one
  where an annotator changed a capital or a space and nothing else.

## Decision

**At a lesson's word reading on Android the player writes a sentence of
their own with the word, and a model answers whether a fluent speaker
would say it, with the sentence corrected when not. The phone asks the
api, the api asks the AI service, and the service asks Groq. The
service runs as a third Vercel project and holds the only model key.
The answer is stored once and decides no game state. No player sees an
answer until a run over human corrections clears a bar stated here.
Every step spends as few of Groq's requests and tokens as it can, and a
sentence already answered is never sent again.**

### The words

- **Own sentence**: a sentence the player writes with a word at its
  lesson's word reading.
- **Sentence feedback**: the answer to an own sentence. Its **kind** is
  `natural`, `corrected` or `unclear`. Not *verdict*, which is a
  review's (`ReviewVerdict`) and the content review's.
- **Feedback budget**: the own sentences the api sends on in any 24
  hours.
- **Served candidate**: the candidate that answers players. The
  roadmap's *sentence judge* is no judge in the service's words: a
  judge grades a candidate's answer, and this is a candidate, served.
- **Bar**: the counts a run must show before its candidate marks a
  draft or answers a player, stated before the run. ADR 059 used the
  word in B3 and `CONTEXT.md` never held it.
- **Label** widens. It was *the owner's own verdict on an example*. In
  a dataset built from a licensed corpus it is the corpus's human
  annotators' verdict. A model's mark is still never a label.

### 1. What the player writes and what comes back

- **The place is the lesson's word reading and nowhere else**, under
  the word's listen and record controls. The word, its gloss and its
  frame are already on that screen, so the control opens no new place
  to meet a word (ADR 042, ADR 057). No review shows it: a review is
  answered from the page alone.
- **The player writes one sentence, at most 200 characters.** The
  design system gains a field of more than one line; trunk has none.
  The field is an ordinary text field, so whatever the phone's
  keyboard offers fills it. The client asks for no microphone here and
  makes no transcript.
- **The model reads the sentence and nothing else of the game.** It
  does not judge whether the sentence uses the word, or uses it in the
  card's sense: no dataset measures that, and a claim nothing measured
  is not made.
- **A capital, the spacing of punctuation and the shape of a quote
  mark are not judged.** The service reads the sentence and the
  model's correction as section 4 reads a sentence. A `corrected`
  answer whose correction reads the same as its sentence leaves the
  service as `natural`, with no correction, in a run and in `serve`
  alike. So no player is handed a
  correction of words they wrote right, and the bar measures the
  answer a player gets. The player speaks the sentence at an
  interview: a capital is not heard there.
- **The answer is one kind and at most one sentence.** `natural`: a
  fluent speaker would say it, and nothing is changed. `corrected`: the
  sentence as a fluent speaker would say it, with the fewest changes
  and the same meaning. `unclear`: the model cannot tell what the
  sentence means, and corrects nothing.
- **The model writes no explanation.** The kind is drawn in fixed copy,
  in the scaffold language. The one text of the model the player reads
  is the correction, in English, drawn under their own sentence.
- **It is practice, as a word reading and a recording are.** It changes
  no card, no review log line, no skill, no resource and no next step.
  It earns nothing, and no read of the town carries it.
- **The phone's voice does not say a correction.** ADR 060 lets the
  phone say *only English the api sent* that is learning content. A
  correction is not, and ADR 060 is not amended here.
- **The web draws none of it.** The api's route serves any client.

### 2. The path: the phone, the api, the AI service, Groq

- **The phone posts the word's id and the sentence to the api**, as a
  signed-in call through the generated client.
- **The api holds the game's side.** A use case of `packages/domain`
  takes the `Clock` and two ports: the store of feedback requests, and
  the sentence feedback itself, whose adapter in `apps/api` calls the
  service over HTTP. It is the api's first call to another service.
- **A request no stored answer serves is three steps, and no
  transaction is open during the second.**
  1. One transaction locks the player's row, counts the feedback
     budget (section 5) and writes the request's row: the player, the
     word, the sentence and the instant.
  2. The api calls the service. No row is locked and no transaction is
     open.
  3. One statement writes the end onto the row: the kind and the
     correction, or that it failed.
- **It never enters `mutateTown`** and takes no town lock: it is not a
  town mutation (N4), and no read of the town waits on it.
- **An answer is stored once and never recomputed.** Its row names the
  model id asked, the prompt id, the model the response named and the
  tokens used. A sentence a row already answers is never sent again,
  by any player (*Every request saved*, rule 1). A new prompt or a new
  model rewrites no row.
- **The service gains one command, `serve`, the only one that opens a
  port.** `run`, `draft` and `judge` go on starting no web server, and
  `AiApplicationTest`'s rule narrows to them. `serve` states what a run
  states: the prompt id, the model id, every parameter and a cap in
  requests and tokens (ADR 059, A2, A3).
- **The service's new feature is `sentencefeedback`**, a feature beside
  `contentreview` and `drafting`, with its own model port and Groq's
  adapter of it. The use case that answers one sentence is the one the
  offline run measures: the run and `serve` are two driving adapters of
  it. Groq's variable keeps one reader (A5): Groq's two adapters share
  the client that reads it.
- **The service still holds no game state and no database.** It never
  learns who wrote a sentence: the api sends the sentence alone.
- **The wire between the two, which the service owns**, as the api owns
  the worksheet row's:

  | | |
  |---|---|
  | Request | `POST /sentence-feedback`, `Authorization: Bearer <token>`, body `{ "sentence": "…" }` |
  | 200 | `{ "kind": "natural" \| "corrected" \| "unclear", "correction": "…" \| null, "modelId": "…", "promptId": "…", "servedModel": "…", "promptTokens": n, "cachedTokens": n, "completionTokens": n }` |
  | 401 | the token is missing or wrong |
  | 422 | the sentence is blank or over 200 characters |
  | 503 | `{ "failure": "<the member of the sealed failure>" }`, for every failure of a call |

  The api parses it at its edge into its own types. Nothing in the
  workspace imports `apps/ai`, as before.
- **The api proves itself with a shared secret.** `AI_SERVICE_TOKEN`
  is 32 random bytes the owner sets in both Vercel projects. The api
  sends it as a bearer, and the service compares it in constant time
  and answers 401 without it. It is no model key. The api reads it and
  `AI_SERVICE_URL` as it reads `SMTP_URL`: it refuses to compose
  without them.
- **The first call ships on the service's own HTTP client**, as
  `GroqVerdictModel` is built: no vendor SDK and no hidden retry
  (`.claude/rules/ai-architecture.md`). The Spring AI adapter of ADR
  059, section 2, comes after, as *a second adapter of the same port*
  measured against this one, with its ten attempts set to one before it
  may serve.

### 3. The host, its cost and the key

- **The service runs on Vercel's Container runtime, as a third project,
  `mygame-ai`**: root directory `apps/ai`, region `iad1` beside the api
  and the database, git deploys off, deployed by `deploy.yml` from
  `trunk` before the api. Vercel builds the image from
  `apps/ai/Dockerfile`.
- **It costs nothing, on an account that cannot be billed.** The team
  is on Hobby (ADR 031), and a Hobby limit passed stops the feature for
  30 days and bills nothing. This is the bound ADR 059, A3, asks of a
  vendor's account.

  | What | Cost | What bounds it |
  |---|---|---|
  | The container, 2 GB and 1 vCPU | $0 inside Hobby's 4 CPU-hours and 360 GB-hours a month, shared by the three projects | the feedback budget; past a limit the feature stops |
  | The image in Vercel's registry | listed at $0.10 a GB, no Hobby allowance stated | the deploy slice reads the usage page after the first deploy |
  | Groq, the free plan | $0 | an organization with no payment method (A5) |
  | The rows in Neon | inside the project ADR 031 made | the feedback budget, about 30 rows a day |

- **A charge of any size, or a payment method asked for, stops the
  deploy slice** and reopens this section.
- **The order of magnitude.** If each of a day's 30 requests woke the
  container alone, it would hold 2 GB for 5 minutes 30 times: 5
  GB-hours a day, 150 a month, of the 360. A burst of sentences wakes
  it once. The slice's own reading replaces this sum.
- **The host is chosen with the measured start in hand**, as ADR 059,
  section 8, asks: 1.1 seconds and about 200 MB on the owner's machine,
  before a web server. The deploy slice measures a cold request on the
  host and reports it.
- **A cold request that passes the api's wait (section 5) is fixed in
  the image**: class data sharing first, a native image after. Never a
  longer wait, and never a request sent on a timer to keep the
  container awake (N2, W7).
- **The model key lives in one place: `GROQ_API_KEY` in the production
  environment of `mygame-ai`**, set by the owner in the project's
  settings and read by Groq's adapter alone. It is never in the image,
  the `Dockerfile`, a workflow, the api's project or a preview
  environment.
- **It is a key of its own, in a Groq project of its own**, in the
  owner's one organization, so it is revoked and its use is read apart
  from the runs' key. The project's limits are left as the
  organization's: the adapter fails an answer whose headers state other
  limits than the table's row.
- **`model_key_named` stands unchanged.** The api, the web, the Android
  client, the packages and `.github` still name no model key.
- **Leaving Vercel changes the host and nothing else.** The service is
  an image that listens on a port. Render's free web service is the
  fallback this ADR names, at the price of a one minute spin-up.

### 4. The bar before a player sees an answer

**Phase 2's dataset and judge do not serve.** `first-v1` holds frames
Townword wrote, labelled in check 7's vocabulary, the shipped ones by a
model. `VerdictModel` answers one of six names. No judge has been
measured. None of it says whether a model corrects a learner's
sentence.

**New gold labels are needed, and nobody has to write them.** The
owner cannot judge English, and a model's mark is never a label. JFLEG
holds four people's corrections of each learner's sentence.

- **One reading picks the examples and grades the answers.** A
  sentence is read in lower case, as its words and its punctuation
  marks. An *edit* inserts, deletes or replaces one word or one mark:
  a final period added is one edit, and case, the spacing of
  punctuation and the shape of a quote mark are none. A reference
  *changes* a sentence when it is at least one edit away under that
  reading.
- **The reading is these four steps and this table, and each side
  that writes it tests it against the table**: the service in slice 1,
  the api in slice 4. First, a typographic quote becomes a straight
  one: ‘ and ’ become ', “ and ” become ". Every letter goes to
  lower case. A run of letters and digits is one word, an accented
  letter being a letter. Every other character that is no space is a
  mark of its own. Spaces, a line break among them, part words and
  are dropped. A keyboard or a model may write either quote, and a
  correction that swaps one for the other changes nothing a player
  can see. JFLEG's dev split holds no typographic quote, so the first
  step moves no count of the Context.

  | The sentence | Read as |
  |---|---|
  | `I study English on Monday.` | `i` `study` `english` `on` `monday` `.` |
  | `i study english on monday .` | the same as the row above |
  | `I study English on Monday` | `i` `study` `english` `on` `monday`, another sentence: it ends in no mark |
  | `Hello , how are you ?` | `hello` `,` `how` `are` `you` `?` |
  | `Hello,how are you?` | the same as the row above |
  | `I don't know.` | `i` `don` `'` `t` `know` `.` |
  | `I don’t know.` | the same as the row above |
  | `She said “no”.` | `she` `said` `"` `no` `"` `.` |
  | `I like café.` | `i` `like` `café` `.`: an accented letter is a letter, no mark |
  | `I like` and `coffee.` on two lines | `i` `like` `coffee` `.`: a line break is a space |
  | `It's a well-known fact!` | `it` `'` `s` `a` `well` `-` `known` `fact` `!` |

- **The dataset is `sentence-feedback/jfleg-v1`: 60 examples from
  JFLEG's dev split**, each 200 characters or shorter, taken in the
  file's order: the first 40 that all four references change, labelled
  `corrected`, and the first 20 that none changes, labelled `natural`.
  A sentence that some references change and others leave alone, such
  as dev line 17, is in neither group, so a `natural` answer to a
  `corrected` example is always a miss, and a correction of one can
  always be closer. An example holds
  the sentence and its four references. The dataset's builder joins
  JFLEG's tokens into plain text by one rule its README states.
- **It is CC BY-NC-SA 4.0**, with a licence file beside it that names
  JFLEG's authors. Townword charges nothing (W5).
- **JFLEG is for measuring alone.** No sentence of it enters a prompt,
  and none is shown to a player. The test split is left unread, for a
  later and larger measurement.
- **The candidate is the prompt `sentence-feedback-1` on
  `openai/gpt-oss-120b`**, with every parameter stated on the run's
  command (A2), the smallest request of *Every request saved*, rule 4,
  among them. The prompt's fixed part comes first and the sentence
  last, so Groq's prompt cache can reuse the prefix (rule 3).
- **Code grades it alone.** A correction is *closer* when the fewest
  edits from it to any of the four references are fewer than from the
  sentence to any of them, both counted under that one reading. An
  answer is graded as it leaves the service: a correction no edit away
  from its sentence is a `natural` answer (section 1), a miss on a
  `corrected` example and left alone on a `natural` one.

| Count | The bar |
|---|---|
| **Missed**: labelled `corrected`, answered `natural` | at most 4 of the 40 |
| **Good corrections**: labelled `corrected`, answered `corrected` with a correction that is closer | at least 28 of the 40 |
| **Left alone**: labelled `natural`, answered `natural` | at least 14 of the 20 |

- **The run is complete, or it clears nothing.** An example with no
  answer counts in no row's favor.
- **The bar is stated here, before the run**, as ADR 059, A1, asks.
- **The first count guards the player from a wrong sentence called
  right, the second from a wrong correction, the third from a right
  sentence changed.** A candidate that answered `corrected` to
  everything would fail the third. One that answered `natural` to
  everything would fail the first two.
- **The bar is coarse, and this ADR says so.** A candidate that misses
  one error in five clears the first count on 40 examples about 8 % of
  the time. One whose corrections are good six times in ten clears the
  second about 13 % of the time. One that leaves half of the right
  sentences alone clears the third about 6 % of the time.
- **`serve` names the three the run named**: the prompt id, the model
  id and the parameters. A changed one is a new candidate, measured
  before it answers a player (A2).
- **The release is the key.** Every slice may merge and deploy before
  the bar is read: without `GROQ_API_KEY` the service fails each call
  with `KeyMissing`, and the player reads that the check is not
  available. The owner sets the key only after a comment on the bar's
  ticket shows the three counts cleared.

### 5. The waits, the budget and the three refusals

**Each wait outlasts the one under it, so a failure names its nearest
cause.**

| Who waits | For whom | At most |
|---|---|---|
| The service | Groq, one request, never retried | 10 seconds |
| The api | the service, a cold start included | 20 seconds |
| The phone | the api, on this call alone | 30 seconds |

- **The wait lives in one request the phone holds, and nothing else
  waits on it.** While it is out the player listens, records or goes on
  to the next word. An answer that lands after the player left is still
  stored.
- **There is no queue, no job and no poll.** The api does this work
  only inside a player's request and idles at zero CPU without one
  (N2). W7 stands. Vercel allows the api's function 300 seconds, so
  `vercel.json` needs no `maxDuration`.
- **The phone's call sets its own timeouts.** The signed-in client's
  are not this call's.
- **At runtime no request is retried and none is paced by waiting.** A
  retry is a counted request and a longer wait. A request the minute's
  limits cannot hold is refused.

**The feedback budget is counted by the api, on read, from the stored
rows** in the 24 hours before the request, by the injected clock. No
process resets a counter (ADR 005).

| Bound | Count | Of Groq's day for `openai/gpt-oss-120b` |
|---|---|---|
| One player | 20 requests | 2 % of its 1 000 requests |
| The game | 30 requests | 3 % of its 1 000 requests |
| One request at its most | 1 500 tokens | |
| The game's day at its most | 45 000 tokens | 22.5 % of its 200 000 tokens |

- **The two counts are content**, as the waiting list's cap is.
- **Every admitted request counts, whatever its end**, since Groq may
  have counted it (A3). A sentence answered from a stored row, or
  refused by code, counts nothing.
- **A player's count is exact**: the player's row is locked while it is
  read and the request written. The game's count can pass 30 by the
  players who ask in the same instant. The service's cap and Groq's own
  limits stand behind it.
- **`serve` states a cap of 30 requests and 45 000 tokens** and refuses
  to start when a request at its most passes 1 500 tokens: the prompt
  with the longest sentence it admits, at the row's bytes per token,
  and the output cap, reasoning included. Each request is reserved before
  it is sent and settled with its usage, as a run's is. An instance
  forgets its count when Vercel stops it, so the day's bound is the
  api's.
- **The budget comes out of the half Hello does not keep.** #2361 and
  ADR 059, B5, hold a day's runs under 100 000 tokens, *so Hello keeps
  half of the day*. The game's 45 000 are now inside that 100 000: on a
  day the owner starts runs, their caps stay at or under 55 000
  together. No count is kept across them. The owner starts every run
  and is the one who counts, and Groq's 429 is the bound behind the
  owner.

**The game refuses in three ways, each a new member of `DomainError`.**

| Member | When | On the wire | What the player reads |
|---|---|---|---|
| `SentenceFeedbackUnavailable` | the service is unreachable, slow past the api's wait, without its key, or answers any failure: Groq's 429, a model that is gone, an answer off the schema, another model served | 503, a kind alone, as `MailNotSent` | the check is not available now, the sentence was not checked, try later |
| `FeedbackBudgetSpent`, with `nextAt` | the player's 20 or the game's 30 are spent | 429, with `nextAt` as `HiringOrderNotFound` sends `startedAt` | no more checks until the time the phone draws from `nextAt` |
| `OwnSentenceRefused`, with its `fault`: `blank`, `tooLong`, `noLetter` or `notLatin` | code refuses the sentence before anything is counted or sent | 422, with the `fault` | fixed copy, `refusal.OwnSentenceRefused` in the catalog, by `fault`; slice 5 (#2424) draws it on the phone |

- **None changes anything else.** The lesson runs on, the reading,
  the voice and the recording work, and the field keeps the sentence.
- **`nextAt` is the instant the oldest counted request leaves the 24
  hours.**
- **What code can refuse is refused before anything is counted or
  sent** (*Every request saved*, rule 2).
- **The service's failure is logged by its member's name** and never
  shown: the player reads one line whatever the cause.

### Every request saved

**The owner accepted this ADR's three open calls on 2026-12-03 and set
the rule that governs each step: spend as few of Groq's requests and
tokens a day as the feature can. It is a decision here, not a side
effect, and these six rules keep it.**

1. **The stored answers are the cache, and they are read by the
   sentence.** Before anything is counted, the api reads the sentence
   as section 4 reads one, in lower case and as its words and its
   punctuation marks, and looks for a row that reading already
   answered. A sentence one player had answered is never sent again,
   by that player or another, under that word or another: the model
   reads the sentence alone, so the word and the player change nothing
   in its answer. It needs no second table, and a reused answer
   writes no row.
   - **Only a row whose end holds a kind is reused.** A row that
     failed, or one with no end yet, answers nothing: the sentence is
     sent again, as a new counted request.
   - **A reused answer costs nothing**: no request, no count against
     the feedback budget and no wait on the service. It is given even
     while the service is down or the budget is spent.
   - **No stored answer corrects what the key does not see.** The
     service answers `natural` for a correction no edit away from
     its sentence (section 1), so every sentence one key gathers is
     owed the same kind, and a stored correction always changes a word
     or a mark of the sentence it is served for.
   - **It shows the kind and the correction, and nothing of who wrote
     the sentence first.**
2. **Code refuses what needs no model, before the budget is counted.**
   In this order: a blank sentence; one over 200 characters; one with
   no letter; one with a letter outside the Latin script; a word id the
   lexicon does not hold. Then comes the stored answer of rule 1. None
   of them sends a request. Latin letters alone do not tell Spanish
   from English, so a sentence in another Latin-script
   language is sent.
3. **The prompt is ordered for Groq's prompt cache**: the fixed
   instructions and the answer's schema first, the player's sentence
   last, and nothing that varies before it, no date, no id and no
   word. Groq caches on `openai/gpt-oss-120b` with no parameter, on
   *exact prefix matches* alone, and *cached tokens do not count
   towards your rate limits*. Nothing is built on that sentence. The
   page adds that they *are subtracted from your limits after
   processing*, it promises no hit, *cache hits are not guaranteed*,
   and the least length it caches *varies by model, ranging from 128
   to 1024 tokens*, with no number given for this model. So the prompt
   is never lengthened to reach it, each answer's `cached_tokens` is
   recorded, and the feedback budget goes on counting every request at
   its most.
4. **A request is the smallest the bar was measured with.**
   `reasoning_effort` is `low`, the least Groq offers on this model,
   which cannot turn reasoning off (`docs/research/free-model-tiers.md`).
   `max_completion_tokens` is 512 or fewer, reasoning included, the
   number the ticket of slice 1 states before the run. `serve` sends
   the same two and never a larger one: a larger one is a new candidate
   (A2). One sentence is one request: none is retried, and none asks
   for an explanation.
5. **Zero Data Retention is tried before a player is told anything**
   (section 6).
6. **One player is expected to send about 10 requests a day**: one
   lesson's five words, a sentence each, and a second try after a
   correction. That is half of the player's 20, a third of the game's
   30, and 15 000 tokens at the most of the 45 000. When the budget is
   spent the player reads, in fixed copy, that the day's checks are
   used and the time the next one opens, drawn from `nextAt`. The
   field keeps the sentence, a sentence already answered still gets
   its answer, and nothing else in the game changes.

### 6. What a player is told, and what Groq may do with a sentence

- **A sentence reaches Groq's free plan alone.** Groq trains on
  nothing it is sent and keeps nothing by default.
- **ADR 059, A6, said a player's sentence never reaches a tier *whose
  terms train on it or let a person read it*. This ADR accepts one
  exception and tells the player of it**: Groq may log a request while
  it troubleshoots an error or investigates suspected abuse, and keeps
  that log up to 30 days. The owner accepted it on 2026-12-03, for as
  long as Zero Data Retention cannot be turned on.
- **It never reaches Gemini's unpaid tier**, which trains on what it is
  sent and lets a reviewer read it. *Unpaid tier* in A6 names that
  tier, as ADR 059, B4, already read it when it sent a draft to Groq.
- **Only the sentence is sent.** No player id, no email, no word, no
  town and no earlier sentence goes with it.
- **A line stands above the send control every time**, in fixed copy,
  in the scaffold language. It says that a model checks the sentence
  and can be wrong; that the sentence leaves the game for Groq, a
  company in the United States, which may keep it up to 30 days to fix
  a fault or look into abuse; and to write nothing private. With Zero
  Data Retention on, it says that Groq keeps nothing, in place of the
  30 days. The ticket's copy reviewer settles the wording. Nothing is
  asked once and remembered: the line is the notice Groq's agreement
  asks the customer to give.
- **The owner tries Zero Data Retention first.** Groq's page says
  *all customers may enable* it in the console's Data Controls. It is
  the first step of slice 2 and needs neither slice 1 nor #2361, and
  slice 5 (#2424) waits on it (#2422's comment) to write the notice.
  - **If it turns on, the exception above is dropped**: A6 holds as
    ADR 059 wrote it, and the notice says that Groq keeps nothing. It
    is the organization's setting, so Hello's too, and the owner
    checks that Hello still answers.
  - **If the console refuses a free organization, the exception
    stands** as the owner accepted it, and the notice says the 30
    days. The agreement speaks of *eligible customers* and does not
    define them.
- **A stored sentence is a player's data.** It never enters a dataset,
  a write-up or any file of this public repository, and never a prompt
  of a run. Its answer serves the same words from any player; the
  sentence itself is shown to no one but its writer.
- **The copy is fixed copy**, each key listed in
  `packages/catalog/src/fixedCopyKeys.ts` by the change that adds it,
  as ADR 060 did for the voice controls. N6 is amended by row id to
  name it.

### 7. What is amended

In this pull request:

- **PRD N5** gains: a model's answer to a sentence the player wrote is
  feedback, never learning content; the api asks the AI service for it
  at runtime, stores it once and lets it decide no game state. Learning
  content is still drafted offline and never generated at runtime.
- **PRD N6** names the Android sentence feedback among the copy that is
  always in the scaffold language.
- **PRD S26** is new, the feature's row, marked *not yet shipped*.
- **ADR 037, Generation.** *The api and CI hold no model key* stands
  whole. *Call no model* stands for CI and narrows for the api: it
  calls no model itself, and it asks the AI service for sentence
  feedback alone.
- **ADR 059.** Section 3's *no player's data reaches a model before the
  later ADR*: this is that ADR, for one sentence at a time, to Groq
  alone. Section 5's *a change under `apps/ai/` deploys nothing* and
  section 8 end with the deploy slice. Its section 6 and A5 gain a
  third key, the runtime's, which reaches the container and never the
  owner's keychain or a run. Its section 9 is answered here. A6's last
  line takes the exception of section 6 above, unless Zero Data
  Retention turns on. A7's first line keeps *no model key* for the api,
  the web, the Android client and CI, and its *call no model* reads as
  ADR 037's now does. B5's sum of a day's runs falls from 100 000
  tokens to 55 000 from the release on. *Label* widens. The roadmap's
  row for phase 3 named Spring AI and a queue: the first is put after
  the first call and the second is refused.
- **ADR 060, Not decided**, points here for its third line.
- **`CONTEXT.md`** gains the words above.

What stands unamended: N1, N2, N4, W6, W7; ADR 037's gate and content
review; ADR 059's sections 1, 2, 4 and 7, A1 to A4, B1 to B4 and B6 to
B8, and every rule of section 6 and A5 on where a key may never be; ADR
060's rules on the phone's voice and the recording. A run is still
never a test, never part of a gate and never in CI.

### 8. What section 9 of ADR 059 asked

| It asked | Answered in |
|---|---|
| the amendment of N5 and of ADR 037's *call no model* | 7 |
| how the api proves itself to the service, and the service's host | 2, 3 |
| that a model's answer is stored once, with its model id and prompt id, and never recomputed on a read | 2 |
| that no model call runs inside `mutateTown`'s transaction | 2 |
| where the wait lives so the player never waits, against N2 and W7 | 5 |
| what the game does when the service is down, as a member of `DomainError` | 5 |
| what a player is told before a sentence they wrote is sent to a third party | 6 |
| which tier a player's sentence may reach (A6) | 6 |

### 9. Phase 2's tickets

- **#2361 blocks the owner's run of slice 2, and nothing else.** It is
  the first call on the owner's keys and on Groq's adapter family, it
  answers what Groq's `model` reads (ADR 059, open question 6), and its
  record measures the Groq row's bytes per token. Sixty requests fit
  under 100 000 tokens only at 1 666 a request, prompt and output cap
  together. While the row holds one token a byte, a request at its most
  may pass that, and `serve`'s 1 500.
- **No slice's code waits on #2361**: every test passes a fake of the
  model's port.
- **#2382 merged while this ADR was written**, so trunk holds `judge`
  and no slice here meets it.
- **#2383, #2384 and #2385 block nothing here and wait on nothing
  here.** They are the drafting lane, which answers no player.
- **They meet this work in one place: Groq's one day.** The owner
  starts #2361, the run of slice 2 and a drafting run's judging step on
  different days, and from the release on holds a day's runs under
  55 000 tokens (section 5).

### 10. The slices

In the order they can land. 1 and 4 start at once, in parallel.

1. **The candidate, measured offline.** In `apps/ai`: the feature
   `sentencefeedback`, its model port and Groq's adapter, the prompt
   `sentence-feedback-1`, the dataset `sentence-feedback/jfleg-v1` with
   its licence and README, the reading tested against section 4's
   table, the code grader with the three counts, and the command that
   runs it. No model is called.
2. **The owner's run and the bar.** Its first step waits on nothing:
   Zero Data Retention tried in Groq's console, with a comment that
   says whether it turned on. Then, after 1 and #2361, the owner starts
   the run under a cap at or under 100 000 tokens, a comment shows the
   three counts beside their thresholds and says *cleared* or *not
   cleared*, and the write-up `docs/ai/3-sentence-feedback.md` is
   filed from it, with the tokens Groq's cache served. Not cleared: a
   new prompt id is a new candidate and its own ticket.
3. **The service serves and is deployed, with no key.** After 1.
   `serve`, the route, the bearer, the cap; `apps/ai/Dockerfile`;
   `mygame-ai` and its job in `deploy.yml`, which waits on the AI leg.
   Its pull request reports a cold request's time on the host, the
   container's memory and the usage page. It edits the files of the
   table below.
4. **The api asks, stores, reuses and refuses.** The use case and its
   two ports, the checks code makes and the reuse of a stored answer by
   the sentence's reading, tested against section 4's table, the two
   `DomainError` members, the database table and its migration, the
   adapter over HTTP against a stub, the route, the contracts and
   `openapi.json`. It needs no service: the wire is in section 2.
5. **The phone.** After 4. The own sentence under the word's controls
   at the lesson's word reading, the field of more than one line, the
   notice in the wording slice 2's first step fixes, the three kinds
   and the three refusals, the copy in the
   catalog, the call's own timeouts, and the flow on an emulator
   against the real api.
6. **The owner's release.** After 2 cleared, 3 and 5. The Groq project
   and its key, `GROQ_API_KEY` set in
   `mygame-ai`, and the first own sentence answered on the owner's
   phone. It removes S26's mark.

### What the slices edit

This ADR edits none of them. Until a slice lands, the code and the rule
files go on saying what trunk holds.

| Where | It says | It becomes | Slice |
|---|---|---|---|
| `CLAUDE.md`, Stack | *AI service: Spring Boot on Kotlin, never deployed until its ADR (ADR 059)* | deployed as `mygame-ai`, a third Vercel project (ADR 062) | 3 |
| `.claude/rules/ai-architecture.md` | *never deployed until the later ADR*; no rule on serving | the `sentencefeedback` feature, `serve`, the bearer, the cap of a served candidate | 1, 3 |
| `apps/ai/CLAUDE.md`, `apps/ai/ARCHITECTURE.md` | four features, three commands, *it opens no port* | the fifth feature, its commands, the one command that opens a port | 1, 3 |
| `AiApplicationTest` | *it starts no web server* | `run`, `draft` and `judge` start none | 3 |
| `apps/ai/datasets/README.md`, a licence beside the new dataset | one format, CC BY-SA 4.0 | and the sentence feedback format, CC BY-NC-SA 4.0 for that folder | 1 |
| `.github/scripts/needs-deploy.sh`, `deploy.yml`, `.claude/rules/github-workflows.md` | `apps/ai/*` is docs-only; two projects | a change under `apps/ai/` deploys `mygame-ai`; three projects, the service first | 3 |
| `apps/api/CLAUDE.md` | the variables `dev` and `openapi:write` need | and `AI_SERVICE_URL`, `AI_SERVICE_TOKEN`, with the stub a local run uses | 4 |
| `.claude/rules/verification.md` | the `apps/ai` row | and what a change to the served candidate owes: the run that cleared the bar | 3 |
| `docs/PRODUCT_REQUIREMENTS.md`, S26 | *not yet shipped (ADR 062)* | the mark removed | 6 |

## Considered options

The feature:

- **The player says the sentence.** It is the owner's goal, and it
  needs a transcript made on the phone, which ADR 060 left to an ADR of
  its own. A written sentence ships now, and a transcript later fills
  the same field.
- **The model explains the correction.** Prose in English a beginner
  may not read, or in Spanish that no catalog reviewed, and nothing in
  JFLEG to grade it against.
- **The model judges the word's use.** Closer to the lesson. No
  labelled data says whether a learner used a word in its card's
  sense.
- **The answer rates the card or pays.** A model would decide state,
  and ADR 059 holds that a model's output *never decides state live*.
- **The control on a review, or in Read more as well.** A review is
  answered from the page alone. Read more is a second screen to build
  before the first has answered one sentence.

The path and the host:

- **The api calls Groq itself, in TypeScript.** No new host, and the
  fastest to ship. It puts a model key in the api, writes the cap, the
  limits and the adapter a second time, and builds nothing of the
  service the owner is learning on. ADR 059 turned it down for the
  same reasons.
- **The phone calls the service.** One hop fewer. The service would
  need the player's session, and the budget a database.
- **The key on the phone.** A key in an APK is public.
- **Answer at once and finish after the response**, through
  `AfterResponse`, the phone polling for the end. The player's request
  returns sooner. It adds a state, a second route and a poll for a
  wait of seconds, and work after a response is the job W7 asks a
  measurement for.
- **Render's free web service.** No beta, and its page asks for no
  payment method. A tenth of a CPU and a minute to spin up put a JVM's
  first answer past any wait a player would sit through.
- **Cloud Run, Koyeb or Fly.io.** Each asks for a billing account or a
  card, and the owner's accounts are ones that cannot be billed.
- **The owner's machine behind a tunnel.** The phone would work only
  while the machine is awake, and it is a long-running process on the
  machine the owner's rule protects.
- **A native image from the first deploy.** The fastest start. It is a
  second build to keep green before anything shows the JVM's start is
  too slow.
- **Vercel's OIDC token in place of the shared secret.** Nothing to
  rotate. The service would fetch Vercel's keys on a cold start, inside
  the player's wait, and a local run would need an issuer of its own.
  It is the next step when the secret is not enough.
- **Spring AI for the first call.** The roadmap named it. Its client
  retries ten times unless told otherwise, and the candidate that
  clears the bar must be the adapter that serves.

The amendment:

- **N5 left as it reads.** A correction is not learning content, so
  the row could be read as untouched. *Never generated at runtime*
  would then sit beside a model answering at runtime with nothing to
  tell them apart.
- **N5 opened to content generated at runtime.** Nothing asks for it,
  and the content gate reads committed files.

The bar:

- **`first-v1` and the content review's candidate.** They exist. They
  measure frames against five causes.
- **The owner's labels, or a model's.** The owner cannot judge English,
  and a model's marks measure agreement between models.
- **GLEU, JFLEG's own metric, as the bar.** The number a write-up would
  compare with others': the README reports 38.21 for the unchanged
  source and 55.26 for the references on dev. It scores a whole run,
  not an example, and its script is Python with numpy and scipy. A
  write-up may report it later from the run's record.
- **A judge on Gemini grading each correction.** JFLEG is public, so
  A6 allows it. No judge is measured, no adapter of a verdict reaches
  Gemini, and 20 requests a day make it a matter of weeks.
- **No bar, and a line that says a model can be wrong.** The fastest
  release. The one reader cannot tell a wrong correction from a right
  one.
- **The whole dev split.** 754 requests are more than a week of the
  100 000 tokens a day's runs may take.

The waits and the budget:

- **A retry at runtime.** It doubles the wait and the count for a
  failure the player can answer by sending again.
- **Hello's chain behind Groq.** Its second link trains on what it is
  sent, and an answer from another model is no answer of the served
  candidate (A4).
- **The Groq project's limits lowered to the budget.** A bound at the
  vendor. The adapter would read the lowered numbers in the headers
  and fail every answer as `StaleLimits`.
- **The budget in settled tokens.** Truer to what Groq counts. The api
  would need each answer's usage before it could admit the next
  request.
- **A day that resets at midnight.** Groq does not say which day it
  counts, and a reset is a process or a second rule.

The requests saved:

- **A stored answer reused for one player and one word alone.** What
  this ADR first wrote. The model reads the sentence alone, so a second
  player or a second word would spend a request on an answer the game
  already holds.
- **The cache in the service.** Nearer the model. The service holds no
  database, and an instance forgets what it held when Vercel stops it.
- **The prompt lengthened to reach the cache's least length.** A hit is
  not guaranteed, and every miss would pay for the padding.
- **The stored answer read by the sentence's raw text.** No player
  would be served a correction of what they wrote right, and a capital
  would still be corrected. *english* and *English* would be two
  requests for one answer, and the bar, whose grader counts neither a
  capital nor a space, would stand behind neither correction.
- **A list of English words, to refuse Spanish by code.** It would
  refuse a right sentence whose word the list lacks, and a check
  refused in error costs the learner more than a request costs the
  day.

The order:

- **Phase 3 after all of phase 2.** The drafting lane answers no
  player and measures another prompt.

## Consequences

- **A player's writing is stored for the first time.** Until now a
  player gave the game an email, a password and a town's name.
- **One player's answer serves another's same words.** Nothing of the
  first player is shown. A stored answer also outlives the candidate
  that gave it: its row names the prompt and the model, so a slice that
  withdraws a candidate can stop reusing its rows.
- **A missing capital is never corrected.** *i study english on
  monday* is answered `natural`. It is the cost of one reading for the
  bar, the answer and the key. `natural` claims that a fluent speaker
  would say the sentence, never that it is written right.
- **The sentence's reading is written twice**, in the service, for its
  grader and its answers, and in the api's key. A drift between them
  changes no grade. A key looser than the service's reading would
  serve a correction of words written right, so each side tests its
  reading against the one table of section 4. Neither reads the
  other's files, and slices 1 and 4 stay parallel.
- **A stored answer serves every player**, so an instant answer while
  the budget is spent tells a player that someone wrote that
  exact sentence before.
- **The api depends on a second service**, and the game stays whole
  without it: only the check is refused.
- **Production gains a third project, on a beta.** Vercel may change
  or end it. The fallback is named, and its price is a slow first
  answer.
- **`apps/ai` deploys.** Its leg is not a required check (ADR 059,
  section 5), so slice 3 makes the deploy wait on it.
- **Two secrets join production**: the shared token, in two projects,
  and the runtime key, in one. Whoever holds the token can spend the
  service's cap and nothing else.
- **Runs and players now share Groq's day**, with Hello. A full judging
  step of a drafting run, 88 230 tokens at its most, no longer fits a
  day the game is played: the owner caps it at 55 000, 18 drafts.
- **The answer can be wrong, and the one player cannot tell.** The bar
  is 60 sentences read once. The line above the send control says what
  the bar cannot.
- **JFLEG's sentences are not the owner's.** They were written for the
  TOEFL exam, at a mean of 18.6 tokens in the dev split. A beginner's
  sentence about a card word is shorter and plainer, and the write-up
  says what the number does not cover.
- **A third licence boundary appears**, CC BY-NC-SA 4.0, on one folder
  of `apps/ai/datasets/`. Its condition holds while Townword charges
  nothing.
- **A sentence can try to instruct the model.** The answer is bound to
  a schema, shown only to the player who wrote it, and decides
  nothing.
- **A first answer after five idle minutes is slower.** How much is
  slice 3's measurement.
- **The budget counts each request at its most**, so a day's real use
  of Groq is under the 45 000 it reserves.
- **A second account can spend the game's day.** Sign-up is open and
  the game's count is 30. The owner is the only player; the first
  stranger who does it is the measurement that splits the count.
- **Leaving the feature deletes one route, one table and one control.**
  No card, skill or town holds anything of it.

## Not decided

Each needs its own ADR or amendment before a ticket:

- a transcript of what the player said, as ADR 060 left it;
- the phone's voice saying a correction, and a recording of an own
  sentence;
- an explanation of a correction, and feedback on the word's use;
- a list of the player's own sentences, or a read that brings the last
  one back;
- the web's control;
- the Spring AI adapter, and a second vendor behind Groq;
- a measurement of the served candidate on what players write.

## References

- #2415; ADR 059, the phase table, sections 2, 3, 5, 8 and 9, A1 to A7,
  B3 to B5 and the Note of 2026-12-03; ADR 037, Generation; ADR 060,
  Not decided; ADR 031; ADR 005; ADR 042; ADR 057;
  `docs/PRODUCT_REQUIREMENTS.md`, rows N2, N4, N5, N6, W5, W7;
  #2361, #2382, #2383, #2384, #2385.
- `apps/android/core/designsystem/src/main/kotlin/com/emm/mygame/core/designsystem/control/MyGameTextField.kt`;
  `apps/android/feature/school/src/main/kotlin/com/emm/mygame/feature/school/words/`
  (`LessonWordsScreen.kt`, `ReadingWordBlock.kt`,
  `WordTakeControls.kt`);
  `apps/android/core/network/src/main/kotlin/com/emm/mygame/core/network/platform/ApiRepositories.kt`.
- `packages/domain/src/DomainError.ts`,
  `packages/domain/src/platform/domain/Refusal.ts` and
  `AfterResponse.ts`;
  `packages/domain/src/town/application/mutateTown.ts`;
  `apps/api/src/composeServer.ts`;
  `apps/api/src/platform/infrastructure/http/respondRefusal.ts`;
  `packages/contracts/src/platform/ApiError.ts`; `apps/api/vercel.json`.
- `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/AiConfiguration.kt`
  and `contentreview/infrastructure/GroqVerdictModel.kt`;
  `apps/ai/domain/src/main/kotlin/com/emm/mygame/ai/run/domain/`
  (`RunFailure.kt`, `ModelLimits.kt`, `BytesPerToken.kt`);
  `apps/ai/app/src/test/kotlin/com/emm/mygame/ai/AiApplicationTest.kt`;
  `apps/ai/gradle/libs.versions.toml`;
  `apps/ai/datasets/content-review/first-v1.json`;
  `scripts/mygame-structure-check`;
  `.github/scripts/needs-deploy.sh`; `.github/workflows/deploy.yml`.
- Vercel, read 2026-12-03:
  https://vercel.com/docs/functions/runtimes/container,
  https://vercel.com/docs/functions/limitations,
  https://vercel.com/docs/plans/hobby,
  https://vercel.com/docs/container-registry/limits-and-pricing,
  https://vercel.com/docs/release-phases,
  https://vercel.com/docs/release-phases/public-beta-agreement,
  https://vercel.com/docs/deployment-protection,
  https://vercel.com/docs/oidc.
- Other hosts, read 2026-12-03: https://render.com/docs/free,
  https://docs.cloud.google.com/free/docs/free-cloud-features,
  https://www.koyeb.com/docs/faqs/pricing,
  https://fly.io/docs/about/pricing/.
- Groq, read 2026-12-03: https://console.groq.com/docs/your-data,
  https://console.groq.com/docs/legal/services-agreement (last
  modified 2026-06-22), https://console.groq.com/docs/projects,
  https://console.groq.com/docs/rate-limits,
  https://console.groq.com/docs/prompt-caching;
  `docs/research/free-model-tiers.md`.
- Spring AI, read 2026-12-03:
  https://docs.spring.io/spring-ai/reference/api/chat/groq-chat.html.
- JFLEG, read 2026-12-03: https://github.com/keisks/jfleg (its README,
  last updated 2018-12-07, and `dev/dev.src`, `dev/dev.ref0` to
  `dev/dev.ref3`); Napoles, Sakaguchi and Tetreault, *JFLEG: A Fluency
  Corpus and Benchmark for Grammatical Error Correction*, EACL 2017,
  https://aclanthology.org/E17-2037/.

## Amendment (2026-12-05)

Section 5's *a request at its most*, while the Groq row is unmeasured (`BytesPerToken.Unmeasured`, one token a byte), is read with 200 one-byte characters: `serve` refuses to start when the prompt with a sentence of 200 one-byte characters, at the row's bytes per token, and the output cap pass 1 500 tokens. With `sentence-feedback-1` and 512 that is 1 368. A sentence of multi-byte characters may pass 1 500 at one token a byte, `"é".repeat(200)` makes 1 568, and it is sent: no refusal is added to section 2's 422, which stays a blank sentence or one over 200 characters. Such a request is still reserved at its bytes before it is sent and settled with its usage under `serve`'s cap of 45 000 tokens, as section 9 foresees. The service counts a sentence's characters as code points, as the api does. Once #2361 measures the row, the same check reads the row's measured bytes per token. Nothing else here changes.

## Note (2026-12-09): the Groq row is measured at 2 bytes a token

PR #2568 set the Groq `openai/gpt-oss-120b` row of `AiConfiguration.limitTable` to `BytesPerToken.Measured(bytes = 2)`, from #2361's record; #2565 holds the arithmetic, at least 2.106 bytes a token. The Hydrogen row, `gemini-4-hydrogen`, stays `BytesPerToken.Unmeasured`, one token a byte.

This supersedes three passages, each a dated fact that stays as written:

- *What trunk holds, checked at `ea64d3dd2`*: **Both rows of the limit table are unmeasured** (`BytesPerToken.Unmeasured`, one token a byte). Only the Hydrogen row is.
- Section 9, *While the row holds one token a byte, a request at its most may pass that, and `serve`'s 1 500.* The Groq row no longer holds one token a byte, and a request at its most no longer passes 1 500 (below).
- The Amendment (2026-12-05)'s 1 368, and its *Once #2361 measures the row, the same check reads the row's measured bytes per token*, which now holds.

The Amendment's request at its most is `sentence-feedback-1` with a sentence of 200 one-byte characters and an output cap of 512 (`--max-completion-tokens`, `apps/ai/Dockerfile`). `ModelLimits.mostOf` returns one request and `bytesPerToken.tokensIn(prompt) + maxOutputTokens`, and `BytesPerToken.Measured.tokensIn` is the prompt's bytes divided by `bytes`, rounded up:

- The template is 668 bytes. `{{sentence}}` is 12 of them, so the prompt is 656 + 200 = 856 bytes.
- At one token a byte: 856 + 512 = 1 368, the Amendment's figure.
- At 2 bytes a token: 856 / 2 = 428, with no remainder, and 428 + 512 = **940** tokens, under `serve`'s 1 500 (`MOST_REQUEST_TOKENS`).
- A sentence of 200 characters of two bytes, `"é".repeat(200)`, makes a prompt of 656 + 400 = 1 056 bytes: 1 056 / 2 + 512 = 1 040 tokens at 2 bytes, where it made 1 568 at one.

Everything else the Amendment says stands, among it that `serve` refuses a request over 1 500 at its start and that a sentence of multi-byte characters is sent, reserved at its bytes. `serve`'s cap of 45 000 tokens does not change.

## Note (2026-12-10): `jfleg-v2` holds 58 examples, and the bar keeps its three counts

`sentence-feedback-1` did not clear the bar over `jfleg-v1` (#2422: 0 missed, 17 good corrections, 19 left alone), and `sentence-feedback-2` was written after its 60 answers were read (`docs/ai/3-sentence-feedback.md`). The owner chose (2026-12-10) to measure it on sentences no candidate has answered: `sentence-feedback/jfleg-v2`. #2585 holds the decision.

`jfleg-v2` is built as section 4 builds `jfleg-v1`, from the dev split, in the file's order, each sentence 200 characters or shorter, and shares no id and no sentence with it:

- the next 40 sentences that all four references change, `dev-54` to `dev-107`, labelled `corrected`;
- the 18 sentences left that none changes, `dev-404` to `dev-735`, labelled `natural`. The dev split holds 38 such sentences (Context), and `jfleg-v1` took the first 20.

It holds 58 examples, not 60. No sentence is added from `jfleg-v1`, from the test split or from another source: a `jfleg-v1` sentence is one whose answer was read, the test split stays unread as section 4 leaves it, and another source is not built by section 4's method.

The bar over `jfleg-v2`, stated before its run (ADR 059, A1):

| Count | The bar |
|---|---|
| **Missed** | at most 4 of the 40 |
| **Good corrections** | at least 28 of the 40 |
| **Left alone** | at least 14 of the 18 |

The three numbers are section 4's, and `FeedbackReport` reads them unchanged. The third is harder to clear than over 20: a candidate that leaves half of the right sentences alone clears it about 1.5 % of the time, where section 4 says about 6 %. At least 13 of the 18 would hold section 4's figure, at about 5 %, and is not taken: the grader stays as it graded `sentence-feedback-1`, and the count errs against the candidate, never for it. Section 4's first two coarseness figures stand, since the 40 `corrected` examples stay 40.

The run's most with `sentence-feedback-2`, 743 bytes, and 512 completion tokens is 58 requests and 53 158 tokens at the Groq row's 2 bytes a token, under section 5's 55 000. `CommittedSentenceFeedbackTest` admits that run under a cap of 55 000 and pins the most.

Every sentence of the dev split that no reference changes under the reading is now in `jfleg-v1` or `jfleg-v2`, so the dev split has no unread `natural` sentence left. A dataset after `jfleg-v2` needs the test split or a new decision, and this note makes neither.

This supersedes, for the run over `jfleg-v2` alone, section 4's *60 examples* and *at least 14 of the 20*. Everything else of section 4 stands, and `jfleg-v1` and its bar are unchanged.

## Note (2026-12-11): `sentence-feedback-2` did not clear, a second look clears nothing, and `jfleg-v3` takes the test split's `natural` sentences alone

`sentence-feedback-2` did not clear the bar over `jfleg-v2` (#2586: 3 missed, 24 good corrections, 16 left alone), and `sentence-feedback-3` was written after its 58 answers were read (`docs/ai/4-sentence-feedback-2.md`). The dev split has no unread `natural` sentence left (note of 2026-12-10), and the test split holds 34, each 200 characters or shorter.

- **A second look clears nothing.** A run of a candidate over a dataset whose answers were read before its prompt was written is a second look. Whatever its report prints, it unblocks no release. `FeedbackReport` cannot tell one from a first look, so the run's ticket says which it is.
- **A candidate earns a first look with a second look.** `sentence-feedback-3` runs over `jfleg-v2` first, with every parameter of #2586's run; its most is 58 requests and 53 158 tokens. Only a candidate whose second look shows at most 4 missed, at least 28 good corrections and at least 14 of the 18 left alone is run over new sentences.
- **`jfleg-v3` is the next first look**, built as section 4 builds `jfleg-v1`, each sentence 200 characters or shorter, in the file's order: the next 40 sentences of the dev split that all four references change, `dev-108` to `dev-156`, labelled `corrected`, and the first 20 sentences of the test split that none changes, `test-23` to `test-392`, labelled `natural`. An id of the test split is `test-<line>`. Its ticket is filed only after a second look earns it.

The bar over `jfleg-v3`, stated before its run (ADR 059, A1), is section 4's:

| Count | The bar |
|---|---|
| **Missed** | at most 4 of the 40 |
| **Good corrections** | at least 28 of the 40 |
| **Left alone** | at least 14 of the 20 |

The grader and the three numbers do not change. Six corrections of #2586's run tie with their sentence, and a tie graded good would have read that run as cleared: a bar moved toward a candidate after its answers were read measures nothing.

*Every request saved*, rule 4, stands: 512 completion tokens and `low`. Groq refused 3 of the 69 requests sent with `sentence-feedback-2`, and the record keeps nothing that says why; no answered request passed 269 completion tokens.

With a 743-byte template the most over `jfleg-v3` is 60 requests and 54 957 tokens, under section 5's 55 000; a template of 745 bytes passes it.

The test split's 548 sentences that every annotator changes stay unread, for section 4's later and larger measurement. After `jfleg-v3` it holds 14 unread `natural` sentences.

This supersedes section 4's *The test split is left unread* for the 20 `natural` sentences of `jfleg-v3` alone, and the last paragraph of the note of 2026-12-10, whose decision this is. Context's *509* sentences of 200 characters or shorter is 510 by the rebuild (#2585). Everything else stands.

## Note (2026-12-25): Groq's day is 100 requests, and its minute 10

Groq's `x-ratelimit-limit-requests` header now states 100 requests a day for `openai/gpt-oss-120b`, where the row said 1 000: #2616's run of 2026-12-25 stopped at its first answer with `StaleLimits`, one request spent. Groq's rate-limits page (https://console.groq.com/docs/rate-limits, read 2026-12-25) lists 10 requests a minute, 100 a day, 8 000 tokens a minute and 200 000 a day. #3356 sets the row of `ProductionLimitTable.kt` to those four; the bytes per token stay 2.

The page did not say which plan its table is for. The headers confirm only the day's requests and the minute's tokens, so the 10 requests a minute and the 200 000 tokens a day rest on the page alone, and no answer can show them stale.

This supersedes two cells of section 5's table, *Of Groq's day for `openai/gpt-oss-120b`*. The counts themselves do not change:

| Bound | Count | Of Groq's day |
|---|---|---|
| One player | 20 requests | 20 % of its 100 requests |
| The game | 30 requests | 30 % of its 100 requests |

The two token rows of that table stand.

What the new numbers change:

- **Requests now bind a day that has a run in it.** #2616's run is 58 requests at its most, and with the game's 30 that is 88 of the 100. Hello shares the organization, and the limit is a ceiling over all its projects, so 12 are left for Hello. A second start of that size does not fit the same day, though section 5 bounds a day's runs in tokens alone. This note sets no bound in requests: the owner starts every run and is the one who counts.
- **A run is paced at 10 requests a minute** by `MinutePacer`, which reads the row. #2616's run does not feel it: at about 900 tokens a request, the 8 000 tokens a minute already hold it to 8. `CommittedSentenceFeedbackTest` admits that run under its cap of 60 requests and 55 000 tokens and holds it to at most 10 a minute.
- **`serve` keeps its cap of 30 requests and 45 000 tokens**, which is inside the row's day. It paces nothing: an 11th request inside one minute is still sent, Groq answers 429, and the player reads `SentenceFeedbackUnavailable`, as section 5 has it for a request the minute cannot hold. With the old row, `serve` would have failed every answer that stated 100 requests a day as `StaleLimits`.

Everything else stands.

## Note (2026-12-27): the phone will say whether a sentence is right and hold the correction back, and one last run decides it

`sentence-feedback-3` did not clear the bar over `jfleg-v3` (#3361: 1 missed, 25 good corrections, 17 left alone). It is the third candidate to fall short on the second count alone: 17, 24 and 25 where 28 are asked. The runs are written up in `docs/ai/5-sentence-feedback-3.md`. The owner delegated what follows (#3368).

**The decision is a new measure, and it comes with a smaller promise. The learner is told whether a fluent speaker would say their sentence. The corrected sentence is not shown. The bar then holds three counts of the kind, which is what is shown, and one run over unread sentences reads them. If that run falls short, the feature is parked.**

### Why the correction goes

- **The second count does not guard what it was written to guard.** Section 4 says it guards the player *from a wrong correction*. *Closer* is a distance to a human's sentence, and a correction can move closer and still be wrong. In the run that met all three counts (#2616), `dev-60` was answered *he took it upon himself to narrowed his research*: the learner had written *to narrow*, all four annotators keep it, and the correction counts as good. At least six of that run's 28 good corrections leave or add a fault that no annotator let stand.
- **The kind has held on every first look.** Of 120 sentences that all four annotators change, three candidates answered `corrected` to 96, `unclear` to 20 (10, 4 and 6) and `natural` to 1, and Groq refused 3. They left 52 of 58 right sentences alone. Each met the first count and the third.
- **A claim nothing measured is not made** (section 1, on the word's use). The kind is measured against people's labels. That a correction is right is measured by nothing here, so it is not shown.

What the learner loses is real: they asked for the sentence corrected, and they get *not like this* and try again. What they keep is the answer they can act on without judging English: this sentence can be said.

### The measure

- **What a run grades does not change**: the answer as it leaves `AnswerSentence`, under section 4's reading, against JFLEG's human labels. A model's mark is still never a label.
- **A correction is graded by the same rule**, `isCloser`: strictly fewer edits to a reference than the sentence has. Its count is still printed and has no threshold. **No number of good corrections shows a correction to a player.** That needs a measure of whether a correction is right, checked against people's judgments of corrections, and a note of its own.

The bar over `jfleg-v4`, stated before its run (ADR 059, A1):

| Count | The bar |
|---|---|
| **Missed**: labelled `corrected`, answered `natural` or not answered | at most 4 of the 40 |
| **Caught**: labelled `corrected`, answered `corrected` | at least 28 of the 40 |
| **Left alone**: labelled `natural`, answered `natural` | at least 11 of the 14 |
| **Good corrections** | reported, no bar |

- **The first number is section 4's.** A candidate that misses one error in five clears it about 8 % of the time.
- **Caught keeps the guard against `unclear`.** Good corrections held it too: an `unclear` answer to a wrong sentence counted against the 28. Without it a candidate that answered `unclear` to all 40 wrong sentences and `natural` to the right ones would clear, and tell the learner nothing about a wrong sentence.
- **Its 28 is section 4's second number, kept and not chosen anew.** It was written with the three earlier answers known, 30, 33 and 33 `corrected` of 40, and all three pass it. It is still looser than the count it replaces, since any correction counts, the ones that change what was not wrong among them. A candidate that catches six in ten clears it about 13 % of the time, and one that catches eight in ten about 96 %.
- **The third is section 4's 14 of 20 over fewer sentences, rounded against the candidate**: 7 in 10 of 14 is 9.8, so 10 would do, and 11 is asked. One that leaves half of the right sentences alone clears it about 3 % of the time, and one that leaves nine in ten alone about 96 %.
- **One kind for everything fails**: `natural` the first count, `unclear` the second, `corrected` the third.

**This measure was chosen after three misses, and it stops asking for what was missed**, that 28 corrections be closer. That is the objection to it. The answer is that the correction leaves the screen with that demand, and what stays on the screen, the kind, keeps every number it had: a bar that kept the correction and lowered 28 would be the bar moved toward the candidate. No finished run is regraded, and none clears by this note.

Added 2026-12-27: *keeps every number it had* says too much. The kind keeps the 4 and the 28, and a share no lower for Left alone, 11 of 14 where it was 14 of 20. The 28 is the same number over another count: it counted good corrections, and it now counts `corrected` answers.

### The sentences and the run

- **`jfleg-v4` is built as section 4 builds `jfleg-v1`**, each sentence 200 characters or shorter, in the file's order: the next 40 sentences of the dev split after `dev-156` that all four references change, labelled `corrected`, and the last 14 sentences of the test split, after `test-392`, that none changes, labelled `natural`. The labels are the annotators'. The dev split holds 390 such unread sentences. The test split's sentences that every annotator changes stay unread.
- **The candidate is `sentence-feedback-3`, unchanged**, with every parameter of #3361's run. It still writes a correction: a prompt that did not ask for one would be a new candidate, and a correction that reads as its sentence leaves as `natural`, which is part of the answer the run grades. Its second look (#2616) met the three counts, with 35 caught, and no answer to a `jfleg-v4` sentence exists, so this is a first look.
- **Its most is 54 requests and at most 52 812 tokens**: 743 bytes of template less the 12 of `{{sentence}}`, with 200 one-byte characters, is 931 bytes, 466 tokens at 2 bytes a token, and 512 more for the answer, 978 a request. The dataset's ticket pins the exact figure. The cap stays 60 requests and 55 000 tokens. With the game's 30 requests, 84 of Groq's 100 a day are spoken for, and Hello has 16.
- **One finished run.** A start that stops at a failure is no measurement and may be started again. A finished run is not. After it JFLEG has no unread `natural` sentence, so this corpus gives no first look after it.

### The slices, in order

None is filed by this note.

1. **The dataset** `jfleg-v4`, its README lines, and the test that pins the run's most.
2. **The report**: `FeedbackReport` clears on Missed, Caught and Left alone, 4, 28 and 11, and prints two counts with no bar: good corrections, and `unclear` answers to `corrected` examples. `.claude/rules/ai-architecture.md` follows.
3. **The owner's run**, once, after 1 and 2. Its comment says *cleared* or *not cleared*.

Cleared:

4. **The correction stays on the server.** The api answers `corrected` with no `correction`; the contract, `openapi.json`, Hono, `apps/backend` and the phone change together, since the phone's client is generated from `openapi.json`. The service's wire and the stored row keep the correction. The phone's line for `corrected`, *A fluent speaker would say:*, becomes one that says a fluent speaker would not say it that way and invites another try. The copy reviewer settles it in both languages.
5. **`serve` names `sentence-feedback-3`** in `apps/ai/Dockerfile`, with the run as its evidence.
6. **The owner's release** (#2425), only after 4 is on the owner's phone.

Not cleared: **the feature is parked**, and one slice takes the link off the phone. The route, the table, the service without its key and the four datasets stay. What reopens it is a set of sentences labelled by people that no candidate has answered, right sentences among them.

### What the phone draws until then

In a lesson's *Out loud*, once the word's sentence is shown, the phone draws the link *Write your own sentence* (`OwnSentencePractice` in `OutLoudPart.kt`; the practice opened from Review has none). It opens the notice, the field and *Check my sentence*. With no `GROQ_API_KEY` the service fails `KeyMissing` before it calls Groq, the api answers `SentenceFeedbackUnavailable`, and the phone says: *The check is not available now. Your sentence was not checked. Try again later.* The request is stored and counts against the player's 20.

**It stays so until the run of slice 3 is read, and no longer.** The link leads nowhere today and *try again later* promises too much, but one run settles it, and taking the link out to put it back is two changes to the phone. Either end of the run closes it: slice 4 to 6, or the slice that removes the link.

### The two other answers

- **A fourth candidate under the same measure.** It might well clear: it needs three more, and 11 of the 15 sentences without a good correction in #3361's run are ones a prompt could reach. But luck is near too, since a candidate whose corrections are good 26 times in 40 clears 28 about 31 % of the time, and a fourth try is a fourth draw. And the count, met, still lets `dev-60` through. It would spend the last 14 `natural` sentences to show a correction nobody has shown to be right.
- **Parking now.** It is the cheapest answer and leaves nothing to trust wrongly. It also drops an answer that three first looks support, on human labels, for want of one run. It is what happens if that run falls short.

And two measures that were weighed:

- **A model, or a rule, that lets in sound corrections far from the references.** It repairs one side of the count, the side that favors the candidate, and leaves `dev-60` counted as good. Two Claude sessions read the same four corrections of #3361's run, `dev-117`, `dev-119`, `dev-135` and `dev-143`. One called all four sound and the other two of them: `dev-119` keeps *when I go to travel*, and `dev-143` keeps *three persons*, which all four annotators change. The owner cannot settle that, and no set of human judgments here checks the model that would.
- **A tie counted as good.** It would admit `dev-134`, *it would be better on one way or the other one*, and `dev-107`, which keeps the one error all four annotators repair.

### What is amended

- **Section 1**: a `corrected` answer is drawn as its kind alone. *The one text of the model the player reads* is then none.
- **Section 4's bar**, for the run over `jfleg-v4`: the table above. The bars of `jfleg-v1` to `jfleg-v3` stand as the bars their runs were read against.
- **The note of 2026-12-11**: its *After `jfleg-v3` it holds 14 unread `natural` sentences* is where `jfleg-v4` takes them. Its rule on second looks stands, read with this note's three counts.
- **PRD S26 and `CONTEXT.md`** (*Sentence feedback*), in this pull request.
- **Slice 4 of this note**: `apps/backend` does not change with the others. It is practice, no client calls it, and it may lag (ADR 069, amendment of 2026-12-20), so it goes on answering the correction until it catches up.

Until slice 4 lands, the code and the rule files go on saying what trunk holds. Everything else stands.
