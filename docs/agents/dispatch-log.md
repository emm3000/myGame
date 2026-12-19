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
| sonnet:low | 128 | 110 | 3 | 5 | 10 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 109 | 80 | 11 | 15 | 3 |
| opus:high | 972 | 668 | 118 | 124 | 61 |
| fable:high | 101 | 71 | 3 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2813 | opus:high | MERGE |  | 1 | +667/-24 |
| #2814 | opus:high | MERGE |  | 1 | +1569/-7 |
| #2815 | opus:high | FIX FIRST | spec | 2 | +1135/-120 |
| #2816 | opus:high | MERGE |  | 1 | +1594/-99 |
| #2817 | opus:high | FIX FIRST | judgment | 2 | +2569/-258 |
| #2818 | opus:high | MERGE |  | 1 | +1375/-183 |
| #2819 | opus:high | FIX FIRST | checklist | 2 | +663/-1072 |
| #2830 | opus:high | MERGE |  | 1 | +1206/-96 |
| #2832 | opus:high | FIX FIRST | checklist | 2 | +194/-12 |
| #2850 | opus:high | FIX FIRST | checklist | 2 | +546/-4 |
| #2851 | opus:high | MERGE |  | 1 | +67/-1 |
| #2852 | opus:high | FIX FIRST | judgment | 2 | +425/-0 |
| #2854 | opus:high | FIX FIRST | judgment | 2 | +249/-4 |
| #2856 | opus:high | FIX FIRST | judgment | 3 | +424/-2 |
| #2857 | opus:high | FIX FIRST | judgment | 2 | +176/-4 |
| #2858 | opus:high | FIX FIRST | spec | 2 | +173/-10 |
| #2859 | opus:high | MERGE |  | 1 | +145/-5 |
| #2860 | opus:high | MERGE |  | 1 | +229/-0 |
| #2862 | opus:high | FIX FIRST | judgment | 2 | +16/-3 |
| #2864 | opus:high | FIX FIRST | judgment | 2 | +28/-26 |
