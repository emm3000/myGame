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
| sonnet:low | 138 | 117 | 5 | 5 | 11 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 341 | 250 | 41 | 46 | 4 |
| opus:high | 1002 | 681 | 123 | 134 | 63 |
| fable:high | 101 | 71 | 3 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #3365 | sonnet:low | MERGE |  | 1 | +7/-7 |
| #3366 | opus:medium | MERGE |  | 1 | +32/-23 |
| #3373 | opus:high | FIX FIRST | judgment | 2 | +361/-2 |
| #3374 | opus:medium | MERGE |  | 1 | +48/-28 |
| #3375 | opus:high | FIX FIRST | judgment | 2 | +246/-7 |
| #3379 | opus:medium | MERGE |  | 1 | +640/-9 |
| #3380 | opus:medium | MERGE |  | 1 | +219/-58 |
| #3384 | opus:medium | MERGE |  | 1 | +155/-10 |
| #3386 | opus:medium | MERGE |  | 1 | +193/-1 |
| #3387 | opus:medium | MERGE |  | 1 | +24/-3 |
| #3388 | opus:medium | MERGE |  | 1 | +192/-31 |
| #3392 | opus:medium | MERGE |  | 1 | +13/-12 |
| #3393 | opus:medium | MERGE |  | 1 | +311/-41 |
| #3394 | opus:medium | MERGE |  | 1 | +44/-36 |
| #3395 | opus:medium | MERGE |  | 1 | +31/-22 |
| #3398 | opus:medium | MERGE |  | 1 | +70/-9 |
| #3403 | opus:medium | MERGE |  | 1 | +197/-12 |
| #3404 | opus:medium | MERGE |  | 1 | +222/-119 |
| #3405 | opus:medium | MERGE |  | 1 | +281/-59 |
| #3406 | sonnet:low | MERGE |  | 1 | +47/-29 |
