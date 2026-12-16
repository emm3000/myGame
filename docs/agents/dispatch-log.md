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
| sonnet:low | 122 | 106 | 3 | 3 | 10 |
| sonnet:medium | 7 | 5 | 0 | 2 | 0 |
| sonnet:high | 3 | 0 | 0 | 2 | 1 |
| opus:medium | 108 | 80 | 11 | 14 | 3 |
| opus:high | 928 | 638 | 112 | 117 | 60 |
| fable:high | 98 | 70 | 2 | 20 | 6 |

## Recent

| PR | Model:effort | First review | Cause | Rounds | Lines +/- |
|---|---|---|---|---|---|
| #2702 | opus:high | MERGE |  | 1 | +21/-18 |
| #2701 | opus:high | MERGE |  | 1 | +35/-80 |
| #2703 | opus:high | MERGE |  | 1 | +28/-65 |
| #2704 | opus:high | FIX FIRST | judgment | 2 | +158/-34 |
| #2705 | opus:high | MERGE |  | 1 | +2952/-4 |
| #2706 | opus:high | FIX FIRST | judgment | 2 | +807/-88 |
| #2709 | opus:high | MERGE |  | 2 | +3678/-380 |
| #2710 | opus:high | MERGE |  | 1 | +483/-17 |
| #2711 | sonnet:low | FIX FIRST | judgment | 2 | +29/-27 |
| #2718 | opus:high | MERGE |  | 2 | +297/-93 |
| #2721 | opus:high | MERGE |  | 1 | +95/-42 |
| #2723 | sonnet:low | FIX FIRST | judgment | 3 | +12/-5 |
| #2732 | opus:high | MERGE |  | 1 | +266/-25 |
| #2734 | opus:high | MERGE |  | 1 | +583/-14 |
| #2735 | opus:high | MERGE |  | 1 | +156/-53 |
| #2737 | opus:high | MERGE |  | 1 | +490/-33 |
| #2738 | opus:high | MERGE |  | 1 | +67/-13 |
| #2739 | opus:high | MERGE |  | 2 | +9/-5 |
| #2740 | opus:high | MERGE |  | 1 | +410/-31 |
| #2744 | opus:high | FIX FIRST | judgment | 2 | +559/-6 |
