# Peer

The one playbook a dispatched peer session reads, beside its issue and the docs its dispatch names. The orchestrator's side is `docs/agents/multi-session.md`; a peer skips it.

## The ticket

- The issue's `Done when` list is the contract and wins over any file list in the dispatch. Read it with `gh issue view <n> --json title,body,comments`: corrections to a stale body live in the comments. Run every criterion before opening the PR.
- One ticket, one small PR. When the work outgrows the ticket, stop and report.
- Past about 60% context without a PR: commit, open a partial PR, report.

## Isolation

- Work only in your worktree, `../mygame-<name>`, on a branch made there with `git fetch` and `git switch -c <branch> origin/trunk`. The main checkout is the owner's: no git command runs in it or with `-C` against it.
- The api, the web, Postgres and mail run only on the ports and container names your dispatch gives (`apps/api/CLAUDE.md`, Local database and Local mail). Before `docker run`, `lsof -nP -iTCP:<port> -sTCP:LISTEN` prints nothing.
- Never Neon: every database command runs against your own container.
- Never symlink another worktree's `node_modules` into yours: its workspace links resolve to that peer's sources, and an install there rewrites yours. Your worktree runs its own `pnpm install --frozen-lockfile`.
- Android: your own AVD `mygame-<name>`, created and started as `apps/android/CLAUDE.md` (Commands) says, or the kept one your dispatch names. Every other AVD belongs to another peer or repo.
- Stop only what you started, by PID or `adb -s emulator-<port> emu kill`. `pkill` and `killall` are denied: they match by name, and on 2026-12-24 one closed the owner's own programs. The children of a process you started: `kill $(pgrep -P <pid>)`. `netsimd` serves every emulator on the machine, so it is never yours to stop.
- Never run `./gradlew --stop`: a Gradle daemon serves every checkout on the machine, so `--stop` reaches other peers' builds. Your daemon idles out on its own.
- Outside your worktree and your containers the machine stays as it was: no `brew services`, no LaunchAgent, no global install.
- A command never waits on stdin: a script goes in a scratchpad file and runs as `python3 <file>`, never as `python3 - <<'EOF'` inside a pipeline. When a command has printed nothing for two minutes, `pgrep` shows what it runs: a Gradle or test run goes on, a process waiting on stdin is killed.

## Refused commands

`permissions.deny` in `.claude/settings.json` binds every session, in bypass mode too. One match refuses the whole Bash call, and the message names no rule. Read the list before your first command.

- The list denies actions, not spellings. Another form with the same effect is the denied action too: `rm -r -f` or `find -delete` for `rm -rf`, `git restore <file>` for `git checkout -- <file>`. Never write one, and never hide one inside a script or another shell. `rm -rf`, `eval` and a path to an `.env` file cause most refusals. Use a new `mktemp -d` folder in place of emptying an old one, `git rm` for a tracked file, plain `rm` for a file you made, and each command written out in place of `eval`.
- Keep a push, a `gh pr create` and a deletion each in its own call, so a refusal costs one step.
- After a refusal, read the list. When the step reaches its goal without the denied action, such as `adb` commands written out in place of `eval`, do it that way and go on. When the step needs the denied action, skip it, go on with the rest of the ticket, and name it in the PR body and the reply as not run.
- When the call matches nothing on the list, the refusal came from somewhere else: do not retry the step in another form. Go on with the rest and report it to the orchestrator.
- Ask the owner in your pane only for an action that cannot be undone or that leaves the machine and that this playbook and your dispatch do not already give you. Say what you will do, and go on with other work while you wait.

## Inner loop

The commands that run one file or one module, each with one measured run (#1200, #2763):

| Command | Wall clock |
|---|---|
| `pnpm --filter @mygame/domain test src/learning/curriculum/application/StartLesson.test.ts` | 0.7 s |
| `pnpm --filter @mygame/domain test src/learning/reviews` | 0.9 s |
| `pnpm --filter @mygame/api test src/placement/infrastructure/http/placementRoutes.test.ts` | 2.9 s |
| `pnpm --filter @mygame/web test 'src/app/(signed-in)/(today)/NextStepCard.test.tsx'` | 2.8 s |
| `taskpolicy -c utility ./gradlew :feature:lessons:testDebugUnitTest --tests '<Class>'` | 2.0 s JVM, 6.1 s Robolectric |
| `taskpolicy -c utility ./gradlew :feature:lessons:testDebugUnitTest` | 12.3 s |
| `taskpolicy -c utility ./gradlew :app:test --tests '<Class>'` | 1.9 s, `BackendApplicationTest` |
| `taskpolicy -c utility ./gradlew :app:test` | 1.9 s |

A path is relative to its package; the `:feature:` rows run in `apps/android` and the `:app:` rows in `apps/backend`; an api test needs `DATABASE_URL` on your container. `pnpm gate` and the Android leg run before the push. A change whose every path is one `.github/scripts/code-changed.sh` prints `false` for owes no local `pnpm gate`, only the rows of `.claude/rules/verification.md` it touches; commit first, then `bash .github/scripts/code-changed.sh "$(git merge-base origin/trunk HEAD)" HEAD` answers.

## Red runs

A ticket that adds or changes behavior writes each new rule's test first (`mattpocock-skills:tdd`). The PR body quotes, per rule, the test's name and the failing assertion line its red step printed. Mutations are `pr-reviewer`'s: it runs the few a risky change needs.

## Content

A content review (ADR 037, check 7) blocks a frame for one of five causes:

1. **Gap fit**: another word of the word's lesson fits the gap.
2. **Card sense**: the frame, the gloss and the definition do not name one sense.
3. **Unadmitted structure**: the frame leans on a structure `grammar.json` admits only after the frame's lesson.
4. **Anchor frame copy**: a later frame copies its word's anchor frame.
5. **Not speech**: an uncontracted pronoun form where speech contracts (*I am* for *I'm*), a narrated sentence instead of something said to someone, or a written connector where talk uses *like*, *a lot of* or *but*.

A ticket that adds or changes a frame prints its worksheet once the gate is green, with `$scratch` a scratchpad folder:

```bash
git show origin/trunk:apps/api/content/lessons/words.json >"$scratch/base-words.json"
pnpm --filter @mygame/api content:worksheet "$scratch/base-words.json"
```

Each row is a frame absent from trunk, beside its word's gloss, definition and anchor frame, its gap filled with each other word of the word's lesson. Before the PR opens, the drafter spawns a fresh subagent, one that drafted nothing, which marks every row `ok` or with the cause it blocks on and a rewrite. The drafter fixes each blocked row, and the PR body carries the marked sheet.

## Screenshots

A ticket that draws a screen shoots once, at the head the PR opens with, on its emulator against the real api, the flow exercised (`.claude/rules/verification.md`, the `apps/android` row): `android screen capture --device=emulator-<port> --no-metrics -o <file>.png`. A Robolectric capture stands in only for a state the emulator cannot reach against the real api, and the PR body names that state and why it cannot be reached. A ticket's shots are:

- each changed composable at the default scale, and again at 360×640, font scale 2.0, in es;
- published under the folder `<n>/`, the issue number, on the one orphan branch `assets`, that head's short SHA in every file name, linked in the PR body as `https://raw.githubusercontent.com/emm3000/myGame/assets/<n>/<file>`.

`assets` is append-only: each round adds one commit on top of `origin/assets` with a plain push. Never `--force` or `--force-with-lease` on it, never delete or rewrite it, locally or on origin; no script does either, so the links stay the PR's evidence after the merge. Build the commit from a temporary index, which checks out no other ticket's files, creates no local branch, and publishes only the files you name. `$shots` is a scratchpad folder holding only this round's images:

```bash
git fetch origin assets
GIT_INDEX_FILE="$shots.index" git read-tree origin/assets
for file in "$shots"/*.png; do
  GIT_INDEX_FILE="$shots.index" git update-index --add --cacheinfo "100644,$(git hash-object -w "$file"),<n>/${file##*/}"
done
commit=$(git commit-tree "$(GIT_INDEX_FILE="$shots.index" git write-tree)" -p origin/assets -m "chore(assets): <n> visual check at <short sha>")
rm "$shots.index"
git push origin "${commit}:refs/heads/assets"
```

A rejected push means another peer appended first: run the block again, which fetches and rebuilds your commit on the new `origin/assets`.

A fix round reshoots only the composables it redraws.

## The PR

- Open it in the turn `pnpm gate` goes green, or for a change that owes no gate (Inner loop) the turn its criteria hold: push the branch, `gh pr create` with `Closes #<n>`. `pr-reviewer` reviews it; CI and the merge are the orchestrator's.
- Your ticket branch and a `--force-with-lease` on it after a rebase are yours to push without asking, and so is your plain-push append to `assets`. `trunk` is never yours.
- Evidence a criterion turns on goes in the PR body in full; for a measurement, the measured lines.
- A deleted test is listed in the PR body with the rule it covered and the test that still covers it, or the reason the rule is gone.

## The reply

- To the orchestrator, in 1-2 lines: the PR URL and the gate's exit code, or `no gate owed` in its place, with the exit code of each leg the change owes.
- A fix report quotes, for each blocking item, the command and the output line that shows the fix. A claim without output is not a report.
- After the merge, leave the worktree clean and report. The orchestrator closes the cycle.
