---
paths:
  - "apps/backend/**"
---
# Backend architecture

`apps/backend` is the api written again in Spring Boot and Java, as the owner's practice: the same wire and the same schema as Hono's `apps/api`, which serves production with no end date. It is written to production standards and kept easy to switch to; no client calls it (ADR 069, amendment of 2026-12-20). This file holds only the laws the code cannot show. Each names its source and what checks it; a check that has not landed names its ticket, and until it lands review holds the law. The style is `java-style.md`; the tests are `backend-testing.md`.

## Modules

- `core` holds `domain` and `application`; `app` holds `infrastructure` and Spring Boot, and depends on `core`, never the reverse. `core` depends on `spring-context` and `spring-tx` alone, so a web or JPA type does not compile there (ADR 069, section 2; the build of #2820).
- `domain` is plain Java: the JDK and the domain. `application` takes only `@Service` and `@Transactional` from Spring (ADR 069, section 2; ArchUnit, #2822).

## Features and layers

- Feature first, then the layer: `com.emm.mygame.backend.<feature>.domain`, `.application` and `.infrastructure`, and a sub-area repeats the grammar (`learning.reviews.domain`). ADR 052's features and ADR 054's three layers stand (ADR 069, section 2).
- `infrastructure` holds one package per technology, `http` and `persistence` among them (ADR 054, section 2).
- `infrastructure.spring` is the exception: its `@Configuration` classes build the domain classes that use no technology, such as `PlacementOffer`. Every other `@Configuration` sits in the package of the technology it configures (#2971).
- A class reads another feature's `application` only when that feature is to its left in `platform <- content <- account <- learning <- placement`; `domain` packages are not ordered among features (ADR 055; ADR 069, section 8). ArchUnit checks it, and fails a class of a feature the order does not name (#2944).

## Use cases

- A use case is one class named by a verb phrase, with one public `execute(command)`, in a package per action beside its command and result, and calls no other use case: one class answers one thing an adapter asks (ADR 054, section 3; ADR 069, section 2). ArchUnit checks its shape (#2822).
- `@Service` on the class and `@Transactional` on `execute`, with three exceptions. A use case that only reads, in one statement, carries no `@Transactional` and takes no lock, since PostgreSQL gives one statement one snapshot (the PostgreSQL documentation, *Read Committed Isolation Level*). A use case that checks a password against its stored hash, `CheckPassword`, carries none either: it queries before the slow check, so one transaction would hold one of the pool's 2 connections through it, and a lazy fetch would not help (`CheckPasswordTransactionTest` shows that no connection is in use). The controller then calls `SignIn`, whose transaction starts after the check. A use case that calls another service, `SendVerificationMail`, `SendResetMail` or `AskSentenceFeedback`, carries none (*Transactions and the player's lock*, last bullet). The Spring reference prefers `@Service` to `@Component` for this layer (*Classpath Scanning*) and `@Transactional` on a concrete class's method (*Using @Transactional*), whose proxy intercepts only a call from outside: a use case never calls its own `execute`.
- A use case earns its class when it enforces a rule or coordinates more than one port. A simple read goes from the controller to a read port (`architecture.md`, use-case admission; ADR 069, section 2). Review holds it.
- No interface for one implementation, no `port.in` or `port.out` package, no unit-of-work port: `@Transactional` is the unit of work, and Spring builds the classes (ADR 069, section 2). ArchUnit refuses a package named `port` (#2822).

## Persistence

- A repository interface lives in its feature's `domain`. `infrastructure.persistence` holds its adapter, the Spring Data interface, the JPA entity and the mapper: a domain object and a JPA entity are two classes, so Hibernate shapes no rule (ADR 069, section 2).
- Drizzle owns the schema, with no end date: Flyway holds its baseline, version 1, and nothing after it. Flyway never runs at startup, and Hibernate's `ddl-auto` is `validate`, never another value (ADR 069, section 4 and its amendment).
- No code sets session state on a connection: no `SET`, no session advisory lock, no SQL `PREPARE`. Neon's pooler runs PgBouncer in transaction mode and refuses them (ADR 069, section 4).

## Failures

- A refusal is an unchecked exception in a sealed hierarchy, one per feature or per sub-area with its own `domain` package, such as `ReviewException`, carrying its `kind`'s `params` and never a player-facing line (ADR 038). It replaces `Result` in `apps/backend` alone; Hono keeps `Result` (ADR 069, section 2 and its amendment).
- Unchecked, because Spring rolls back on a `RuntimeException` and not on a checked one, so *a refusal writes nothing* (ADR 065) holds with no rollback rule per method (the Spring reference, *Rolling Back a Declarative Transaction*). This departs from *Effective Java* Item 70, which keeps unchecked exceptions for programming errors: here the framework's rollback default decides.
- A `@RestControllerAdvice` maps each hierarchy with a `switch` over its sealed root and no `default`, so an unmapped refusal does not compile (ADR 069, section 2). The first lands with `account`, slice 2. What Spring MVC answers by itself has its own advice, from #2824 in slice 1. That advice also catches every `Exception`, with a 500, so a feature's advice carries `@Order(Ordered.HIGHEST_PRECEDENCE)`: Spring takes the first advice that handles the exception, and without an order the first is the one registered first.

## Hono's wire

- Java adds nothing to the wire and changes no client. Every answer is Hono's: the operations of `apps/api/openapi.json`, `ApiError` with its kinds and their `params` (`packages/contracts/src/platform/ApiError.ts`), every status, and the refusals with no body that `apps/api/src/platform/infrastructure/http/respondRefusal.ts` sends. No `ProblemDetail`, and what Spring answers by itself is mapped to the same shapes (ADR 069, section 3).
- Spring Security is set as Hono is: stateless, no form login, no CSRF token (ADR 069, section 3; #2825).
- A route, a refusal, a table or a rule changes in Hono first, as the product needs. Java may lag and follows when the owner works on it; it never holds a Hono change back, and never changes one of them on its own (ADR 069, amendment of 2026-12-20).

## Transactions and the player's lock

- A mutating use case's transaction starts by locking the player's row with `PlayerRepository.lock`, so two mutations of one player serialize (PRD N4; ADR 069, section 2). `AdmitSentenceFeedback` alone looks for a stored answer before the lock, as Hono does: serving one changes nothing. The lock is a row lock inside the transaction, never a session advisory lock (section 4). What the mutation decides on is read after the lock, since what was read before it may be stale, and a loaded entity is not read again. A use case that learns which player to lock from a token or an email reads only the player's id first (`AccountTokenRepository.findPlayerId`, `PlayerRepository.findId`). `VerifyEmailRaceTest` and `RequestPasswordResetRaceTest` show it; review holds it for each later use case. `SignIn` takes `CheckedCredentials`, which only `CheckPassword` can build: it locks the player, reads the hash again and refuses one that is not the hash checked, so a reset leaves no session for the old password (`SignInRaceTest`). `SignUp` has no row to lock: it inserts the player itself, and no other transaction sees that row before the commit (the PostgreSQL documentation, *Read Committed Isolation Level*); review holds it.
- A write that is one `UPDATE` of the player's own row and decides on nothing read before it needs no use case and no `PlayerRepository.lock`: the controller calls the repository (`architecture.md`, use-case admission), and the statement takes that row's lock itself (the PostgreSQL documentation, *Row-Level Locks*), so N4 holds. An increment is written in the statement, `scaffold_version + 1`, never read and saved. `PlayerRepositoryAdapterTest` shows it for `storeScaffold`; review holds it for each later write.
- A use case that stores a new password makes its hash before its first query, so a slow hash holds none of the pool's 2 connections. `execute` stays one `@Transactional` method: `spring.datasource.connection-fetch=lazy` takes the connection at the first statement, not when the transaction opens (Spring's `LazyConnectionDataSourceProxy`). `ResetPasswordTransactionTest` shows it; review holds it for each later use case.
- No use case opens a transaction across a call to another service, the mail server or the AI service: `SendVerificationMail`, `SendResetMail` and `AskSentenceFeedback` are not `@Transactional` (ADR 062, section 2; ADR 069, section 2). The controller calls such a use case after the transactional one returns, so the call holds none of the pool's 2 connections: `SignUpMailConnectionTest` shows it for the two sign-ups, `ResendVerificationMailControllerTest` for the resend, `RequestPasswordResetControllerTest` for the reset request. Never from a `@TransactionalEventListener`: Spring runs it after the commit and before it gives the connection back (`AbstractPlatformTransactionManager.processCommit`; ADR 069, amendment of 2026-12-21). Work that outlives its request goes only through `AfterResponse`, which drops what exceeds its cap and waits for the rest, up to a bound, before the pool closes (`AfterResponseShutdownTest`).

## Events

- An event exists only for a reaction that may come later; every other collaboration is a direct call, in one transaction unless it calls another service. None exists today (ADR 069, section 2 and its amendment of 2026-12-21). The first one is a new decision, not a ticket's choice. ArchUnit keeps Spring's `ApplicationEventPublisher` out of `application` (#2822).

## Time

- Time is an injected `java.time.Clock`, which only `app` binds; `core` never reads the system clock, and nothing is `@Scheduled`. State is derived on read, and a test fixes the instant (ADR 005, ADR 036, PRD N2). ArchUnit checks both (#2822).

## Copy

- The server writes no player-facing string of its own: a mail's copy comes from `packages/catalog`, whose `pnpm --filter @mygame/catalog generate:java` writes `MailMessages.java`, never `catalog generate`; the fixed copy keys' file comes with the `content` slice (ADR 038; ADR 069, section 6 and its amendment, proposal 2).
