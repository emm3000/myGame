---
paths:
  - "apps/ai/**"
---
# AI architecture

`apps/ai` measures models and drafts later frames for Townword (ADR 059 and its amendment of 2026-12-03). It decides no game rule, holds no game state and is never deployed until the later ADR of ADR 059, section 9. This file holds only the laws the code cannot show; it never restates a class's behavior.

## Modules

- `:app` depends on `:domain`, never the reverse. `:domain` is pure Kotlin: the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone. `:app` holds the Spring Boot adapters and the composition root.
- Features depend one way: `drafting` and `sentencefeedback` each import `contentreview` and `run`, `contentreview` imports `run`, and neither `run` nor `contentreview` names `drafting` or `sentencefeedback`, nor does either of those two name the other. `platform`, the command line, imports the four and none of them imports it.

## The drafting run

- Its two steps are commands: `draft` writes the drafts, `judge` marks each draft the api's gate passed (ADR 059, amendment of 2026-12-03, B2).
- The judge sends each row once, the frame of one word once, and never a row an earlier record under `--record-to` holds an answer for from the same prompt, model and parameters: a second verdict is a search for `ok`. Only `ok` keeps a draft; a cause, an answer off the schema or any failure drops it.
- The kept drafts and the record are written under `apps/ai/runs` alone, never under `apps/api/content/`.

## The sentence feedback

- The service reads a sentence and a correction as ADR 062, section 4, reads them, and a `corrected` answer whose correction reads as its sentence leaves `AnswerSentence` as `natural` with no correction. The run grades what leaves `AnswerSentence`, so the bar measures the answer a player gets.
- No sentence of a dataset under `apps/ai/datasets/sentence-feedback` enters a prompt, and no prompt holds a part that varies before the sentence, which comes last.

## Failures

- A failure of a run is a value: a member of the sealed `RunFailure`, carried by `Outcome.Failure`, never a thrown exception, and no exception leaves a vendor's adapter. A feature's own failure joins through `RunFailure.FeatureFailure`, so `run` never names a feature's type.

## Vendors

- No vendor SDK and no hidden retry: one call to a model's port is one HTTP request. Retries belong to the run, where the plan counts them.
- Each model port names its `vendor`, and a plan whose model's limit row names another vendor stops with `RunFailure.VendorNotWired` (`RunPlan.admit`).

## The key

- `scripts/mygame-ai-run` reads each vendor's key from the keychain into its own environment and is the only way a run starts.
- Each vendor's client is the one reader of that vendor's variable: `GroqChat` for Groq, which every Groq adapter shares, and `GeminiDraftModel` for Gemini. A run with no key for a vendor it calls stops and names the variable, never a value.
- A key is never in a file under the repository, a Gradle property, a Spring property, a command-line argument or a log. CI and the api hold no model key (`scripts/mygame-structure-check`).

## The cap

- Before the first call, the worst-case sum, each request once and once more for each retry, is checked against the cap, the cap against the model's day and the largest request against its minute. The sum and the cap are printed.
- Each request is reserved before it is sent and settled with its usage.
- The minute window slides: no 60 seconds hold more than the model's limits.
