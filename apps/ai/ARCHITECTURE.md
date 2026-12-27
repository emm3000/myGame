# AI service architecture

The map of the AI service, `apps/ai`: a Spring Boot application on Kotlin that measures models and drafts later frames for Townword and decides no game rule. The decision and its reasons are ADR 059 (`docs/adr/059-the-ai-service-sits-beside-the-api.md`); the laws are `.claude/rules/ai-architecture.md`, the commands and traps `apps/ai/CLAUDE.md`. This file holds the layout only. The tree is the inventory.

## The modules

One row for each module of `apps/ai/settings.gradle.kts`. A new module adds its row in the same commit: `checkStructure` fails when this table and the settings name different modules.

| Module | What it holds |
|---|---|
| `:domain` | Pure Kotlin: each feature's `domain` and `application` packages, the types, the ports and the use cases. It depends on the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone, so the compiler refuses a Spring or vendor import in it |
| `:app` | The Spring Boot application: each feature's `infrastructure` package, the adapters and the feature's `@Configuration`, and at its root the composition root, `AiConfiguration.kt`, which only imports the feature configurations, and the entry point, `AiApplication.kt` |

The arrow:

```
:app    -> :domain
:domain -> nothing in the project
```

Beside them, `apps/ai/build-logic` is an included build, not a module: it holds `checkStructure` and the limits it enforces.

## The features

A package is `com.emm.mygame.ai.<feature>.<layer>`, the layer `domain` or `application` in `:domain` and `infrastructure` in `:app`. A feature is named for what it does for Townword, never for a technique or a vendor.

| Feature | `:domain` | `:app` | What it does |
|---|---|---|---|
| `run` | `run.domain`, `run.application` | `run.infrastructure` | The bounds of any run: the limit table, the cap in requests and tokens (`SpendLedger`), the minute's pacing (`MinutePacer`), the retry count with its default and longest wait (`RetryPolicy`), the `Wait` port, the recorder's port every run's recorder extends (`Recorder`), and `RunFailure`, the failures any run can meet. The bounded run the five runs share (`BoundedRun`): it admits the plan, records the header, sends each request through the one loop that sends a request and its retries (`RequestLoop`) and records the end. The vocabulary the runs share: the record's header and end (`RunHeader`, `RunEnd`), the prompt's id (`PromptId`), the model's parameters (`ModelParameters`, `ReasoningEffort`), the dataset's and the example's ids (`DatasetId`, `ExampleId`) and a report's `Completeness`; how a sentence is read word by word (`SentenceReading`, in `run.domain.reading`); `GroqChat`, the one client of Groq's API every Groq adapter shares, with its request and answer, the reader of a prompt's template (`PromptReader`), the reader of a dataset's file the sentence feedback and the call share (`DatasetFile`), the JSON Lines record (`JsonLinesRecord`) and where records live, the `apps/ai/runs` directory of a git checkout (`RecordRoot.kt`); the production limit table (`ProductionLimitTable.kt`), the runs' retry policy (`RunRetryPolicy.kt`), the HTTP client every vendor's adapter is built on (`VendorRestClient.kt`) and the beans every feature shares (`RunConfiguration`) |
| `contentreview` | `contentreview.domain`, `contentreview.application` | `contentreview.infrastructure` | The content review run (ADR 037, check 7): the dataset, the prompt, the model's port `VerdictModel`, the recorder's port `ReviewRecorder`, the code grader and the report; the use case `RunContentReview`; Groq's adapter of the port over the shared `GroqChat`, the dataset and prompt readers and the JSON Lines recorder |
| `drafting` | `drafting.domain`, `drafting.application` | `drafting.infrastructure` | The two steps of a drafting run (ADR 059, amendment of 2026-12-03, B2 steps 2, 4 to 6). The step that drafts later frames: the brief, the draft, the drafting prompt, the model's port `DraftModel`, the recorder's port `DraftRecorder`, an earlier record and the briefs it drafted for the same prompt and model (`EarlierDraftRecord`) and their port `EarlierDraftRecords`; the use case `DraftLaterFrames`; Gemini's adapter, the brief and record readers, the JSON Lines recorder and the file of drafts. The step that judges the drafts the gate passed: the gated draft, the judge's entry, the recorder's port `JudgeRecorder`, an earlier record and the verdicts it holds for the same prompt, model and parameters (`EarlierJudgeRecord`, `JudgeIdentity`) and their port `EarlierJudgeRecords`; the use case `JudgeGatedDrafts`, which sends each row once through `VerdictModel`; the reader of the api's gated drafts, the reader of earlier verdicts, the JSON Lines recorder and the file of kept drafts |
| `sentencefeedback` | `sentencefeedback.domain`, `sentencefeedback.application` | `sentencefeedback.infrastructure` | The sentence feedback candidate (ADR 062, section 4): the dataset of learners' sentences and their references, the prompt whose sentence comes last, the model's port `FeedbackModel`, the recorder's port `FeedbackRecorder`, the grader and the bar each dataset is read against (`FeedbackBar`): for `jfleg-v4` the kinds alone, missed, caught and left alone, and for the datasets before it good corrections in place of caught; the use case `AnswerSentence`, which answers one sentence and reads a correction against it, and the use case `RunSentenceFeedback`, the offline run over a dataset; Groq's adapter `GroqFeedbackModel` over the shared `GroqChat`, the dataset and prompt readers and the JSON Lines recorder; the served candidate, `ServeSentenceFeedback`, which checks the sentence, holds the cap of `serve` and reserves each request before it is sent, and its HTTP adapter, `SentenceFeedbackRoute`, with the bearer `ServiceBearer` |
| `call` | `call.domain`, `call.application` | `call.infrastructure` | Dana, the caller of a call, measured offline (ADR 072, section 5): the call phrase and whether a text says it (`CallPhrase`), the turn she answers (`CallTurn`), the dataset of scripted calls, the prompt whose turn comes last, the model's port `CallModel`, the recorder's port `CallRecorder`, the grade of a line (`CallGrade`) and the four counts beside their bar (`CallReport`, `CallBar`); the use case `RunScriptedCalls`, the offline run over a dataset; Groq's adapter `GroqCallModel` over the shared `GroqChat`, the dataset and prompt readers and the JSON Lines recorder. Nothing serves it yet |
| `platform` | none | `platform.infrastructure.commandline` | The command line and its six commands, each in its own sub-package: `run` in `review`, `draft`, `judge`, `feedback`, `call` and `serve`, the one that opens a port. At the package's root, what every command shares: the flags spelled once (`SharedFlags.kt`, `CapFlags.kt`), their reader (`FlagValues.kt`), the exit statuses (`ExitStatus.kt`) and the lines every run prints (`ConsoleText.kt`). It names no Townword word |

The features depend one way:

```
platform         -> call, sentencefeedback, drafting, contentreview, run
call             -> run
sentencefeedback -> run
drafting         -> contentreview, run
contentreview    -> run
run              -> nothing of another feature
```

A failure only the content review meets is a member of `ContentReviewFailure`, one only a drafting run meets a member of `DraftingFailure`, one only the sentence feedback meets a member of `SentenceFeedbackFailure`, one only the call meets a member of `CallFailure`, and each joins `RunFailure` through `RunFailure.FeatureFailure`, so `run` never names a feature's type.

## One run, end to end

`scripts/mygame-ai-run <seconds> run …`, from the repository root, starts the jar under `/usr/bin/timeout` with the model keys in its environment:

1. `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/AiApplication.kt` starts the context `AiConfiguration` builds from the feature configurations it imports, no web server, and hands the arguments to `CommandLine`, whose exit status is the process's.
2. `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/platform/infrastructure/commandline/CommandLine.kt` reads the command, `run`, and hands the rest to `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/platform/infrastructure/commandline/review/ReviewCommand.kt`, which reads every flag through `ReviewArguments.kt` beside it, its flags the shared ones of `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/platform/infrastructure/commandline/SharedFlags.kt` and `CapFlags.kt` with the run's bounds, refusing with exit 64 a flag missing, unknown, repeated or malformed.
3. `ReviewCommand` reads the prompt through `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/contentreview/infrastructure/ReviewPromptReader.kt`, whose template `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/run/infrastructure/PromptReader.kt` reads from `apps/ai/app/src/main/resources/prompts/<id>.txt`, and the dataset through `DatasetReader.kt` beside `ReviewPromptReader.kt`, then builds a `ContentReviewRun` with a `SpendLedger` of the run's cap.
4. It hands the run to the `RunContentReview` that `ContentReviewConfiguration` builds with a `JsonLinesReviewRecorder` on `apps/ai/runs`, resolved from the repository root the script starts in.
5. `apps/ai/domain/src/main/kotlin/com/emm/mygame/ai/contentreview/application/RunContentReview.kt` renders each example's request and hands them to `apps/ai/domain/src/main/kotlin/com/emm/mygame/ai/run/application/BoundedRun.kt`, which the five runs share. The bounded run admits the plan with `RunPlan` against the limit table, the cap and the `VerdictModel`'s vendor, which answers the model's limit row with the run's most, refusing a model whose row names another vendor with `RunFailure.VendorNotWired`, hands the `RunHeader` to `ReviewCommand`, which prints the run's most and cap, and records it.
6. For each example in the dataset's order it hands the request to `apps/ai/domain/src/main/kotlin/com/emm/mygame/ai/run/application/RequestLoop.kt`. The loop reserves the request on the `SpendLedger`, books it on the `MinutePacer`, waits through `Wait` (`apps/ai/app/src/main/kotlin/com/emm/mygame/ai/run/infrastructure/SleepingWait.kt`) until the booked instant, and sends it with the admitted row through the port `VerdictModel`.
7. `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/contentreview/infrastructure/GroqVerdictModel.kt` sends one request to Groq, checks the limit headers against the row it was sent with and the served model, and answers a `ModelVerdict` or a `RunFailure`, never a vendor type.
8. The loop settles the reservation with the answer's usage, retries, and answers the bounded run. A verdict, or an answer off the schema (`RunFailure.AnswerOffSchema`, also Groq's 400 that carries a `failed_generation`), is recorded as the example's `ReviewEntry` and the run goes on (`RunStep.Continue`). A rate limit waits its `retry-after`, or the run's default, and an unreachable model is asked again at once, each within the run's `RetryPolicy` (`apps/ai/domain/src/main/kotlin/com/emm/mygame/ai/run/domain/RetryPolicy.kt`): a spent count stops the run with `RunFailure.RetriesSpent`, and a rate-limit wait past the run's longest with `RunFailure.RetryWaitPastLongest`. Every other failure stops the run (`RunStep.Stop`), recorded as its `RunEnd.Stopped`.
9. `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/contentreview/infrastructure/JsonLinesReviewRecorder.kt` appends the header, each entry and the end, one JSON line each, to `apps/ai/runs/<instant>-<model id>-<prompt id>.jsonl`, which git ignores.
10. `RunContentReview` answers the `ReviewRecord`; `ReviewCommand` grades it with `ReviewReport.of` against the dataset, prints it through `ReviewReportText.kt` beside it and exits 0 when the run is complete, 1 otherwise.

## One served sentence, end to end

The image `apps/ai/Dockerfile` builds starts `serve` with the served candidate and its cap on its command line, `PORT` and `AI_SERVICE_TOKEN` in its environment:

1. `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/platform/infrastructure/commandline/serve/ServeCommand.kt` reads the flags through `ServeArguments.kt` and the environment through `ServeEnvironment.kt`, both beside it, refusing with exit 64, reads the prompt, and admits the candidate with `ServeSentenceFeedback.admitted`, which refuses with exit 1 when the prompt with 200 one-byte characters and the output cap pass 1 500 tokens. It prints the candidate, the cap and that measure, and starts `SentenceFeedbackServer`, in `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/sentencefeedback/infrastructure`, the JDK's HTTP server on `PORT`, the one port the service opens.
2. `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/sentencefeedback/infrastructure/SentenceFeedbackRoute.kt` answers 401 to a missing or wrong bearer, reads the sentence and hands it to `ServeSentenceFeedback`.
3. `apps/ai/domain/src/main/kotlin/com/emm/mygame/ai/sentencefeedback/application/ServeSentenceFeedback.kt` checks the sentence as an `OwnSentence`, which refuses a blank sentence and one over 200 code points, reserves the request on the `SpendLedger` of the cap, asks `AnswerSentence` once and settles the reservation with the answer's usage.
4. The route answers 200 with the wire of ADR 062, section 2, 422 to a refused sentence and 503 with the failure's member name, which it logs.

## Where a new thing goes

A new thing goes in its feature's package of the layer for its role. A new feature word is a new package in each module that holds it, and its row above.

A new use case adds, in order:

1. Its types and ports in `<feature>.domain` of `:domain`, and their tests beside them in `apps/ai/domain/src/test`.
2. The use case, one class with one `execute`, in `<feature>.application`, tested with fakes of its ports.
3. Each port's adapter in `<feature>.infrastructure` of `:app`, tested against a stub, never a model.
4. Its `@Bean` lines in its feature's configuration, `<Feature>Configuration.kt` in `<feature>.infrastructure`, each a constructor call. A new feature's configuration joins the `@Import` of `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/AiConfiguration.kt`.
5. The command that runs it, in a sub-package of its own under `platform.infrastructure.commandline`, as `review` holds `ReviewCommand.kt`: the command, and its arguments, whose flags are the shared ones of `SharedFlags.kt` and `CapFlags.kt` with its own bounds, plus its own; its `@Bean` in `CommandLineConfiguration.kt`, its name there in `CommandLine`'s map, and its usage line, built from its flags, in `CommandLine.kt`.

A new failure is a member of `RunFailure` when any run can meet it, or of the feature's own sealed failure, such as `ContentReviewFailure`, when only that feature can.

A new prompt is a new file `apps/ai/app/src/main/resources/prompts/<id>.txt`, its SHA-256 pinned in `PromptReaderTest`; a changed prompt is a new id. A new dataset is a file `apps/ai/datasets/content-review/<name>-v<version>.json`, `apps/ai/datasets/sentence-feedback/<name>-v<version>.json` or `apps/ai/datasets/call/<name>-v<version>.json`, in the format of `apps/ai/datasets/README.md`. A new model is a row of `productionLimitTable`, in `apps/ai/app/src/main/kotlin/com/emm/mygame/ai/run/infrastructure/ProductionLimitTable.kt`, read from its vendor's page.

## The checks

The AI leg of the gate runs them; its command is the `apps/ai` row of `.claude/rules/verification.md`. None has a baseline: a finding is fixed by shape.

- The compiler: `:domain` cannot import Spring, Jackson or a vendor's type, since it does not depend on one.
- `detekt`: formatting and the complexity limits, its thresholds in `apps/ai/config/detekt/detekt.yml`, over both modules and the main sources of `build-logic`.
- `checkStructure`: the limits of `apps/ai/build-logic/convention/src/main/kotlin/com/emm/mygame/ai/buildlogic/StructureLimits.kt` on a production file's lines, a test file's lines, a package's production files and a file's private `var`s; and the module table above names the modules of `settings.gradle.kts`. It runs `build-logic`'s own tests first.
- `test`: every module's tests, which call no model.
- `bootJar`: the jar `scripts/mygame-ai-run` starts builds, the one `apps/ai/Dockerfile` copies into the image `serve` runs in.
- Outside the leg, `scripts/mygame-structure-check`, in `pnpm gate`, fails when a model key's name appears under `apps/api/`, `apps/web/`, `apps/android/`, `packages/` or `.github/`.
