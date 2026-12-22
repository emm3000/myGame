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
| sonnet:low | 130 | 111 | 4 | 5 | 10 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 163 | 124 | 17 | 18 | 4 |
| opus:high | 998 | 680 | 122 | 132 | 63 |
| fable:high | 101 | 71 | 3 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #3009 | opus:high | MERGE |  | 1 | +2545/-2 |
| #3010 | opus:medium | MERGE |  | 1 | +418/-0 |
| #3012 | opus:medium | MERGE |  | 1 | +115/-51 |
| #3011 | opus:medium | MERGE |  | 1 | +211/-32 |
| #3015 | opus:medium | FIX FIRST | checklist | 2 | +548/-19 |
| #3014 | opus:medium | FIX FIRST | checklist | 2 | +332/-0 |
| #3016 | opus:medium | MERGE |  | 1 | +73/-34 |
| #3017 | opus:medium | MERGE |  | 1 | +410/-27 |
| #3018 | opus:medium | MERGE |  | 1 | +789/-0 |
| #3020 | opus:medium | MERGE |  | 1 | +523/-8 |
| #3021 | opus:medium | MERGE |  | 1 | +362/-0 |
| #3022 | opus:medium | MERGE |  | 1 | +789/-84 |
| #3019 | opus:medium | MERGE |  | 1 | +264/-6 |
| #3027 | opus:medium | MERGE |  | 1 | +3/-0 |
| #3024 | opus:medium | MERGE |  | 1 | +113/-25 |
| #3023 | opus:medium | FIX FIRST | checklist | 2 | +443/-32 |
| #3026 | opus:medium | FIX FIRST | checklist | 2 | +524/-0 |
| #3028 | opus:medium | FIX FIRST | checklist | 2 | +488/-0 |
| #3030 | opus:medium | MERGE |  | 1 | +1316/-4 |
| #3031 | opus:medium | MERGE |  | 1 | +98/-108 |
