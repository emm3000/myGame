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
| sonnet:low | 126 | 108 | 3 | 5 | 10 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 950 | 656 | 113 | 120 | 60 |
| fable:high | 98 | 70 | 2 | 20 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2753 | opus:high | FIX FIRST | judgment | 2 | +397/-1 |
| #2769 | opus:high | FIX FIRST | checklist | 2 | +3215/-19281 |
| #2767 | fable:high | FIX FIRST | spec | 2 | +760/-11 |
| #2786 | opus:high | MERGE |  | 1 | +32/-32 |
| #2787 | opus:high | MERGE |  | 1 | +868/-391 |
| #2720 | fable:high | MERGE |  | 1 | +377/-2 |
| #2789 | opus:high | MERGE |  | 1 | +419/-9714 |
| #2791 | opus:high | FIX FIRST | judgment | 2 | +542/-65 |
| #2790 | opus:high | FIX FIRST | checklist | 2 | +503/-7965 |
| #2794 | opus:high | MERGE |  | 1 | +3/-3 |
| #2792 | opus:high | FIX FIRST | checklist | 2 | +630/-4556 |
| #2793 | opus:high | MERGE |  | 1 | +2459/-274 |
| #2795 | opus:medium | FIX FIRST | judgment | 2 | +10/-0 |
| #2796 | opus:high | FIX FIRST | checklist | 2 | +1042/-12595 |
| #2797 | sonnet:low | MERGE |  | 1 | +98/-99 |
| #2798 | opus:high | MERGE |  | 1 | +1999/-2005 |
| #2799 | opus:high | MERGE |  | 1 | +3058/-16313 |
| #2801 | opus:high | MERGE |  | 1 | +209/-4261 |
| #2802 | opus:high | MERGE |  | 1 | +0/-2 |
| #2800 | opus:high | FIX FIRST | spec | 2 | +2015/-939 |
