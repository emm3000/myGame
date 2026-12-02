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
| sonnet:low | 97 | 84 | 3 | 3 | 7 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 782 | 545 | 95 | 90 | 51 |
| fable:high | 85 | 64 | 2 | 13 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2304 | opus:high | MERGE |  | 1 | +24/-33 |
| #2305 | fable:high | FIX FIRST | judgment | 3 | +586/-0 |
| #2316 | opus:high | MERGE |  | 1 | +2/-2 |
| #2317 | opus:high | MERGE |  | 1 | +714/-1 |
| #2318 | opus:high | FIX FIRST | judgment | 2 | +95/-0 |
| #2322 | opus:high | MERGE |  | 1 | +67/-1 |
| #2323 | opus:high | MERGE |  | 1 | +266/-0 |
| #2324 | opus:high | MERGE |  | 1 | +302/-0 |
| #2326 | sonnet:low | FIX FIRST | spec | 2 | +73/-1 |
| #2328 | sonnet:low | MERGE |  | 1 | +21/-3 |
| #2325 | opus:high | FIX FIRST | judgment | 2 | +47/-9 |
| #2329 | opus:high | FIX FIRST | judgment | 2 | +241/-3 |
| #2330 | opus:high | MERGE |  | 1 | +40/-4 |
| #2331 | opus:high | FIX FIRST | judgment | 2 | +51/-43 |
| #2333 | opus:high | MERGE |  | 1 | +177/-37 |
| #2334 | fable:high | FIX FIRST | judgment | 2 | +647/-1 |
| #2340 | opus:high | FIX FIRST | spec | 2 | +112/-40 |
| #2342 | opus:high | FIX FIRST | checklist | 2 | +389/-441 |
| #2341 | opus:high | MERGE |  | 2 | +53/-30 |
| #2343 | opus:high | MERGE |  | 2 | +396/-2 |
