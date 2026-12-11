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
| sonnet:low | 118 | 103 | 3 | 3 | 9 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 898 | 616 | 109 | 112 | 60 |
| fable:high | 92 | 67 | 2 | 17 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2610 | opus:high | MERGE |  | 1 | +218/-15 |
| #2611 | opus:high | FIX FIRST | judgment | 2 | +401/-211 |
| #2612 | fable:high | MERGE |  | 1 | +512/-0 |
| #2617 | sonnet:low | MERGE |  | 1 | +28/-0 |
| #2618 | opus:high | MERGE |  | 1 | +133/-27 |
| #2619 | sonnet:low | MERGE |  | 1 | +13/-0 |
| #2622 | fable:high | FIX FIRST | judgment | 2 | +734/-38 |
| #2649 | fable:high | MERGE |  | 1 | +331/-115 |
| #2648 | fable:high | FIX FIRST | judgment | 2 | +565/-0 |
| #2647 | fable:high | FIX FIRST | judgment | 3 | +505/-3 |
| #2652 | fable:high | MERGE |  | 1 | +484/-5 |
| #2651 | opus:high | FIX FIRST | judgment | 2 | +3576/-980 |
| #2653 | opus:high | MERGE |  | 1 | +637/-109 |
| #2654 | opus:high | FIX FIRST | checklist | 2 | +4199/-17 |
| #2656 | opus:high | MERGE |  | 1 | +881/-26 |
| #2657 | opus:high | FIX FIRST | checklist | 2 | +1055/-1164 |
| #2655 | opus:high | FIX FIRST | judgment | 2 | +479/-330 |
| #2658 | opus:high | MERGE |  | 1 | +452/-27 |
| #2659 | opus:high | MERGE |  | 1 | +575/-42 |
| #2660 | opus:high | FIX FIRST | checklist | 2 | +528/-3042 |
| #2661 | opus:high | MERGE |  | 1 | +1173/-6597 |
