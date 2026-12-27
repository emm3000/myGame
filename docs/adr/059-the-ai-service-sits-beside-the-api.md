---
status: proposed, the models narrowed to free tiers, the cap counted in requests and tokens and the key replaced by one for each vendor by the amendment of 2026-12-02, offline drafting of later frames admitted behind a measured judge by the amendment of 2026-12-03, the first drafting run admitted with no judge, behind the content gate and the owner's marks, by the amendment of 2026-12-23, phase 3 decided and section 9 answered by ADR 062, amendment of 2026-12-03: the service is deployed and answers the api for sentence feedback, its principle that Townword is never rewritten reversed for practice alone, since Hono stays in production (ADR 069, amendment of 2026-12-20), section 3, A6 and B5 amended by ADR 072 for its first version: a call's text reaches Groq's free plan alone, and a run on `openai/gpt-oss-20b` is held by that model's own day
date: 2026-12-01
---
# The AI service sits beside the api

## Context

The owner is learning AI engineering through backend work in Spring
Boot and Kotlin, with Townword as the portfolio, as ADR 034 kept the
native clients a portfolio and a way to learn each platform. The
roadmap the owner agreed on 2026-12-01:

| Phase | What it builds | Calls a model |
|---|---|---|
| 1 | The Anthropic API called from Kotlin with no framework, structured output, then a Spring Boot 4 service with its HTTP client, its config and its secrets | from the owner's machine |
| 2 | Evals of the content review: a hand-labelled dataset, code graders and a judge validated against the owner's labels | from the owner's machine |
| 3 | A sentence judge the api calls, with Spring AI, service-to-service auth, timeouts, a queue | at runtime, for a player |
| 4 to 6 | Retrieval with pgvector, a conversation agent, production hardening | at runtime |

And the principles agreed with it:

- AI is the core and Spring is the vehicle.
- Townword is never rewritten: the service sits beside the Hono api.
- The game stays server-authoritative: a model's output passes evals
  and is stored; it never decides state live and never runs inside a
  transaction.
- Every phase ends with a write-up in English, with numbers.

Phase 3 is the first runtime model call. A later ADR amends PRD row N5
and ADR 037 before it ships. This ADR decides what phases 1 and 2 need
and what every later phase inherits.

What trunk holds, checked at `7a83c8899`:

- **No model runs anywhere the game runs.** ADR 037, Generation: *The
  api and CI hold no model key and call no model*. N5: learning content
  is *drafted offline, never generated at runtime*. No workflow under
  `.github/` names a model or a model key.
- **A Kotlin server was decided once and undone.** ADR 033 moved the
  whole stack to Kotlin. ADR 034 superseded it before anything was
  built: *The server stays in TypeScript on Vercel*, a Kotlin server
  being *a rewrite of a working api for nothing*.
- **One Gradle project already lives outside the pnpm workspace.**
  `apps/android` holds no `package.json`, because `pnpm-workspace.yaml`
  takes every `apps/*` directory with one as a package
  (`apps/android/CLAUDE.md`, Gotchas). It reads the TypeScript side
  only through files: `apps/api/openapi.json`, the catalog's generated
  `strings.xml`, the projection cases, the art and the design tokens
  (`.github/scripts/android-changed.sh` lists them).
- **Its gate is its own leg.** `pnpm gate` is JavaScript only, and
  `biome.json` excludes `apps/android`. CI's `android` job runs the
  Gradle leg, and only when `changes` prints `true`. Branch protection
  requires `gate` alone (`.claude/rules/github-workflows.md`).
- **Any path that is not `docs/`, a `.md` file or `apps/android/`
  deploys production** (`.github/scripts/needs-deploy.sh`).
- **The learning content is files**: under
  `apps/api/content/lessons/`, 67 lesson files, `words.json` with 335
  entries, `texts.json` with 8 texts, `grammar.json` and
  `curriculum.json`. The directory is CC BY-SA 4.0, Townword's glosses,
  frames and definitions included (ADR 037, Licence).
- **The content gate is TypeScript**: a Vitest suite under
  `apps/api/src/content/gate/`, ten check modules in `checks/`, over
  the content `readGateContent(directory)` reads from a directory.
- **The content review (ADR 037, check 7) is a Claude Code session.**
  An opus:high reviewer that drafted nothing validates each content
  pull request (`docs/agents/multi-session.md`). It blocks a frame for
  one of five causes: gap fit, card sense, unadmitted structure, anchor
  frame copy, not speech (`docs/agents/peer.md`, Content).
- **What it reads is the frame worksheet.** `pnpm --filter @mygame/api
  content:worksheet <base words.json>` prints one row per frame absent
  from the base: the word, the frame, the `es` gloss, the definition,
  the anchor frame, the gap filled with each other word of the lesson,
  and an empty mark (`frameWorksheetOf.ts`). It prints a Markdown
  table, for a pull request's body.
- **Nobody has measured that review.** A merged content pull request
  carries the sheet as fresh subagents marked it, and a comment with
  the reviewer's count (#2073: *0/25 frames blocked*). Both are a
  model's marks. No frame carries the owner's.
- **Every town mutation locks two rows**: `mutateTown` locks the
  player's row, then the town's (`apps/api/CLAUDE.md`, Gotchas). N4
  makes each mutation one transaction, N2 keeps the api at zero CPU
  with no requests, and W7 admits no job runner without a measurement.

What the sources say, read on 2026-12-01:

- Spring AI 2.0.0 went GA on 2026-06-12, *designed to be used with
  Spring Boot 4.0 / 4.1 and Spring Framework 7.0*. Its reference
  documents two evaluators, `RelevancyEvaluator` and
  `FactCheckingEvaluator`, and no tooling for a dataset or for
  validating a judge.
- Spring Boot's current reference, for 4.2.0, requires Java 17 or
  later and Gradle 8.14 or later, or 9.x. `apps/android` builds with
  Gradle 9.9.2, Kotlin 2.4.21 and a JVM 17 target.
- Anthropic publishes a Java SDK, `com.anthropic:anthropic-java`, for
  Java 8 or later, which reads `ANTHROPIC_API_KEY`. Kotlin calls it as
  any JVM library.
- A Messages response reports its `usage` in input and output tokens.
  The Message Batches API halves both prices and finishes most batches
  in under an hour. A Console workspace takes a spend limit of its own.
- Prices per million tokens, input and output: Claude Opus 5.5, $4 and
  $20; Claude Sonnet 5.5, $2 and $10; Claude Haiku 5.5, $0.10 and
  $0.50 for prompts up to 100 000 tokens, $0.50 and $2.50 above.
- Vercel Functions list no JVM runtime. The Container runtime runs any
  image, is *available in Beta on all plans*, and scales a function
  down after 5 minutes without traffic in production.
- Two counts of AI-engineer job posts name Python in 71 % and 82.5 %
  of them, TypeScript in 13 % and 23.4 %. The one that counts Java
  finds it in 10 %; neither counts Kotlin.

## Decision

**The AI service is `apps/ai`: a Spring Boot and Kotlin Gradle project
of its own, outside the pnpm workspace and beside the Hono api. It is
hexagonal, as the backend is. In phases 1 and 2 it opens no port and
holds no game state: the owner runs it as a command over files. The api
and CI go on holding no model key and calling no model.**

### The words

They name the service's own code, never a game rule. *Review* stays
the game's word, one answer to a due card: the check on a pull request
is always the *content review*.

- **AI service**: the Gradle project `apps/ai`.
- **Candidate**: what an eval measures, a prompt at one version run on
  one model. Not *subject*, which the content gate's grammar checks
  use (`subjectPronouns.ts`).
- **Example**: one input to a candidate, stored with the text it was
  labelled on. Not *case*, which the projection's fixtures use.
- **Label**: the owner's own verdict on an example. A model's mark is
  never a label.
- **Dataset**: a named, versioned set of examples with their labels.
- **Grader**: what scores a candidate's answer against a label. A
  **code grader** is a function. A **judge** is a model, trusted only
  as far as its agreement with the labels has been measured.
- **Run**: one candidate over one dataset under one stated cap.

No `CONTEXT.md` term changes. The slice that creates `apps/ai` adds a
section *The AI service* there with these words, as *The Android
client* holds the client's.

### 1. It lives in `apps/ai`, outside the pnpm workspace

- **`apps/ai` is a Gradle project with its own wrapper and its own
  `gradle/libs.versions.toml`**, every version exact. Its root project
  is `myGame-ai` and its base package `com.emm.mygame.ai`: the repo
  keeps the identifier `myGame`.
- **It never holds a `package.json`**, for the reason `apps/android`
  holds none.
- **It shares no build with `apps/android`.** Two builds, two version
  catalogs. The client's build carries AGP, Compose and Robolectric,
  and the two legs must run and fail apart.
- **Nothing in the workspace imports it and it imports nothing of the
  workspace.** It reads files (section 4). From phase 3 the api reaches
  it over HTTP alone, never through a shared module.
- **Phase 1 pins a Spring Boot line the stable Spring AI names**, so
  phase 3 adds Spring AI without a Spring Boot upgrade in the same
  slice.

### 2. It is hexagonal, in two modules

**`:domain` is pure Kotlin and depends on the Kotlin standard library
alone. `:app` is the Spring Boot application: the adapters and the
composition root.** The compiler is the leak check: `:domain` cannot
import what it does not depend on. This is `packages/domain` beside
`apps/api`, in one build.

What carries over from `.claude/rules/architecture.md`:

- **Feature first, then the layer** (ADR 052, ADR 054): a package is
  `com.emm.mygame.ai.<feature>.domain`, `.application` or
  `.infrastructure`. `:domain` holds the first two, `:app` the third.
- **A feature is named for what it does for Townword**, `contentreview`
  first, never for a technique (`llm`, `rag`, `agent`) or a vendor.
- **A use case is one class with a constructor and one `execute`**, and
  it never imports another use case.
- **A port is an interface in its feature's `domain` package.** The
  model is behind one. A use case never sees a vendor's type, an HTTP
  status or raw model text: the adapter answers a parsed value or a
  failure.
- **A failure is a member of one sealed interface, never a thrown
  exception**: the provider unreachable, a rate limit, a refusal, an
  answer that fails its schema, a cap reached.
- **Time is injected**: a use case takes the clock, and nothing in
  `:domain` reads the wall clock.
- **Only the composition root constructs an adapter.** Spring scans
  nothing: a `@Configuration` class builds every use case and adapter
  by calling its constructor, and no class of `:domain` carries a
  Spring annotation, since it cannot.
- **No comments, explicit types, English names**:
  `.claude/rules/kotlin-style.md`, `naming.md` and `principles.md`
  bind `apps/ai` as they bind `apps/android`.
- **Tests name a rule in a sentence and pass fakes, never mocks**, as
  `.claude/rules/android-testing.md` asks of the client; the service's
  own rule file says it for `apps/ai`.

What is the service's own:

- **A prompt is data, as content is (N5).** It is a file of `apps/ai`
  with an id. A changed prompt is a new id, never an edit under an old
  one.
- **Every stored answer of a model names its model id and its prompt
  id.** A number in a write-up names both, with the dataset's version
  and the commit.
- **Phase 3's Spring AI adapter is a second adapter of the same port.**
  The phase 2 suite then measures one against the other.

What does not carry over: zod and `packages/contracts`, lazy
evaluation, the api's feature order, Biome and
`scripts/mygame-structure-check`. The service holds no resource, no
queue of the game and no game rule.

### 3. In phases 1 and 2 it opens no port

**The service is one Spring Boot application that starts, runs one
command and exits. It starts no web server.** The command line is its
only driving adapter until phase 3 adds HTTP, and the use cases do not
change when it does.

- The api has no URL to call, so N2, N5 and ADR 037 hold with nothing
  to enforce.
- No port is open, so there is nothing to authenticate and nothing to
  deploy (section 8).
- **It never reads or writes the game's database, in any phase.** It
  takes no `DATABASE_URL` of the game. If a phase needs storage, the
  service gets a database of its own.
- **No player's data reaches a model before the later ADR.** Phases 1
  and 2 send committed content and the owner's labels, both already
  public in this repository.
- **A test calls no model.** The gate's tests pass a fake of the
  model's port; the HTTP adapter is tested against a stub on the
  machine. A run is never a test, and never part of a gate.

### 4. It reads Townword through files the api prints

**One direction, through files: the api side prints, `apps/ai` reads.
No Kotlin parses the lexicon's files to rebuild what TypeScript already
computes, and no gate check is written twice.**

- **A dataset is a snapshot.** An example holds the text it was
  labelled on, with where it came from: the word's id and the commit.
  A run reads `apps/ai` alone, so a later edit of `words.json` changes
  no labelled example, and one commit reproduces a run.
- **An example of the content review is a worksheet row**, the input
  the reviewer already reads. Building a dataset takes rows from the
  frame worksheet. Before the first phase 2 dataset, a ticket adds a
  machine-readable output of those rows to `apps/api`, beside the
  Markdown table. Each row carries its word's id, which the table
  leaves out, and the command takes a content directory, as
  `readGateContent` does, where today's reads the shipped one alone.
  The api owns that shape, and `apps/ai` parses it at its edge into
  its own types.
- **The label's vocabulary is check 7's**: `ok`, or one of the five
  causes of `docs/agents/peer.md`.
- **Defects are real and seeded.** Shipped frames passed the content
  review, so most real rows are `ok`. A seeded defect is written into
  the dataset and never into `apps/api/content/`.
- **The gate's verdict is printed, never recomputed.** Where an
  example needs it, to keep a row the gate already refuses out of the
  reviewer's dataset or to grade a seeded defect by code, a command of
  `apps/api` prints the gate's failures for a content directory, and
  the example stores them. That command does not exist yet. Its ticket
  is TypeScript, under `pnpm gate`, and is filed only when a seeded
  example first needs it.
- **A dataset that copies learning content carries the content's
  licence**: a `LICENSE.md` beside it, CC BY-SA 4.0, as
  `apps/api/content/lessons/` carries one.
- **The service measures the content review and does not replace it.**
  Check 7 stays as ADR 037 wrote it. A result that argues for changing
  it is a docs ticket.

### 5. Its gate is its own leg

- **`pnpm gate` stays JavaScript only**, as ADR 034 left it. The AI leg
  is Gradle, run in `apps/ai` with `taskpolicy -c utility`, as the
  Android leg is: detekt, the tests, the build. Its exact command is
  written once, in its row of `.claude/rules/verification.md`, by the
  slice that creates the project.
- **CI's `ai` job is a job of `ci.yml`, never a second workflow.** It
  runs only when `changes` says an AI input changed. Those inputs are
  one list in one script, as `android-changed.sh` is the one list of
  Android's: `apps/ai/` to start, and any file from outside that a test
  of `apps/ai` reads.
- **It is not a required check**, as `android` is not. Review reads a
  red one.
- **It holds no secret and calls no model.**
- **A change under `apps/ai/` deploys nothing.** The path joins the
  docs-only rule of `needs-deploy.sh`.

### 6. The key

- **The model key is read from one environment variable,
  `ANTHROPIC_API_KEY`, by one adapter.** It is never in a file under
  the repository, a Gradle property, a Spring property with a default,
  a command-line argument or a log. A run with no key stops at its
  start and names the variable, never a value.
- **It reaches one process.** One script, `scripts/mygame-ai-run`,
  starts every run: it reads the key from the owner's secret store
  into its own environment, never from a shell profile every session
  inherits, and then replaces itself with the bounded run (section 7).
- **It is a key of this project alone, in a workspace of its own**, so
  the provider's spend limit bounds it apart from everything else the
  owner runs.
- **CI holds no model key.** A run in CI, a scheduled one included,
  needs the owner's word and the amendment of ADR 037 first.
- **The api holds no model key** until the later ADR.
- **A check holds both, not review alone.** The slice that creates
  `apps/ai` adds one check to `scripts/mygame-structure-check`, which
  the root `gate` script already ends in. It searches only where the
  key is forbidden, `apps/api/`, `apps/web/`, `apps/android/`,
  `packages/` and `.github/`, for the name `ANTHROPIC_API_KEY`, and
  fails on any hit. It does not search `apps/ai/`, `scripts/` or the
  docs, where the adapter, its test, the script, its test and this
  ADR name the variable.
- **Until the owner answers open question 3, only the owner starts a
  run that calls a model.**

### 7. What a run may cost, and the owner's machine

**A run states its cap in dollars on its command and refuses to start
without one.**

- **Before the first call it prints the most it can spend, and over
  the cap it does not start.** That sum counts every model call the
  run can make: the candidate's call on each example, the judge's call
  on each answer, and every retry of either. Each call is priced at
  its whole prompt and its `max_tokens` of output.
- **A prompt's tokens are counted, never guessed.** The provider's
  token counting endpoint, `count_tokens`, counts each prompt for the
  model that will read it. Before the run, a judge's prompt is counted
  with the candidate's answer at its `max_tokens`; before it is sent,
  it is counted as it is.
- **Both prices are the dearest the request can incur.** The input is
  priced as a cache write where the run caches, 1.25 or 2 times the
  base price. Input and output take the tier the counted prompt falls
  in: Claude Haiku 5.5 charges five times as much for both above
  100 000 prompt tokens. The prices come from a dated table the
  service holds as data; a model absent from it is refused.
- **Retries are counted in one place.** The adapter turns off the
  SDK's own, 2 by default on a 408, a 409, a 429, a 5xx or a
  connection error, and the run's config holds the one retry count the
  sum multiplies by. A retry is paid for, so an unbounded one is
  unbounded spend.
- **One request bills one model.** The adapter never sends
  `fallbacks`, which would run a second model inside the request at
  that model's prices. A refusal is a failure, as section 2 lists it.
- **During the run every request is reserved before it is sent.** The
  run sets a request's most against the cap and sends it only if it
  fits. Checking and reserving are one atomic step on one integer
  count of micro-dollars, a lock or a compare-and-set, so two requests
  cannot both take the last of the cap. When the response's `usage`
  arrives, the run gives back the difference. A request that ends with
  no `usage`, a timeout or a dropped connection, keeps its whole
  reservation, since the provider may still bill it. So requests in
  flight together cannot pass the cap, and the count never runs under
  the bill.
- **A run the cap stops is a failure of the sealed interface**, and
  its report says it is incomplete.
- **Concurrency and each request's timeout are bounded numbers** in
  the run's config.
- **`java` is the direct child of `/usr/bin/timeout -k 1 <seconds>`.**
  `scripts/mygame-ai-run` ends in `exec /usr/bin/timeout -k 1 <seconds>
  java -Xmx<size> -jar <the built jar>`, so nothing stands between the
  bound and the JVM. Never `./gradlew bootRun`: a Gradle daemon
  outlives the command that started it, and a JVM Gradle forks is the
  daemon's child, outside the group the bound kills.
- **After a run, `ps` proves it dead** before the work closes, as the
  owner requires of every process that can loop or grow.
- **The whole record of a run is written outside git**: each
  example's answer, its tokens and its latency. The write-up quotes
  the failures it analyses and commits its numbers.
- **A write-up is `docs/ai/<phase>-<slug>.md`.**

The order of magnitude, at the prices above. A candidate over 200
examples of 2 000 input and 1 000 output tokens reads 0.4 and writes
0.2 million tokens: $5.60 on Claude Opus 5.5, $2.80 on Claude
Sonnet 5.5, $0.14 on Claude Haiku 5.5, and half of each through the
Message Batches API. A judge on Claude Sonnet 5.5 that reads 2 500 and
writes 500 tokens per answer adds $2.00. So an Opus candidate with
that judge spends $7.60 when nothing is retried. With `max_tokens` at
those 1 000 and 500, no caching and 2 retries allowed, the sum the run
prints before it starts is three times that, $22.80; a larger
`max_tokens` or a cache write raises it. A cap of $6 would pass a
check that counted the candidate alone. The run's own sum replaces
this one.

### 8. Deployment waits for the later ADR

**Nothing is deployed in phases 1 and 2.**

- Nothing calls the service, and a run starts on the owner's machine.
- A deployed service would hold a model key on a host, which is the
  line ADR 037 draws and the later ADR has to move.
- Where it runs depends on what phase 3 decides. Production is two
  Vercel projects (ADR 031), and Vercel runs a JVM only through its
  Container runtime, in beta, which scales a function down after 5
  minutes without traffic. A host is chosen with the service's measured
  start time and memory in hand, not before the service exists.

### 9. What the later ADR owes

Before phase 3 ships, one ADR settles, each against this repository's
rules:

- the amendment of N5 and of ADR 037's *call no model*;
- how the api proves itself to the service, and the service's host;
- that a model's answer is stored once, with its model id and prompt
  id, and never recomputed on a read;
- that no model call runs inside `mutateTown`'s transaction (N4);
- where the wait lives so the player never waits, against N2 and W7;
- what the game does when the service is down, as a member of
  `DomainError`;
- what a player is told before a sentence they wrote is sent to a
  third party.

### What the first slice edits

This ADR edits none of them. The slice that creates `apps/ai` does, in
its own pull request:

| Where | It says | It becomes |
|---|---|---|
| `CLAUDE.md`, Workspace | *Beside them, `apps/android` is a Gradle project outside the pnpm workspace* | `apps/android` and `apps/ai` are; `apps/ai` is the AI service (ADR 059), with its own `CLAUDE.md` |
| `CLAUDE.md`, Workspace, the diagram | five lines, the pnpm packages | the same five, and under them one sentence: `apps/ai` imports nothing of the workspace and nothing imports it; it reads files the api prints |
| `CLAUDE.md`, Stack | web, api, persistence, production | and *AI service: Spring Boot on Kotlin, never deployed until its ADR (ADR 059)* |
| `CLAUDE.md`, Commands | the Android leg | and the AI leg, with `taskpolicy` |
| `CLAUDE.md`, Detailed rules | eleven rows | a row for a new `.claude/rules/ai-architecture.md`: the two modules, the model's port, the tests, the key, a run's bounds |
| `.claude/rules/kotlin-style.md` | paths under `apps/android/` | and under `apps/ai/` |
| `.claude/rules/verification.md` | no row | a row for `apps/ai`: its leg; for a run, its cap, its `timeout` line and its `ps` |
| `.claude/rules/github-workflows.md` | `ci.yml`'s jobs; the docs-only rule | the `ai` job; `apps/ai/` in the docs-only rule |
| `.github/workflows/ci.yml`, `.github/scripts/` | `changes` prints `android` | it prints `ai` too, from the one list of AI inputs |
| `.github/scripts/needs-deploy.sh` | `docs/* \| *.md \| apps/android/*` | and `apps/ai/*` |
| `biome.json` | `!apps/android` | and `!apps/ai` |
| `scripts/` | no script starts a model | `mygame-ai-run`, the one way a run starts, with its `test-mygame-ai-run` |
| `scripts/mygame-structure-check` | nothing looks for a model key | one check: `ANTHROPIC_API_KEY` named under `apps/api/`, `apps/web/`, `apps/android/`, `packages/` or `.github/` |
| `CONTEXT.md` | no section | *The AI service* |

`naming.md` and `principles.md` already cover `apps/**`.

## Considered options

| | Teaches | Risk to the game | Fits the repo |
|---|---|---|---|
| Rewrite the api in Spring Boot | a JVM backend, no AI until parity | high: one cut of a working api | breaks ADR 034 |
| **A Spring Boot service beside the api (chosen)** | AI, on the stack the owner wants to be hired for | none in phases 1 and 2 | as `apps/android` does |
| AI inside the TypeScript api | AI alone | the lowest | natively: a port and an adapter |
| A Python harness | AI, in the language most posts ask for | none | a third toolchain |

- **Rewrite the api in Spring Boot and Kotlin.** ADR 034 already
  refused it. It is parity work on a working api that touches no AI,
  and *rebuild, never adapt* makes it one cut.
- **Python for the evals.** The honest alternative: the posts ask for
  it far more than for Java, and Spring AI's two evaluators leave the
  dataset, the graders and the judge's validation to be built by hand.
  It loses on the owner's goal, a backend role on Spring Boot and
  Kotlin, where a harness in a language the service does not use shows
  nothing of that stack. What it costs is in Consequences.
- **The model calls inside `apps/api`, in TypeScript.** The smallest
  change and no new project. It builds no Spring service, which is the
  vehicle the owner chose, and it would put a model key in the api
  before any eval exists.
- **A repository of its own.** ADR 001 keeps *one issue tracker* and
  counts what a second repository costs: a change that touches both
  sides *becomes two PRs that cannot be reviewed or reverted together*.
  The content, the content review and the write-ups live here. This
  ADR adds a reason of its own: the portfolio reads as one repository.
- **One Gradle build with `apps/android`.** One wrapper and one
  catalog, but every AI change would run the client's leg and every
  client upgrade would move the service.
- **One module, the layers as packages.** Less build. The leak check
  would be a script or a test; with two modules it is the compiler, as
  it is for `packages/domain`.
- **A plain Kotlin command with no Spring.** Enough for phase 2's
  arithmetic. It leaves config, secrets and wiring unlearned, and phase
  3 would rebuild the application around the use cases.
- **An HTTP service from phase 1 with no caller.** An endpoint nobody
  calls is an untested design and an open port to secure, and a run
  that outlasts a request needs the job runner phase 3 has not decided.
- **A run as a JUnit test behind a tag.** One mistaken task would spend
  money in a gate. A test proves the harness and a run measures a
  model.
- **Kotlin reads `words.json` and the lesson files itself.** It would
  write the worksheet's gap filling and the gate's checks a second
  time, and two implementations drift.
- **The model's marks as labels.** The merged pull requests hold
  hundreds of marked rows for free. A judge validated against a
  model's marks measures agreement between models, not correctness.
- **A cap in tokens.** Exact, and it needs no price table. The owner
  budgets in dollars and a write-up reports dollars.

## Consequences

- **The portfolio trades reach for fit.** Kotlin is absent from both
  counts of job posts and Java is in one post in ten. The owner chose
  the JVM segment knowing it, and the write-ups carry the method, which
  no language owns.
- **Phase 2 builds its eval tooling.** The dataset format, the code
  graders, the confusion matrix and the judge's validation are the
  service's own code, in `:domain`. That is what the phase is about,
  and its cost.
- **The candidate is not the reviewer.** Check 7's reviewer is a Claude
  Code session with tools and a repository to read. A run measures a
  prompt that carries the same five causes through the API. Every
  phase 2 write-up says so, and a number is never read as the session's
  own.
- **The labels are the owner's hours.** No example exists until the
  owner marks it, and nothing else in phase 2 can start before a first
  dataset does.
- **Up to two tickets land in `apps/api`**, both ordinary TypeScript
  under `pnpm gate`: the worksheet's machine-readable output, before
  the first phase 2 dataset, and the command that prints the gate's
  failures, only when a seeded example needs it.
- **The cap costs runs that would have fit.** A sum of every call at
  its most, times its retries, refuses a run whose real spend is a
  third of it or less. The owner raises the cap on purpose; the run
  never guesses.
- **A second Gradle build joins the repo**, with its own Kotlin, its
  own detekt config and its own CI job. The two builds' Kotlin versions
  move apart unless a slice moves them together.
- **A second dataset licence boundary appears.** `apps/ai/datasets/`
  is CC BY-SA 4.0 in a repository otherwise all rights reserved, as the
  lessons directory is.
- **The api and CI still hold no model key**, so ADR 037 and N5 stand
  unamended through phase 2. ADR 037's Generation admits a model
  called from code in one sentence: *Groq alone is admitted as an
  offline drafting script outside `apps/`*. That clause rules what
  drafts content, and the service drafts none: it measures the content
  review and writes no file under `apps/api/content/`.
- **The cap is only as good as the price table.** A price change makes
  it wrong until the table's date moves; the provider's spend limit is
  the bound that does not depend on it.
- **Leaving Spring rewrites `:app` and nothing else.** No use case, no
  grader and no dataset names it.

## Open questions

For the owner. Nothing above depends on the answers except where it
says so.

1. **Which models.** The candidate's and the judge's in phase 2, and
   whether a second vendor is measured. The model table of
   `.claude/skills/wave/SKILL.md` chooses who writes the code, not what
   a run calls.
2. **The budget.** A monthly ceiling and the spend limit set on the
   project's workspace. A run always states its own cap.
3. **Who starts a paid run.** The owner alone, which holds until
   answered, or a peer session inside the cap its ticket states.
4. **What phase 2 stores in Postgres.** The roadmap names
   Testcontainers. This ADR fixes only that it is never the game's
   database; a dataset and its labels read best as files in git.
5. **How public a run is.** The repository is public. A dataset and a
   write-up are committed; whether a run's whole record is published
   too is the owner's.

## Amendment (2026-12-02): free-tier models alone

Settled by the owner on 2026-12-02: **`apps/ai` calls only models a
vendor serves at no charge**, because the owner has no money to spend
on model APIs. No Anthropic key, no paid key of any vendor, no monthly
spend.

What stands and what this replaces:

| Where | Stands | Replaced |
|---|---|---|
| Context, the roadmap | phases 2 to 6 | phase 1 calls a free-tier model's HTTP API from Kotlin, with no vendor SDK |
| Context, the sources | Spring, Vercel, the job posts | the Anthropic SDK, the Message Batches API and the prices |
| Sections 1 to 5 and 8 | whole | nothing |
| 6. The key | every rule on where a key may never be | the variable, the keychain item, the workspace and its spend limit |
| 7. What a run may cost | the sum before the first call, the atomic reservation, the bounded JVM, the record | dollars, the price table, `count_tokens`, the worked example |
| 9. What the later ADR owes | every line | one line more (A6) |
| Open questions | 4 and 5 | 1 and 2 answered, 3 restated, 6 added |

What trunk holds, checked at `1b50e1bf3`:

- **The `run` feature of `:domain` counts money and nothing else**
  (#2311, #2314): `MicroDollars`, `PriceTable`, `ModelPrice`,
  `TokenPrices`, `LongPromptTier`, `PromptCaching`, `RunPlan.admit`,
  `SpendLedger` with its `Reservation`, and the six members of
  `RunFailure`.
- **Nothing on trunk can call a model.** No port of the model, no
  adapter, no run command, no prompt and no dataset exist.
- **The key is Anthropic's by name in two scripts** (#2310, #2307):
  `scripts/mygame-ai-run` reads `ANTHROPIC_API_KEY` from the keychain
  item `myGame-anthropic-api-key`, and `model_key_named` of
  `scripts/mygame-structure-check` searches for that one name. #2315
  is open: no key was created.
- **The owner already runs a free chain** in the Hello repo
  (`supabase/functions/_shared/providers.ts`): Groq
  `openai/gpt-oss-120b`, then Gemini `gemini-3.1-flash-lite`, then
  OpenRouter `minimax/minimax-m3:free`. A 429 cools a link down, one
  minute for Groq, until the next midnight in Los Angeles for Gemini,
  one hour for OpenRouter, and the request goes to the next link. ADR
  037 read the three links' terms on 2026-11-04 and turned the chain
  down for drafting.

What the sources say, read on 2026-12-02; every quote and URL is in
`docs/research/free-model-tiers.md`:

- **Groq's free plan serves four chat models.** Two are production:
  `openai/gpt-oss-120b` and `openai/gpt-oss-20b`, each at 30 requests
  a minute, 1 000 a day, 8 000 tokens a minute and 200 000 a day.
  `llama-3.3-70b-versatile` left the free plan on 2026-08-16.
- **Groq's limits are the organization's.** A project can only lower
  them, and its acceptable-use policy forbids a second account or
  organization made to pass them.
- **Groq counts no tokens before a request**: no endpoint, no
  tokenizer guidance. A response reports its `usage`, and its headers
  state the day's requests and the minute's tokens.
- **Groq *is not permitted to use Inputs or Outputs for training***
  (Services Agreement 4.2) and keeps no inference data by default.
- **Gemini's free tier serves no Pro-class model.** Google's upgrade
  table sends every free Flash model to `gemini-4-hydrogen`, stable
  since 2026-11-12; that it is the strongest free one is inferred from
  that table. No source compares it with `openai/gpt-oss-120b`.
  `gemini-3.1-flash-lite` shuts down on 2027-05-07.
- **Gemini's free limits are not published.** They *can be viewed in
  Google AI Studio*, signed in, per project. Its tokens per minute
  count input tokens, its day resets at midnight Pacific time, and a
  failed request still counts.
- **Gemini's unpaid tier trains on what it is sent**, and *human
  reviewers may read, annotate, and process your API input and
  output*.
- **Neither vendor pins a model.** Groq *may implement an automatic
  upgrade* of an id. Google's stable models *usually don't change*,
  and since 2026-12-01 `gemini-2.5-pro` is answered by
  `gemini-3.8-flash`.
- **Neither promises a repeated answer.** Groq's `seed` is best
  effort. Gemini ignores `temperature` from 3.6 Flash on, and thinking
  cannot be turned off on `gemini-4-hydrogen` or reasoning on
  `openai/gpt-oss-120b`.
- **OpenRouter's `:free` models share 50 requests a day** across all
  of them, 1 000 once the account has bought 10 credits.
  `minimax/minimax-m3:free` answers 404, as it did on 2026-11-04.
- **Cerebras, Mistral and GitHub Models serve no free API tier.**

### The words

Added to *The words* above, for the service's own code:

- **Vendor**: who serves a model over an API. Groq and Google today.
  *Provider* in sections 2, 6 and 7 above names the same thing. New
  text and code say *vendor* alone, as
  `.claude/rules/ai-architecture.md` does.
- **Free tier**: what a vendor serves at no charge to an account that
  cannot be billed.
- **Limit**: a vendor's bound on one model in one window: requests a
  minute, requests a day, tokens a minute, tokens a day.
- **Cap**: a run's own bound, as before. It is now a count of requests
  and a count of tokens for each model the run calls.

### A1. The models

**The first candidate runs on Groq and the first judge on the Gemini
API.**

| Role | Vendor | Model id | Requests a minute | Requests a day | Tokens a minute | Tokens a day |
|---|---|---|---|---|---|---|
| Candidate | Groq | `openai/gpt-oss-120b` | 30 | 1 000 | 8 000 | 200 000 |
| Judge | Google | `gemini-4-hydrogen` | 5 | 20 | 250 000, input tokens | none |

- **The candidate is `openai/gpt-oss-120b`.** It is a production model
  with a schema-bound answer (`json_schema`, `strict`), and its limits
  are published and stated back in each response. Its weights are
  open, Apache 2.0 (ADR 037), so the id names a model that exists
  beyond the vendor. Groq's terms are the one free tier here that
  trains on nothing: what phase 2 measures there is what phase 3 could
  send a player's sentence to.
- **The judge is `gemini-4-hydrogen`.** It is another vendor's and
  another family than the candidate, so a judge never grades its own
  kind. That it is the strongest model Google serves free is inferred
  from Google's upgrade table, and nothing read compares it with the
  candidate: the next rule is what settles whether it can grade.
- **Strong enough to grade is measured, never assumed.** A judge is
  *trusted only as far as its agreement with the labels has been
  measured*: before a judge's grade enters a write-up, a run of the
  judge alone over the labelled dataset reports its agreement with the
  owner's labels, cause by cause. The phase 2 ticket states the bar
  before that run, never after it. A judge under the bar grades
  nothing.
- **A code grader needs no judge.** The label's vocabulary is closed,
  `ok` or one of five causes, so code grades a candidate's verdict
  against the label. A judge grades only what code cannot, and phase 2
  starts without one.
- **A run's judge is never its candidate's model**, and it is another
  vendor's while the table holds one.
- **Gemini's row was read by the owner on 2026-12-03**, in AI Studio
  at `https://aistudio.google.com/rate-limit`, free tier, for the key's
  own project, MyGame (`gen-lang-client-0091391320`), which has no
  billing account, as A5 requires. The page shows no tokens a day, so
  that limit is *none* (A3). The rule stands for any limit a vendor
  states where only the owner can read it: *unread* is not *none*, and
  the model is refused until the owner's numbers are in the table, as
  any model absent from the table is (A3).
- **20 requests a day is at most 20 judged examples a day**, 10 where
  each is reserved one retry. It is enough: phase 2 starts without a
  judge, and the judge's agreement run over the labelled dataset can be
  spread over several days.
- **A second candidate is a new row**: `openai/gpt-oss-20b`, or a
  Gemini model judged by `openai/gpt-oss-120b`. A preview model is
  admitted knowing Groq says it *may be discontinued at short notice*.
- **OpenRouter is not admitted.** Fifty requests a day across every
  free model is 25 examples with a judge, and the 1 000 are bought.
  Nothing in its free list is stronger than the candidate by its own
  metadata. A `:free` id can be gone within weeks, with no notice. Its
  strongest endpoints train on prompts, and their terms forbid
  distributing the answers. Gemini's 20 a day are fewer than its 50,
  but only the judge draws on them: the candidate keeps Groq's 1 000.

### A2. A model id is pinned by the table and checked on every answer

- **The limit table names each model by the exact id the vendor
  serves**, with its vendor, its limits and the date they were read.
  Never an alias (`gemini-flash-latest`), a router or a `:free`
  variant. It replaces the price table, and a model absent from it is
  still refused.
- **Every stored answer names the model its response names**, beside the
  model id and prompt id section 2 already asks: Groq's `model` and
  `system_fingerprint`, Gemini's `modelVersion`. A response that names
  another model than the request asked for is a failure of the sealed
  interface, never an answer.
- **A model that is gone stops the run.** The vendor's answer for a
  removed id is a failure of the sealed interface, and the run's
  report says it is incomplete. No other model takes its place (A4).
- **Its row is deleted, never edited into another model.** A
  replacement is a new row with its own date, and so a new candidate:
  a write-up never joins numbers across two model ids. A new judge is
  measured against the labels again before it grades.
- **The record outlives the model.** Each example's answer is already
  written outside git (section 7), so answers of a model that is gone
  can still be graded.
- **A run states every parameter a vendor would default**: the output
  cap, the reasoning effort or thinking level, the seed, and the
  temperature where the model reads one. They are stored with the
  run's record.
- **What repeats is the run, not its answers.** One commit reproduces
  a run's inputs, as section 4 says. Neither vendor promises the same
  answer twice, so a write-up that leans on a small difference reports
  the spread of repeated runs.

### A3. The cap counts requests and tokens

**A run states its cap in requests and tokens for each model it
calls, on its command, and refuses to start without one. Nothing in
`:domain` counts money.** This replaces the first sentence of section
7 and its bullets on prices. *A cap in tokens*, which Considered
options turned down because the owner budgeted in dollars, is now the
decision: the owner budgets no dollars.

- **Before the first call the run prints the most it can use**, for
  each model: every call the run can make, each retry counted, is one
  request and the tokens of its whole prompt and its output cap.
- **It does not start when** a model is absent from the limit table,
  when that sum passes the run's cap, when the cap passes the model's
  limit for a day, or when one request at its most passes the model's
  tokens a minute and so could never be sent.
- **A limit the vendor does not state is recorded as none**, never as
  zero and never guessed. The cap alone bounds that count.
- **The cap is a share of a day, and the owner picks it.** Groq's
  limit belongs to the organization, and Hello's first link is the
  same model: a run that took the whole day would leave Hello's
  players on its second link until the day turns.
- **A prompt's tokens are estimated, and the estimate runs over.** No
  money rides on the count any more, and Groq counts nothing before a
  request. A row holds a dated number of bytes per token, set under
  the least the model's `usage` has shown; a prompt's tokens are its
  UTF-8 bytes divided by it, rounded up. A row with no measurement
  holds 1, one token a byte. One rule for every vendor.
- **The output cap is on every request and holds the reasoning.**
  Thinking tokens are output on Gemini, and Groq files reasoning
  tokens under the completion's.
- **During the run every request is reserved before it is sent**, as
  section 7 has it: one request and its most tokens, checked and
  reserved in one atomic step over both counts. When `usage` arrives
  the run gives back the tokens not used; the request stays counted. A
  request that ends with no `usage` keeps its whole reservation, since
  the vendor may have counted it. A `usage` above its reservation is
  counted in full and is a failure: the row's bytes per token are
  wrong.
- **The run paces itself under the limits of a minute**, by the
  injected clock, and never learns them from a 429.
- **A rate limit is a failure, and its retry is a counted one.** The
  run waits what the vendor's `retry-after` names, or a bounded number
  of its config where the vendor names none, and never past the bound
  of `scripts/mygame-ai-run`. A run the day's limit stops is
  incomplete, as a run its cap stops is.
- **Where a response states its limits, the run checks them against
  the row.** Groq's `x-ratelimit-limit-requests` is the day's requests
  and `x-ratelimit-limit-tokens` the minute's tokens. Another number
  stops the run: the table is stale, or the key is of a plan the table
  does not describe.
- **No count stands for money: the account does.** Each key belongs
  to an account that cannot be billed (A5). That is the bound that
  does not depend on the table, as a workspace's spend limit was.
- **Retries are still counted in one place.** The adapter is the
  service's own HTTP client with no vendor SDK, so nothing retries
  beside the run's one retry count.

The order of magnitude, on the candidate's row. An example of 2 000
prompt tokens and an output cap of 1 000 is 3 000 tokens a request.
A day's 200 000 tokens admit 66 examples with no retry, 33 with one
and 22 with two; the day's 1 000 requests never bind first. At 8 000
tokens a minute two such requests fit a minute, so 66 examples take 33
minutes at the least. A worksheet row of 800 prompt tokens with an
output cap of 400 admits 166 examples a day with no retry. The run's
own sum replaces this one.

### A4. One request, one model, still

**The ban on `fallbacks` stands, and its reason changes.** No second
model bills anything now. A run measures one candidate, *a prompt at
one version run on one model*: an answer another model gave is another
candidate's, and one run that mixed them would measure neither.

- **Hello's chain is not reused.** It keeps a player from waiting, and
  nobody waits on a run. A 429 is waited out or ends the run (A3); it
  never moves the request to another vendor.
- **No request leaves the choice to a vendor**: no router, no list of
  models, no alias, and no retry of an SDK.
- **A substitution the vendor makes on its own is caught only where
  the response names it** (A2). No page says whether Gemini's
  `modelVersion` names the model a re-routed id was answered by, or
  what Groq's `model` reads after an automatic upgrade. A substitution
  the response hides passes unseen, and each vendor's deprecations
  page is then the only signal (open question 6).

### A5. The keys

Everything section 6 says of where a key may never be holds for each.

- **One variable for each vendor, read by that vendor's one adapter**:
  `GROQ_API_KEY` and `GEMINI_API_KEY`. A run with no key for a vendor
  it calls stops at its start and names the variable.
- **One keychain item for each**: `myGame-groq-api-key` and
  `myGame-gemini-api-key`. `scripts/mygame-ai-run` reads both into its
  own environment and refuses to start while either is missing.
  `ANTHROPIC_API_KEY` and `myGame-anthropic-api-key` leave the script
  and its test.
- **Each key is this project's alone**: a Groq project of its own, in
  the owner's one organization, and a Google project of its own. Never
  Hello's keys, and never a second Groq organization, which Groq's
  policy forbids.
- **Each account cannot be billed.** The Groq organization is on the
  Free plan with no payment method. The Google project has no billing
  account: once one is linked, its requests are billed and its free
  quota is gone.
- **The check searches for every model vendor's key name**:
  `model_key_named` fails on `GROQ_API_KEY`, `GEMINI_API_KEY`,
  `ANTHROPIC_API_KEY` or `OPENROUTER_API_KEY` under `apps/api/`,
  `apps/web/`, `apps/android/`, `packages/` or `.github/`: the two the
  service reads and the two it turned down, since the ban is on a key
  of any model.
- **#2315 is replaced by an owner's ticket**: the two keys in the
  keychain, each account's plan checked, and Gemini's limits read and
  recorded.

### A6. What a vendor may do with a prompt

**A prompt holds Townword's committed learning content and the owner's
labels, both already public in this repository, and never a player's
data.** Section 3 says so for phases 1 and 2; a tier that trains on
what it is sent makes it a rule of every phase.

| Vendor | Trains on a prompt | A person may read it | Kept |
|---|---|---|---|
| Groq, free plan | no (Services Agreement 4.2) | only to troubleshoot or investigate abuse | not by default; such logs up to 30 days |
| Gemini API, unpaid | yes | yes, cut from the account, the key and the project first | no period named; 55 days for abuse monitoring |

- **Gemini's unpaid terms are accepted for public content alone.**
  The lessons are CC BY-SA 4.0 and the labels are committed. ADR 037
  read the same terms on 2026-11-04: *usable for public content*.
- **Nothing that is not already public here reaches an unpaid tier**:
  no player's sentence, no account data, no draft that is not
  committed.
- **The paid-only rule for the EEA, the UK and Switzerland** binds
  *API Clients* made available to users there. A run on the owner's
  machine serves no user.
- **Neither vendor's terms restrict measuring a model or publishing
  the numbers.**
- **Section 9 gains one line.** The later ADR also settles which tier
  a player's sentence may reach: never one whose terms train on it or
  let a person read it.

### A7. PRD N5 and ADR 037 stand

- **The api, the web, the Android client and CI hold no model key and
  call no model.** A free key is still a key: nothing here moves the
  line, and the check of A5 holds it.
- **N5 is unamended.** Learning content is drafted offline and never
  generated at runtime.
- **The api asks the service, and never a model**: for sentence feedback
  (ADR 062) and for a caller's line (ADR 072).
- **ADR 037's Generation clause is unamended.** The service drafts no
  content and writes no file under `apps/api/content/`. Its admission
  of Groq alone as an offline drafting script rules drafting, as
  before.
- **A run is still never a test, never part of a gate and never in
  CI.**

### What the follow-up slices edit

This amendment edits none of them. Until a slice lands, the code and
the rule files go on saying what trunk holds.

| Where | It says | It becomes |
|---|---|---|
| `apps/ai/domain`, the `run` feature | `MicroDollars`, `PriceTable`, `ModelPrice`, `TokenPrices`, `LongPromptTier`, `PromptCaching` | deleted; a dated limit table, and counts of requests and tokens as whole numbers |
| `RunPlan.admit` | one sum of micro-dollars against one cap | a sum of requests and tokens for each model, against the cap and the limits (A3) |
| `SpendLedger` | one `Long` of micro-dollars | requests and tokens, reserved in one atomic step |
| `RunFailure` | `ModelNotPriced`, `SpendOverflows`, `BilledAboveReservation` | named for the limit table and for use; `OverCap` and `CapReached` carry requests and tokens |
| `.claude/rules/ai-architecture.md`, *A run's bounds* | the dollar arithmetic | A3 |
| `.claude/rules/ai-architecture.md`, *The key* | `ANTHROPIC_API_KEY`, `myGame-anthropic-api-key` | A5 |
| `.claude/rules/verification.md`, the `apps/ai` row | *its cap in dollars* | its cap in requests and tokens |
| `apps/ai/CLAUDE.md` | `PriceTable`, `SpendLedger`, *the cost arithmetic* | the new names |
| `CONTEXT.md`, *The AI service* | nine words | and *Vendor*, *Free tier*, *Limit*, *Cap* |
| `scripts/mygame-ai-run`, `scripts/test-mygame-ai-run` | one variable, one keychain item | two of each (A5) |
| `scripts/mygame-structure-check`, its test | one key name | four (A5) |
| #2315 | an Anthropic key, a workspace, a spend limit | closed; the owner's ticket of A5 |

The tickets, in the order they can land:

1. The limit table and a run's cap in requests and tokens replace the
   price table. It edits *A run's bounds*, `apps/ai/CLAUDE.md`, the
   `verification.md` row and `CONTEXT.md`.
2. Each request reserved in requests and tokens before it is sent,
   after 1.
3. `scripts/mygame-ai-run` reads one key for each vendor. It edits
   *The key*.
4. The structure check searches for every model vendor's key name.
5. The owner's: the two keys, each account's plan, Gemini's limits.
   After 3, which names the keychain items.

Two more wait for phase 1 to be ticketed, since trunk has no run
command to pace and no adapter to check: the model's port with Groq's
adapter over HTTP, which owes the model named by each answer (A2) and
the limits check (A3); and the pacing under a minute's limits.

### Considered options

- **Dollars kept, pinned at 0, with requests and tokens beside
  them.** A price table of zeros admits every run, so the dollar sum
  would bound nothing while the code read as if it did, and two
  currencies would travel through `RunPlan` and the ledger for one.
  *Rebuild, never adapt.* The price arithmetic stays in git history
  (#2311, #2314); a paid model returns only with an ADR of its own.
- **Hello's chain as the run's fallback.** It answers from whichever
  link is awake, which is what a player needs and what a measurement
  cannot have (A4).
- **OpenRouter as a third vendor, or 10 credits bought once for its
  1 000 a day.** The owner spends nothing, and A1 gives the rest.
- **`gemini-4-hydrogen` as the candidate and `openai/gpt-oss-120b` as
  the judge.** Which of the two is the stronger is inferred, never
  measured, so it decides nothing here. The tier does: what phase 2
  measured would sit where a player's sentence can never reach.
- **One vendor for both roles**, `openai/gpt-oss-120b` judging
  `openai/gpt-oss-20b`: one key, limits all published. The judge would
  grade its own family, and both roles would draw on Hello's
  organization.
- **`gemini-decision-1` as the judge.** Its limits are published and
  large, and it answers a choice or a score. It writes no reasons, and
  a write-up *quotes the failures it analyses*. It can be measured
  later as any row is.
- **Gemini's `countTokens` for an exact count.** Free and outside the
  quota, and a second path for one vendor. A wrong estimate now costs
  a refused or an incomplete run, never money.
- **A count of the day kept across runs.** It would mirror a counter
  only the vendor holds and Hello also moves. The vendor's 429 is that
  bound, and it costs nothing.
- **A second Groq organization for the service.** Its own quota, and a
  breach of Groq's acceptable-use policy.
- **An open-weights model on the owner's machine.** No limit, no
  terms and an id that never changes. A 120B model does not fit the
  machine, a model server is the unbounded process the owner's machine
  rule exists for, and phase 1 is about calling an API.

### Consequences

- **A day bounds a run.** Tens of examples a day on the candidate,
  where a dollar cap bought hundreds. A dataset that outgrows a day is
  cut to one or run across days; the ticket that first meets it
  decides which, and the record already holds each answer with its
  model id and prompt id.
- **The candidate is further from the reviewer.** Check 7's reviewer
  is a Claude Code session; the candidate is an open-weights model on
  a free plan. A phase 2 number says what that model does with the
  prompt, and every write-up says so.
- **A run draws on Hello's quota** on Groq, and the cap is the only
  thing that keeps a share for its players.
- **The judge's row was read on 2026-12-03**, and Google says of its
  limits that they *are not guaranteed*. At 20 requests a day the judge
  grades a sample, or code grades alone.
- **Numbers carry a date.** Groq gave its 2026 shutdowns 17 to 60
  days of notice. A write-up names the model id and the day of the
  run, and a number is never extended to the model that replaced it.
- **The estimate refuses runs that would fit**, more so while a row
  holds one token a byte. The first run on a model measures its row.
- **Phase 3 cannot reuse the judge's tier.** A player's sentence never
  reaches Gemini's unpaid tier (A6), so the later ADR picks its model
  with that in hand.
- **Two merged slices are rebuilt** (#2311, #2314). Their tests of the
  atomic reservation and of the sum carry over as rules; their
  arithmetic does not.

### Open questions

Replacing 1 to 3 above. 4 and 5 stand, and 6 is new.

1. **Which models.** Answered: A1.
2. **The budget.** Answered: nothing is spent. A run still states its
   own cap, now a share of a day.
3. **Who starts a run that calls a model.** No run is paid, so what is
   left to guard is the day's quota Hello shares and the owner's
   machine. The owner alone, which holds until answered, or a peer
   session inside the cap its ticket states.
6. **Whether a response names a substituted model.** New, and not the
   owner's: the docs do not say what Gemini's `modelVersion` or Groq's
   `model` reads when the vendor answers from another model than the
   id asked for (A4). The ticket of each vendor's adapter settles it
   from the first responses it reads, and until then a write-up names
   the check as partial.

## Amendment (2026-12-03): the service drafts later frames offline

Settled by the owner on 2026-12-03 (#2375): **`apps/ai` also drafts
learning content offline.** A free-tier model writes the drafts, the
content gate and a judge measured against the owner's labels drop what
fails, and what is left ships only as committed files through the
content gate and the content review. Nothing is generated at runtime:
the api, the web, the Android client and CI still hold no model key
and call no model.

This amendment decides what is drafted first, the loop, the bar the
judge clears before any draft is kept, the models, the cap and the
terms the text ships under. It writes no code.

What stands and what this replaces:

| Where | Stands | Replaced |
|---|---|---|
| Decision, the opening | no port, no game state, a command over files | nothing |
| 3. No port | whole: no player's data, a test calls no model | nothing |
| 4. Files the api prints | no Kotlin parses the lexicon, no gate check written twice, the gate's verdict printed and never recomputed, *the service measures the content review and does not replace it* | *One direction*: a file of drafts goes the other way, from the service to a command of `apps/api` (B2) |
| 7 and A3. A run's bounds | whole, for each step of a drafting run | nothing |
| Consequences | every other line | *the service drafts none* |
| A1. The models | the two rows, and *a run's judge is never its candidate's model* | the roles are a run's, never a row's (B4) |
| A6. What a vendor may do with a prompt | whole, *no draft that is not committed* included | nothing |
| A7. PRD N5 and ADR 037 stand | no key and no model in the api, the clients and CI; N5; a run is never a test, never in a gate, never in CI | *ADR 037's Generation clause is unamended. The service drafts no content* |
| Open questions | 3 to 6 | 7 added |

What trunk holds, checked at `b512b28bf`:

- **A word carries one to three frames** (ADR 044): the anchor frame
  and up to two later frames, each naming the lesson it is written
  for, `fromLessonId`. `LexiconContentSchema` of `packages/contracts`
  refuses a fourth.
- **The lexicon has room for 255 more later frames.** `words.json`
  holds 335 entries and 750 frames: 100 entries with one frame, 55
  with two and 180 with three.
- **The gate reads a later frame at the lesson it names.**
  `framePlacementsOf` refuses one that names a lesson the curriculum
  does not list, a unit lesson, or a lesson not after its word's own.
  `checkFrames` holds it to the frame rule at that lesson, and
  `repeatedGapWordFailuresOf` refuses one that repeats the two words
  before the gap and the one after of an earlier frame of its word.
  `checkGrammar` reads it at the same lesson.
- **The gate is a Vitest suite and nothing else.** No command of
  `apps/api` prints its failures for a content directory; section 4
  left that command to the first example that needed it.
- **The worksheet's rows print for any content directory.** `pnpm
  --filter @mygame/api content:worksheet-rows <content directory>
  <base words.json>` prints, as JSON, one row for each frame the
  directory holds and the base lacks; against trunk's own `words.json`
  it prints `[]`.
- **The service holds one command, one use case and one model port**:
  `run`, `RunContentReview` and `VerdictModel`, with Groq's adapter
  alone. `AiConfiguration` names Gemini only in its limit table: no
  adapter calls it.
- **One prompt exists, `content-review-1`**, 1 549 bytes. Filled with
  each of the 750 shipped rows it is 1 588 to 1 917 bytes.
- **Both rows of the limit table are unmeasured**, one token a byte
  (A3).
- **No judge has been measured.** #2360, the owner's first dataset,
  and #2361, the first run over it, are open. `apps/ai/datasets/`
  holds its `README.md` and its `LICENSE.md` and no dataset.
- **ADR 037's drafter is already a model**: *a Claude Code authoring
  session*, whose model's name *goes in the pull request body*. Its
  Generation admits a model called from code in one sentence: *Groq
  alone is admitted as an offline drafting script outside `apps/`*.
- **The content lane already has a number.** *Two content PRs above
  10 % blocked at first review reopen this lane's process*
  (`docs/agents/multi-session.md`).

What the sources say of a model's output, read on 2026-12-03:

| Vendor | Source | What it says |
|---|---|---|
| Groq | Services Agreement, *Last Modified: June 22, 2026*, https://console.groq.com/docs/legal/services-agreement | §1: *"Output(s)" means responses generated by the AI Model Services to Inputs. Outputs are Customer Data.* §8.1: *As between the parties, Customer retains all Intellectual Property Rights in Customer Data (including in Inputs and Outputs)*. §4.2: *Groq is not permitted to use Inputs or Outputs for training or fine-tuning any AI Model Services or other models, unless explicitly granted permission or instructed by Customer.* §4.3: *Customer acknowledges that AI Model Services may, in some scenarios, produce the same or similar generated Output for multiple customers.* |
| Google | Gemini API Additional Terms of Service, *Effective March 23, 2026*, https://aistudio.google.com/docs/terms | Use of Generated Content: *Some of our Services allow you to generate original content. Google won't claim ownership over that content. You acknowledge that Google may generate the same or similar content for others and that we reserve all rights to do so.* And: *You're responsible for your use of generated content, and for the use of that content by anyone you share it with.* Use Restrictions: *You may not use the Services to develop models that compete with the Services*. Unpaid Services: *human reviewers may read, annotate, and process your API input and output.* |
| Google | Google APIs Terms of Service, *Last modified: November 9, 2021*, https://developers.google.com/terms | 5(e): *Unless expressly permitted by the content owner or by applicable law, you will not, and will not permit your end users or others acting on your behalf to, do the following with content returned from the APIs*, among them *Copy, translate, modify, create a derivative work of, sell, lease, lend, convey, distribute, publicly display, or sublicense to any third party*. Its opening: *If there is a conflict between these terms and additional terms applicable to a given API, the additional terms will control for that conflict.* |

- **Groq's agreement holds no clause on publishing, distributing or
  licensing an Output.** What it restricts is the service: §6.3(c)
  forbids reselling *the Cloud Services*, and §6.3(e) building
  offerings that *compete with the Cloud Services*.
- **Groq's agreement does not tell a free plan from a paid one** for
  who owns an Output or what may be done with it.
- **Neither vendor stands behind the text.** Groq's §13 disclaims
  *non-infringement* and its §15.1 indemnity leaves out *AI Model
  Services*. Google: *Use discretion before relying on, publishing, or
  otherwise using content provided by the Services.*
- **The Google APIs Terms never define *content owner*.** The phrase
  is in 5(e) alone.

### The words

Added to *The words* above, for the service's own code:

- **Draft**: a later frame a model wrote that no pull request holds
  yet. Not *drafter*, which stays ADR 037's and
  `docs/agents/peer.md`'s word for the session that opens a content
  pull request.
- **Drafting run**: two steps, each started and bounded as a run is.
  In the first, one candidate writes drafts from briefs. In the
  second, one judge marks each draft the gate passed.
- **Brief**: what the candidate reads to draft for one word, printed
  by the api.
- **Kept**: a draft the gate passed and the judge answered `ok`.
  Every other draft is **dropped**.

*Candidate* and *judge* keep their meaning. The candidate of a drafting
run is the prompt that drafts, on its model. Its judge is a prompt of
the content review, one that was itself a candidate until a run
measured it against the labels.

### B1. The first content kind is the later frame

**The service drafts later frames for card words trunk already
teaches, and nothing else.** A draft that ships is one more entry in
its word's `frames`, in `apps/api/content/lessons/words.json`: a
`frame`, its `gappedFrame` and the `fromLessonId` it is written for.
It is the *usage example* #1001 asked for and ADR 044 decided.

- **It is the smallest thing a model can add.** The word's gloss, its
  definition and its anchor frame have already passed the gate and the
  content review. A draft adds one sentence and changes none of them.
- **It is what the judge was measured on.** A dataset's example is a
  worksheet row, and a new later frame is a worksheet row. No other
  kind of content has a labelled dataset.
- **The gate checks all of it by code**, the checks trunk holds: the
  lexicon's schema, at most three frames; the placement of
  `fromLessonId`; check 3, the frame rule at that lesson, with the
  words around the gap; and check 6, grammar at that lesson.
- **Its place is fixed, so a draft never moves a card.** *A word's
  frames keep their positions* (ADR 044): a draft is appended, never
  inserted before a frame and never put in a frame's place.
- **An anchor frame, a gloss, a definition, a lesson, a unit or a text
  is never drafted by the service.** Each is another kind, and each
  needs its own dataset and its own amendment first.

### B2. The loop: draft, gate, judge, keep or drop

**Every step between two models is code, and the code that knows the
content is the api's.**

1. **The api prints the briefs.** For each word the run drafts for, a
   command of `apps/api` prints what a draft needs: the word's row,
   the lesson the draft is written for, and the words that lesson
   admits, as the frame rule reads them. That command is
   `content:briefs`. The service parses the file at its edge, as it does a
   dataset.
2. **The candidate drafts.** One request holds one brief and asks for
   three drafts of one later frame, in a schema-bound answer. A draft
   is a sentence: the candidate never writes a `gappedFrame`.
3. **The gate drops first.** A second command of `apps/api`,
   `content:drafts`, takes the file of drafts. It puts each draft,
   alone, into a copy of the content built in memory (`withEntry`,
   `draftVerdictsOf.ts`), never on disk, which matches a copy on disk
   only while no other `GateContent` field is built from `words.json`.
   It derives the draft's `gappedFrame`, and prints the gate's failures for it. A
   draft with a failure is dropped and never reaches the judge: code
   is free and the judge's requests are counted. For each draft with
   none it prints the worksheet row, the object `content:worksheet-rows`
   prints.
4. **The judge marks each row once.** One request, one row, the prompt
   and the parameters the judge was measured with (B3). `ok` keeps the
   draft. A cause, an answer off the schema or a failure drops it.
5. **A dropped draft is never asked again**, of the judge or of the
   candidate. A second verdict on one draft is a search for `ok`, and
   a rewrite to order is a new draft of a later run.
6. **The record holds every draft with what became of it**: the gate's
   failures or the judge's verdict, with the model each response named
   (A2). It is written where a run's record is, under the `apps/ai/runs`
   the run command already requires, which git ignores.

- **The service writes no file under `apps/api/content/`**, as
  before. A kept draft reaches `words.json` in a pull request, by the
  session that opens it (B6).
- **The file of drafts is the one file that travels from the service
  to the api.** The api owns its shape, as it owns the worksheet
  row's. Still nothing in the workspace imports `apps/ai`, and
  `apps/ai` imports nothing of it.
- **Each of the two steps that calls a model is started as a run is**:
  through `scripts/mygame-ai-run`, under its own cap, its own
  `/usr/bin/timeout -k 1 <seconds>` and its own `ps` (section 7).
- **The owner alone starts them**, while open question 3 stands.

### B3. Drafting waits for a judge that cleared the bar

**No drafting run starts until one complete run of its judge, over a
dataset of the owner's labels, shows both counts below.** The judge is
a prompt id on a model id with every parameter stated (A2), and the
drafting run names the same three.

The bar reads the label-by-answer counts the run's report already
prints. The judge keeps an example when it answers `ok`; an example
with no answer is not kept.

| Count | The bar |
|---|---|
| **False keeps**: examples labelled with a cause and answered `ok` | at most 1 in 10 of the examples labelled with a cause, rounded down |
| **Good kept**: examples labelled `ok` and answered `ok` | at least 7 in 10 of the examples labelled `ok`, rounded up |

- **The dataset holds at least ten examples labelled with a cause,
  each cause at least twice, and at least five labelled `ok`.**
  #2360's `first-v1` meets the first two by its own *Done when*; the
  third is the owner's labelling.
- **The run is #2361, or one like it**: `content-review-2` on
  `openai/gpt-oss-120b`, graded by code alone, its report `complete`.
- **The bar is stated here, before that run.** A1 asks for the bar
  before the run and never after it, and #2361 is open.
- **The first count guards the content, the second the quota.** A
  false keep is a defect a person must then catch. A good frame
  dropped costs one draft, and a judge that drops everything would
  clear the first count alone.
- **Which cause the judge names does not enter the bar.** Any cause
  drops a draft. The write-up still reports the six-by-six counts.
- **On ten examples the bar is coarse, and the amendment says so.** A
  judge that keeps three defects in ten still clears the first count
  on ten examples about 15 % of the time: 0.7^10 + 10 × 0.3 × 0.7^9 =
  0.149. That is why B6 puts a person after the judge.
- **A changed prompt, model or parameter is a new judge**, measured
  again before it marks a draft (A2).
- **The judge's seeded defects are not a model's drafts.** #2360's
  dataset is shipped rows and defects the owner wrote in. B6 measures
  the judge on real drafts.

### B4. The models

**In a drafting run the candidate is `gemini-4-hydrogen` on the Gemini
API and the judge is `openai/gpt-oss-120b` on Groq.** Both rows are
A1's. A row names a model; the role is the run's. In the content
review's own runs Groq's model is the candidate and may one day be
graded by Gemini's; here Groq's model, once measured, is the judge.

- **The judge is the one model a run on trunk can measure.** #2361
  runs `content-review-2` on `openai/gpt-oss-120b`, and the adapter,
  the use case and the report exist.
- **The candidate is then the other vendor's**, by A1: *a run's judge
  is never its candidate's model, and it is another vendor's while the
  table holds one*. A judge never marks its own kind's sentences.
- **A6 holds without a word changed.** A brief is committed content,
  so nothing that is not public reaches Gemini's unpaid tier. A draft
  is not committed, and it reaches Groq alone, which trains on
  nothing. With the roles the other way, every draft would reach the
  tier that trains on it and lets a person read it.
- **Gemini's 20 requests a day draft more than Groq's tokens can
  judge.** A request drafts three sentences, and Gemini states no
  tokens a day. The judge's requests are the scarce count either way
  (B5).
- **What Google keeps of a draft costs nothing.** It trains on its own
  output and a reviewer may read it. A kept draft is headed for a
  public CC BY-SA file.
- **A second drafting candidate is a new row and a new prompt id**, as
  A1 has it. It needs no new judge.

### B5. The cap of a drafting run

**Each step states its own cap, as A3 has it, and neither passes this
ceiling.** A ticket may lower one. Only an amendment raises one.

| Step | Model | Requests | Tokens | Of the model's day |
|---|---|---|---|---|
| Draft | `gemini-4-hydrogen` | 10 | 300 000 | half of its 20 requests; it states no tokens a day |
| Judge | `openai/gpt-oss-120b` | 30 | 100 000 | 3 % of its 1 000 requests, half of its 200 000 tokens |

- **Ten requests leave Gemini's other ten** to a judge's agreement
  run of A1, which draws on the same day.
- **300 000 tokens bound what Gemini does not.** A limit a vendor
  does not state is none, and *the cap alone bounds that count* (A3).
  It is ten requests of 30 000 at their most: a brief of 20 000 bytes
  at one token a byte and an output cap of 10 000, thinking included.
  `grammar.json` is 10 616 bytes and the 335 lemmas are 2 103, so
  20 000 has room for both whole. One request at 30 000 is under the
  model's 250 000 tokens a minute.
- **100 000 tokens is the ceiling #2361 already sets** for a run on
  Groq's organization, *never raise the tokens past 100 000*, so
  Hello keeps half of the day.
- **That half is the day's, not the run's.** The owner starts no two
  runs on Groq whose caps together pass 100 000 tokens in one day.
  No count is kept across runs (the amendment of 2026-12-02,
  Considered options); the owner starts every run and is the one who
  counts.
- **Three drafts a request make the two steps meet**: ten requests
  write 30 drafts, and 30 is the judge's cap in requests.
- **A retry is counted in each sum**, as before.

The order of magnitude, on the judge's row. The largest shipped row
fills `content-review-1` to 1 917 bytes, 1 917 tokens at one token a
byte. With #2361's output cap of 1 024 a request is 2 941 at its most.
Thirty are 88 230 tokens, under the cap. With one retry each, 15
drafts are 30 requests and the same 88 230 tokens. At 8 000 tokens a
minute two such requests fit a minute and a third does not, so 30 take
14 minutes at the least. The run's own sum replaces this one.

So one drafting run keeps 10 later frames at the most, one for each
brief (B6), and fewer by every draft the gate, the judge or the owner
drops.

### B6. The owner reads every kept draft, and a session opens the pull request

**A kept draft is still only a draft. The owner marks each one `ok` or
with a cause before any pull request holds it.**

- **The mark is a label.** It is *the owner's own verdict*, in check
  7's vocabulary, on a row a model wrote. The judge's `ok` beside it
  is a model's mark.
- **Only a draft the owner marks `ok` goes on, and one at the most for
  each brief.** Where the owner marks two `ok`, the owner picks.
- **The marks measure the judge on real drafts.** A kept draft the
  owner marks with a cause is a false keep, the first count of B3, on
  sentences a model wrote. Such a draft is never written under
  `apps/api/content/`. It may enter a dataset, under the dataset's
  licence, as a seeded defect does (section 4).
- **The lane's 10 % binds the judge.** When the owner marks a cause on
  more than 10 % of the kept drafts of two drafting runs in a row, no
  third starts until a judge, the same or a new one, clears B3's bar
  on a dataset version that holds those drafts with the owner's marks.
- **A peer session opens the pull request, from the owner's marked
  file**, as a content ticket like any other and as #2360 lets a peer
  open its own. It writes each surviving draft into `words.json`, runs
  `pnpm gate` on the real directory, prints the worksheet and has a
  fresh subagent mark it (`docs/agents/peer.md`, Content).
- **The content review reads it as any content pull request** (ADR
  037, check 7): the opus:high reviewer, the count of blocked frames,
  the orchestrator's note. The judge and the owner's read come before
  that review and replace no part of it.

The pull request's body names, beside the marked worksheet:

- the candidate: its model id, its prompt id, and the model its
  responses named;
- the judge: its model id, its prompt id and its parameters, with the
  dataset's name and version and the two counts of B3 that it cleared;
- the day of each step;
- the drafts written, the drafts the gate dropped, the drafts the
  judge dropped under each cause, the kept drafts the owner marked
  under each cause, and the drafts that enter;
- for each row, the judge's verdict and the owner's mark.

### B7. The licence and the vendors' terms

**A draft that ships is content of `apps/api/content/lessons/`, CC
BY-SA 4.0, as every frame there is.**

- **`LICENSE.md` there needs no new line.** It says the frames are
  *written by Townword*. ADR 037 already has a model draft them, in a
  Claude Code session, and puts the model's name in the pull request
  body, never in the licence. B6 keeps it there.
- **A draft that enters a dataset is CC BY-SA 4.0 too**, under
  `apps/ai/datasets/LICENSE.md`.
- **Only the candidate's output ships.** The judge's output is one
  verdict name, and it is quoted in a pull request and a write-up.
- **Groq's terms, the judge's vendor, leave an output the customer's**
  (§1, §8.1) and restrict nothing done with it.
- **Google's terms, the candidate's vendor, are read here as allowing
  it, and the owner accepted that reading on 2026-12-03, as a reading
  and not as legal advice.** Google *won't claim ownership* of
  generated content, and the Gemini terms add: *You're responsible for
  your use of generated content, and for the use of that content by
  anyone you share it with* (https://aistudio.google.com/docs/terms).
  The Google APIs Terms, 5(e), forbid distributing *content returned
  from the APIs* unless *the content owner* or the law permits. They
  never say who that owner is: *content owner* appears once in them,
  in section 5, which opens with *Our APIs contain some third party
  content* (https://developers.google.com/terms). Where the two
  documents conflict *the additional terms will control*. The reading:
  a sentence Google disclaims has no owner to ask but the one who
  asked for it, so 5(e) forbids nothing here.
- **Before each drafting run, the dates of both Google pages are
  re-read**, the Gemini API Additional Terms and the Google APIs Terms.
  A changed date reopens open question 7 until the owner answers
  again.
- **The ban on models that compete with Google's binds what Townword
  builds with the API**, and Townword trains no model. It does not
  reach who later reuses a CC BY-SA file.
- **The licence shares what Townword holds, and neither vendor says
  how much that is.** Neither stands behind the text, and each says
  another customer may be given the same sentence. What stands behind
  a frame is the gate, the owner's read and the content review.

### B8. PRD N5 stands, and ADR 037's Generation is amended

- **N5 is unamended, because it already says this.** *Learning content
  is drafted offline, never generated at runtime, and ships only
  through the content gate* and *the content review and merge*. A
  drafting run is offline: the owner starts it on the owner's machine,
  and no request of a player, no job of the api and no workflow can.
  Its drafts reach a player only as a committed file that passed both.
  N5 never said who drafts.
- **ADR 037's first sentence of Generation stands**: *The api and CI
  hold no model key and call no model*. The check of A5 holds it.
- **Two sentences of ADR 037's Generation are amended, in this pull
  request.** *The drafter is a Claude Code authoring session* gains
  the drafting run as a second source of a later frame. *Groq alone is
  admitted as an offline drafting script outside `apps/`* becomes this
  amendment: the script is `apps/ai`, and the model that drafts is
  Gemini's, with Groq's as its judge.
- **ADR 037's table of the three links stands as read on 2026-11-04.**
  It called Gemini *usable for public content, no gain over the
  drafter*. The gain now is not the sentence: it is a second vendor,
  so that Groq's measured model can judge.
- **A drafting run is still never a test, never part of a gate and
  never in CI**, and section 9's later ADR still owes everything it
  owed before a model answers a player.

### What the follow-up slices edit

This amendment edits ADR 037 and nothing else. Until a slice lands,
the code and the rule files go on saying what trunk holds.

| Where | It says | It becomes |
|---|---|---|
| `apps/api`, the content commands | the worksheet and its rows | and the briefs (B2, step 1) |
| `apps/api`, the content commands | no command prints the gate's failures | one takes a file of drafts and prints, for each, the gate's failures or its worksheet row (B2, step 3) |
| `apps/ai`, the model ports | `VerdictModel`, Groq's adapter | and the drafting model's port, with Gemini's adapter over HTTP, which owes A2's served model and A3's bounds |
| `apps/ai`, the command line | one command, `run` | and the two steps of a drafting run (B2) |
| `.claude/rules/ai-architecture.md` | *`apps/ai` measures models for Townword* | it measures models and drafts later frames; the drafting feature, its port, its failures |
| `apps/ai/CLAUDE.md` | three features, one command | the drafting feature and its commands |
| `CONTEXT.md`, *The AI service* | thirteen words | and *Draft*, *Drafting run*, *Brief*, *Kept* |
| `docs/agents/peer.md`, Content | the worksheet and the fresh subagent | and what a drafting pull request's body names (B6) |
| `docs/agents/multi-session.md` | the lane's 10 % | and the owner's marks on kept drafts (B6) |

The tickets, in the order they can land:

1. The api prints the briefs. TypeScript, under `pnpm gate`.
2. The api takes a file of drafts and prints the gate's failures or
   the worksheet row of each. TypeScript, under `pnpm gate`.
3. The drafting model's port and Gemini's adapter, with the step that
   drafts. After 1, whose file it reads.
4. The step that judges the rows of 2 with a measured judge and writes
   the record and the kept drafts.
5. The owner's: #2360 and #2361, then B3's bar read on #2361's
   report. Drafting waits here whatever else has landed.
6. The owner's first drafting run, and the content ticket that opens
   its pull request. It edits `docs/agents/peer.md` and
   `docs/agents/multi-session.md`.

### Considered options

- **Groq drafts and Gemini judges**, the roles as A1's table first
  wrote them. The shipped text would come under the cleaner terms, and
  ADR 037's *Groq alone* would stand. It loses on three counts. Every
  draft would reach the unpaid tier, against A6. The judge would have
  20 requests a day, so 20 drafts judged, 10 with a retry. And no run
  on trunk measures a judge on Gemini: #2361 measures Groq's model, so
  drafting would wait on an adapter and a run nobody has ticketed.
- **One vendor for both**, `openai/gpt-oss-20b` drafting and
  `openai/gpt-oss-120b` judging. One key and no new adapter. The judge
  would mark its own family's sentences, and both steps would draw on
  Hello's organization (the amendment of 2026-12-02 turned the same
  pair down).
- **A whole lesson, an anchor frame or a text first.** More content
  for each request. A lesson adds glosses and definitions no dataset
  has labelled, moves the order check 2 holds, and gives the player a
  card. A later frame adds a sentence to a card that exists.
- **No judge: the gate, then the content review.** It needs no bar and
  no wait. The content review's reader would then read every draft the
  gate passes, and what the gate cannot see, a gap two words fit or a
  sentence nobody says, is most of what a model gets wrong. Filtering
  that is what the judge is for, and measuring the filter is phase 2.
- **No person before the pull request.** The bar is read on ten or so
  defects, most of them seeded. Until the judge has a number on a model's
  own drafts, the owner's read is the only thing that gives it one.
  A later amendment can lift it with that number in hand.
- **A bar that waits for forty labelled examples or more.** A count a
  write-up could lean on. It would hold drafting behind hours of
  labelling before one real draft exists to label, and the owner's
  marks on kept drafts grow the dataset with better examples than
  seeds.
- **The service writes `words.json` and opens the pull request.**
  Fewer hands. A model key and a write to the content would then sit
  in one process, and section 4's line, files the api prints and the
  service reads, is what keeps a draft from shipping by accident.
- **The frame rule in Kotlin, so one process runs the loop.** No
  second command and no file between them. It writes the gate twice,
  and *two implementations drift* (Considered options, above).
- **Several rows in one request of the judge.** Three times the drafts
  for the same requests. The judge was measured one row a request, and
  a batch is another prompt, so another judge.
- **Asking again for a dropped draft**, the judge for a second verdict
  or the candidate for a rewrite. Each raises the count of kept drafts
  and makes it mean less (B2, step 5).
- **A script outside `apps/`, as ADR 037 wrote it.** It would call a
  model with none of what the service already holds: the cap, the
  ledger, the pacing, the record and the key's one way in.

### Consequences

- **The volume is small, and the numbers are the point.** Ten later
  frames a run at the most, so the 255 the lexicon has room for are 26
  runs at the least. What each run adds to a write-up, drafts written, dropped
  by the gate, dropped by the judge and marked by the owner, is the
  first measure of a generation loop this repository has.
- **The owner's read is the narrow place, on purpose.** Thirty rows a
  run at the most. It is also the only label a draft ever gets.
- **Text from an unpaid tier ships to players.** Google trains on it
  and may read it. Nothing in it is private, and nothing of a player
  was in the brief.
- **Two tickets land in `apps/api`**, both ordinary TypeScript under
  `pnpm gate`. The second is the command section 4 foresaw, with a
  file of drafts as its reason.
- **Gemini's adapter is written for drafting first**, not for the
  judge A1 named. Its port is the drafting model's, and a judge on
  Gemini is still a later adapter of `VerdictModel`.
- **`gemini-4-hydrogen` is not pinned.** Google can answer the id from
  another model (A4), so each draft's record names the model its
  response named, and a write-up never joins drafts across two.
- **A drafting run draws on Hello's quota** through its judge, up to
  half of Groq's day.
- **The judge's number is thin until the owner's marks thicken it.**
  Every write-up says how many examples stood behind the bar.
- **Check 7 reads fewer bad rows, or the judge is not doing its
  work.** A drafting pull request counts in the lane's 10 % as any
  other.

### Open questions

3 to 6 stand, and 7 is new.

7. **Whether the owner accepts the reading of the Google APIs Terms,
   5(e)** (B7). Answered by the owner on 2026-12-03: the reading is
   accepted and the roles stand, Gemini `gemini-4-hydrogen` drafting
   and Groq `openai/gpt-oss-120b` judging. Ticket 3 no longer waits on
   it.

## Note (2026-12-03): the labels of `first-v1` are a model's

The owner is learning English and cannot judge a frame's English, so
for `first-v1` alone an opus:high session builds and labels the
dataset (#2360, the owner's comment of 2026-12-03). This is an
exception to Consequences, *The labels are the owner's hours*, for
this dataset only. It also overrides *Decision*'s *The words*,
**Label** ("A model's mark is never a label"), for this dataset alone.
Its seeded examples are labelled by construction; its shipped examples
carry silver labels, so the first run measures agreement with Opus,
not with a human, and its write-up says so. `first-v2` replaces the
shipped examples' labels with a fluent human's when one is available.

## Amendment (2026-12-03): ADR 062 decides phase 3

ADR 062 is *the later ADR* this one names. It decides the first runtime
model call, sentence feedback on Android, and answers every line of
section 9, A6's among them. It edits no code. Until its slices land,
the service on trunk opens no port and is deployed nowhere.

What stands and what ADR 062 replaces:

| Where | Stands | Replaced |
|---|---|---|
| Context, the roadmap | phases 4 to 6; phase 3 is a model answering a player's sentence through the api | *with Spring AI* waits for a second adapter after the first call; *a queue* is refused (W7) |
| The words | every word | *Label* is also the verdict of a licensed corpus's human annotators; a model's mark is still never one |
| 2. Hexagonal, in two modules | whole; *Phase 3's Spring AI adapter is a second adapter of the same port* | nothing |
| 3. No port | no game database, in any phase; a test calls no model | one command, `serve`, opens a port; one sentence of a player at a time reaches Groq, and no other player's data reaches a model |
| 5. Its gate is its own leg | `pnpm gate` stays JavaScript only; the `ai` job holds no secret and calls no model | *A change under `apps/ai/` deploys nothing*: it deploys the service, and the deploy waits on the AI leg |
| 6 and A5. The keys | every rule on where a key may never be; the two keys of a run, their variables and their keychain items | a third key, the runtime's, in a Groq project of its own, which lives in the production environment of the service's host and reaches no run |
| 8. Deployment | nothing deploys before the slice of ADR 062 that does | the host: Vercel's Container runtime, a third project |
| 9. What the later ADR owes | nothing left owed | every line, answered by ADR 062 |
| A6. What a vendor may do with a prompt | nothing of a player reaches Gemini's unpaid tier | a player's sentence reaches Groq's free plan, whose logs for a fault or suspected abuse, kept up to 30 days, the owner accepted on 2026-12-03 and the player is told of; the owner first tries Zero Data Retention, and with it on this line stands as written; a stored sentence enters no dataset and no run |
| A7. PRD N5 and ADR 037 stand | the api, the web, the Android client and CI hold no model key; a run is never a test, never in a gate, never in CI | N5 and ADR 037's Generation are amended: the api calls no model itself and asks the service for sentence feedback and, by ADR 072, for a caller's line, which is never learning content |
| B5. The cap of a drafting run | each step's ceiling | from the release of sentence feedback, a day's runs on Groq stay at or under 55 000 tokens together, since the game's day takes 45 000 of the 100 000 |

## References

- The amendment by ADR 062: #2415;
  `docs/adr/062-sentence-feedback-is-the-first-runtime-model-call.md`.
- The amendment of 2026-12-03: #2375, the owner's decision; #1001 and
  ADR 044, the later frame; #2360 and #2361, the first dataset and the
  first run; ADR 037, Generation and check 7;
  `docs/PRODUCT_REQUIREMENTS.md`, row N5;
  `packages/contracts/src/content/LexiconContent.ts`;
  `apps/api/src/content/gate/framePlacementsOf.ts`,
  `repeatedGapWordFailuresOf.ts` and `checks/checkFrames.ts`;
  `apps/api/src/printFrameWorksheetRows.ts`;
  `apps/ai/app/src/main/resources/prompts/content-review-1.txt`;
  `apps/api/content/lessons/LICENSE.md` and
  `apps/ai/datasets/LICENSE.md`; `docs/agents/multi-session.md`, the
  content lane. Read on 2026-12-03:
  https://console.groq.com/docs/legal/services-agreement,
  https://aistudio.google.com/docs/terms,
  https://developers.google.com/terms.
- The amendment of 2026-12-02: `docs/research/free-model-tiers.md`,
  with every vendor page it quotes; the owner's Hello repo,
  `supabase/functions/_shared/providers.ts`; ADR 037, Generation;
  #2307, #2310, #2311, #2314, #2315.
- ADR 001, one workspace; ADR 005, lazy evaluation; ADR 031, Vercel
  and Neon; ADR 033 and ADR 034, the Kotlin server decided and undone,
  and the project outside pnpm; ADR 035 and ADR 037, content behind an
  offline gate and *call no model*; ADR 052 and ADR 054, feature first,
  then the layers.
- `docs/PRODUCT_REQUIREMENTS.md`, rows N2, N4, N5, W7.
- `.claude/rules/architecture.md`, `kotlin-style.md`,
  `android-testing.md`, `github-workflows.md`, `verification.md`.
- `docs/agents/peer.md`, Content; `docs/agents/multi-session.md`, the
  content reviewer; #2073, a marked sheet and its count.
- `apps/api/src/content/infrastructure/json/frameWorksheetOf.ts`;
  `apps/api/src/content/gate/`; `.github/scripts/android-changed.sh`
  and `needs-deploy.sh`; `apps/android/CLAUDE.md`.
- Spring AI 2.0.0:
  https://spring.io/blog/2026/06/12/spring-ai-2-0-0-GA-available-now/,
  https://docs.spring.io/spring-ai/reference/2.0/api/testing.html.
- Spring Boot's requirements:
  https://docs.spring.io/spring-boot/system-requirements.html.
- Anthropic: https://github.com/anthropics/anthropic-sdk-java,
  https://platform.claude.com/docs/en/about-claude/pricing,
  https://platform.claude.com/docs/en/build-with-claude/batch-processing,
  https://platform.claude.com/docs/en/manage-claude/workspaces.
- Vercel: https://vercel.com/docs/functions/runtimes,
  https://vercel.com/docs/functions/runtimes/container.
- The job posts:
  https://aishippingblog.com/p/what-1000-job-descriptions-reveal
  (2026-03-04, 1 000 and more posts),
  https://dev.to/gnana_6392e836fd500a957dc/ai-engineer-skills-companies-want-in-2026-3449-posting-analysis-5f9l
  (2026-05-12, 3 449 posts).

## Note (2026-12-09): the Groq row is measured at 2 bytes a token

PR #2568 set the Groq `openai/gpt-oss-120b` row of `AiConfiguration.limitTable` to `BytesPerToken.Measured(bytes = 2)`, from #2361's record; #2565 holds the arithmetic, at least 2.106 bytes a token. The Hydrogen row, `gemini-4-hydrogen`, stays `BytesPerToken.Unmeasured`, one token a byte.

This supersedes one passage. *What trunk holds, checked at `b512b28bf`* says **Both rows of the limit table are unmeasured**, one token a byte (A3). Only the Hydrogen row is unmeasured now. That list is a dated fact and stays as written.

A3's rule is unchanged: a measured row holds a dated number of bytes per token, set under the least the model's `usage` has shown, and a row with no measurement holds 1. `BytesPerToken.Measured` holds no date, so this Note carries it. Nothing else here changes.

## Amendment (2026-12-23): the first drafting run has no judge

Settled by the owner on 2026-12-11 (#2383). **The first drafting run
has two filters: the content gate, then the owner's mark on every draft
the gate passes.** No judge marks its drafts. **B3 stands for every
later run**: none starts until a judge clears the bar.

The owner read B3's bar that day on #2361's run, `content-review-2` on
`openai/gpt-oss-120b` over `first-v1`: 5 false keeps where at most 1 is
allowed, 8 good kept where at least 6 are owed. **Not cleared**, and
this amendment does not change that reading. It lets one run go ahead
without a judge. It writes no code.

What stands and what this replaces, for the first drafting run alone:

| Where | Stands | Replaced |
|---|---|---|
| The words | *Draft*, *Brief*, *dropped* | *Drafting run*: its first step alone, in one start or more. *Kept*: a draft the gate passed |
| B1. The later frame | whole | nothing |
| B2. The loop | steps 1 to 3 and 5; the owner alone starts the run | step 4: no judge marks a row. Step 6: the run's record holds each brief's drafts and the model that answered, and the gate's failures are in what `content:drafts` prints |
| B3. The bar | whole, for every later run | it does not hold back the first |
| B4. The models | the candidate, `gemini-4-hydrogen` on the free tier | the judge: there is none, and no draft reaches Groq |
| B5. The cap | the draft step's row, 10 requests and 300 000 tokens | the judge's row bounds nothing |
| B6. The owner's marks | the owner marks each kept draft `ok` or with a cause, at most one `ok` for each brief; a peer session opens the pull request; the content review reads it as any other | the body names no judge, no verdict and no draft a judge dropped, and says that the run had none; a row the review blocks is dropped, never rewritten (Consequences); the 10 %, below |
| B7 and B8 | whole, the re-read of both Google pages before the run included | nothing |
| ADR 064, section 5 | whole: no judge has cleared the bar, so the run drafts for no work word and no unit | nothing |

A start that stops before it prints `complete` does not end the first
run: the owner may start the draft step again, with the same prompt,
model and parameters, while all its starts together stay at or under
B5's 10 requests and 300 000 tokens, the request that stopped a start
counted; once a start prints `complete`, or no request is left, the
first run is over and B3 binds the next.

- **`content:drafts` already prints what the owner marks.** For each
  draft it prints the gate's failures or, when there are none, the
  worksheet row. It reads the file of drafts and calls no model.
- **The owner reads at most 30 rows**: ten requests, three sentences
  each. At most ten frames enter, one for each brief.
- **B6's 10 % measures nothing here.** It is the share of a judge's
  kept drafts that the owner marks with a cause, and it binds that
  judge. With no judge, the same share says how often the candidate
  writes a defect the gate cannot see. The pull request reports it as
  that, and the run is not one of the *two drafting runs in a row*.

### Considered options

- **The next judge first**: a new prompt, model or parameter, measured
  against B3's bar before anything is drafted. It is what B3 asks, and
  every later run still waits for it. For the first run the owner chose
  the marks instead.
- **No judge and no owner's mark**: the gate, then the content review.
  The amendment of 2026-12-03 turned it down, and it stays turned down:
  here the owner reads every draft the gate passes before a pull
  request holds one.

### Consequences

- **The owner reads what a judge would have dropped.** The rows are at
  most the 30 the amendment of 2026-12-03 already counted, with more
  defects among them.
- **The marks are the first labels on a model's own drafts.** They
  measure the candidate behind the gate, and no judge.
- **The owner's `ok` does not vouch for the English.** The owner is
  learning it (the Note of 2026-12-03; ADR 064, section 5), so the mark
  says that the sentence fits the card. Natural American English is the
  delegated reviewer's to judge, on every row (ADR 049, *Who validates
  a batch*). In this run a row that the fresh subagent or that reviewer
  blocks is dropped, never rewritten: a rewrite is a sentence the owner
  never marked.
- **The run spends nothing of Groq's day**, which Hello and the
  sentence feedback share.

References: #3206; #2383, the owner's reading and decision; #2361, the
run it read; #2384, the first drafting run; ADR 037, Generation and
check 7; ADR 049, *Who validates a batch*; ADR 064, section 5;
`apps/api/src/printDraftVerdicts.ts` and
`apps/api/src/content/gate/draftVerdictsOf.ts`;
`apps/ai/app/src/main/kotlin/com/emm/mygame/ai/platform/infrastructure/commandline/draft/DraftArguments.kt`.

## Note (2026-12-25): Groq's day is 100 requests, and its minute 10

Groq's `x-ratelimit-limit-requests` header now states 100 requests a day for `openai/gpt-oss-120b`, and A3's check of the stated limits stopped #2616's run at its first answer with `StaleLimits`. Groq's rate-limits page (https://console.groq.com/docs/rate-limits, read 2026-12-25) lists 10 requests a minute, 100 a day, 8 000 tokens a minute and 200 000 a day. #3356 sets the row of `ProductionLimitTable.kt` to those four; the bytes per token stay 2.

The page did not say which plan its table is for. The headers confirm only the day's requests and the minute's tokens, so the 10 requests a minute and the 200 000 tokens a day rest on the page alone. The numbers are `openai/gpt-oss-120b`'s: `openai/gpt-oss-20b` has no row, and its own are read before it gets one.

This supersedes four passages, each a dated fact that stays as written:

- A1's table, the candidate's row: 10 requests a minute and 100 a day, not 30 and 1 000. Its two token limits stand.
- A1, *the candidate keeps Groq's 1 000*: it keeps 100, still more than the 50 a day of OpenRouter's free models.
- A3, *the day's 1 000 requests never bind first*. The three counts beside it stand, since 66 examples with no retry, 33 with one and 22 with two are each 66 requests. The smaller row of 800 prompt tokens and an output cap of 400 is now bound by requests: 100 examples a day with no retry, not 166.
- B5's table, the judge's row: 30 requests are 30 % of the day's 100, not 3 % of 1 000. The caps of 30 requests and 100 000 tokens stand.

B5 keeps half of the day for Hello in tokens. Its rule counts no requests, and two judging steps are now 60 of the organization's 100. This note adds no rule: the owner starts every run and is the one who counts. ADR 062's note of the same day holds what this changes for the sentence feedback.

A3's rules are unchanged. Nothing else here changes.
