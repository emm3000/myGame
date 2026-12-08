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
| sonnet:low | 105 | 90 | 3 | 3 | 9 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 834 | 568 | 105 | 105 | 55 |
| fable:high | 91 | 66 | 2 | 17 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2455 | opus:high | FIX FIRST | judgment | 2 | +1169/-1463 |
| #2458 | opus:high | MERGE |  | 1 | +25/-6 |
| #2460 | opus:high | MERGE |  | 1 | +154/-23 |
| #2461 | opus:high | MERGE |  | 1 | +114/-100 |
| #2462 | opus:high | FIX FIRST | spec | 2 | +656/-190 |
| #2471 | opus:high | MERGE |  | 1 | +25/-14 |
| #2472 | opus:high | MERGE |  | 1 | +144/-302 |
| #2474 | sonnet:low | MERGE |  | 1 | +12/-22 |
| #2473 | sonnet:low | MERGE |  | 1 | +15/-10 |
| #2475 | sonnet:low | MERGE |  | 1 | +11/-7 |
| #2476 | opus:high | MERGE |  | 1 | +358/-111 |
| #2477 | opus:high | MERGE |  | 1 | +124/-75 |
| #2488 | opus:high | MERGE |  | 1 | +46/-37 |
| #2489 | opus:high | MERGE |  | 1 | +50/-46 |
| #2491 | sonnet:low | MERGE |  | 1 | +3/-3 |
| #2490 | opus:high | MERGE |  | 1 | +181/-23 |
| #2492 | sonnet:low | MERGE |  | 1 | +11/-11 |
| #2459 | opus:high | MERGE |  | 1 | +254/-12 |
| #2494 | opus:high | MERGE |  | 1 | +127/-30 |
| #2447 | opus:high | FIX FIRST | checklist | 3 | +444/-6 |
