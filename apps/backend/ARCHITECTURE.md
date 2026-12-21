# Backend architecture

The map of the Java backend, `apps/backend`: practice beside Hono's `apps/api`, which serves production with no end date. No client calls it. The decision and its reasons are ADR 069 (`docs/adr/069-the-backend-moves-to-spring-boot-in-java.md`); the laws are `.claude/rules/backend-architecture.md`, the style `.claude/rules/java-style.md`, the tests `.claude/rules/backend-testing.md`, the commands and traps `apps/backend/CLAUDE.md`. This file holds the layout only, and names only what exists.

## The modules

| Module | What it holds |
|---|---|
| `core` | The `domain` and `application` layers, on `spring-context` and `spring-tx` alone, and in `src/testFixtures` the fakes and the contract tests of its ports, which the tests of both modules run |
| `app` | The `infrastructure` layer and Spring Boot, on `core`: `BackendApplication`, the entry point, at the root of `com.emm.mygame.backend`, which leaves out Spring Boot's generated user, and `application.properties`, which listens on `PORT`, 8080 without it, runs Spring MVC on virtual threads, turns off Spring's form content filter, sizes the HikariCP pool, and sets Hibernate to validate the schema and to hold no session open across a request. The database's URL, user and password come from `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`, and the application does not start without a database |

`Dockerfile` builds the image `mygame-backend` runs: `build` builds `app`'s jar with Spring's ahead-of-time code and extracts it, its libraries beside it; `native` compiles that jar into one executable with GraalVM; the last stage holds the executable on Ubuntu, with no JVM. The gate and the tests run on the JVM.

## The features

Every package sits under `com.emm.mygame.backend`, feature first, then the layer, then one package per technology in `infrastructure`.

| Feature | Package | What it holds |
|---|---|---|
| `platform` | `platform.infrastructure.http` | `HealthController`, which answers `GET /health` with `HealthResponse`; the parts that answer what Spring MVC and the servlet container would answer by themselves as Hono does, through `HonoAnswers`: `SpringMvcExceptionHandler`, the advice for an unknown path, a known path asked with another method, a body that cannot be read or is not valid, and a handler that throws; `JsonRequestFilter`, which has every body read as JSON whatever its `Content-Type`; `JsonMapperConfiguration`, which has a body refuse an unknown field, unless its type is annotated to ignore one, and a number or a boolean sent as text; `OptionsRequestFilter`, which answers every `OPTIONS` as an unknown path before Spring MVC sees it; `ServletErrorController`, which replaces Spring Boot's error page; `ServerFailureFilter`, around Spring Security and Spring MVC, which writes one log line for every answer of 500 or above, such as `GET /health 500 IllegalStateException`: the method, the path as it was asked, the status, the error's class name and, for a failed query, its SQLSTATE, never the error's message, a query string, a header or a body, and which keeps what a filter throws from Tomcat, whose own log line holds the message; `ContentNegotiationConfiguration`, which ignores `Accept`, as Hono does; and `SecurityConfiguration`, Spring Security's one filter chain, which keeps no session, asks for no CSRF token and answers a request that lacks a session with a 401 and no body |
| `platform` | `platform.infrastructure.time` | `ClockConfiguration`, which binds the one `java.time.Clock`, in whole milliseconds as Hono's dates are |
| `platform` | `platform.infrastructure.persistence` | `UuidIdConfiguration`, which registers `UUID[]` for the native executable: Hibernate builds an array of an entity's id type by reflection, and without it the executable does not start |
| `account` | `account.domain` | `AccountToken`, which a link's token redeems, and `Player`, with their ids, `TokenDigest` and `AccountTokenKind`; their ports, `AccountTokenRepository` and `PlayerRepository`, whose `lock` makes two mutations of one player wait for each other; and the sealed `AccountException` with its one refusal, `TokenInvalidException` |
| `account` | `account.application.verifyemail` | `VerifyEmail`, the use case behind `POST /auth/verify-email`, and its command |
| `account` | `account.infrastructure.http` | `VerifyEmailController` with its request, and `AccountExceptionHandler`, which answers each `AccountException` with Hono's status and `ApiError`, the record of `platform.infrastructure.http` |
| `account` | `account.infrastructure.persistence` | for each port its adapter, its Spring Data interface, its JPA entity and its mapper, and a converter for each Postgres enum |
| `learning` | `learning.scaffold.domain` | `Scaffold`, the value `Player` holds |

## The tests

| Where | What it holds |
|---|---|
| `com.emm.mygame.backend` | `ArchitectureRules` and its test, the layer and shape rules of ArchUnit; `CheckstyleConfigurationTest`, which checks the Checkstyle configuration; `BackendApplicationTest`, which starts the context; `SharedPostgres`, the base class of every test that starts a context, which holds the one Postgres container of the test JVM and has Flyway build its schema from `V1__baseline.sql`; `HonoRecordTest`, which sends every request of Hono's record and compares the answers |
| `com.emm.mygame.backend.platform.infrastructure.http` | One test class for each controller, the advice, the filter and the configuration, through MockMvc, and on a real Tomcat on a random port where the answer goes through the servlet container, with `RealPort`, their shared client; `FailingController`, the test-only controller that throws, `RefusingFilter`, the test-only filter behind Spring Security that refuses a request, and `FailingFilter`, the one that throws, each imported by name |
| `com.emm.mygame.backend.platform.infrastructure.persistence` | `DataSourceTest`, the pool's values on Postgres, `BaselineTest`, the tables the baseline builds, and `SchemaValidationTest`, where an entity with no table stops the start |
| `app/src/test/resources` | The three files `pnpm --filter @mygame/api backend:print` writes, never edited by hand: `db/migration/V1__baseline.sql`, the schema Drizzle's migrations build; `hono/record.json`, what Hono answered to each request of a script; and `printed-at.txt`, the commit of `trunk` both were printed at |
| `com.emm.mygame.fixtures` | The classes `ArchitectureRulesTest` checks the rules against, and `UnmigratedEntity`, the entity `SchemaValidationTest` scans; outside `com.emm.mygame.backend`, so no other test's context finds it |
| `core`, `src/test` | The use case's tests on the fakes and a fixed clock, with no Spring context, and each fake under its port's contract |
| `com.emm.mygame.backend.account` | `AccountRows`, the rows a test on Postgres starts from; under it, each adapter against its port's contract, the route through MockMvc, and `VerifyEmailTransactionTest`, the rollback on Postgres, and `VerifyEmailRaceTest`, a redemption that waits on the player's lock while another transaction holds it |
