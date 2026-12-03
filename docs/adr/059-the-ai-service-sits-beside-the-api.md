---
status: proposed, the models narrowed to free tiers, the cap counted in requests and tokens and the key replaced by one for each vendor by the amendment of 2026-12-02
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

## References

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
