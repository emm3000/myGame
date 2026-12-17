---
status: proposed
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
| A failure is a domain exception in one sealed hierarchy per feature, mapped in a `@RestControllerAdvice`. This replaces `Result` on the server | the advice switches over the sealed type, so an unmapped refusal does not compile |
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
| `packages/catalog` | stays the only source of copy. Its generator writes one more file, the four `mail.*` keys for Java, under its drift test, as it writes each `strings.xml` | the server ships no ICU runtime either |
| `apps/api/content` | stays until the deletion, since Hono's bundle reads it there; then it moves to `apps/backend/content`. One copy in git at all times | Vercel builds the image from the project's root |
| The content gate, 57 files | ported in the `content` slice: plain Java in `core`, run by a JUnit test over the shipped lessons | it calls the domain's `headwordOf`, `lemmaWordsOf`, `isUnitLemma` and `bandOf`. Left in TypeScript, it would keep those alive and write the lexicon's rules twice |
| The files printed for `apps/ai` | Gradle tasks print them, byte for byte what `content:worksheet-rows`, `content:briefs` and `content:drafts` print on trunk's content | `apps/ai` parses them at its edge (ADR 059, section 4) |

### 7. Hosting, and the bar

`mygame-backend` runs on Vercel's Container runtime, as `mygame-ai`
does. **The JVM's cold start is the biggest risk**: the container scales
down after 5 idle minutes, so each sitting starts cold. Slice 1 measures.

- **The bar**: 10 cold requests of `/health`, each after 6 idle
  minutes. **Go on when the median is at most 5 s and none passes
  10 s.** Five is what `mygame-ai` took once, with less to start. Hono
  is measured the same way, so the owner sees the cost.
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
| 2 | `account` | `V1` and the schema test; the filter; both password tests; `PlayerSignedUp`; the mailer; the record's command. The reset mail must still leave after the response: unverified on a container |
| 3 | `placement` | the lesson reader, and the parts of `learning` it reads. Trunk's `placement` imports `learning` in 39 places: the bands, the band start, the player's lock |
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

This pull request changes these ADRs' status lines and no other file.
ADR 005, 036, 037's checks, 038, 055, 062, 063 and 068 are untouched.

| ADR | What changes |
|---|---|
| 001 | the api leaves the pnpm workspace, at the deletion; one repository stands |
| 006 | Postgres stands; JPA and Flyway replace Drizzle |
| 031 | *The api is one function built from a JavaScript bundle* gives way to a container; `mygame-backend` replaces `mygame-api`; the migrate step runs Flyway. Neon and its two URLs stand |
| 034 | *The server stays in TypeScript* is reversed; its contract and its bearer stand |
| 052 | sections 1 and 2 stand; 3 and 5 to 8, the grammars, the limits, the checks and the map, are rewritten for Java |
| 054 | sections 1 and 6 stand; 3's steps, 4's unit-of-work port and 5's `composeUseCases.ts` give way to section 2 |
| 059 | *Townword is never rewritten* is reversed; section 4 stands, printed by Java. `apps/ai` keeps its own laws |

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
2. **The bar's numbers.** 5 s, 10 s and 2 hours are this ADR's.
3. **The Java's formatter and linter.** Slice 1's ticket names them.

## References

- ADR 001, 005, 006, 031, 034, 036 to 038, 040, 052 to 055, 059, 062,
  063, 068; #2423, #2772 to #2785; PRD rows N2 to N4 and W7.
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
  - https://raw.githubusercontent.com/spring-projects/spring-security/main/crypto/src/main/java/org/springframework/security/crypto/argon2/Argon2PasswordEncoder.java
