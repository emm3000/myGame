# apps/ai

The AI service (ADR 059): Spring Boot on Kotlin, a Gradle project of its own, outside the pnpm workspace and sharing no build with `apps/android`. Trunk holds two modules, `:domain` and `:app`, and five features: `run`, the bounds of a run in requests and tokens (`RunPlan`, `LimitTable`, `SpendLedger`), and what the runs share: `RunHeader`, `RunEnd`, `PromptId`, `ModelParameters`, `DatasetId`, `ExampleId`, `Completeness`, and `GroqChat`, the one client of Groq's API, the prompt reader and the JSON Lines record; `platform`, the command line, `app/src/main/kotlin/com/emm/mygame/ai/platform/infrastructure/commandline`, and its five commands, each in its own sub-package, `review` for `run`, then `draft`, `judge`, `feedback` and `serve`, beside the flags they share, `SharedFlags.kt` and `CapFlags.kt`; `contentreview`, the content review run, the model's port `VerdictModel` and Groq's adapter of the port, `GroqVerdictModel`; `drafting`, the two steps of a drafting run: `draft`, which drafts later frames from the api's briefs through the port `DraftModel` and Gemini's adapter over HTTP, `GeminiDraftModel`, and `judge`, which marks each draft the api's gate passed through `VerdictModel` and writes the record and the kept drafts; and `sentencefeedback`, the sentence feedback candidate (ADR 062): the reading of a sentence, the model's port `FeedbackModel` and Groq's adapter of it, `GroqFeedbackModel`, the use case that answers one sentence, `AnswerSentence`, the offline run that grades it against the bar, `RunSentenceFeedback`, and the served candidate, `ServeSentenceFeedback`, which `serve` answers over HTTP through `SentenceFeedbackRoute`. `serve` is the one command that opens a port; it runs in the image `Dockerfile` builds, deployed as `mygame-ai` (ADR 062). The map for a human, the modules, the features, one run end to end, where a new thing goes and the checks, is `ARCHITECTURE.md`. The rules: `.claude/rules/ai-architecture.md`, `kotlin-style.md`, `naming.md`, `principles.md`. This file holds only the commands and the traps nothing else catches.

## Commands

Run from `apps/ai`. Every Gradle command runs as `taskpolicy -c utility ./gradlew …`: a Gradle daemon keeps the priority it started with, so one run without the prefix leaves a full-priority daemon behind. CI's `ci.yml` runs plain `./gradlew`, since Linux has no `taskpolicy`.

- The AI leg of the gate is the `apps/ai` row of `.claude/rules/verification.md`, exactly what CI's `ai` job runs. Green before every push that touches `apps/ai`, on top of `pnpm gate`.
- `taskpolicy -c utility ./gradlew :domain:test` — the pure module's tests alone.
- `taskpolicy -c utility ./gradlew checkStructure` — the size limits of `build-logic/convention/.../StructureLimits.kt` and the module table of `ARCHITECTURE.md` against `settings.gradle.kts`, after `build-logic`'s own tests. No baseline: a finding is fixed by shape.
- `taskpolicy -c utility ./gradlew bootJar` — writes `app/build/libs/myGame-ai.jar`, the one artifact `scripts/mygame-ai-run` starts.
- A run that calls a model starts only through `scripts/mygame-ai-run <seconds> [arguments...]`, never `./gradlew bootRun` and never from a test. `scripts/test-mygame-ai-run` is the script's own test. The four commands, every flag required, each path relative to the repository root, record under `apps/ai/runs`:

  ```
  scripts/mygame-ai-run <seconds> run --dataset apps/ai/datasets/content-review/<name>-v<version>.json --prompt <id> --model openai/gpt-oss-120b --cap-requests <n> --cap-tokens <n> --retries <n> --max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>
  scripts/mygame-ai-run <seconds> draft --briefs <briefs file> --prompt draft-later-frame-1 --model gemini-4-hydrogen --cap-requests <n> --cap-tokens <n> --retries <n> --max-output-tokens <n> --thinking-level <low|medium|high> --seed <n> --temperature <x> --top-p <x> --drafts-to apps/ai/runs/<name>.json
  scripts/mygame-ai-run <seconds> judge --rows <gated drafts file> --prompt content-review-1 --model openai/gpt-oss-120b --cap-requests <n> --cap-tokens <n> --retries <n> --max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x> --record-to apps/ai/runs --kept-to apps/ai/runs/<name>.json
  scripts/mygame-ai-run <seconds> feedback --dataset apps/ai/datasets/sentence-feedback/jfleg-v1.json --prompt sentence-feedback-1 --model openai/gpt-oss-120b --cap-requests <n> --cap-tokens <n> --retries 0 --max-completion-tokens 512 --reasoning-effort low --seed <n> --temperature <x> --top-p <x>
  ```

- The image, from `apps/ai`, with no model key: `/usr/bin/timeout -k 1 900 taskpolicy -c utility docker build -t <tag> .`, then `docker run --rm -e PORT=<port> -e AI_SERVICE_TOKEN=<32 or more characters> -p 127.0.0.1:<port>:<port> <tag>`. Without `GROQ_API_KEY` every sentence answers 503 `KeyMissing`, and nothing calls a model. `serve`'s candidate and cap are its `ENTRYPOINT`; `PORT` defaults to 8080 there, and `mygame-ai`'s settings set the same `PORT`, since Vercel routes to port 80 without it.

## Gotchas

- Never add a `package.json` here: pnpm takes every directory with one under `apps/*` as a workspace package, as it would for `apps/android`.
- Every checkout shares one Gradle daemon. Never `./gradlew --stop` or kill a daemon: it kills other checkouts' builds. A bounded run that must leave no JVM behind uses `--no-daemon`.
- Versions live only in `gradle/libs.versions.toml`, each one exact, and the detekt thresholds only in `config/detekt/detekt.yml`.
- `:domain` depends on the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone (its tests add JUnit). A Spring annotation or a vendor type in it fails to compile.
- The application builds its context from `AiConfiguration` and the feature configurations it `@Import`s, one `<Feature>Configuration` in each feature's `infrastructure` package, with no component scan: a configuration missing from the `@Import` list is never read. `AiApplicationTest` starts that context, and pins that it starts no web server: `serve` opens its own, so `run`, `draft` and `judge` open none.
- detekt runs without type resolution, so rules that need it report nothing and review catches `!!`.
- The draft writes `--drafts-to`, and the judge `--kept-to`, before the record: a failed header leaves an empty file that a rerun with the same flag refuses, and a failed record append lets the next run ask that brief or row again into a second file.
- `apps/ai/Dockerfile` pulls its base images from `mirror.gcr.io`, Google's mirror of Docker Hub. If the mirror drops a digest, name the same digest on Docker Hub.

A PR adds a gotcha here only when it is a trap no code, rule or test catches, in one line, and never narrates its module.
