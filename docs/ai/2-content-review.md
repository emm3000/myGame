# Phase 2: the first content-review run

`content-review-2`, a prompt that carries ADR 037's five review causes, read the 20 examples of the dataset `first` v1 through `openai/gpt-oss-120b`, and 15 of 20 answers matched their labels. Every miss read a problem as `ok`. The run is the one ADR 059 section 7 asks for; the issue is #2361 and this write-up is #2566.

## What this measures

- **The candidate is not the reviewer.** Check 7's reviewer is a Claude Code session with tools and a repository to read. A run measures a prompt through the API, never that session's check, so no number below is read as the session's own (ADR 059, Consequences, *The candidate is not the reviewer*).
- **The shipped examples' labels are silver.** The owner cannot judge a frame's English, so an Opus session labelled `first-v1` (ADR 059, the Note of 2026-12-03). The seeded examples are labelled by construction; the shipped ones carry Opus's labels, so the number is agreement with Opus, not with a human. `first-v2` replaces them with a fluent human's labels when one is available.

## The run

| | |
|---|---|
| Model | `openai/gpt-oss-120b` |
| Prompt | `content-review-2` |
| Dataset | `first` v1, 20 examples |
| Day | 2026-12-09 |
| Parameters | `--max-completion-tokens 1024 --reasoning-effort low --seed 1 --temperature 1 --top-p 1 --retries 0` |
| Cap | 20 requests, 80 000 tokens |
| Most the run could spend | 20 requests, 54 618 tokens |
| Spent | 14 109 usage tokens |
| End | complete, no failure |
| Result | 15 of 20 matched |

The command, from the repo root on trunk at `49d08195c`. `run` records under `apps/ai/runs` by itself, so the command names no record file; the record is gitignored and is not part of this commit.

```
scripts/mygame-ai-run 1800 run --dataset apps/ai/datasets/content-review/first-v1.json --prompt content-review-2 --model openai/gpt-oss-120b --cap-requests 20 --cap-tokens 80000 --retries 0 --max-completion-tokens 1024 --reasoning-effort low --seed 1 --temperature 1 --top-p 1
```

The script execs `/usr/bin/timeout -k 1 1800 java -Xmx1g -jar apps/ai/app/build/libs/myGame-ai.jar run ...`, so the bound is the JVM's parent.

## The printed report

```
most for openai/gpt-oss-120b: 20 requests, 54618 tokens
cap for openai/gpt-oss-120b: 20 requests, 80000 tokens
dataset first v1
model openai/gpt-oss-120b
prompt content-review-2
day 2026-12-09
complete
verdict               labelled  answered  matched  unanswered
ok                           8        13        8           0
gap_fit                      3         3        3           0
card_sense                   3         2        2           0
unadmitted_structure         2         0        0           0
anchor_frame_copy            2         2        2           0
not_speech                   2         0        0           0
label\answer          ok  gap_fit  card_sense  unadmitted_structure  anchor_frame_copy  not_speech
ok                     8        0           0                     0                  0           0
gap_fit                0        3           0                     0                  0           0
card_sense             1        0           2                     0                  0           0
unadmitted_structure   2        0           0                     0                  0           0
anchor_frame_copy      0        0           0                     0                  2           0
not_speech             2        0           0                     0                  0           0
matched 15 of 20
```

## The miss pattern

Five examples missed, each a labelled problem the candidate answered `ok`:

| Example | Label | Frame |
|---|---|---|
| `shipped-06` | `card_sense` | *The cost will go down next year.* (word *down*) |
| `seeded-unadmitted_structure-1` | `unadmitted_structure` | *We used to stop work in the spring.* (word *stop*) |
| `seeded-unadmitted_structure-2` | `unadmitted_structure` | *Your friend is so good at this.* (word *friend*) |
| `seeded-not_speech-1` | `not_speech` | *The old man didn't know how the children got to the farm.* (word *how*) |
| `seeded-not_speech-2` | `not_speech` | *I am not sure at all about this.* (word *at all*) |

- Every miss read a problem as `ok`; no row in the matrix puts a problem verdict on a different problem verdict.
- No `ok` example was flagged: the `ok` row is 8 of 8, and the `ok` column holds 5 problem examples besides.
- `unadmitted_structure` and `not_speech` were never answered, 0 of 2 each, so two of the five causes drew no correct verdict from this prompt on this model.
- `shipped-06` carries a silver label. Its miss is a disagreement with Opus, not with a human.
- The dataset has 2 or 3 examples per problem verdict, so a rate per verdict is coarse: 0 of 2 is not a measured 0 %. The run is one seed at temperature 1; ADR 059, A2, says a write-up that leans on a small difference reports the spread of repeated runs, and none was run.

## The served-model check is partial

ADR 059, A2, makes a response that names another model than the request asked for a failure.

- 20 of 20 answers named `openai/gpt-oss-120b`, and no answer failed.
- The 20 answers carry 15 distinct `system_fingerprint`s. A fingerprint names the serving instance, not the model version, so it cannot say the model version stayed the same. The check is **partial**: it proves the model id, not the weights behind it (ADR 059, open question 6).
