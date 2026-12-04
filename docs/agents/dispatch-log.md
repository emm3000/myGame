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
| sonnet:low | 101 | 86 | 3 | 3 | 9 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 810 | 556 | 102 | 96 | 55 |
| fable:high | 87 | 64 | 2 | 15 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2374 | opus:high | MERGE |  | 1 | +47/-12 |
| #2376 | fable:high | MERGE |  | 1 | +547/-4 |
| #2378 | sonnet:low | MERGE |  | 1 | +19/-11 |
| #2388 | opus:high | MERGE |  | 1 | +66/-0 |
| #2392 | sonnet:low | MERGE |  | 1 | +2/-2 |
| #2391 | opus:high | MERGE |  | 2 | +418/-6 |
| #2393 | opus:high | MERGE |  | 2 | +527/-14 |
| #2394 | opus:high | MERGE |  | 1 | +484/-43 |
| #2396 | opus:high | FIX FIRST | judgment | 2 | +2728/-115 |
| #2400 | sonnet:low | MERGE |  | 1 | +15/-53 |
| #2401 | opus:high | MERGE |  | 1 | +84/-24 |
| #2402 | opus:high | FIX FIRST | judgment | 2 | +418/-0 |
| #2403 | opus:high | FIX FIRST | judgment | 2 | +342/-1186 |
| #2407 | fable:high | MERGE |  | 1 | +151/-1 |
| #2408 | opus:high | FIX FIRST | judgment | 2 | +535/-6 |
| #2409 | opus:high | FIX FIRST | judgment | 2 | +969/-15 |
| #2413 | sonnet:low | MERGE |  | 1 | +20/-9 |
| #2417 | fable:high | FIX FIRST | judgment | 3 | +653/-21 |
| #2416 | opus:high | FIX FIRST | checklist | 3 | +1720/-24 |
| #2418 | fable:high | FIX FIRST | judgment | 6 | +1034/-6 |
