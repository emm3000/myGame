# apps/ai

The AI service (ADR 059): Spring Boot on Kotlin, a Gradle project of its own, outside the pnpm workspace and sharing no build with `apps/android`. Trunk holds two modules, `:domain` and `:app`, and five features: `run`, the bounds of a run in requests and tokens (`RunPlan`, `LimitTable`, `SpendLedger`); `platform`, the command line and its four commands, `run`, `draft`, `judge` and `feedback`; `contentreview`, the content review run, the model's port `VerdictModel`, `GroqChat`, the one client of Groq's API, and Groq's adapter of the port, `GroqVerdictModel`; `drafting`, the two steps of a drafting run: `draft`, which drafts later frames from the api's briefs through the port `DraftModel` and Gemini's adapter over HTTP, `GeminiDraftModel`, and `judge`, which marks each draft the api's gate passed through `VerdictModel` and writes the record and the kept drafts; and `sentencefeedback`, the sentence feedback candidate (ADR 062): the reading of a sentence, the model's port `FeedbackModel` and Groq's adapter of it, `GroqFeedbackModel`, the use case that answers one sentence, `AnswerSentence`, and the offline run that grades it against the bar, `RunSentenceFeedback`. It opens no port. The map for a human, the modules, the features, one run end to end, where a new thing goes and the checks, is `ARCHITECTURE.md`. The rules: `.claude/rules/ai-architecture.md`, `kotlin-style.md`, `naming.md`, `principles.md`. This file holds only the commands and the traps nothing else catches.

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

## Gotchas

- Never add a `package.json` here: pnpm takes every directory with one under `apps/*` as a workspace package, as it would for `apps/android`.
- Every checkout shares one Gradle daemon. Never `./gradlew --stop` or kill a daemon: it kills other checkouts' builds. A bounded run that must leave no JVM behind uses `--no-daemon`.
- Versions live only in `gradle/libs.versions.toml`, each one exact, and the detekt thresholds only in `config/detekt/detekt.yml`.
- `:domain` depends on the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone (its tests add JUnit). A Spring annotation or a vendor type in it fails to compile.
- The application builds its context from `AiConfiguration` alone, with no component scan, and `AiApplicationTest` pins that it starts no web server.
- detekt runs without type resolution, so rules that need it report nothing and review catches `!!`.
- A change under `apps/ai/` deploys nothing: the path is in the docs-only rule of `.github/scripts/needs-deploy.sh`.
- The draft writes `--drafts-to`, and the judge `--kept-to`, before the record: a failed header leaves an empty file that a rerun with the same flag refuses, and a failed record append lets the next run ask that brief or row again into a second file.

A PR adds a gotcha here only when it is a trap no code, rule or test catches, in one line, and never narrates its module.
