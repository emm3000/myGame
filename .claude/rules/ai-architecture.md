---
paths:
  - "apps/ai/**"
---
# AI architecture

`apps/ai` measures models for Townword (ADR 059). It decides no game rule, holds no game state and is never deployed until the later ADR of ADR 059, section 9. This file says what trunk holds as fact and what code still to come must do as a constraint, each marked *When X lands*.

## Modules

- `:domain` is pure Kotlin and depends on the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone. `:app` is the Spring Boot application: the adapters and the composition root. The compiler is the leak check: `:domain` cannot import what it does not depend on.
- A package is `com.emm.mygame.ai.<feature>.domain`, `.application` or `.infrastructure`. `:domain` holds the first two, `:app` the third. A feature is named for what it does for Townword, never for a technique or a vendor. Trunk holds two: `run` and `platform`.
- When a use case lands, it is one class with a constructor and one `execute`, and it never imports another use case.
- Nothing in the workspace imports `apps/ai` and it imports nothing of the workspace. It reads files the api prints and never reads or writes the game's database.

## The words

*Candidate*, *example*, *label*, *dataset*, *grader*, *judge* and *run* are ADR 059's words. Never *subject* or *case* for a candidate or an example, and a model's mark is never a label.

## Failures

- A failure of a run is a member of the sealed `RunFailure`, carried by `Outcome.Failure`, never a thrown exception. A `require` in an `init` block guards a value's own invariant, never a runtime condition.
- When the model's port lands, it is an interface in its feature's `domain` package, and a use case never sees a vendor's type, an HTTP status or raw model text: the adapter answers a parsed value or a failure.
- When a use case lands, it takes the clock, and nothing in `:domain` reads the wall clock.
- When prompts land, each is a file of `apps/ai` with an id, a changed prompt is a new id, and every stored answer of a model names its model id and its prompt id.

## Composition

- `AiConfiguration`, annotated `@Configuration`, is the composition root: it builds every bean by calling a constructor in a `@Bean` method. Spring scans nothing, and no class of `:domain` carries a Spring annotation.
- The command line is the only driving adapter. The application starts no web server, runs one command and exits with its status.

## Tests

- A test name is a sentence naming the rule, and a test passes a fake, never a mock (`android-testing.md` holds the same rule for the client).
- A test calls no model. When the model's adapter lands, the gate's tests pass a fake of its port and the HTTP adapter is tested against a stub on the machine. A run is never a test and never part of a gate.

## The key

- One key for each vendor the service calls: `scripts/mygame-ai-run` reads `GROQ_API_KEY` from the keychain item `myGame-groq-api-key` and `GEMINI_API_KEY` from `myGame-gemini-api-key` into its own environment, refuses to start while either is missing or empty, and is the only way a run starts.
- `scripts/mygame-structure-check` fails when a model key's name it searches for appears under `apps/api/`, `apps/web/`, `apps/android/`, `packages/` or `.github/`. CI and the api hold no model key.
- When a vendor's adapter lands, it is the one reader of that vendor's variable, from the environment. A key is never in a file under the repository, a Gradle property, a Spring property, a command-line argument or a log, and a run with no key for a vendor it calls stops at its start and names the variable, never a value.

## A run's bounds

- `RunPlan.admit` sums the most a run can spend, every call at its whole prompt and its `max_tokens`, each retry counted, and refuses a sum over the cap with `RunFailure.OverCap` and a sum that overflows with `RunFailure.SpendOverflows`.
- Prices come from the dated `PriceTable`: a model absent from it is refused with `RunFailure.ModelNotPriced`. Money is whole micro-dollars (`MicroDollars`), never a floating-point number.
- `SpendLedger` reserves each request's most against the cap before it is sent, in one compare-and-set on one `Long` of micro-dollars, and refuses one that does not fit with `RunFailure.CapReached`. Its `Reservation` settles once: a bill gives back the most less the cost, no usage keeps the whole reservation, a bill above the reservation is counted in full and answers `RunFailure.BilledAboveReservation`, and a second settle answers `RunFailure.ReservationAlreadySettled`.
- When a run command lands, it states its cap in dollars and refuses to start without one.
- `scripts/mygame-ai-run` makes `java -Xmx1g` the direct child of `/usr/bin/timeout -k 1 <seconds>`. After a run, `ps` shows its JVM gone before the work closes (`verification.md`, the `apps/ai` row).
