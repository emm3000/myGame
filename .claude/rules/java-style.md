---
paths:
  - "apps/backend/**/*.java"
  - "apps/backend/**/*.kts"
---
# Java style

The backend's Java (ADR 069). Its Gradle scripts are Kotlin and take the Comments section alone. Every rule names its source: an ADR, the JDK, the Spring reference, *Effective Java* (3rd edition) by item, the Google Java Style Guide by section. A rule marked *own* is this repo's choice, not an industry convention. Formatting is Spotless with google-java-format, which #2820 wires: never hand-format.

## Comments

None. No Javadoc, no `//`, no `/* */`, no commented-out code, no banners. A name carries the meaning or the code is restructured until it does. Three exceptions, each one line, each stating a constraint the reader cannot derive from the code:

1. A link to the external spec or issue a workaround exists for.
2. A `@SuppressWarnings` with its reason on the line above.
3. A `TODO(#issue)` that names an open GitHub issue.

Source: the root `CLAUDE.md` and `kotlin-style.md`. This departs from Google 7.3 and *Effective Java* Item 56, which ask Javadoc on every visible class and member: both write for a library's callers, and the backend publishes no library. Checkstyle fails every other comment, a `/* */` and a Javadoc included (`apps/backend/config/checkstyle/checkstyle.xml`).

## Types

- `var` only when the initializer is a constructor call that names its full type: `var answered = new AnsweredReview(rating, dueAt)`. Never with the diamond: `var cards = new ArrayList<>()` infers `ArrayList<Object>` (G6, "Take care when using var with diamond or generic methods"). Every other local writes its type: `Card card = cards.find(playerId, wordId).orElseThrow(...)`. The JDK's *Local Variable Type Inference: Style Guidelines*, G3: "Consider var when the initializer provides sufficient information to the reader". Narrowing it to a constructor call is *own*, the line `kotlin-style.md` draws.
- A field, a parameter and a return type name the interface the caller depends on: `List<Card>`, never `ArrayList<Card>`. Item 64.
- No raw type: Item 26.
- A method never returns `null`. A lookup that may find nothing returns `Optional`, a collection returns empty: Items 54 and 55. `Optional` is a return type: its API note says it is "primarily intended for use as a method return type", and Item 55 keeps it out of a collection's elements, keys and values. Never a field or a parameter either: *own*, stricter than both sources, since an `Optional` field or parameter can itself be `null` and gives absence two spellings. It is unwrapped with `orElseThrow`, which the API note of `get` names as "the preferred alternative".
- A collection a type exposes is unmodifiable: `List.copyOf`, `Stream.toList()`. Item 17, for an immutable value, and Item 50, for a copy that keeps a caller from changing it.
- A number or a flag is a primitive: `int`, `long`, `boolean`. Item 61, "Prefer primitive types to boxed primitives": `==` on two boxed values compares identity, and unboxing a `null` throws `NullPointerException`. A boxed type appears only where an object is required: a type argument such as `List<Integer>`, and a JPA entity's generated identifier and nullable columns. Hibernate's 5.0 mapping guide asks "a nullable (i.e., non-primitive) type" for the identifier, and Spring Data's default new-entity check reads a `null` identifier as new. The entity's mapper turns a nullable column into an `Optional` or a type of its own, so absence in the domain is never a boxed `null` and no method returns one.

## Idioms

- A value, a command, a result, a request body and a response body are `record`s. A record validates in its compact constructor and throws `IllegalArgumentException`, a programmer's error and never a refusal: the JDK's records (JEP 395), Items 49 and 72.
- An entity, which has identity and a state that changes, is a class.
- A field is `private final` unless reassignment is the point: Items 15 and 17. A local and a parameter carry no `final`: *own*. Java has no `val`, and the word on every line costs more reading than the rare reassignment it guards in a method held under the limits below.
- A class Spring proxies or Hibernate subclasses is never `final`: a `@Transactional` use case (ADR 069, section 2, where a `final` one stopped the context) and a JPA entity, which also owes a `protected` constructor with no parameters (Jakarta Persistence 3.2, section 2.1).
- Package-private by default. `public` only for what another package reads: a domain type, a port, a use case with its command and result. A controller, its request and response, an adapter, a JPA entity and a mapper stay package-private. Item 15; where the line falls is *own*, the shape the owner approved.
- A closed set of states is a `sealed interface` of records (JEP 409); a refusal is its feature's sealed exception (`backend-architecture.md`). A choice over a sealed type or an `enum` is a `switch` with arrow labels and no `default`, written as an expression or with patterns: JEP 441 makes the compiler refuse a missing case there, and a plain `switch` statement over an enum still compiles with one missing. The rule `typescript-style.md` and `kotlin-style.md` hold.
- A dependency comes through the class's one constructor, into a `private final` field, with no `@Autowired`. The Spring reference, *Dependency Injection*, "Constructor-based or setter-based DI?": "The Spring team generally advocates constructor injection"; *Using @Autowired*: the annotation "is not necessary if the target bean defines only one constructor". No field or setter injection, and a class never builds its own dependency: Item 5.
- No Lombok: ADR 069, section 1. Records cover the values, and every line a learner reads stays in the source.
- A `catch` throws the exception of its own layer or rethrows; it never swallows and never catches `Exception` to carry on. Items 73 and 77. One exception, *own*: an outermost boundary catches `Exception | Error` and neither translates nor rethrows. There are two: `ServerFailureFilter`, around a request, which answers the 500, and `AfterResponse`, around work that outlives its request. Each writes the one line that names the failure's class. Rethrown, the failure would reach Tomcat or the thread's uncaught exception handler, which print its message, and a message can hold a player's data.
- A method reference where it is shorter and clearer: `map(CardMapper::toDomain)`. Item 43.

## Names

- Google 5.2 and 5.3: packages lowercase and concatenated, no underscore (`learning.reviews.application.answer`); types `UpperCamelCase`; methods, fields and locals `lowerCamelCase`; `UPPER_SNAKE_CASE` for a `static final` deeply immutable constant. An acronym is a word: `PlayerId`, `HttpStatus`.
- An accessor has no `get`: `card.schedule()`, as a record's is (JEP 395). *Own*, so a class and a record read alike.
- A method in new code is named for a person, by the first step that fits. *Own*.
  1. A method on the object that owns the data: `word.band()`.
  2. A verb, when no object clearly owns it: `chooseNextStep(...)`, `countRetainedWords(...)`.
  3. `*Of` only on a short private helper with one argument, never one call inside another: `causeOf(failure)`.
- The JDK's factories keep their names: `List.of`, `List.copyOf`, `Enum.valueOf`. *Own*.
- An exception class ends in `Exception`, as the JDK's do. A refusal's class is its wire `kind` plus `Exception`, so `ReviewNotDueException` answers `ReviewNotDue` (ADR 038's kinds): *own*, so the advice reads as a table.
- A test method's name follows `backend-testing.md`.

| Thing | Pattern | Example | Package |
|---|---|---|---|
| Entity | noun, a class | `Card` | `<feature>.domain` |
| Value object | noun, a record | `WordId`, `Schedule` | `<feature>.domain` |
| Repository | entity + `Repository`, an interface | `CardRepository` | `<feature>.domain` |
| Other port | noun + role, an interface | `PasswordHasher`, `TokenGenerator` | `<feature>.domain` |
| Refusal | area + `Exception`, sealed; each member kind + `Exception` | `ReviewException`, `ReviewNotDueException` | `<feature>.domain` |
| Use case | verb phrase, one public `execute` | `AnswerReview` | `<feature>.application.<action>` |
| Command | use case + `Command`, a record | `AnswerReviewCommand` | beside its use case |
| Result | what came out, a record | `AnsweredReview` | beside its use case |
| Controller | use case + `Controller`, one endpoint | `AnswerReviewController` | `<feature>.infrastructure.http` |
| Request, response | use case + `Request` or `Response`, records | `AnswerReviewRequest` | beside its controller |
| Advice | refusal root + `Handler` | `ReviewExceptionHandler` | `<feature>.infrastructure.http` |
| Repository adapter | port + `Adapter` | `CardRepositoryAdapter` | `<feature>.infrastructure.persistence` |
| Spring Data interface | entity + `JpaRepository` | `CardJpaRepository` | `<feature>.infrastructure.persistence` |
| JPA entity | entity + `Entity` | `CardEntity` | `<feature>.infrastructure.persistence` |
| Mapper | entity + `Mapper`, hand-written | `CardMapper` | `<feature>.infrastructure.persistence` |
| Fake | `InMemory` + port, in `core/src/testFixtures` | `InMemoryCardRepository` | its port's package |
| Test | subject + `Test`, in test sources | `AnswerReviewTest` | its subject's package |

Sources: ADR 069, section 2, for the use case, its package, the controller per endpoint, the adapter, the Spring Data interface, the entity and the mapper; ADR 054, section 3, for "use case + `Controller`"; Google 5.2.2 for "+ `Test`". The command, the result, the advice, the refusal and the fake are *own*, from the example the owner approved. `naming.md` rejects an `Impl` suffix and an `I` prefix here too.

## Files

- One top-level type per file, named after it: Google 2.1 and 3.4.1. A private nested type only its host reads may live inside it.
- The folders are the packages under `com.emm.mygame.backend` (ADR 069, section 1).

## Structure limits

ADR 052, until ADR 069's rewrite of it: 250 lines a production file, 600 a test file, 30 production files a package and 50 lines a method with about 30 the target (section 6), and at most 7 methods a class besides its constructor and accessors (section 9, Readability standards). Checkstyle's `FileLength` and the root build's `checkFilesPerPackage` fail the build on the first three; review holds the last two, which no ticket checks yet. ADR 052's 5 exports a file has no Java form: a file holds one top-level type. A finding is fixed by shape (Flat control flow in `principles.md`), never by a suppression.
