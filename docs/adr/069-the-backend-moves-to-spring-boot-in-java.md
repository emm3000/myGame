---
status: accepted, amended 2026-12-20, Hono staying the production backend with no end date, the Java backend being practice kept ready for a switch, the freeze lifted, and the cutover and the deletion options without a date, and its one event removed by the amendment of 2026-12-21, and its hand deploy made the last step of the Java work by the amendment of the same day on the deploy, and the lesson files printed into `apps/backend` by the amendment of the same day on the lessons, and a tolerance for the FSRS doubles admitted, and their cases written by `backend:print`, by the amendment of the same day on FSRS
date: 2026-12-17
---
# The backend moves to Spring Boot, in Java

## Context

On 2026-12-17 the owner decided to rewrite the backend in Spring Boot
and Java, to consolidate Spring Boot and learn what the Java job market
uses. **This reverses the position of 2026-12-01**, which ADR 059
records: *Townword is never rewritten: the service sits beside the Hono
api*. That ADR refused this option as *parity work on a working api*.
It still is: the owner now wants it as practice. No learner gains.

What trunk holds, checked at `e81a0d593`; each section names the rest:

- **The backend is `apps/api` on Hono and `packages/domain`**: 5
  features, 18 use cases, 25 controllers, 12 tables, 61 migrations.
- **The wire is 25 operations** in `apps/api/openapi.json`, emitted from
  the zod schemas of `packages/contracts`. Android's client is generated
  from the file, and the web imports the schemas.
- **Both clients reach the api through one address**: the web rewrites
  `/api/*` to `mygame-api-six.vercel.app`, and Android's release build
  calls `https://mygame.emm3000.com/api/`.
- **A JVM already runs on this host.** `mygame-ai` is Spring Boot 4.1.3
  on Java 17, with no database. One cold request was measured: 4.84 s
  after 20 minutes idle, 0.60 s and 0.88 s warm (#2423).

## Decision

**The backend is rebuilt as `apps/backend`: Spring Boot 4.x on Java 25,
a Gradle build of its own. It answers the same wire on the same
database. One cutover moves every request to it, and then Hono is
deleted. It starts when ADR 068's tickets, #2772 to #2785, are merged.**
The owner accepted it on 2026-12-17, on a summary of the freeze, the
bar with Hono as the fallback, the slices, the rollback and the gate.

### 1. The project

- **`apps/backend`**, root project `myGame-backend`, package
  `com.emm.mygame.backend`, Vercel project `mygame-backend`: **the same
  names before and after the cutover**, so the riskiest step renames
  nothing. What answers `/api/*` is still called *the api*.
- **A Gradle build of its own, as `apps/ai` is**: its own wrapper and
  version catalog, every version exact, no `package.json`.
- **The stack is the owner's**: Spring MVC on virtual threads, Security,
  Bean Validation, Data JPA with Hibernate, Flyway, JUnit, AssertJ,
  Testcontainers, ArchUnit. No Lombok, Kafka, Redis, WebFlux, command
  bus or microservices. Kotlin is a later phase, one feature as a pilot.

### 2. The shape

Strict hexagonal: feature first, then `domain`, `application` and
`infrastructure`. ADR 052's features and ADR 055's order stand. A
project in this shape ran green on 2026-12-17, on Java 25 and Spring
Boot 4.1.3. Its advice answers `ProblemDetail`, which section 3 forbids.

| Rule | Why, and what checks it |
|---|---|
| Two modules: `core` holds `domain` and `application`; `app` holds `infrastructure` and Spring Boot | `core` depends on `spring-context` and `spring-tx` alone, so a web or JPA type does not compile there |
| `domain` is plain Java. `application` takes only `@Service` and `@Transactional` from Spring | ArchUnit |
| A use case is one class named by a verb phrase (`AnswerReview`), with one public `execute(command)`, in a folder per action (`application/answer/`) beside its command and result. It calls no other use case | ArchUnit. Never `final`: in that project a `final` class with `@Transactional` stopped the context (`Could not generate CGLIB subclass`) |
| No interface for one implementation, no `port/in` or `port/out` folder, no unit-of-work port | `@Transactional` is the unit of work, and Spring builds the classes: no `composeUseCases` file |
| A repository interface lives in `domain` (`CardRepository`). `infrastructure/persistence` holds `CardRepositoryAdapter`, `CardJpaRepository`, `CardEntity` and `CardMapper` | a domain object and a JPA entity are two classes, so Hibernate shapes no rule |
| `infrastructure/http` holds one controller per endpoint with its request and response records. A simple read goes from the controller to a read port | the use-case admission of `architecture.md`, unchanged |
| A failure is an unchecked domain exception in one sealed hierarchy per feature, mapped in a `@RestControllerAdvice`. This replaces `Result` on the server | the advice switches over the sealed type, so an unmapped refusal does not compile. Unchecked, because by default Spring rolls back on a `RuntimeException` and not on a checked one: *a refusal writes nothing* (ADR 065) holds with no rule per method |
| An event only for a reaction that may come later. The one event is `PlayerSignedUp`, published through `DomainEventPublisher`, a port of the domain. Its `@TransactionalEventListener` sends the verification mail after the commit | answering a review stays direct calls in one transaction |
| A mutating use case's transaction starts by locking the player's row. `AskSentenceFeedback` is not `@Transactional` | N4; and no transaction may stay open while it calls the AI service (ADR 062, section 2) |
| Time is an injected `java.time.Clock`. No `@Scheduled` | ADR 005 and N2 stand |
| No god files | a size check fails the build, as `checkStructure` does in `apps/ai` |

### 3. The contract, and the proof

**No client changes at any step**: Android is still generated from
`openapi.json` and the web still imports `packages/contracts`. So a red
client build always means that the server differs.

- **The error shape is frozen**: `ApiError` (ADR 038), its 18 kinds,
  the two with `params`, every status, and the refusals with no body
  (`respondRefusal.ts`). **No `ProblemDetail` during the migration.**
  The advice also maps what Spring answers by itself, and Spring
  Security is set as Hono is: stateless, no form, no CSRF token.
- **TypeScript prints and Java reads**, as for `apps/ai` (ADR 059,
  section 4). A command of `apps/api` runs scripted sittings on Hono
  and prints each exchange: request, status, `Set-Cookie`, body. The
  clock, ids, tokens and random source are fixed, as `createApp` lets a
  test do, and its content is a small directory no new lesson moves.
- **The Java tests replay the record** on Postgres in Testcontainers and
  compare every answer, JSON as values, nothing masked. It is complete
  with every operation, every status each declares, every `ApiError`
  kind and every refusal with no body.
- **Each server reads what the other wrote**: a CI job runs a sitting on
  one and reads it on the other, both ways. The rollback rests on it.
- **zod stays the one place a wire shape is written.** The deletion
  moves the emitter of `openapi.json` into `packages/contracts`, on the
  library `@hono/zod-openapi` wraps. The file must come out unchanged.

### 4. The database

| Question | Decision | Why |
|---|---|---|
| The baseline | Flyway's `V1__baseline.sql` is a `pg_dump` of the schema Drizzle's migrations build. A CI test builds one database with each tool and fails on any difference | the tests get the real schema on an empty database |
| Who owns the schema | Drizzle until the deletion; then Flyway. **No `V2` exists until Hono is deleted**, and `V2` drops Drizzle's journal | Hono can always take the database back |
| Data | none moves. At the cutover production is marked once with Flyway's `baseline` at version 1, which writes Flyway's history table alone. `baselineOnMigrate` stays off | its page warns that it *removes the safety net* against a wrong database |
| When Flyway runs | in `deploy.yml`, on the direct URL, never at startup | as `drizzle-kit migrate` does today (ADR 031): a cold start pays no migration, a broken one deploys nothing |
| Hibernate | `ddl-auto=validate`, never another value | the tests validate against what Flyway built. Unverified: that it passes over the eight Postgres enums and the checks; `account` finds out |
| The connection | Neon's pooled URL through a small HikariCP pool, which validates a connection before use and retires it by `maxLifetime` | the pooler is PgBouncer in transaction mode: it refuses `SET`, session advisory locks and SQL `PREPARE`, and supports a JDBC driver's protocol-level prepared statements. So no code sets session state, and the player's lock is a row lock in its transaction |
| The variables | `mygame-backend` has its own: a JDBC URL, a user and a password. Until the cutover they name a Neon branch, never production | pgJDBC refuses `postgresql://user:password@host`, the form of today's `DATABASE_URL` |

### 5. Sessions, passwords and FSRS

| What must survive | Decision | Proof |
|---|---|---|
| Sessions | opaque sessions stay: 32 random bytes in the cookie `session` or as a bearer, stored as a SHA-256 digest. A filter of `account` turns either into the `PlayerId`. JWT between the api and `apps/ai` is a possible last step, not part of this | the cutover signs nobody out: the cross-read of section 3 signs in on one server and reads the session on the other |
| Passwords | trunk writes Argon2id, `m=19456,t=2,p=1`, with `@node-rs/argon2` 2.2.1. Java uses Spring Security's `Argon2PasswordEncoder(16, 32, 1, 19456, 2)`, which reads the parameters from the stored hash | **proven both ways on 2026-12-17**: Spring Security 7.1.3 on Bouncy Castle 1.86 matched trunk's hash and refused a wrong password, and `@node-rs/argon2` did the same with Java's hash. `account` keeps both as tests |
| FSRS | TypeScript computes the cases and the Java tests check them. A script of `packages/domain` prints chains of reviews: each state, rating and instant, with the stability, difficulty, due instant and retrievability that follow. The file is committed with the Java tests, and a Vitest test fails if it drifts | Java must give **the same due instant and the same doubles to the last bit**: they are stored as `double precision` and each feeds the next review. Unverified: that V8's and the JDK's power functions agree. A case that differs is reported before any tolerance is admitted |

### 6. What happens to each TypeScript part

| Part | Fate | Why |
|---|---|---|
| `apps/api`, Hono, Drizzle | deleted in the last slice | the goal |
| `packages/domain` | deleted. The web's one import, the type `WordStanding`, moves to `packages/contracts`, which already declares its values and imports nothing of the domain | nothing else reads it once the gate moves |
| `packages/contracts` | stays, for the web. It gains the emitter and loses the content files' schemas | section 3 |
| `packages/catalog` | stays the only source of copy. Its generator writes two more files for Java, under its drift test, as it writes each `strings.xml`: the four `mail.*` keys, and the keys of `fixedCopyKeys.ts`, which the gate's chrome check reads | the server ships no ICU runtime either |
| `apps/api/content` | stays until the deletion, since Hono's bundle reads it there; then it moves to `apps/backend/content`. One copy in git at all times | Vercel builds the image from the project's root |
| The content gate, 57 files | ported in the `content` slice: plain Java in `core`, run by a JUnit test over the shipped lessons. One check differs: the chrome check parses each message of `packages/catalog/en.json` with `@formatjs/icu-messageformat-parser`, so in Java it lives with the test, and its parser is a test dependency (Open question 3) | it calls the domain's `headwordOf`, `lemmaWordsOf`, `isUnitLemma` and `bandOf`. Left in TypeScript, it would keep those alive and write the lexicon's rules twice |
| The files printed for `apps/ai` | Gradle tasks print them, byte for byte what `content:worksheet-rows`, `content:briefs` and `content:drafts` print on trunk's content | `apps/ai` parses them at its edge (ADR 059, section 4) |

### 7. Hosting, and the bar

`mygame-backend` runs on Vercel's Container runtime, as `mygame-ai`
does. **The JVM's cold start is the biggest risk**: the container scales
down after 5 idle minutes, so each sitting starts cold. Slice 1 measures.

- **The bar**: 10 cold requests of `/health`, each after 6 idle
  minutes. **Go on when the median is at most 5 s and none passes
  10 s.** Five is what `mygame-ai` took once, with less to start. Hono
  is measured the same way, so the owner sees the cost.
- **What the numbers hold.** `scripts/mygame-cold-health` takes them.
  Before Tomcat listens, the backend opens a Neon connection to validate
  its schema, so its cold `/health` includes that connection and, when
  Neon is suspended, the wake-up. Hono's never touches Neon. Once
  started, the backend's `/health` queries nothing, so what a fresh
  pooled connection costs after 10 idle seconds is measured by the first
  slice whose route queries.
- **Active CPU has a bar too.** Hobby gives all projects 4 hours a
  month, and past a limit a feature stops for 30 days (ADR 062, section
  3): here, the whole app. All projects used 31 min 52 s in 30 days
  (#2423). Go on when a month of the owner's sittings, at the cost
  slice 1 reads, keeps every project under 2 of the 4 hours.
- **Over a bar, in order**: the JVM's AOT cache in the image; a native
  image; then **stop**, and Hono stays. Never a timer that keeps it
  awake (N2, W7), a paid plan or another host without a new decision.

### 8. The slices, the freeze, the cutover and the rollback

| # | Slice | What it owes |
|---|---|---|
| 1 | Skeleton | the build, ArchUnit, the size check, CI's `backend` job, the image and `mygame-backend`. It starts all the api will start: MVC, Security, JPA over Hikari on a Neon branch, and `/health` with Hono's body. Section 7's bars decide whether slice 2 starts |
| 2 | `account` | `V1` and the schema test; the filter; both password tests; `PlayerSignedUp`; the mailer; the record's command. With them, what trunk's `account` reads of `learning`: `Scaffold`, `Lesson`'s ids and `chromePhaseOf`, all `domain`, and the tables `cards` and `retained_lessons` behind its chrome reader (ADR 052's schema exemption). The reset mail must still leave after the response: unverified on a container |
| 3 | `placement` | the lesson reader, and the 12 files of `learning` that trunk's `placement` imports, in 39 lines. Eleven are `domain`: `Band`, `BandCatalog`, `bands`, `BandStart`, `BandStartRepository`, `BandWord` and `Headword` of `curriculum`; `Lesson`, with the `WordFrame` it imports, and `compareWordIds`; `Scaffold` and `glossOf` of `scaffold`. One is `application`, `mutateLearner`, which is not ported: it is `@Transactional` and `Accounts.lockPlayer`, slice 2's. So `placement` reads `learning`'s `domain` alone, and the ArchUnit rule is ADR 055's as written: a class reads another feature's `application` package only when that feature is to its left in `platform <- content <- account <- learning <- placement`, and `domain` packages are not ordered. They do cross back: trunk's `learning` reads `PlacementRepository`, `PlacementScore`, `placedOutBandsOf` and `placementScoresOf`, and `content` reads `PlacementWordCatalog`, all `domain` of `placement` |
| 4 | `learning` | the FSRS cases; reviews, lessons, texts, frames, the learner read, sentence feedback; N3's figure, warm |
| 5 | `content` | the gate and the three printed files |
| 6 | Cutover | below |
| 7 | Deletion | section 6; `V2`; the edits of section 9. Its ticket is filed, with its blocking edges, before slice 1 merges (ADR 040) |

- **The freeze.** From slice 2 to the deletion no ticket adds or changes
  a route, a refusal, a table or a rule, in Hono or in Java. A bug is
  fixed in Hono, its record printed again, and Java follows.
- **The cutover is one commit: the rewrite in `apps/web/vercel.json`
  names the backend.** Before it, the record is complete and green, the
  cross-reads pass, the schemas are equal, the owner has used the Java
  api on a Neon branch of production, `mygame-backend` holds
  production's variables and `baseline` has run. **No period where both
  write**: no client names Hono's own domain.
- **The rollback is reverting that commit**: Hono serves again on the
  same schema and reads what Java wrote, until the owner starts the
  deletion. A Neon branch taken at the cutover is the way back from
  wrong rows, and it loses the reviews since.

### 9. What is amended, and the edits that follow

This pull request changes the status lines of the ADRs it amends, and
no other file. Every ADR was searched for `packages/domain`, Hono,
Drizzle, esbuild, `Result`, the composition root and Vitest.

| ADR | What changes |
|---|---|
| 001 | the api leaves the pnpm workspace, at the deletion; one repository stands |
| 004 | the rule stands and moves: the rules live in a layer no framework enters, `domain` in `core`, plain Java, with its port interfaces, time through a clock and no use case for a pass-through. The module's dependencies and ArchUnit replace the leak check. What goes: the package, its TypeScript and the web's reuse of it; *zero runtime dependencies*, since `core` carries `spring-context` and `spring-tx` for `application`; *use cases return `Result<T, DomainError>` and never throw*, for sealed exceptions; *composes them in one file*, for Spring; the arrow from `packages/contracts` to the domain |
| 006 | Postgres stands; JPA and Flyway replace Drizzle |
| 008 | the lessons stay JSON files, read at start-up through a port of the domain; the folder becomes `apps/backend/content` at the deletion, and Java parses them in place of the zod schema of `packages/contracts` |
| 031 | *The api is one function built from a JavaScript bundle* gives way to a container; `mygame-backend` replaces `mygame-api`; the migrate step runs Flyway. Neon and its two URLs stand |
| 034 | *The server stays in TypeScript* is reversed; its contract and its bearer stand |
| 036 | the scheduler and its rules stand, py-fsrs 6.3.2 still winning a difference; *a pure function in `packages/domain`, ported to TypeScript* becomes Java in `core`, under section 5's proof |
| 037 | the checks stand; *a Vitest suite in `apps/api`* becomes a JUnit suite that CI's `backend` job runs, not `pnpm gate` (section 6) |
| 038 | the catalog, its key set and its generator stand; the api's typed TypeScript functions give way to the generated Java of section 6, and `apps/api -> packages/catalog` leaves the workspace's arrows |
| 052 | sections 1 and 2 stand; 3 was superseded by ADR 054; 4 keeps the one line ADR 054 left it, *a pass-through earns no file*; 5 to 9, the file names, the limits, the checks, the map and the standards' homes, are rewritten for Java |
| 054 | sections 1, 6 and 7 stand, on `core` and `app`: the three layers, the controller class, the gatherers in `infrastructure/http`. 3 keeps its class and loses its steps; 4's unit-of-work port and 5's `composeUseCases.ts` give way to section 2; 2, 9, 10 and 12, the folders, what stays a function, the tests and the checks, are rewritten for Java; 8, 11, 13 and 14 record a migration that is done |
| 055 | sections 1 and 2 stand, read in `core`; section 3's Biome overrides give way to the ArchUnit rule of section 8, slice 3 |
| 059 | *Townword is never rewritten* is reversed; section 4 stands, printed by Java. `apps/ai` keeps its own laws |
| 015, 035, 041 to 045, 048, 049, 062 to 068 | untouched. Each names a `DomainError` member, a Drizzle adapter or a path of `packages/domain` or `apps/api` as the place of a rule: Java ports the rule, and a refusal keeps its `kind` |
| 002, 027, 028, 046, 056, 061 | untouched: they name those in passing. No other ADR in force names them, and a superseded one takes no clause |

Edits that follow, none made here. New: `backend-architecture.md` and
`java-style.md` in `.claude/rules/`; `apps/backend`'s `CLAUDE.md` and
`ARCHITECTURE.md`. Changed: `architecture.md`, `typescript-style.md`,
`testing.md`, `principles.md`, `verification.md`, `github-workflows.md`,
the root `CLAUDE.md` and `ARCHITECTURE.md`, `docs/agents/peer.md`, PRD
row N3, `scripts/mygame-structure-check`. CI: a `backend` job in `ci.yml`
behind a `backend-changed.sh`; two jobs for it in `deploy.yml`;
`needs-deploy.sh`; `android-changed.sh`.

## Considered options

- **Stay on Hono.** No cost, no risk, and the learner loses nothing. It
  is what section 7 falls back to. Not chosen: the goal is the Java.
- **Kotlin from the start.** The owner knows it and `apps/ai` uses it.
  Not chosen: Java is the practice the owner wants. Kotlin comes after.
- **Java beside Hono, routes moved one at a time.** Smaller steps, each
  live at once. Rejected: two servers would write one database for the
  whole migration, which *rebuild, never adapt* calls a shim.
- **Migrate before the redesign.** Rejected by the owner: the redesign
  is what the learner feels, and it would move the wire under the port.
- **`ProblemDetail`, or a spec emitted by Java, now.** Both are market
  practice. Not now: either changes the clients mid-migration.
- **The gate left in TypeScript**, and **Flyway at startup**: rejected
  in sections 6 and 4. **`mygame-api` pointed at the container**:
  rejected, since its rollback is a redeploy, not one reverted line.

## Consequences

- **Features stop** from slice 2 to the deletion; new lessons go on.
  **Each sitting may start slower**: the bar bounds that, no more.
- **A wire shape is written twice**, in zod and in a Java record. The
  record ties them.
- **Trunk's tests do not carry over**, but for the record, the FSRS
  cases and the gate's cases. The rest is written again.
- **Two JVM projects, two sets of laws**: in `apps/ai` a failure is a
  value and Spring scans nothing; here it is thrown and Spring scans.
- **Testcontainers starts Postgres on the owner's machine** at each
  test run, under the machine-safety rules.

## Open questions

1. **Who writes the Java.** The orchestrator recommends that a session
   writes the skeleton and `account` as the example and the owner
   writes the rest with review, since learning is the goal. Unanswered.
2. **The CPU bar's number.** The owner accepted 5 s and 10 s. The 2
   hours of section 7 were not in what the owner read: unanswered.
3. **The Java's formatter and linter**, and the ICU parser of the gate's
   chrome check. The tickets of slices 1 and 5 name them.

## References

- ADR 001, 004 to 006, 008, 031, 034, 036 to 038, 040, 052 to 055, 059,
  062, 063, 068; #2423, #2772 to #2785; PRD rows N2 to N4 and W7.
- `apps/api/openapi.json`; `app.ts`, `Argon2PasswordHasher.ts` and
  `tokenDigest.ts` in `apps/api/src`; `apps/web/vercel.json`.
- Read on 2026-12-17:
  - https://vercel.com/docs/functions/runtimes/container
  - https://neon.com/docs/connect/connection-pooling
  - https://neon.com/docs/guides/java
  - https://github.com/brettwooldridge/HikariCP/wiki/About-Pool-Sizing
  - https://documentation.red-gate.com/fd/flyway-baseline-on-migrate-setting-277578974.html
  - https://docs.spring.io/spring-boot/reference/features/spring-application.html
  - https://docs.spring.io/spring-framework/reference/integration/aot-cache.html
  - https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html
  - https://raw.githubusercontent.com/spring-projects/spring-security/main/crypto/src/main/java/org/springframework/security/crypto/argon2/Argon2PasswordEncoder.java

## Amendment (2026-12-20): Hono stays, and Java is practice

On 2026-12-20 the owner decided that **Hono stays the production backend,
with no end date**. The Java backend goes on as the way they learn Spring
Boot, written to production standards and kept easy to switch to. This
ADR planned the opposite: one cutover, then the deletion of Hono.

The body above stays as it was accepted. Where it and this amendment
differ, this amendment wins, and the table below names each sentence.

### What the owner decided

1. **Hono serves both clients.** The cutover and the deletion (section 8,
   slices 6 and 7) are options the owner may take one day. Neither is a
   plan, and neither has a date.
2. **The freeze of section 8 is lifted.** Routes, refusals, tables and
   rules change in Hono as the product needs.
3. **Java may lag.** It catches up when the owner works on it, and it
   never holds a Hono change back.
4. **What keeps the switch easy stands**: the same wire, proven by
   replaying Hono's record; the same schema, which Drizzle owns; sessions
   and passwords each server can read from the other; and the one-line
   rewrite in `apps/web/vercel.json`, whose revert is the rollback.
5. **The switch is easy only once every operation is ported.**
6. **The way of working stands**: the Java rules, the tests, the review,
   small pull requests, and the owner's approval of each one.
7. **`mygame-backend` is deployed by hand, never by a push.** #2868 did
   it: `.github/workflows/deploy-backend.yml` runs only when someone
   starts it.

### What trunk holds, checked at `724e95154`

- **Java answers 1 of 27 operations**, `GET /health`. The Context's 25
  was right at `e81a0d593`; ADR 068 then added `GET /lessons/{lessonId}`
  and `GET /words`.
- **Slice 1 is done. Slices 2 to 5 are not started**: no record, no
  `V1__baseline.sql`, no Flyway, no FSRS cases and no entity exist.
- **No client calls the backend.** `apps/web/vercel.json` sends `/api/*`
  to `mygame-api`, and Android's release build goes through the web.
- **Section 7's latency bar is met**: the native executable's ten cold
  starts had a median of 2.695 s and a maximum of 3.131 s, against 5 s
  and 10 s. Hono's had 2.617 s and 3.081 s (#2828).
- **The CPU estimate is under its bar**: all projects used 48 min 41 s in
  30 days, against 2 hours. What the native executable costs alone, and
  what a request that queries costs, are not measured (#2828).

### What this overrides

A sentence not named here stands. *Until the cutover* and *until the
deletion* now mean *with no end date*, and *at the cutover* and *at the
deletion* mean *if the owner chooses it*.

Where a row names a proposal, that proposal replaces the accepted
sentence, as corrected below: the owner agreed to all six on 2026-12-20,
and the orchestrator then changed parts of them. They are written out
after the table, and what the orchestrator changed is listed after them.

| Where | The sentence | Read now |
|---|---|---|
| Title | *The backend moves to Spring Boot, in Java* | a Java backend is built beside Hono, as practice |
| Decision | *The backend is rebuilt as `apps/backend`*; *It answers the same wire on the same database*; *One cutover moves every request to it, and then Hono is deleted* | it is built there and serves no client; it answers the same wire on the same schema, in a database of its own, a Neon branch and never production's; decision 1 |
| 2 | *This replaces `Result` on the server* | in `apps/backend` alone; Hono keeps `Result` |
| 3 | *No client changes at any step*; *So a red client build always means that the server differs* | Java changes no client; Hono and the clients change together, as the product needs |
| 3 | *The error shape is frozen* | Java copies Hono's error shape, which may change |
| 3 | *No `ProblemDetail` during the migration* | none while Java must answer as Hono does |
| 3 | *It is complete with every operation, every status each declares, every `ApiError` kind and every refusal with no body* | true of the record; Java replays the operations it has ported, and all of them before a switch |
| 3 | *a CI job runs a sitting on one and reads it on the other, both ways* | no CI job: a script, run when Java catches up (proposal 3) |
| 3 | *The deletion moves the emitter of `openapi.json` into `packages/contracts`* | only if Hono is deleted |
| 4, The baseline | *A CI test builds one database with each tool and fails on any difference* | the printing of `V1` compares the two schemas, and no CI test does (proposals 1 and 2) |
| 4, Who owns the schema | *Drizzle until the deletion; then Flyway. No `V2` exists until Hono is deleted, and `V2` drops Drizzle's journal* | Drizzle, with no end date, and no `V2` |
| 4, Data | *At the cutover production is marked once with Flyway's `baseline` at version 1* | only if the owner switches |
| 4, When Flyway runs | *in `deploy.yml`, on the direct URL, never at startup* | never at startup stands; `deploy.yml` runs Drizzle's migrations, and Flyway, once slice 2 brings it, runs in the Java tests |
| 5, FSRS | *a Vitest test fails if it drifts* | that test is not written (proposal 2) |
| 6 | the *Fate* column: each *deleted*, each *moves*, *It gains the emitter and loses the content files' schemas*, and the Gradle tasks that print for `apps/ai` | every TypeScript part stays and stays in use. Slice 5 ports the gate and the printers as practice; the Vitest gate and the api's printers are the ones that count |
| 6, `packages/catalog` | *Its generator writes two more files for Java, under its drift test* | a command of their own writes them, and the drift test leaves them out (proposal 2) |
| 7 | *Section 7's bars decide whether slice 2 starts* (section 8, slice 1); *Over a bar, in order* | answered: the owner read the figures on 2026-12-20 and said to go on |
| 8, slice 6 | *Cutover* | decision 1; *The cutover is one commit* and *The rollback is reverting that commit* still say how a switch is made |
| 8, slice 7 | *Deletion*; *Its ticket is filed, with its blocking edges, before slice 1 merges* | decision 1; #2829 stays open and waits on the owner's choice |
| 8, slice 2 | *`V1` and the schema test* | `V1` alone: the printing compares the two schemas, and no CI test does (proposals 1 and 2) |
| 8, slice 3 | the 12 files and their 39 lines | a count of 2026-12-17; the slice's ticket counts again |
| 8, The freeze | *From slice 2 to the deletion no ticket adds or changes a route, a refusal, a table or a rule, in Hono or in Java*; *A bug is fixed in Hono, its record printed again, and Java follows* | decisions 2 and 3 |
| 9 | the *What changes* column | nothing in it changes the api in production. What it says of Java binds the Java of `apps/backend` alone, and the rest waits on a switch. The thirteen status lines it changed now say what is in force |
| 9, Edits that follow | *two jobs for it in `deploy.yml`*; the edits that assume Hono is gone | decision 7; they wait on the deletion |
| Considered options | *Stay on Hono*: *Not chosen: the goal is the Java* | chosen for production; the Java goes on beside it |
| Considered options | *The gate left in TypeScript*, rejected | the gate that counts stays in TypeScript while Hono is in production; slice 5's Java port is practice |
| Consequences | *Features stop from slice 2 to the deletion*; *Each sitting may start slower* | neither happens: Hono is not frozen and serves every sitting |
| Open question 1 | *Unanswered* | answered by the owner on 2026-12-17: sessions write the Java, and the owner reviews each pull request (#2820) |
| Open question 2 | *unanswered* | closed: the owner read the estimate on 2026-12-20 and said to go on (#2828) |

*Java beside Hono, routes moved one at a time* stays rejected: Java may
stand beside Hono, but a switch moves every request at once, so two
servers never write production's database together.

### Proposals the owner agreed to

None of these six came from the owner. The session that wrote this
amendment proposed the first five, and the orchestrator the sixth. The
owner agreed to all six on 2026-12-20 (the comment on #2869). Their reviews
found flaws, so the text below is corrected, and the table after it says
what the orchestrator changed. The owner did not decide those changes.
Nothing here is built: slice 2's tickets build it.

1. **Java reads printed files, all from one commit of `trunk`.** There are
   four: Hono's record, `V1__baseline.sql`, the FSRS cases and the chrome
   lessons. They are committed in `apps/backend`, beside a file that holds
   that commit's SHA, which the printing writes. Printing also checks
   them: the record is complete, and `V1`, applied to an empty database,
   gives the schema Drizzle's migrations give.
   - *The chrome lessons* file holds the id of each chrome lesson and the
     ids of its words, and nothing else. Every answer that carries a
     player has a `chromePhase`, which is computed from the player's
     scaffold, those ids and the player's progress: for the scaffold
     `none` it is `english`, whatever the other two hold. The image is
     built from `apps/backend` alone, so it cannot read
     `apps/api/content`, where the one copy of the content stays
     (section 6).
   - *The replay needs other ids.* Hono's record is printed over a small
     content directory of its own (section 3), so the tests that replay
     it use that directory's chrome lessons, never the shipped ids of
     this file.
2. **No check of a Hono pull request reads those files.**
   `backend-changed.sh` keeps listing `apps/backend/` and `ci.yml` itself,
   so a change in Hono never runs the Java tests.
   - The Vitest test on the FSRS cases is not written.
   - The catalog's Java files are written by a command of their own, never
     by `catalog generate`, and the catalog's drift test leaves them out.
     Otherwise a Hono pull request that edits a mail's copy would have to
     commit a file in `apps/backend`, and that runs the Java tests.
   - A Hono pull request owes Java one thing: the printing commands must
     still compile. They are TypeScript, in `packages/domain` for the FSRS
     cases and in `apps/api` for the other three files. The catalog's
     command, in `packages/catalog`, must compile too. If a change breaks
     one some other way, the next printing finds out and repairs it.
3. **Java catches up at the start of each slice**, in a pull request of
   its own. At one commit, `trunk`'s tip, it prints the files again and
   runs the catalog's Java command. Then it fixes the Java tests that turn
   red. `V1` is written again, never followed by a `V2`: no lasting
   database holds Flyway's history (proposal 6), so nothing remembers the
   old one. From the slice that ports sign-in, it also runs the cross-read
   of section 3, both ways, as a script whose output goes in the pull
   request. No new CI job.
4. **Two questions show how far Java lags.**
   - *How many operations are ported?* Two commands count them, and they
     work today (`apps/backend/CLAUDE.md`). They print 1 and 27.
   - *What changed in Hono since the files were printed?*
     `git log --oneline <SHA>..origin/trunk -- apps/api/openapi.json apps/api/src apps/api/migrations apps/api/content packages/domain/src packages/contracts/src packages/catalog`.
     Each line is a change to read, and not always one to port: Android's
     copy is in `packages/catalog` too. For example, files printed at
     `e81a0d593` would be 32 commits behind `724e95154`, with no migration
     among them.
5. **Before a switch the lag is zero.** Both counts are equal, the files
   are printed at the commit `mygame-api` runs, and the second question
   prints nothing. From that printing until the switch, no change to
   those paths merges, so new lessons and new copy wait too. The rest of
   section 8's list for the cutover holds too.
6. **`mygame-backend` is deployed by hand once, at the close of each
   slice.** Before it, Drizzle's migrations, at the printed commit, give
   the Neon branch its schema: Hibernate validates at start, and the
   application does not start on a table or a column it lacks. Until a
   switch, Flyway is a test dependency alone. It runs `V1` only on the
   tests' databases, so no lasting database holds its history.

What the orchestrator changed on 2026-12-20, after the owner agreed
(#2870):

| Proposal | As the owner read it | Why it changed |
|---|---|---|
| 1 | three printed files | without the chrome lessons, Java cannot compute `chromePhase`. The fourth file is the orchestrator's choice. #2874's review then added the scaffold and the ids the replay needs (#2875) |
| 2 | one printing command, in `apps/api`; the catalog's generator writes the Java files; `backend-changed.sh` lists `apps/backend/` alone | section 5 puts the FSRS script in `packages/domain`; `catalog generate` writes every file, and its output is committed; the script also counts `ci.yml` |
| 3 | it *runs the generator* | it follows proposal 2. It now says that the catalog's files come from the same commit, or the SHA would not date them |
| 4 and 5 | paths without `apps/api/content` and `packages/catalog`; 16 commits behind | a changed lesson or mail showed no lag, and could merge just before a switch |
| 6 | the Neon branch *gets the schema*, with no tool named | if Flyway gave it, the branch would keep Flyway's history, and the next `V1` would fail its checksum |

### What it costs

- **Java can fall far behind**, and the longer it does, the larger the
  next catch-up. No check warns of it; someone has to ask.
- **The switch is not a way out today.** If Hono failed now, Java could
  answer `/health` and nothing else.

### Still open

- Open question 3's second half: the ICU parser of the gate's chrome
  check, for slice 5. The formatter and the linter are settled: Spotless
  with google-java-format, and Checkstyle (#2820, #2823).
- **After a switch**, how long Hono is kept for the rollback, and whether
  the wire and the schema pause meanwhile. The rollback needs Hono to
  read what Java wrote. The owner decides it with the switch.

Read for this amendment: #2820, #2823, #2827, #2828, #2829, #2867 to #2870, #2872;
`apps/api/openapi.json`, `apps/web/vercel.json`,
`apps/android/app/build.gradle.kts`, `.github/workflows/deploy.yml`,
`.github/workflows/deploy-backend.yml`,
`.github/scripts/backend-changed.sh`, `packages/catalog/CLAUDE.md`,
`chromePhaseOf.ts` in `packages/domain/src`, and the sources under
`apps/backend`.

## Amendment (2026-12-21): a sign-up's mail is a direct call, and no event is left

On 2026-12-21 the owner chose that **the sign-up's controllers send the
verification mail themselves, after `SignUp.execute` returns** (#2927).
The backend's one event goes, and nothing takes its place. No client
calls the Java backend, so no player was affected.

### Why

Section 2 had a `@TransactionalEventListener` send the mail *after the
commit*. That is true and not enough: Spring runs the listener after the
commit and **before it gives the connection back**. In spring-tx 7.0.11,
`AbstractPlatformTransactionManager.processCommit` calls
`triggerAfterCompletion`, which runs the listener, and only then
`cleanupAfterCompletion`, which releases the connection. The Javadoc of
`TransactionSynchronization.afterCompletion` warns of it: *the
transactional resources might still be active and accessible*.

So each mail held one of the pool's 2 connections for the whole send, and
two sign-ups waiting on a slow mail server held them all. Measured on
2026-12-20, on the JVM, with two sign-ups at once and an unrelated
`GET /auth/session`:

| Mail server | The sign-ups | `GET /auth/session` |
|---|---|---|
| accepts and never greets | 201 after 3.1 s | 401 after 2.0 s |
| takes 2.5 s for each reply | 201 after 16.3 s | **500 after 8.2 s**, at the pool's `connection-timeout` |

SMTP's limit of 3 seconds bounds one read, never the whole send.

### What this overrides

A sentence not named here stands.

| Where | The sentence | Read now |
|---|---|---|
| 2 | *An event only for a reaction that may come later. The one event is `PlayerSignedUp`, published through `DomainEventPublisher`, a port of the domain. Its `@TransactionalEventListener` sends the verification mail after the commit* | no event exists, and neither does the port. `SignUp` answers `SignedUp`: the session, and the `VerificationLink` to mail. Each of the two sign-up controllers then calls `SendVerificationMail`, as the resend's does |
| 8, slice 2 | *`PlayerSignedUp`* | not owed |

The rest of section 2's row stands: answering a review stays direct calls
in one transaction. Its first sentence stays as the bar for a new event.

### What it costs

- **Each controller that signs a player up must send the mail.** Nothing
  in the compiler asks for it; `SignUpMailConnectionTest` fails if either
  of today's two does not.
- **The answer still waits for the mail**, as Hono's does. Only the
  connection is free meanwhile (`SignUpMailConnectionTest`).
- **A mail is still lost if the process stops between the commit and the
  send**, as it was with the listener. The player asks for another with
  `POST /auth/verify-email/resend`.

### What would bring an event back

A second reaction to one fact, which may come later and which the caller
should not know about. It is a new decision, never a ticket's choice, and
its listener must not call another service while it holds the
transaction's connection. A mail that has to survive a stopped process is
not a reason for this event: it was in memory, and would be lost too.

### Considered options

- **Keep the listener and run it on another thread, with `@Async`.** The
  answer would stop waiting for the mail. Rejected: whether Vercel's
  container finishes work after its answer is not known, the question
  #2907 waits on.
- **A larger pool.** Rejected: it moves the limit and does not remove it,
  and each instance would hold more of Neon's connections.

Read for this amendment: #2906, #2907, #2927; the sources of spring-tx
7.0.11; `SignUp.ts` in `packages/domain/src/account/application`; the
sources under `apps/backend`.

## Amendment (2026-12-21): the hand deploy is the last step of the Java work

On 2026-12-21 the owner decided that **`mygame-backend` is deployed by
hand once, as the last step of the Java work** (#2876, #2937). Proposal 6
of the amendment of 2026-12-20 had one deploy at the close of each slice.

### What this overrides

A sentence not named here stands.

| Where | The sentence | Read now |
|---|---|---|
| Amendment of 2026-12-20, proposal 6 | *`mygame-backend` is deployed by hand once, at the close of each slice* | it is deployed by hand once, as the last step of the Java work (#2937). No slice waits for a deploy |
| 7, *What the numbers hold* | *Once started, the backend's `/health` queries nothing, so what a fresh pooled connection costs after 10 idle seconds is measured by the first slice whose route queries* | it is measured at the one hand deploy (#2937) |

The rest of proposal 6 stands for that deploy: before it, Drizzle's
migrations, at the printed commit, give the Neon branch its schema, and
Flyway stays a test dependency.

### What it costs

Until that deploy, nothing shows that Java on Vercel's container:

- answers a route that queries;
- finishes work after its answer, as `POST /auth/forgot-password` needs
  to send its mail. This stays a condition of any switch (#2876).

Read for this amendment: #2876, #2937, #2941, #2942.

## Amendment (2026-12-21): Java reads a printed copy of the lesson files

`backend:print` will also copy `apps/api/content/lessons` into
`apps/backend`, byte for byte, dated by the same `printed-at.txt`, and
Java will parse those files itself. `apps/api/content` stays the only
copy anyone edits. The planning session of slice 3 proposed this, and the
owner agreed on 2026-12-21 (#2943). #2947 builds it: nothing of it is
built yet.

### Why

The image is built from `apps/backend` alone (`ci.yml`,
`deploy-backend.yml`), so Java cannot read `apps/api/content`. Proposal 1
of the amendment of 2026-12-20 printed only the ids of the chrome lessons
and of their words. Slice 3's `placement` needs more: the words of each
band.

### What this overrides

A sentence not named here stands.

| Where | The sentence | Read now |
|---|---|---|
| 6, `apps/api/content` | *One copy in git at all times* | one copy that is edited, in `apps/api/content`, and a printed one in `apps/backend` that is not |
| Amendment of 2026-12-20, proposal 1 | *There are four: Hono's record, `V1__baseline.sql`, the FSRS cases and the chrome lessons* | there are still four, and the lesson files replace the chrome lessons as the fourth. They are printed twice: from `content/` for the application, and from `recordContent/` for the tests |
| The same, *The chrome lessons* | *file holds the id of each chrome lesson and the ids of its words, and nothing else* | no such file. Java reads the chrome lessons and their words from the printed lesson files |
| The same | *where the one copy of the content stays* | the one copy that is edited stays there |
| The same, *The replay needs other ids* | *the tests that replay it use that directory's chrome lessons, never the shipped ids of this file* | they use the lesson files printed from `recordContent/`, never the shipped ones |

Proposals 4 and 5 stand as written: the second question of proposal 4
already lists `apps/api/content`.

### What it costs

- **The folder is twice in git**: 86 files and 397,050 bytes today,
  beside its `.gitattributes`.
- **A new lesson reaches Java only at the next printing**, as decision 3
  of the amendment of 2026-12-20 (*Java may lag*) allows.
- **The licence travels with the copy.** `LICENSE.md` and the attribution
  files are part of the folder, and the content is CC BY-SA 4.0.

### Considered options

- **A narrow file with only what `placement` reads.** Smaller. Rejected:
  the bands are computed in TypeScript, and slice 4 needs the frames and
  the texts, so it would be replaced.
- **The folder packed at deploy time.** No second copy. Rejected:
  `deploy-backend.yml` packs and accepts `apps/backend` alone and `ci.yml`
  builds the image from it, so each build would need the same step. Java
  would also run lessons newer than its code, and a changed file shape
  would stop it at start.

Read for this amendment: #2941, #2943, #2947, #2948;
`apps/api/src/printBackendFiles.ts`, `.github/workflows/ci.yml`,
`.github/workflows/deploy-backend.yml`, `apps/backend/Dockerfile`,
`placementSamplesDrawn.ts` in `packages/domain/src`, and the files of
`apps/api/content/lessons`.

## Amendment (2026-12-21): the FSRS doubles have a tolerance

Java uses `StrictMath.pow`. The FSRS cases compare the due instant, the
state, the step and the retained instant exactly, and the stability, the
difficulty and the retrievability within a relative 1e-12. A pure builder
in `packages/domain` makes the cases and `backend:print` writes them to
disk (#2992), so the cases and the record share one commit. The planning
session of slice 4 proposed this, and the owner agreed on 2026-12-21
(#2984). The formulas are ported and held against the cases: #3010 the
stability and the difficulty, #3015 the steps and the due instant.

### Why

Section 5 asks for equal bits and says that a case that differs is
reported before any tolerance is admitted. This is that report. The bits
are not equal:

- Over 1,333,852 pairs of base and exponent, `StrictMath.pow` and
  `Math.pow` of the JDK 25.0.3 differ from `**` of Node 24 in 7.8 %,
  always by 1 ulp.
- V8 does not agree with itself: Node on macOS differs from Node 24 on
  Linux, in Docker, in 2,104 pairs.
- Over 40,000 chains of reviews, 840,000 steps, against the JavaScript
  formulas, the stability differs in 331,014 steps, by at most 3.2e-14 of
  its value. The difficulty differs in none, and the interval in days in
  none.

Neither language promises more. ECMA-262 makes a power like these an
*implementation-approximated* value, and `Math.pow` may be 1 ulp from the
exact result. `StrictMath.pow` is specified as fdlibm 5.3's, so Java's own
result is to be the same on every platform.

A script with a copy of the formulas measured this, on Node for macOS,
not `packages/domain` itself. The pairs for V8 on Linux came from Node 24
in Docker. Not measured: the retrievability alone, `Math.pow` on Linux
x64, and any `pow` in the native executable.

### What this overrides

A sentence not named here stands.

| Where | The sentence | Read now |
|---|---|---|
| 5, FSRS, *Decision* | *A script of `packages/domain` prints chains of reviews* | a pure builder in `packages/domain` makes the chains, and `backend:print` writes them to the file |
| 5, FSRS, *Proof* | *Java must give **the same due instant and the same doubles to the last bit**: they are stored as `double precision` and each feeds the next review* | the due instant, the state, the step and the retained instant are the same; the stability, the difficulty and the retrievability are within a relative 1e-12 |
| The same | *Unverified: that V8's and the JDK's power functions agree. A case that differs is reported before any tolerance is admitted* | measured: they do not. The difference is reported above, and the tolerance is admitted |
| Amendment of 2026-12-20, proposal 2 | *They are TypeScript, in `packages/domain` for the FSRS cases and in `apps/api` for the other three files* | one command of `apps/api` writes all four; the builder of the FSRS cases is in `packages/domain` |
| The same, what the orchestrator changed, proposal 2 | *section 5 puts the FSRS script in `packages/domain`* | section 5 puts the builder there; the file is written from `apps/api` |

### What it costs

- **The two servers may store different last bits** for the same review.
  Each reads the stored value, so both read one card alike, whoever wrote
  it.
- **The cases no longer catch a change of 1e-12 or less** in a formula of
  Java.
- **The measure is of a copy.** #2992 and the tickets that port the
  formulas are the first to hold Java against `packages/domain`. A larger
  difference there is a finding, not a reason to widen the tolerance.

### Considered options

- **Porting glibc's `pow` with its tables.** Rejected: code to carry for
  a difference that moved no interval in the measure and that no learner
  sees.
- **`Math.pow`.** Rejected: it may differ from one JVM or machine to
  another within its 1 ulp.
- **A script in `packages/domain` that writes the file.** Rejected:
  `packages/domain` imports nothing of `node:`, and a second command would
  date the cases apart from the record.

Read for this amendment: #2984, #2985;
`.claude/rules/backend-testing.md`; and, on 2026-12-21:

- https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Math.html
- https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/StrictMath.html
- https://tc39.es/ecma262/multipage/ecmascript-data-types-and-values.html#sec-numeric-types-number-exponentiate
