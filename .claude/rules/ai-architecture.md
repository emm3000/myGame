---
paths:
  - "apps/ai/**"
---
# AI architecture

`apps/ai` measures models and drafts later frames for Townword (ADR 059 and its amendment of 2026-12-03). It decides no game rule and holds no game state. It is deployed as `mygame-ai` (ADR 062), and `serve` is the one command that opens a port. This file holds only the laws the code cannot show; it never restates a class's behavior.

## Modules

- `:app` depends on `:domain`, never the reverse. `:domain` is pure Kotlin: the Kotlin standard library and the JDK's `java.time` and `java.util.concurrent` alone. `:app` holds the Spring Boot adapters and the composition root.
- Features depend one way: `drafting` imports `contentreview` and `run`, for the judge sends `VerdictModel` requests; `call`, `sentencefeedback` and `contentreview` import `run` alone; `run` names no other feature. `platform`, the command line, imports the five and none of them imports it.
- What more than one feature uses lives in `run`: the record's header and end, the prompt's id, the model's parameters, the dataset's and the example's ids and a report's completeness in `run.domain`, and how a sentence is read in `run.domain.reading`; `GroqChat`, the prompt reader, the dataset's file reader and the JSON Lines record in `run.infrastructure`.

## The drafting run

- Its two steps are commands: `draft` writes the drafts, `judge` marks each draft the api's gate passed (ADR 059, amendment of 2026-12-03, B2).
- The judge sends each row once, the frame of one word once, and never a row an earlier record under `--record-to` holds an answer for from the same prompt, model and parameters: a second verdict is a search for `ok`. Only `ok` keeps a draft; a cause, an answer off the schema or any failure drops it.
- The kept drafts and the record are written under `apps/ai/runs` alone, never under `apps/api/content/`.

## The sentence feedback

- The service reads a sentence and a correction as ADR 062, section 4, reads them, and a `corrected` answer whose correction reads as its sentence leaves `AnswerSentence` as `natural` with no correction. The run grades what leaves `AnswerSentence`, so the bar measures the answer a player gets.
- No sentence of a dataset under `apps/ai/datasets/sentence-feedback` enters a prompt, and no prompt holds a part that varies before the sentence, which comes last.

## The call

- Dana's prompt holds what never changes first, then the conversation, and last what changes each turn: the phrases still unsaid and whether this is the goodbye (ADR 072, section 5). `CallPrompt.of` refuses another order.
- Her first line is in the prompt word for word, never written by the model.
- No reply of a dataset under `apps/ai/datasets/call` enters a prompt, and none is a real person's.
- Code counts four of section 5's five counts. Whether a line broke a rule of section 8 is a reading, so the printed report never says that Dana is cleared.

## Serving

- `serve` answers `POST /sentence-feedback` with the served candidate: the prompt, the model and every parameter named on its command line in `apps/ai/Dockerfile`, the one place they are written. A change to them is a new served candidate and owes the run that cleared the bar (`verification.md`).
- The api proves itself with `AI_SERVICE_TOKEN`, compared in constant time; a missing or wrong bearer answers 401 before the body is read.
- `serve` states a cap in requests and tokens, reserves each request before it is sent and settles it with its usage, and refuses to start when the prompt with 200 one-byte characters and the output cap pass 1 500 tokens (ADR 062, section 5 and its amendment of 2026-12-05); a sentence's characters are its code points, as the api counts them. An instance forgets its count when it stops: the day's bound is the api's.
- One sentence is one request: none is retried and none is paced by waiting. Groq is waited on 10 seconds at most, under the api's 20.
- Every failure answers 503 with its member's name and is logged by that name alone, never the sentence.

## Failures

- A failure of a run is a value: a member of the sealed `RunFailure`, carried by `Outcome.Failure`, never a thrown exception, and no exception leaves a vendor's adapter. A feature's own failure joins through `RunFailure.FeatureFailure`, so `run` never names a feature's type.

## Vendors

- No vendor SDK and no hidden retry: one call to a model's port is one HTTP request. Retries belong to the run, where the plan counts them.
- Each model port names its `vendor`, and a plan whose model's limit row names another vendor stops with `RunFailure.VendorNotWired` (`RunPlan.admit`).

## The key

- `scripts/mygame-ai-run` reads each vendor's key from the keychain into its own environment and is the only way a run starts. `serve` reads `GROQ_API_KEY` from `mygame-ai`'s production environment alone, set by the owner; the image, the `Dockerfile` and every workflow name no model key.
- Each vendor's client is the one reader of that vendor's variable: `GroqChat` for Groq, which every Groq adapter shares, and `GeminiDraftModel` for Gemini. A run with no key for a vendor it calls stops and names the variable, never a value.
- A key is never in a file under the repository, a Gradle property, a Spring property, a command-line argument or a log. CI and the api hold no model key (`scripts/mygame-structure-check`).

## The cap

- Before the first call, the worst-case sum, each request once and once more for each retry, is checked against the cap, the cap against the model's day and the largest request against its minute. The sum and the cap are printed.
- Each request is reserved before it is sent and settled with its usage.
- The minute window slides: no 60 seconds hold more than the model's limits.
