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
| sonnet:low | 129 | 110 | 4 | 5 | 10 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 143 | 105 | 17 | 17 | 4 |
| opus:high | 996 | 678 | 122 | 132 | 63 |
| fable:high | 101 | 71 | 3 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2961 | opus:medium | MERGE |  | 1 | +638/-1 |
| #2962 | opus:medium | MERGE |  | 1 | +273/-0 |
| #2965 | opus:medium | MERGE |  | 1 | +117/-2 |
| #2967 | opus:medium | MERGE |  | 1 | +265/-1 |
| #2966 | opus:medium | MERGE |  | 1 | +347/-2 |
| #2963 | opus:medium | MERGE |  | 1 | +16638/-270 |
| #2970 | opus:medium | MERGE |  | 1 | +245/-7 |
| #2968 | opus:medium | MERGE |  | 1 | +272/-47 |
| #2969 | opus:medium | MERGE |  | 1 | +361/-4 |
| #2971 | opus:medium | MERGE |  | 1 | +503/-3 |
| #2972 | opus:medium | MERGE |  | 1 | +442/-7 |
| #2974 | opus:medium | MERGE |  | 1 | +632/-4 |
| #2976 | opus:medium | MERGE |  | 1 | +206/-8 |
| #2975 | opus:medium | MERGE |  | 1 | +314/-24 |
| #2977 | opus:medium | MERGE |  | 1 | +480/-22 |
| #2978 | opus:medium | MERGE |  | 1 | +797/-79 |
| #2979 | opus:medium | MERGE |  | 1 | +450/-40 |
| #2981 | opus:medium | MERGE |  | 1 | +150/-35 |
| #2982 | opus:medium | FIX FIRST | judgment | 2 | +1787/-21 |
| #2983 | opus:medium | MERGE |  | 1 | +185/-37 |
