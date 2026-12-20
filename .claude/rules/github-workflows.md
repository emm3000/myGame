---
paths:
  - ".github/**"
---
# GitHub workflows

The YAML under `.github/workflows/` holds every trigger, step and flag; this rule holds only the reasons it cannot say.

## Every workflow

- **Pinning.** Third-party actions are pinned to a full commit SHA with the version tag in a trailing comment. Never `@main` or a tag alone, not even a major. A CLI is pinned to an exact version the same way: Vercel's through `.github/vercel-cli/package-lock.json`, `firebase-tools` in its `npx` line, at least two weeks old when chosen.
- **Permissions.** A workflow's `permissions` are `contents: read`; a job widens them only for what it does.
- **Secrets.** A secret reaches only the step that needs it, through `env`, never echoed, and a missing one fails its step with its name, never its value. No step holds a Vercel token while code from the repo or a dependency's install script can run.
- **Not runnable from a PR.** `deploy.yml`, `health.yml` and `app-distribution.yml` never run on `pull_request`: `actionlint` is their check before merge.

## `ci.yml`

- On a pull request, `gate` and `vercel` skip only when `changes` prints `code=false` from `code-changed.sh`. Both run under `!cancelled()`, and the `code` step is the last of `changes`, so a failed `changes` job runs them instead of skipping a required check. On a push to `trunk`, `gate` always runs.
- `gate` runs exactly `pnpm gate`, the script in the root `package.json`, never the gate's steps by hand. Two steps sit outside it: the api build-and-probe, which needs a built bundle, and the gate job's tool setup, the pinned `ripgrep` download checked against its sha256, which `scripts/mygame-structure-check` needs (ADR 052). A new service joins the `gate` job, never a second workflow. Its service images come from outside Docker Hub, which refused our runners' pulls for half an hour on 2026-12-16, each pinned to the digest Docker Hub serves for that tag: Google's mirror for Postgres, GitHub's registry for Mailpit.
- `android` is the Android leg of the gate (ADR 034): the command in `verification.md`'s `apps/android` row. It runs under `!cancelled()` and skips only when `changes` prints `android=false` from `android-changed.sh`, so a `changes` job that fails before printing it runs the job. Robolectric downloads its `android-all-instrumented` jars into `~/.m2/repository/org/robolectric` at test time, outside the Gradle cache `setup-gradle` restores, and a failed download kills every suite (#1940): the job restores that folder by the Robolectric version and saves it under a key that also hashes the jars it holds, so a new SDK level saves a new entry instead of downloading on every run.
- `ai` is the AI leg (ADR 059): the command in `verification.md`'s `apps/ai` row, plain `./gradlew` since Linux has no `taskpolicy`. It runs under `!cancelled()` and skips only when `changes` prints `ai=false` from `ai-changed.sh`, as `android` does. It holds no secret and calls no model: a run that calls one needs the owner's word and an amendment of ADR 037 first.
- `backend` is the backend leg (ADR 069, section 9): the command in `verification.md`'s `apps/backend` row, plain `./gradlew`, and it skips only when `changes` prints `backend=false` from `backend-changed.sh`, as `ai` does. It holds no secret. `gradle/gradle-daemon-jvm.properties` pins the daemon to JDK 25, so `setup-java` installs Temurin 25, which satisfies both that pin and the compile toolchain, and the run passes `-Dorg.gradle.java.installations.auto-download=false`, so a mismatch fails the job instead of downloading a second JDK on every run.
- `backend-native` catches what `backend` cannot: the tests run on the JVM, where every class is present, so they stay green over an executable that lacks one. It builds `apps/backend/Dockerfile` as it is, starts the image with Vercel's 2 GB and 1 CPU on the network of its own Postgres service, and probes it. It runs on `pull_request` only, under the condition `backend` has, since Vercel builds every push to `trunk`. It holds no secret. A route of the backend joins the job as one `probe` line. `SPRING_MVC_LOG_RESOLVED_EXCEPTION` is there because the catch-all of `SpringMvcExceptionHandler` logs nothing: without it, a missing class shows as a bare 500. What it does not cover: a class or a bean no probe reaches, Vercel's own CPU, since GraalVM compiles for `x86-64-v3`, and a pull from Docker Hub that is refused, which fails the job, because two of the Dockerfile's base images come from there.
- `vercel` runs on `pull_request` only, never on a docs-only one, and catches what the gate cannot see: Vercel's Hono detection, which needs the plain `Hono` value import in `apps/api/src/index.ts`, its type check of a TypeScript entry, and Nitro's Vercel output (ADR 031). It pulls and builds, never deploys, never `--prod`, and holds no `environment`. A fork gets no secrets, so its `vercel` job fails.

## `deploy.yml`

- It runs after a green `ci` run of a `push` to `trunk`, and only while `vars.DEPLOY_ENABLED == 'true'`; otherwise every job is skipped, not failed.
- Tip guard: it deploys `github.event.workflow_run.head_sha`, and only while that equals `github.sha`. GitHub records the `production` deployment with `github.sha`, so the record always names the commit that ran. Without it, code push C lands before green A's deploy run is created and docs push D cancels C's `ci`: the record names C while production runs A, C-to-D is docs-only, and C never ships. Nor can re-running an old `ci` run roll production back.
- Docs-only rule: `.github/scripts/needs-deploy.sh` skips a diff that holds only `docs/`, `apps/android/` and `.md` files, so a change under `apps/ai/` deploys; a workflow file counts as code. It diffs against the last successful `production` deployment, never `github.event.before`, so a code push whose `ci` run was cancelled still ships with the docs push after it. Only the `deploy` job records a deployment: `pull` and `migrate` declare the environment with `deployment: false`, which relies on `deploy.yml` triggering only from `trunk`.
- `pull`, `build`, `migrate` and `deploy` are chained by `needs:`, so a broken build migrates nothing and a broken migration deploys nothing. `pull` and `deploy` never check out the repo; `build` holds no secret and sets `NITRO_PRESET=vercel` for the web, because Nitro matches `GITHUB_ACTIONS` before `VERCEL`; `deploy` unpacks only `.vercel/output` and `vercel.json` from `build`'s artifact, because the CLI executes any other config file with the token in reach.
- Three projects, the AI service first (ADR 062): `package-ai` and `deploy-ai` run only when `ai-changed.sh` prints `true` against the last successful deployment, and `deploy` waits on `deploy-ai` and runs only when it succeeded or was skipped for no AI change, so a failed service deploy ships no api. Vercel's Container runtime builds the image from source, so `deploy-ai` uploads `apps/ai` and never a prebuilt output: `package-ai`, which holds no secret, runs the AI leg on the very commit it deploys, since `ci`'s `ai` job diffs against the push before it and a docs push that cancels a code push's `ci` would skip the leg, then packs the tracked files with `git archive`, and `deploy-ai` runs no repo code, refuses a path outside `apps/ai`, a link and any file the CLI would read or run as config (`vercel.*`, `now.json`, `.vercel*`), then deploys from the folder above `apps/ai`, since the project's root directory is `apps/ai`. Its secrets, `VERCEL_AI_TOKEN` and `VERCEL_AI_PROJECT_ID`, live in the `production` environment, which `deploy-ai` declares with `deployment: false`.
- The backend (ADR 069): `package-backend` and `deploy-backend` are `package-ai` and `deploy-ai` for `apps/backend`, with the same checks, when `backend-changed.sh` prints `true` against the last successful deployment. `deploy-backend` runs last, after `deploy`: Vercel's Hobby plan runs one build at a time for the whole account, and a `--prebuilt` deploy waits in that queue too, so a backend build ahead of `deploy` would hold the api and the web back after `migrate` has run. Its `if` names the results it needs, because GitHub carries the skip of `deploy-ai` down the whole chain of `needs`. It may take 50 minutes: Vercel compiles the native executable while the CLI waits, and Vercel's own limit for a build is 45. Until it ends, the next run waits. When `deploy` fails, the backend is not deployed, the commit is not recorded, and the next run takes both. When `deploy-backend` fails, `deploy` has already recorded the commit, so the next run compares against it and skips the backend. Re-run the failed job within one day, the life of the `backend-source` artifact it downloads; after that, re-run the `package-backend` job, which packs the source again and runs `deploy-backend` after it, for as long as GitHub allows a re-run, 30 days. Never "Re-run all jobs": its `changes` compares against the recorded commit and skips the backend again. Its secrets are `VERCEL_BACKEND_TOKEN` and `VERCEL_BACKEND_PROJECT_ID`.
- Its concurrency group is `deploy` with `cancel-in-progress: false`: a newer run waits and never cancels a deploy halfway.
- One Vercel token per project and per use, always read as `VERCEL_TOKEN`: `VERCEL_API_TOKEN`, `VERCEL_WEB_TOKEN`, `VERCEL_AI_TOKEN` and `VERCEL_BACKEND_TOKEN` are secrets of the `production` environment, which deploys only from `trunk`; `VERCEL_PREVIEW_API_TOKEN` and `VERCEL_PREVIEW_WEB_TOKEN` are repo secrets. `DIRECT_DATABASE_URL`, Neon's unpooled URL, is set only in `migrate`'s step: migrations are repo code.

## `android-changed.sh`

The one list of Android inputs, read by `ci.yml` and `app-distribution.yml`. A new input from outside `apps/android` joins this list, never a `paths:` filter, which would be a second copy. In doubt it prints `true`: a missed Android build costs more than an extra one. Both callers check out full history: in a shallow clone every base is unknown.

## `ai-changed.sh`

The one list of AI inputs, read by `ci.yml`: `apps/ai/` alone today. A file from outside `apps/ai` that one of its tests reads joins this list, never a `paths:` filter, which would be a second copy. In doubt it prints `true`, as `android-changed.sh` does, and its caller checks out full history for the same reason.

## `backend-changed.sh`

The one list of backend inputs, read by `ci.yml` and `deploy.yml`: `apps/backend/` alone today. A file from outside `apps/backend` that one of its tests reads, such as Drizzle's migrations once the baseline test lands (ADR 069, section 4), joins this list, never a `paths:` filter, which would be a second copy. In doubt it prints `true`, as `ai-changed.sh` does, and its caller checks out full history for the same reason.

## `code-changed.sh`

The one list of what counts as docs-only, read by `ci.yml` and by the rules that waive the local gate: paths under `docs/` or ending in `.md`, minus the ones a check reads or an agent loads (`docs/setting/lessons.md`, every `ARCHITECTURE.md`, every `CLAUDE.md`, `.claude/`, and every file under the paths `model_key_named` in `scripts/mygame-structure-check` searches: `apps/api`, `apps/web`, `apps/android`, `packages` and `.github`). A doc that a test or a check starts to read joins those exceptions in the same PR. In doubt it prints `true`, on an empty diff too, and its caller checks out full history as `android-changed.sh`'s do. `scripts/test-mygame-code-changed` covers it.

## `health.yml`

- One daily `curl` of the production `/api/health` through the web's domain, so it checks the web, the rewrite and the api together; GitHub's failed-run mail is the alert.
- No `environment`: `environment: production` would record a deployment that the docs-only rule reads as the last deploy.
- Its own concurrency group, `health`: in the `deploy` group a queued health run could cancel a queued deploy.
- GitHub disables the schedule after 60 days without repo activity; `gh workflow enable health.yml` restores it.

## `app-distribution.yml`

- It builds the Android release on a `trunk` push that changes an Android input and sends it to Firebase App Distribution.
- Concurrency sits on the `build` job with the decision in the group name, never on the workflow: a workflow-level group would let a web-only push cancel an Android build and then skip its own. `distribute` uploads one at a time, never cancelled halfway.
- A failed `build` is dispatched again, never re-run: a re-run keeps the old `run_number`, which sets `MYGAME_VERSION_CODE`, and can upload a lower `versionCode`.
- `build` holds no secret; `distribute` runs no repo code and holds the signing and Firebase secrets.
- A commit message is free text: the release notes reach the CLI through the `RELEASE_NOTES` env var, never interpolated into the script.

## Branch protection

`trunk` requires the `gate` check, a linear history and rebase merges only. On a docs-only pull request `gate` is skipped by its `if:`, which GitHub reports to the required check as a success. Force pushes to `trunk` are refused by GitHub and by `.claude/settings.json`. `android`, `ai`, `backend`, `backend-native` and `vercel` are not required: review reads a red one, and a skipped `android`, `ai`, `backend` or `backend-native`, or a `vercel` skipped on a docs-only pull request, is not a failure.

## What CI does not do

CI publishes nothing: no image, no release, no tag, no package.
