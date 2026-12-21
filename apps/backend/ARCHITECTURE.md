# Backend architecture

The map of the Java backend, `apps/backend`: practice beside Hono's `apps/api`, which serves production with no end date. No client calls it. The decision and its reasons are ADR 069 (`docs/adr/069-the-backend-moves-to-spring-boot-in-java.md`); the laws are `.claude/rules/backend-architecture.md`, the style `.claude/rules/java-style.md`, the tests `.claude/rules/backend-testing.md`, the commands and traps `apps/backend/CLAUDE.md`. This file holds the layout only, and names only what exists.

## The modules

| Module | What it holds |
|---|---|
| `core` | The `domain` and `application` layers, on `spring-context` and `spring-tx` alone, and in `src/testFixtures` the fakes and the contract tests of its ports, which the tests of both modules run |
| `app` | The `infrastructure` layer and Spring Boot, on `core`: `BackendApplication`, the entry point, at the root of `com.emm.mygame.backend`, which leaves out Spring Boot's generated user, and `application.properties`, which listens on `PORT`, 8080 without it, runs Spring MVC on virtual threads, turns off Spring's form content filter, sizes the HikariCP pool, takes a connection from it at a transaction's first statement and not at its start, and sets Hibernate to validate the schema and to hold no session open across a request. The database's URL, user and password come from `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`, and the application does not start without a database, nor without `SMTP_URL`, `MAIL_FROM` and `WEB_URL`, the mail server, the sender and the web client's address, which a mail's link opens. `SESSION_COOKIE_SECURE` set to exactly `false` drops `Secure` from the session cookie; any other value, or none, keeps it |

`Dockerfile` builds the image `mygame-backend` runs: `build` builds `app`'s jar with Spring's ahead-of-time code and extracts it, its libraries beside it; `native` compiles that jar into one executable with GraalVM; the last stage holds the executable on Ubuntu, with no JVM. The gate and the tests run on the JVM.

## The features

Every package sits under `com.emm.mygame.backend`, feature first, then the layer, then one package per technology in `infrastructure`.

| Feature | Package | What it holds |
|---|---|---|
| `platform` | `platform.infrastructure.http` | `HealthController`, which answers `GET /health` with `HealthResponse`; the parts that answer what Spring MVC and the servlet container would answer by themselves as Hono does, through `HonoAnswers`: `SpringMvcExceptionHandler`, the advice for an unknown path, a known path asked with another method, a body that cannot be read or is not valid, and a handler that throws; `JsonRequestFilter`, which has every body read as JSON whatever its `Content-Type`; `JsonMapperConfiguration`, which has a body refuse an unknown field, unless its type is annotated to ignore one, and a number or a boolean sent as text; `OptionsRequestFilter`, which answers every `OPTIONS` as an unknown path before Spring MVC sees it; `ServletErrorController`, which replaces Spring Boot's error page; `ServerFailureFilter`, around Spring Security and Spring MVC, which writes one log line for every answer of 500 or above, such as `GET /health 500 IllegalStateException`: the method, the path as it was asked, the status, the error's class name and, for a failed query, its SQLSTATE, never the error's message, a query string, a header or a body, and which keeps what a filter throws from Tomcat, whose own log line holds the message; `ContentNegotiationConfiguration`, which ignores `Accept`, as Hono does; and `SecurityConfiguration`, Spring Security's one filter chain, which keeps no session, asks for no CSRF token and answers a request that lacks a session with a 401 and no body |
| `platform` | `platform.infrastructure.time` | `ClockConfiguration`, which binds the one `java.time.Clock`, in whole milliseconds as Hono's dates are |
| `platform` | `platform.infrastructure.persistence` | `UuidIdConfiguration`, which registers `UUID[]` for the native executable: Hibernate builds an array of an entity's id type by reflection, and without it the executable does not start |
| `account` | `account.domain`, `account.application`, `account.infrastructure` | Players, sessions and account tokens, by route and by port in the sections below |
| `account` | `account.mail.domain`, `account.mail.infrastructure` | The mail an account receives: its wording and its sending, the ports `MailCopy` and `Mailer` below. `account` reads it, and it reads nothing of `account` |
| `learning` | `learning.scaffold.domain` | `Scaffold`, the value `Player` holds; `ChromeLessons`, which decides the `ChromePhase` from the scaffold and the player's `ChromeProgress`, the ids of the words they hold a card of and of the lessons they retained, and which refuses to hold no `ChromeLesson` |
| `learning` | `learning.scaffold.infrastructure.json` | `ChromeLessonsConfiguration`, which reads `ChromeLessons` while the application starts, from the file `mygame.chrome-lessons` names: `shipped-chrome-lessons.json` in `app/src/main/resources`, printed by `backend:print` and never edited by hand. It registers that file and `ChromeLesson` for the native executable |

### `account`, by route

One row per route, in alphabetical order. A route's use case and command sit in `account.application.<action>`, its controller and request in `account.infrastructure.http`, its refusals in `account.domain`.

| Route | What answers it |
|---|---|
| `GET /auth/session` | `ReadSessionController`, which reads the `Player` from its repository; `ReadChromePhase` with its command, which reads the player's progress and asks `ChromeLessons` for the phase; `PlayerResponse`, the player as every answer that carries one writes it |
| `POST /auth/reset-password` | `ResetPasswordController` with its request; `ResetPassword` with its command; `NewPassword`, which refuses fewer than 8 code points; `TokenInvalidException` and `WeakPasswordException`. On Postgres, `ResetPasswordTransactionTest` proves the rollback, that a second reset waits on the player's lock and is refused, and that no connection is in use while the password is hashed |
| `POST /auth/sign-in` | `SignInController`, which answers the player and adds the session's `Set-Cookie`; `SignIn` with its command; `InvalidCredentialsException`. On Postgres, `SignInTransactionTest` proves that no connection is in use while the password is checked |
| `POST /auth/sign-in/native` | `NativeSignInController`, on the same `SignIn` and the same `SignInRequest`, which answers `NativeSessionResponse`, the token and the player, and sets no cookie |
| `POST /auth/sign-out` | `SignOutController`, which closes the session with no use case and adds the clearing `Set-Cookie` |
| `POST /auth/verify-email` | `VerifyEmailController` with its request; `VerifyEmail` with its command; `TokenInvalidException`. On Postgres, `VerifyEmailTransactionTest` proves the rollback, and `VerifyEmailRaceTest` a redemption that waits on the player's lock while another transaction holds it |
| `POST /auth/verify-email/resend` | `ResendVerificationMailController`; `ResendVerificationMail` with its command, whose transaction replaces the token and answers a `VerificationLink`, none for a verified player; then, after the commit, `SendVerificationMail` with its command, which opens no transaction and answers a `MailDelivery`; `MailNotSentException`. The link starts with `WebUrl`, a value of `account.domain` that `WebUrlConfiguration` binds from `WEB_URL` in `account.infrastructure.web`. `ResendVerificationMailControllerTest` shows that a mail that is not sent leaves the new token stored and that no connection is in use while it is sent; `ResentLinkTest` redeems the link Mailpit received |
| `PUT /player/scaffold` | `ChangeScaffoldController` with its request, which stores the scaffold with no use case and no lock taken first, then asks `ReadChromePhase` for the phase and answers `PlayerResponse`. On Postgres, `PlayerRepositoryAdapterTest` shows the second of two changes at once wait and answer the next version |

What the routes share in `account.infrastructure.http`:

| Part | What it does |
|---|---|
| `AccountExceptionHandler` | answers each member of the sealed `AccountException` with Hono's status and `ApiError`, the record of `platform.infrastructure.http` |
| `MalformedSignInHandler` | answers a malformed body as a wrong password, a 401 `InvalidCredentials`, on the two sign-in routes alone |
| `SessionAuthenticationConverter` | reads the token from the cookie or else the bearer, and keeps only its digest |
| `SessionAuthenticationManager` | renews the session and answers its `Session`, or refuses |
| `SessionCookie` | reads the cookie and writes Hono's two `Set-Cookie` lines |
| `SessionSecurityConfiguration` | lists the routes that ask for a session and adds the session filter, Spring Security's `AuthenticationFilter`, to the one filter chain for them alone |

### `account`, by port

One row per port, in alphabetical order. The port and its types sit in `account.domain`, those of `MailCopy` and `Mailer` in `account.mail.domain`. A repository's adapter, Spring Data interface, JPA entity, mapper and a converter for each Postgres enum sit in `account.infrastructure.persistence`; the row of any other port names its adapter's package.

| Port | What it holds |
|---|---|
| `AccountTokenRepository` | `AccountToken`, which a link's token redeems and which says when a new token replaces it, with its `TokenDigest` and `AccountTokenKind`, which holds its lifetime and whether it is redeemed more than once; its `issue` deletes the tokens the new one replaces and stores it, under the lock its caller took |
| `ChromeProgressReader` | the `ChromeProgress` of `learning.scaffold.domain`. `ChromeProgressReaderAdapter`, its adapter, reads `cards` and `retained_lessons`, `learning`'s tables, with one native query of `ChromeProgressJpaRepository` and no entity for them |
| `MailCopy` | `MailWording`, a mail's subject and text in the player's scaffold language. In `account.mail.infrastructure.catalog`, `CatalogMailCopy`, its adapter, on `MailMessages`, which `pnpm --filter @mygame/catalog generate:java` writes from the catalog's `mail.*` keys, never edited by hand |
| `Mailer` | `Mail` and `MailDelivery`: a mail that was not sent is a value, not an exception. In `account.mail.infrastructure.smtp`, `SmtpMailer`, its adapter, which logs a failed send by its class alone, and `SmtpConfiguration`, which builds it from `SMTP_URL` and `MAIL_FROM` with a limit of 3 seconds to connect, and on each read and each write. `VerificationMailTest` reads the mail Mailpit receives in each language |
| `PasswordHasher` | `PasswordHash`; the port makes one and checks a password against one, or against a decoy when none is stored. In `account.infrastructure.security`, `SpringSecurityPasswordHasher`, its adapter, which makes its decoy when it is built, and `PasswordHasherConfiguration`, the one place that writes the Argon2id cost, Hono's. `PasswordHasherConfigurationTest` also reads the cost from a hash and verifies one Node wrote |
| `PlayerRepository` | `Player`, with its email as it was written and its scaffold version, and its `PlayerId`; its `lock` makes two mutations of one player wait for each other, its `add` stores a new player with one `INSERT`, their `PasswordHash` beside them, and refuses with `EmailTakenException` when the index `players_email_unique` does, its `save` never writes the scaffold version, its `storePasswordHash` replaces that hash, its `storeScaffold` changes the scaffold and adds 1 to its version with one `UPDATE … RETURNING`, which answers the player after the change, and its `findCredentials` answers `PlayerCredentials`, the player and that hash, for an email in any letter case. `EmailAddress` holds the pattern an email matches |
| `SessionRepository` | `Session`, which lives 30 days from its last renewal; it has no mapper, since `SessionJpaRepository` opens it with one `INSERT`, renews it with one `UPDATE … RETURNING` and never loads the entity |
| `TokenGenerator` | `Token`, whose `toString` is redacted: the one source of session and account tokens. In `account.infrastructure.security`, `SecureRandomTokenGenerator`, its adapter. Its fake hands out the tokens a test names, so the two share no contract |

## The tests

| Where | What it holds |
|---|---|
| `com.emm.mygame.backend` | `ArchitectureRules` and its test, the layer and shape rules of ArchUnit; `CheckstyleConfigurationTest`, which checks the Checkstyle configuration; `BackendApplicationTest`, which starts the context; `SharedPostgres`, the base class of every test that starts a context, which holds the one Postgres container of the test JVM, has Flyway build its schema from `V1__baseline.sql`, and reads the statement that waits on a lock while a race test holds it; `HonoRecordTest`, which sends every request of Hono's printed files to a real port and compares the answers, with the chrome lessons of `record-chrome-lessons.json`, where every other context holds the shipped ones; and `Mailpit`, the one mail server of the test JVM and what it received |
| `com.emm.mygame.backend.platform.infrastructure.http` | One test class for each controller, the advice, the filter and the configuration, through MockMvc, and on a real Tomcat on a random port where the answer goes through the servlet container, with `RealPort`, their shared client, and `RealPortTest`, which tries to take the running server's address; `FailingController`, the test-only controller that throws, `RefusingFilter`, the test-only filter behind Spring Security that refuses a request, and `FailingFilter`, the one that throws, each imported by name |
| `com.emm.mygame.backend.platform.infrastructure.persistence` | `DataSourceTest`, the pool's values on Postgres, `BaselineTest`, the tables the baseline builds, and `SchemaValidationTest`, where an entity with no table stops the start |
| `app/src/test/resources` | `config/application.properties`, what every test context reads: the three mail variables, the server on an address that refuses the connection, and `127.0.0.1`, the one address the test server listens on, so no other program answers for it; and what `pnpm --filter @mygame/api backend:print` writes, never edited by hand: `db/migration/V1__baseline.sql`, the schema Drizzle's migrations build; `hono/<route>.json`, one file per route, what Hono answered to each request of the route's sittings; `record-chrome-lessons.json`, the ids of the chrome lessons Hono held while it was recorded; and `printed-at.txt`, the commit of `trunk` they were all printed at, `shipped-chrome-lessons.json` included |
| `com.emm.mygame.fixtures` | The classes `ArchitectureRulesTest` checks the rules against, and `UnmigratedEntity`, the entity `SchemaValidationTest` scans; outside `com.emm.mygame.backend`, so no other test's context finds it |
| `core`, `src/test` | The use case's tests on the fakes and a fixed clock, with no Spring context, and each fake under its port's contract, or by a test of its own for the tokens |
| `com.emm.mygame.backend.account` | `AccountRows`, the rows a test on Postgres starts from; under it, each adapter against its port's contract, or by a test of its own for the tokens, each route with a use case through MockMvc, and the session filter's parts and, on a real port, its one renewal |
