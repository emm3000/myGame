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
| sonnet:low | 115 | 100 | 3 | 3 | 9 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 888 | 607 | 109 | 112 | 59 |
| fable:high | 91 | 66 | 2 | 17 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2576 | opus:high | MERGE |  | 1 | +7/-0 |
| #2579 | sonnet:low | MERGE |  | 1 | +17/-15 |
| #2580 | opus:high | MERGE |  | 1 | +9/-15 |
| #2582 | fable:high | MERGE |  | 1 | +330/-0 |
| #2587 | sonnet:low | MERGE |  | 1 | +13/-0 |
| #2588 | opus:high | MERGE |  | 1 | +743/-16 |
| #2600 | opus:high | MERGE |  | 1 | +520/-419 |
| #2602 | opus:high | MERGE |  | 1 | +583/-471 |
| #2603 | opus:high | MERGE |  | 1 | +210/-121 |
| #2604 | opus:high | MERGE |  | 1 | +389/-196 |
| #2605 | opus:high | MERGE |  | 1 | +397/-262 |
| #2606 | opus:high | MERGE |  | 1 | +807/-667 |
| #2607 | sonnet:low | MERGE |  | 1 | +321/-300 |
| #2609 | opus:high | FIX FIRST | spec | 2 | +608/-468 |
| #2610 | opus:high | MERGE |  | 1 | +218/-15 |
| #2611 | opus:high | FIX FIRST | judgment | 2 | +401/-211 |
| #2612 | fable:high | MERGE |  | 1 | +512/-0 |
| #2617 | sonnet:low | MERGE |  | 1 | +28/-0 |
| #2618 | opus:high | MERGE |  | 1 | +133/-27 |
| #2619 | sonnet:low | MERGE |  | 1 | +13/-0 |
