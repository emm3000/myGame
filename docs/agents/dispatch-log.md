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
| sonnet:low | 113 | 98 | 3 | 3 | 9 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 868 | 593 | 107 | 109 | 58 |
| fable:high | 91 | 66 | 2 | 17 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2537 | opus:high | FIX FIRST | judgment | 2 | +448/-90 |
| #2538 | opus:high | FIX FIRST | judgment | 2 | +1613/-475 |
| #2539 | opus:high | MERGE |  | 1 | +151/-34 |
| #2540 | opus:high | MERGE |  | 1 | +662/-77 |
| #2543 | opus:high | MERGE |  | 1 | +328/-18 |
| #2545 | opus:high | MERGE |  | 1 | +161/-13 |
| #2546 | opus:high | MERGE |  | 1 | +167/-15 |
| #2547 | opus:high | MERGE |  | 1 | +215/-134 |
| #2557 | opus:high | MERGE |  | 1 | +12/-33 |
| #2559 | opus:high | MERGE |  | 1 | +38/-1 |
| #2558 | opus:high | FIX FIRST | judgment | 2 | +349/-29 |
| #2561 | opus:high | MERGE |  | 1 | +319/-20 |
| #2560 | opus:high | MERGE |  | 1 | +207/-17 |
| #2562 | opus:high | FIX FIRST | checklist | 2 | +255/-18 |
| #2563 | opus:high | FIX FIRST | checklist | 2 | +192/-97 |
| #2564 | opus:high | MERGE |  | 1 | +843/-105 |
| #2429 | opus:high | MERGE |  | 2 | +1347/-36 |
| #2567 | sonnet:low | MERGE |  | 1 | +83/-0 |
| #2568 | opus:high | MERGE |  | 1 | +21/-2 |
| #2569 | opus:high | FIX FIRST | spec | 3 | +1385/-15 |
