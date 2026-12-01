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
| sonnet:low | 87 | 74 | 3 | 3 | 7 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 745 | 512 | 94 | 88 | 50 |
| fable:high | 85 | 64 | 2 | 13 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2219 | opus:high | MERGE |  | 1 | +215/-101 |
| #2222 | sonnet:low | MERGE |  | 1 | +24/-10 |
| #2223 | opus:high | MERGE |  | 1 | +671/-192 |
| #2224 | opus:high | MERGE |  | 1 | +18/-12 |
| #2225 | opus:high | MERGE |  | 1 | +15/-9 |
| #2226 | opus:high | MERGE |  | 1 | +46/-26 |
| #2227 | opus:high | MERGE |  | 1 | +15/-15 |
| #2228 | opus:high | MERGE |  | 1 | +43/-21 |
| #2229 | opus:high | MERGE |  | 1 | +106/-36 |
| #2230 | opus:high | MERGE |  | 1 | +64/-29 |
| #2231 | opus:high | MERGE |  | 1 | +100/-10 |
| #2235 | opus:high | MERGE |  | 1 | +230/-121 |
| #2236 | opus:high | MERGE |  | 2 | +137/-21 |
| #2238 | opus:high | MERGE |  | 1 | +41/-18 |
| #2239 | opus:high | MERGE |  | 1 | +31/-17 |
| #2240 | opus:high | MERGE |  | 1 | +121/-113 |
| #2241 | opus:high | MERGE |  | 2 | +34/-245 |
| #2242 | opus:high | FIX FIRST | spec | 2 | +62/-30 |
| #2244 | opus:high | MERGE |  | 1 | +19/-8 |
| #2246 | sonnet:low | MERGE |  | 1 | +1/-1 |
