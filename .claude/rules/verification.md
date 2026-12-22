---
paths:
  - "**"
---
# Verification

Pick the evidence from the whole work unit: staged, unstaged and new files, or the commit range under review. Every changed area owes its row, on top of `pnpm gate`, which binds every push except of a change whose every path is one `.github/scripts/code-changed.sh` prints `false` for.

| Changed area | Required evidence |
|---|---|
| `packages/domain` | `pnpm --filter @mygame/domain test`; the leak check in `architecture.md` is empty |
| `packages/contracts` | `pnpm --filter @mygame/contracts test`; `pnpm -r typecheck`, since the api and the web consume it |
| `apps/api` routes and adapters | `pnpm --filter @mygame/api test` with `DATABASE_URL` on the session's own Postgres container; a route whose schema changed also owes the Android row, because the generated client changes |
| `apps/api/src/*/infrastructure/persistence/*Tables.ts`, `apps/api/migrations/` | `pnpm --filter @mygame/api db:generate` writes no new file; `pnpm --filter @mygame/api test`, whose migration test applies every migration on an empty database. Never against Neon |
| `apps/web` screens | `pnpm --filter @mygame/web test`; a screenshot of each changed screen in the PR, seeded after the gate (`apps/web/CLAUDE.md`) |
| `apps/web-next` | `pnpm --filter @mygame/web-next test`; `API_URL=http://127.0.0.1:1 pnpm --filter @mygame/web-next build`, which the gate does not run; for a screen, a screenshot in the PR from `next build` and `next start` over a local api |
| `apps/android` | In `apps/android`: `taskpolicy -c utility ./gradlew detekt checkModuleBoundaries checkComposeFreeViewModels checkStructure lintDebug testDebugUnitTest assembleDebug`; for a screen, the flow exercised on an emulator with a screenshot in the PR; a Robolectric capture only for a state the emulator cannot reach against the real api, the PR body naming that state and why it cannot be reached (`docs/agents/peer.md`, Screenshots) |
| `apps/ai` | In `apps/ai`: `taskpolicy -c utility ./gradlew detekt checkStructure test bootJar`; a run that calls a model is never part of this leg, and its report states its cap in requests and tokens for each model, its `/usr/bin/timeout -k 1 <seconds>` line and the `ps` that shows its JVM gone. A change to `apps/ai/Dockerfile`: the image built under `/usr/bin/timeout -k 1 <seconds>` and its container answering `POST /sentence-feedback` on `PORT` with no model key. A change to the served candidate, the prompt, model or a parameter on `serve`'s line in `apps/ai/Dockerfile`: the run that cleared the bar with it (ADR 062, section 4), before it answers a player |
| `apps/backend` | In `apps/backend`: `taskpolicy -c utility ./gradlew check bootJar`, which runs Spotless with google-java-format, Checkstyle, `checkFilesPerPackage`, the tests and the jar; the `ps` that shows its Gradle daemon and test JVMs gone, each killed by PID, never `./gradlew --stop`. CI's `backend-native` job green on the pull request, and a `probe` line in it for each route the change adds, since the tests never run the native executable. A change to `apps/backend/Dockerfile`: the image built under `/usr/bin/timeout -k 1 <seconds>` and its container answering `GET /health` on `PORT`, against a local Postgres container |
| `scripts/**` | `bash -n` or `zsh -n` and `shellcheck` on each changed bash script; its `scripts/test-mygame-*` exits 0 under `/usr/bin/timeout -k 1 <seconds>` |
| `.github/**` | `actionlint` on the changed workflow; a job that runs on `pull_request`: its run on the PR, linked; a `workflow_run` or `schedule` workflow cannot run from its PR, so say so |
| `.claude/**`, `CLAUDE.md` | Frontmatter parses; every path, command and rule a file names exists |
| Docs alone, every path one `code-changed.sh` prints `false` for | Every fact checked against the code it describes; no local `pnpm gate`, no runtime check solely for prose |

## Reporting

- Run the checks after the last edit. A result counts only while its inputs are unchanged.
- Report each command, its exit status and the decisive line. A command that did not start, a missing tool or an unavailable device is **not run**, never passed.
- A failure outside the change is reported as found, never silently fixed or used to shrink the scope.
- The change working, its evidence, the review and the permission to commit are separate facts; report each one.
