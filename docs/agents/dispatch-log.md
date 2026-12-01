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
| sonnet:low | 91 | 78 | 3 | 3 | 7 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 765 | 531 | 94 | 88 | 51 |
| fable:high | 85 | 64 | 2 | 13 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2267 | sonnet:low | MERGE |  | 1 | +14/-33 |
| #2265 | opus:high | MERGE |  | 1 | +3/-2 |
| #2268 | opus:high | MERGE |  | 1 | +40/-6 |
| #2266 | opus:high | FIX FIRST | judgment | 2 | +398/-35 |
| #2269 | opus:high | MERGE |  | 1 | +113/-8 |
| #2270 | opus:high | MERGE |  | 1 | +53/-2 |
| #2271 | opus:high | MERGE |  | 1 | +27/-1 |
| #2272 | opus:high | MERGE |  | 1 | +25/-20 |
| #2273 | sonnet:low | MERGE |  | 1 | +105/-98 |
| #2274 | opus:high | MERGE |  | 1 | +1/-1 |
| #2282 | sonnet:low | MERGE |  | 2 | +14/-11 |
| #2284 | opus:high | MERGE |  | 1 | +30/-24 |
| #2283 | opus:high | FIX FIRST | judgment | 2 | +120/-24 |
| #2286 | opus:high | MERGE |  | 1 | +36/-8 |
| #2289 | sonnet:low | MERGE |  | 2 | +7/-5 |
| #2290 | opus:high | MERGE |  | 1 | +63/-14 |
| #2291 | opus:high | MERGE |  | 1 | +43/-10 |
| #2292 | opus:high | FIX FIRST | checklist | 3 | +123/-62 |
| #2294 | opus:high | MERGE |  | 1 | +114/-31 |
| #2296 | opus:high | MERGE |  | 1 | +16/-34 |
