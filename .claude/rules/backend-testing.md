---
paths:
  - "apps/backend/**/src/test/**"
  - "apps/backend/**/src/testFixtures/**"
---
# Backend testing

JUnit Jupiter and AssertJ (ADR 069, section 1), in the backend's test sources. This file and not `testing.md`, which loads only on a `*.test.ts` file and whose body is Vitest's and Hono's: the split `android-testing.md` made. Where `testing.md` already decides a language-neutral rule, it is restated here for Java with its reason.

## What a test is

- A test names a rule in a sentence, written once, as its method name in snake case: `void refuses_a_review_before_it_is_due()`. JUnit's `DisplayNameGenerator.ReplaceUnderscores` is set as the `junit.jupiter.displayname.generator.default` configuration parameter in `junit-platform.properties`, which #2820 adds with the first test, so the report prints the sentence (JUnit User Guide, *Display Names*, "Setting the Default Display Name Generator"). No `@DisplayName` beside it. *Own*: a `@DisplayName` over a camel-case name writes the sentence twice, and the two drift. It departs from Google 5.2.3, which admits an underscore in a test method's name only between `lowerCamelCase` components, so #2823's Checkstyle method-name check must admit it in test sources.
- A test class is its subject + `Test`, in its subject's package (Google 5.2.2).
- Behavior over structure: assert what the caller observes (the result, the refusal thrown, the stored row, the response's status and body), never a call sequence.
- One rule per test. A name that needs "and" is two tests.
- Fixture locals are named by role (`dueNow`, `frozenClock`), built by small factory methods beside the test, never a shared mutable fixture.
- One assertion library: AssertJ's `assertThat`, and `assertThatThrownBy(...).isInstanceOf(ReviewNotDueException.class)` for a refusal. *Own*.

## Use-case tests

- A use-case test builds the class with `new`, over fakes and `Clock.fixed(...)`, with no Spring context. They run in milliseconds and are the bulk of the suite.
- Every use case has a test for its happy path and one per refusal it throws, and every refusal class has a test that throws it (`testing.md`, Domain tests).
- Lazy evaluation is tested with a later fixed clock, never by waiting: no `Thread.sleep`.
- A fake does not roll back. That a refusal writes nothing is proved on Postgres (ADR 054, section 10).

## Fakes

- A collaborator is a fake: an `InMemory*` class that implements the port, in `core/src/testFixtures`, since the tests of both modules run it. No Mockito and no other mocking library until a ticket proves the need (`testing.md`, `android-testing.md`). Spring Boot's test starter puts Mockito on the classpath; no test imports it, `@MockitoBean` included.
- A port's behavior is one abstract contract test class, port + `ContractTest`, in `core/src/testFixtures`, that the fake's test and the adapter's test each extend, so both pass the same cases (`principles.md`, Liskov). The abstract class is *own*, the Java form of `testing.md`'s contract suite.

## Postgres and HTTP

- A test that needs Postgres starts it in Testcontainers, never Neon (ADR 069, sections 3 and 4). Its schema is Flyway's, under `ddl-auto=validate`.
- An HTTP test goes through MockMvc over the real context and asserts the status, the body and the stored change.
- A container behavior MockMvc cannot reach, such as the error page and every answer sent through it (a filter's `sendError`, a method Tomcat refuses), is tested on a real port: `@SpringBootTest(webEnvironment = RANDOM_PORT)`, in the subject's own test class, each request with a 5-second timeout. The Spring Boot reference, *Testing With a Mock Environment*: code that relies on lower-level servlet container behavior cannot be directly tested with MockMvc.
- The replay of Hono's record compares every answer as JSON values, nothing masked (ADR 069, section 3).
- The FSRS cases compare the due instant, the state, the step and the retained instant with `isEqualTo`, and the stability, the difficulty and the retrievability with `isCloseTo` within a relative 1e-12, `withinPercentage(1e-10)` (ADR 069, the amendment of 2026-12-21 on FSRS).

## Rejected

- A mock of an interface you own. Pass a fake.
- `Thread.sleep`, or a clock that reads the system.
- A test that passes when the method body is deleted.
- Testing what the compiler enforces.
