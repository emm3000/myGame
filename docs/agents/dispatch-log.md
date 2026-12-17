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
| sonnet:low | 127 | 109 | 3 | 5 | 10 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 109 | 80 | 11 | 15 | 3 |
| opus:high | 962 | 662 | 117 | 122 | 60 |
| fable:high | 100 | 71 | 2 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2799 | opus:high | MERGE |  | 1 | +3058/-16313 |
| #2801 | opus:high | MERGE |  | 1 | +209/-4261 |
| #2802 | opus:high | MERGE |  | 1 | +0/-2 |
| #2800 | opus:high | FIX FIRST | spec | 2 | +2015/-939 |
| #2804 | fable:high | FIX FIRST | checklist | 2 | +277/-13 |
| #2805 | sonnet:low | MERGE |  | 1 | +268/-450 |
| #2806 | opus:high | FIX FIRST | judgment | 2 | +275/-129 |
| #2808 | opus:high | FIX FIRST | checklist | 2 | +2133/-1028 |
| #2809 | opus:high | MERGE |  | 1 | +596/-66 |
| #2810 | opus:high | FIX FIRST | judgment | 2 | +2730/-2684 |
| #2811 | opus:high | MERGE |  | 1 | +196/-15 |
| #2812 | opus:high | MERGE |  | 1 | +1955/-4589 |
| #2813 | opus:high | MERGE |  | 1 | +667/-24 |
| #2814 | opus:high | MERGE |  | 1 | +1569/-7 |
| #2815 | opus:high | FIX FIRST | spec | 2 | +1135/-120 |
| #2816 | opus:high | MERGE |  | 1 | +1594/-99 |
| #2817 | opus:high | FIX FIRST | judgment | 2 | +2569/-258 |
| #2818 | opus:high | MERGE |  | 1 | +1375/-183 |
| #2819 | opus:high | FIX FIRST | checklist | 2 | +663/-1072 |
| #2830 | opus:high | MERGE |  | 1 | +1206/-96 |
