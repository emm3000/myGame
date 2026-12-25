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
| sonnet:low | 134 | 113 | 5 | 5 | 11 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 324 | 239 | 39 | 42 | 4 |
| opus:high | 1002 | 681 | 123 | 134 | 63 |
| fable:high | 101 | 71 | 3 | 20 | 7 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #3208 | opus:medium | MERGE |  | 2 | +24/-32 |
| #3330 | opus:medium | FIX FIRST | judgment | 2 | +412/-10 |
| #3332 | opus:medium | FIX FIRST | checklist | 2 | +443/-7 |
| #3335 | sonnet:low | MERGE |  | 1 | +9/-9 |
| #3333 | opus:medium | FIX FIRST | checklist | 2 | +3004/-204 |
| #3337 | opus:medium | FIX FIRST | judgment | 2 | +413/-10 |
| #3338 | opus:medium | MERGE |  | 1 | +684/-53 |
| #3339 | opus:medium | MERGE |  | 1 | +535/-7 |
| #3340 | opus:medium | MERGE |  | 1 | +439/-18 |
| #3341 | opus:medium | MERGE |  | 1 | +620/-84 |
| #3342 | opus:medium | MERGE |  | 1 | +224/-9 |
| #3343 | opus:medium | FIX FIRST | judgment | 2 | +2048/-478 |
| #3347 | sonnet:low | MERGE |  | 1 | +4/-4 |
| #3348 | opus:medium | MERGE |  | 1 | +104/-4 |
| #3350 | sonnet:low | MERGE |  | 1 | +12/-0 |
| #3352 | sonnet:low | MERGE |  | 1 | +3/-3 |
| #3349 | opus:medium | FIX FIRST | judgment | 2 | +427/-29 |
| #3353 | opus:medium | MERGE |  | 1 | +275/-138 |
| #3355 | opus:medium | MERGE |  | 1 | +1/-1 |
| #3359 | opus:medium | MERGE |  | 1 | +150/-10 |
