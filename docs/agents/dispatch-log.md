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
| opus:medium | 125 | 92 | 14 | 16 | 3 |
| opus:high | 994 | 677 | 122 | 131 | 63 |
| fable:high | 101 | 71 | 3 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2912 | opus:medium | MERGE |  | 1 | +384/-22 |
| #2913 | opus:medium | MERGE |  | 1 | +325/-67 |
| #2916 | opus:medium | MERGE |  | 1 | +467/-17 |
| #2918 | opus:medium | MERGE |  | 1 | +240/-21 |
| #2919 | opus:medium | MERGE |  | 1 | +882/-8 |
| #2922 | opus:medium | MERGE |  | 1 | +37/-5 |
| #2921 | opus:medium | FIX FIRST | spec | 2 | +750/-5 |
| #2920 | opus:medium | FIX FIRST | judgment | 2 | +854/-15 |
| #2923 | opus:medium | MERGE |  | 1 | +584/-79 |
| #2924 | opus:medium | FIX FIRST | checklist | 2 | +1233/-11 |
| #2926 | opus:medium | MERGE |  | 1 | +1481/-187 |
| #2928 | opus:medium | FIX FIRST | checklist | 2 | +281/-15 |
| #2929 | opus:high | FIX FIRST | judgment | 2 | +364/-12 |
| #2930 | opus:medium | MERGE |  | 1 | +429/-120 |
| #2931 | opus:medium | MERGE |  | 1 | +269/-211 |
| #2934 | opus:high | MERGE |  | 1 | +133/-158 |
| #2933 | opus:medium | MERGE |  | 1 | +611/-14 |
| #2935 | opus:medium | MERGE |  | 1 | +1001/-11 |
| #2938 | opus:medium | FIX FIRST | checklist | 2 | +518/-9 |
| #2940 | opus:medium | MERGE |  | 1 | +102/-78 |
