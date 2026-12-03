# Dispatch log

The outcome of every merged PR, by the model that ran it. The model table lives only in `.claude/skills/wave/SKILL.md` and is tuned from this log; the loop it serves is `docs/agents/multi-session.md`. `scripts/mygame-merge` writes every row, so nobody types one.

Recent keeps the last 20 PRs, oldest first. When a new row makes it 21, the script adds the oldest row to its model's Summary counts and deletes it.

- **Model:effort** is what ran, which may differ from the table.
- **First review** is `MERGE` or `FIX FIRST`; **Cause**, on FIX FIRST, is `checklist` (a recurring reviewer checklist item, the model was fine), `judgment` (a wrong decision the model made) or `spec` (the issue was wrong or thin).
- **Rounds** counts the reviews until MERGE.
- **Lines +/-** is the PR's additions and deletions as GitHub counts them.

## Summary

Totals of the rows folded out of Recent. Until #1207 they were also split by the five rows of the old table; that split lives in git history.

| Model:effort | PRs | MERGE | FIX FIRST checklist | FIX FIRST judgment | FIX FIRST spec |
|---|---|---|---|---|---|
| sonnet:low | 99 | 85 | 3 | 3 | 8 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 793 | 552 | 95 | 94 | 51 |
| fable:high | 86 | 64 | 2 | 14 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2333 | opus:high | MERGE |  | 1 | +177/-37 |
| #2334 | fable:high | FIX FIRST | judgment | 2 | +647/-1 |
| #2340 | opus:high | FIX FIRST | spec | 2 | +112/-40 |
| #2342 | opus:high | FIX FIRST | checklist | 2 | +389/-441 |
| #2341 | opus:high | MERGE |  | 2 | +53/-30 |
| #2343 | opus:high | MERGE |  | 2 | +396/-2 |
| #2344 | sonnet:low | FIX FIRST | spec | 2 | +18/-12 |
| #2345 | sonnet:low | MERGE |  | 2 | +1/-0 |
| #2349 | opus:high | FIX FIRST | judgment | 2 | +148/-1 |
| #2350 | opus:high | FIX FIRST | spec | 2 | +252/-0 |
| #2351 | opus:high | FIX FIRST | checklist | 3 | +915/-5 |
| #2363 | opus:high | FIX FIRST | checklist | 2 | +317/-53 |
| #2364 | opus:high | FIX FIRST | checklist | 2 | +205/-38 |
| #2365 | opus:high | FIX FIRST | checklist | 2 | +362/-0 |
| #2366 | opus:high | FIX FIRST | spec | 2 | +683/-11 |
| #2367 | opus:high | FIX FIRST | judgment | 2 | +412/-38 |
| #2369 | opus:high | FIX FIRST | spec | 2 | +490/-0 |
| #2370 | opus:high | FIX FIRST | checklist | 2 | +842/-9 |
| #2371 | opus:high | MERGE |  | 1 | +80/-89 |
| #2373 | opus:high | FIX FIRST | checklist | 2 | +900/-24 |
