---
paths:
  - "apps/ai/**"
---
# AI architecture

`apps/ai` measures models for Townword (ADR 059). It decides no game rule, holds no game state and is never deployed until the later ADR of ADR 059, section 9. This file says what trunk holds as fact and what code still to come must do as a constraint, each marked *When X lands*.

## Modules

- `:domain` is pure Kotlin and depends on the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone. `:app` is the Spring Boot application: the adapters and the composition root. The compiler is the leak check: `:domain` cannot import what it does not depend on.
- A package is `com.emm.mygame.ai.<feature>.domain`, `.application` or `.infrastructure`. `:domain` holds the first two, `:app` the third. A feature is named for what it does for Townword, never for a technique or a vendor. Trunk holds three: `run`, `platform` and `contentreview`.
- When a use case lands, it is one class with a constructor and one `execute`, and it never imports another use case.
- Nothing in the workspace imports `apps/ai` and it imports nothing of the workspace. It reads files the api prints and never reads or writes the game's database.

## The words

*Candidate*, *example*, *label*, *dataset*, *grader*, *judge* and *run* are ADR 059's words. Never *subject* or *case* for a candidate or an example, and a model's mark is never a label.

## Failures

- A failure of a run is a member of the sealed `RunFailure`, carried by `Outcome.Failure`, never a thrown exception. A `require` in an `init` block guards a value's own invariant, never a runtime condition.
- The model's port is `VerdictModel`, an interface in `contentreview.domain`: it takes a `VerdictRequest`, the model id, the prompt text and every parameter a vendor would default, and answers a `ModelVerdict`, check 7's `Verdict` with the model the response names, its fingerprint and its `usage`, or a `RunFailure`. A use case never sees a vendor's type, an HTTP status or raw model text.
- Groq's adapter is `GroqVerdictModel` in `contentreview.infrastructure`, built in `AiConfiguration` with the `RestClient` `groqRestClient` builds on `JdkClientHttpRequestFactory` from the base URL and the read timeout, a Jackson 3 `JsonMapper` and `System::getenv`. No vendor SDK and no retry: one call is one request. Every request states `max_completion_tokens`, `reasoning_effort`, `seed`, `temperature`, `top_p` and a strict `json_schema` whose enum is `ok` and the five causes. A model absent from the limit table sends nothing. Every response's limit headers, whichever it states and whatever its status, are checked first by `ModelLimits.checkStated`, and one other than the row's answers `RunFailure.StaleLimits`; a header present but not a whole number answers `RunFailure.LimitHeaderUnreadable`, never a limit unstated. A response that names another model answers `RunFailure.ServedOtherModel`, content off the schema `RunFailure.AnswerOffSchema`, each of the three carrying the response's `usage` for the settle; a 429 answers `RunFailure.RateLimited` with its `retry-after`, error code `model_decommissioned` or `model_not_found` `RunFailure.ModelGone`, a 5xx, a refused connection or a read past the timeout `RunFailure.ModelUnreachable`, and any other refusal `RunFailure.RequestRejected`. No exception leaves it.
- When a use case lands, it takes the clock, and nothing in `:domain` reads the wall clock.
- A `Prompt` is a `PromptId` and a template, built by `Prompt.of`, which refuses any `{{…}}` naming no field of the `WorksheetRow` with `RunFailure.PlaceholderNotInRow`, `{{label}}` and `{{ label }}` included, and a template with no text beside its placeholders with `RunFailure.TemplateBlank`: a prompt renders from an example's row alone, never reads its label and never renders blank. A `Dataset` is a `DatasetId`, a name never blank and a version of at least one, and at least one `Example`, no two with one id; an example holds its row, the commit it was labelled on and its label, a `Verdict`. The recorder's port is `RunRecorder` in `contentreview.domain`: it takes a run's `RunHeader`, whose day is its start's UTC day, then one `RunEntry` per example, its `ModelVerdict` or `RunFailure` with its latency, then its `RunEnd`, complete or stopped by a `RunFailure`. A `RunRecord` holds one entry for each example at most.
- When prompts land, each is a file of `apps/ai` with an id, a changed prompt is a new id, and every stored answer of a model names its model id and its prompt id.

## Composition

- `AiConfiguration`, annotated `@Configuration`, is the composition root: it builds every bean by calling a constructor in a `@Bean` method. Spring scans nothing, and no class of `:domain` carries a Spring annotation.
- The command line is the only driving adapter. The application starts no web server, runs one command and exits with its status.

## Tests

- A test name is a sentence naming the rule, and a test passes a fake, never a mock (`android-testing.md` holds the same rule for the client).
- A test calls no model. A use case's test passes a fake of `VerdictModel`, and `GroqVerdictModel` is tested against a `com.sun.net.httpserver.HttpServer` stub on port 0 of the machine, never a mock or `MockRestServiceServer`. A run is never a test and never part of a gate.

## The key

- One key for each vendor the service calls: `scripts/mygame-ai-run` reads `GROQ_API_KEY` from the keychain item `myGame-groq-api-key` and `GEMINI_API_KEY` from `myGame-gemini-api-key` into its own environment, refuses to start while either is missing or empty, and is the only way a run starts.
- `scripts/mygame-structure-check` fails when a model key's name it searches for appears under `apps/api/`, `apps/web/`, `apps/android/`, `packages/` or `.github/`. CI and the api hold no model key.
- Each vendor's adapter is the one reader of that vendor's variable, from the environment lookup `AiConfiguration` passes, read at each call: `GroqVerdictModel` alone reads `GROQ_API_KEY`, and unset or empty it answers `RunFailure.KeyMissing` naming the variable and sends nothing. A key is never in a file under the repository, a Gradle property, a Spring property, a command-line argument or a log, and a run with no key for a vendor it calls stops at its start and names the variable, never a value.

## A run's bounds

- Nothing in `:domain` counts money (ADR 059, amendment A3). A count is a whole number of requests and of tokens, `RequestsAndTokens`, and a sum past the largest `Long` is refused with `RunFailure.CountOverflows`, never wrapped.
- The `LimitTable` names each model by the exact id its vendor serves, with its `ModelLimits`: the vendor, the day the row was read, its limits a minute and a day in requests and tokens, and its bytes per token. A limit the vendor does not state is `Limit.None`, never zero, and the cap alone bounds that count. A model absent from the table, an unread row included, is refused with `RunFailure.ModelNotInLimitTable`.
- A request counts one request and the tokens of its whole prompt plus its output cap. A prompt's tokens are its UTF-8 bytes over the row's bytes per token, rounded up; a row with no measurement, `BytesPerToken.Unmeasured`, holds one token a byte.
- `RunPlan.admit` sums, for each model, the candidate's call on each example, each with its own prompt, and, when the plan names a judge, the judge's call on each answer, each call counted once and once more for each retry. It refuses the largest request when it passes the model's minute (`RunFailure.RequestOverMinuteLimit`, which names that request), a cap over the model's day (`RunFailure.CapOverDayLimit`) and a sum over the cap (`RunFailure.OverCap`); a sum equal to its cap is admitted. A plan with no judge admits the candidate alone and its answer holds no judge's entry (ADR 059, amendment A1). A run whose judge is its candidate's model is refused with `RunFailure.JudgeIsCandidate`.
- `AiConfiguration` builds the one production `LimitTable` in a `@Bean` method, with the candidate's and the judge's rows of ADR 059, amendment A1: `openai/gpt-oss-120b` on Groq and `gemini-4-hydrogen` on Google, each with the day it was read and `BytesPerToken.Unmeasured`. A test's own table lives in its fixtures.
- When a run command lands, it refuses a judge of the candidate's vendor while the limit table holds another vendor's row (ADR 059, amendment A1).
- `SpendLedger` reserves each request before it is sent: `reserve` takes the request's most tokens and counts exactly one request, both checked and reserved against the model's cap in one compare-and-set of one immutable `RequestsAndTokens`, so the two counts never move or read apart. A request past either count is refused with `RunFailure.CapReached`, which names both, and reserves nothing. A `Reservation` settles once, against its own ledger alone: a `usage` gives back the tokens not used and the request stays counted, a request with no `usage` keeps its whole reservation, a `usage` above its reservation is counted in full and answers `RunFailure.UsageAboveReservation`, and a second settle answers `RunFailure.ReservationAlreadySettled` and gives nothing back. A count of tokens past the largest `Long` is recorded as past it, never wrapped: it refuses every later request and no give-back reopens it, while a count that only reaches the largest `Long` still gives back.
- `MinutePacer` books each request of one model before it is sent and answers the instant it may be sent (ADR 059, amendment A3). The request counts one request and its most tokens, as `ModelLimits.mostOf` sums them, from the instant it was booked for. It is booked for the first instant, no earlier than the injected clock's now nor than the model's last booking, at which the requests and tokens booked in the 60 seconds before it, it included, pass neither of the row's limits a minute. The window slides, so no 60 seconds hold more than the row's limits, and a `Limit.None` count never delays. Finding that instant and booking it are one compare-and-set of one immutable list. A request over the row's minute on its own is refused with `RunFailure.RequestOverMinuteLimit` and books nothing. The pacer never waits: the run command waits until the instant.
- When a run command lands, it states its cap in requests and tokens for each model it calls and refuses to start without one.
- `scripts/mygame-ai-run` makes `java -Xmx1g` the direct child of `/usr/bin/timeout -k 1 <seconds>`. After a run, `ps` shows its JVM gone before the work closes (`verification.md`, the `apps/ai` row).
