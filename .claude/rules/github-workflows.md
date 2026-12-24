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
- **Not runnable from a PR.** `deploy.yml`, `deploy-backend.yml`, `health.yml` and `app-distribution.yml` never run on `pull_request`: `actionlint` is their check before merge. `.github/actionlint.yaml` silences one message, on `deploy-backend.yml`'s `queue` key, which GitHub documents and actionlint 1.7.12 does not know (rhysd/actionlint#657); it goes with the release that does.

## `ci.yml`

- On a pull request, `gate` and `vercel` skip only when `changes` prints `code=false` from `code-changed.sh`. Both run under `!cancelled()`, and the `code` step is the last of `changes`, so a failed `changes` job runs them instead of skipping a required check. On a push to `trunk`, `gate` always runs.
- `gate` runs exactly `pnpm gate`, the script in the root `package.json`, never the gate's steps by hand. Two steps sit outside it: the api build-and-probe, which needs a built bundle, and the gate job's tool setup, the pinned `ripgrep` download checked against its sha256, which `scripts/mygame-structure-check` needs (ADR 052). A service the gate's tests need joins the `gate` job, never a second workflow; `backend-native` declares its own Postgres and its own Mailpit, for the container it starts. The `gate` job's service images come from outside Docker Hub, which refused our runners' pulls on 2026-12-16, each pinned to the digest Docker Hub serves for that tag.
- `android` is the Android leg of the gate (ADR 034): the command in `verification.md`'s `apps/android` row. It runs under `!cancelled()` and skips only when `changes` prints `android=false` from `android-changed.sh`, so a `changes` job that fails before printing it runs the job. Robolectric downloads its `android-all-instrumented` jars into `~/.m2/repository/org/robolectric` at test time, outside the Gradle cache `setup-gradle` restores, and a failed download kills every suite (#1940): the job restores that folder by the Robolectric version and saves it under a key that also hashes the jars it holds, so a new SDK level saves a new entry instead of downloading on every run.
- `ai` is the AI leg (ADR 059): the command in `verification.md`'s `apps/ai` row, plain `./gradlew` since Linux has no `taskpolicy`. It runs under `!cancelled()` and skips only when `changes` prints `ai=false` from `ai-changed.sh`, as `android` does. It holds no secret and calls no model: a run that calls one needs the owner's word and an amendment of ADR 037 first.
- `backend` is the backend leg (ADR 069, section 9): the command in `verification.md`'s `apps/backend` row, plain `./gradlew`, and it skips only when `changes` prints `backend=false` from `backend-changed.sh`, as `ai` does. It holds no secret. `gradle/gradle-daemon-jvm.properties` pins the daemon to JDK 25, so `setup-java` installs Temurin 25, which satisfies both that pin and the compile toolchain, and the run passes `-Dorg.gradle.java.installations.auto-download=false`, so a mismatch fails the job instead of downloading a second JDK on every run.
- `backend-native` catches what `backend` cannot: the tests run on the JVM, where every class is present, so they stay green over an executable that lacks one. It builds `apps/backend/Dockerfile` with the runner's memory and cores, through the build argument `NATIVE_BUILD_LIMITS`, whose default is what Vercel's builder gets, and from a copy of the files `native-inputs.sh` lists. It keeps the image in a cache named by the hash of those files and of the argument, which only the same pull request can read, so a push that changes only a test, a doc or a probe reuses it. It then applies `V1__baseline.sql` to its own Postgres service with `psql`, since the application never migrates, starts the image with Vercel's 2 GB and 1 CPU on the services' network, where its mail goes to Mailpit, and probes it. A second container of the same image mounts `record-lessons` and reads it through `MYGAME_LESSONS`, since the shipped lessons offer no placement and a begin or a skip that writes needs one. It runs on `pull_request` only, under the condition `backend` has: a push to `trunk` skips it because its pull request built the same code. It holds no secret. A route of the backend joins the job as one `probe` line. When a probe fails, the job prints each container's log, where `ServerFailureFilter` writes one line for each answer of 500 or above: the line names the error's class, such as `NoClassDefFoundError`. The class that is missing is in the error's message alone, so the job starts its containers with `--logging.level.org.springframework.web.servlet.mvc.method.annotation.ExceptionHandlerExceptionResolver=DEBUG`, since `application.properties` holds that logger at `info`, and Spring MVC logs `Resolved [...]` with that message. That line also quotes a refused body. The job sets `LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_WEB_SERVLET_MVC_METHOD_ANNOTATION=DEBUG` too, so that its guard reads what Spring logs of each object. That level logs the start of the `toString` of each object read from a body or written to one, so neither goes in `application.properties`, the Dockerfile or production: a message or a body can hold a player's data. What it does not cover: a class or a bean no probe reaches, the message of a failure in a filter, which Spring MVC never sees, Vercel's own CPU, since GraalVM compiles for `x86-64-v3`, and a pull that `mirror.gcr.io` or `ghcr.io` refuses, which fails the job, because the Dockerfile's base images come from there.
- `vercel` runs on `pull_request` only, never on one `code-changed.sh` prints `false` for, and catches what the gate cannot see: Vercel's Hono detection, which needs the plain `Hono` value import in `apps/api/src/index.ts`, its type check of a TypeScript entry, and Nitro's Vercel output (ADR 031). It pulls and builds, never deploys, never `--prod`, and holds no `environment`. It builds `apps/web-next` too (ADR 070), from a copy of the web's pulled settings whose `rootDirectory` it changes on the runner alone, with a dead `API_URL` and no `NITRO_PRESET`. Slice 10 removes that step. A fork gets no secrets, so its `vercel` job fails.

## `deploy.yml`

- It runs after a green `ci` run of a `push` to `trunk`, and only while `vars.DEPLOY_ENABLED == 'true'`; otherwise every job is skipped, not failed.
- Tip guard: it deploys `github.event.workflow_run.head_sha`, and only while that equals `github.sha`. GitHub records the `production` deployment with `github.sha`, so the record always names the commit that ran. Without it, code push C lands before green A's deploy run is created and docs push D cancels C's `ci`: the record names C while production runs A, C-to-D is docs-only, and C never ships. Nor can re-running an old `ci` run roll production back.
- Docs-only rule: `.github/scripts/needs-deploy.sh` skips a diff that holds only `docs/`, `apps/android/`, `apps/backend/` and `.md` files. `scripts/test-mygame-needs-deploy` covers the script. A change under `apps/ai/` deploys. A change of the Java backend does not: only `deploy-backend.yml`, started by hand, ships it. A workflow file counts as code. It diffs against the last successful `production` deployment, never `github.event.before`, so a code push whose `ci` run was cancelled still ships with the docs push after it. Only the `deploy` job records a deployment: `pull` and `migrate` declare the environment with `deployment: false`, which relies on `deploy.yml` triggering only from `trunk`.
- `pull`, `build`, `migrate` and `deploy` are chained by `needs:`, so a broken build migrates nothing and a broken migration deploys nothing. `pull` and `deploy` never check out the repo; `build` holds no secret and builds `apps/web-next` for `mygame-web`, from a copy of the pulled settings whose `rootDirectory` it changes on the runner alone; `API_URL` goes in at the build, for the rewrite, and at the deploy with `--env`, for the server's reads; `deploy` unpacks only `.vercel/output` and `vercel.json` from `build`'s artifact, because the CLI executes any other config file with the token in reach.
- Three projects, the AI service first (ADR 062): `package-ai` and `deploy-ai` run only when `ai-changed.sh` prints `true` against the last successful deployment, and `deploy` waits on `deploy-ai` and runs only when it succeeded or was skipped for no AI change, so a failed service deploy ships no api. Vercel's Container runtime builds the image from source, so `deploy-ai` uploads `apps/ai` and never a prebuilt output: `package-ai`, which holds no secret, runs the AI leg on the very commit it deploys, since `ci`'s `ai` job diffs against the push before it and a docs push that cancels a code push's `ci` would skip the leg, then packs the tracked files with `git archive`, and `deploy-ai` runs no repo code, refuses a path outside `apps/ai`, a link and any file the CLI would read or run as config (`vercel.*`, `now.json`, `.vercel*`), then deploys from the folder above `apps/ai`, since the project's root directory is `apps/ai`. Its secrets, `VERCEL_AI_TOKEN` and `VERCEL_AI_PROJECT_ID`, live in the `production` environment, which `deploy-ai` declares with `deployment: false`.
- Its concurrency group is `deploy` with `cancel-in-progress: false`: a newer run waits and never cancels a deploy halfway.
- One Vercel token per project and per use, always read as `VERCEL_TOKEN`: `VERCEL_API_TOKEN`, `VERCEL_WEB_TOKEN`, `VERCEL_AI_TOKEN` and `VERCEL_BACKEND_TOKEN` are secrets of the `production` environment, which deploys only from `trunk`; `VERCEL_PREVIEW_API_TOKEN` and `VERCEL_PREVIEW_WEB_TOKEN` are repo secrets. `DIRECT_DATABASE_URL`, Neon's unpooled URL, is set only in `migrate`'s step: migrations are repo code.

## `deploy-backend.yml`

- `mygame-backend` is deployed by hand, never by a push (ADR 069, amendment of 2026-12-20): `gh workflow run deploy-backend.yml`, once the last push's `deploy.yml` run has ended. It runs only while `vars.DEPLOY_ENABLED == 'true'`. A failed run is started again with the same command.
- It deploys `trunk`'s tip alone. The same step refuses any other ref or commit twice: before the source is packed, and right before the deploy. When `trunk` moves between the two, nothing is deployed; when it moves later, the deploy goes on with the commit that was the tip.
- `package-backend` and `deploy-backend` split the work as `package-ai` and `deploy-ai` do, with the same checks on the artifact. Its secrets are `VERCEL_BACKEND_TOKEN` and `VERCEL_BACKEND_PROJECT_ID`, in the `production` environment, declared with `deployment: false`: a recorded backend deploy would become the base of `needs-deploy.sh`, and the next push could skip the api and the web.
- It shares the group `deploy`. Vercel's Hobby plan runs one build at a time for the whole account, and a `--prebuilt` deploy waits in that queue too, so a backend build of 16 minutes beside `deploy.yml` would outlast the 10 minutes of its `deploy` job, after `migrate` has run. `queue: max` is there so that a manual run waits behind a pending `deploy.yml` run, which the default would cancel; a `deploy.yml` run that arrives while a manual run waits should cancel that manual run, which is then started again. Both are unproven: GitHub does not document a group where one workflow sets `max` and the other keeps the default. That is why the manual run starts only after `deploy.yml` ends.
- `deploy-backend` may take 50 minutes: Vercel compiles the native executable while the CLI waits, and Vercel's own limit for a build is 45.

## `android-changed.sh`

The one list of Android inputs, read by `ci.yml` and `app-distribution.yml`. A new input from outside `apps/android` joins this list, never a `paths:` filter, which would be a second copy. In doubt it prints `true`: a missed Android build costs more than an extra one. Both callers check out full history: in a shallow clone every base is unknown.

## `ai-changed.sh`

The one list of AI inputs, read by `ci.yml`: `apps/ai/` alone today. A file from outside `apps/ai` that one of its tests reads joins this list, never a `paths:` filter, which would be a second copy. In doubt it prints `true`, as `android-changed.sh` does, and its caller checks out full history for the same reason.

## `backend-changed.sh`

The one list of backend inputs, read by `ci.yml` alone: `apps/backend/`, `native-inputs.sh`, and `ci.yml` itself, whose path the caller passes, so a change in Hono never runs the Java tests (ADR 069, the amendment's proposal 2). In doubt it prints `true`, as `ai-changed.sh` does, and its caller checks out full history for the same reason.

## `native-inputs.sh`

The one list of what stays out of the backend's native image, read by `backend-native`: every tracked file of `apps/backend` is an input except the ones it excludes. It copies the inputs to a folder and prints their hash with the build arguments. The job builds from that copy. A new module's tests join the exclusions in the same PR. `scripts/test-mygame-native-inputs` covers it.

## `code-changed.sh`

The one list of what owes no `pnpm gate`, read by `ci.yml` and by the rules that waive the local gate. Two kinds of path print `false`. The first is `apps/backend/`, its `CLAUDE.md` and `ARCHITECTURE.md` included, since no TypeScript check reads them and `backend` and `backend-native` are its evidence; `MailMessages.java` alone prints `true`, because `packages/catalog` generates it. The second is a path under `docs/` or ending in `.md`, minus the ones a check reads or an agent loads (`docs/setting/lessons.md`, every other `ARCHITECTURE.md` and `CLAUDE.md`, `.claude/`, and every file under the paths `model_key_named` in `scripts/mygame-structure-check` searches: `apps/api`, `apps/web`, `apps/web-next`, `apps/android`, `packages` and `.github`). A doc or a file of `apps/backend` that a TypeScript test or a check of `pnpm gate` starts to read joins the exceptions in the same PR. In doubt it prints `true`, on an empty diff too, and its caller checks out full history as `android-changed.sh`'s do. `scripts/test-mygame-code-changed` covers it.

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

`trunk` requires the `gate` check, a linear history and rebase merges only. On a pull request `code-changed.sh` prints `false` for, `gate` is skipped by its `if:`, which GitHub reports to the required check as a success: on a Java-only one no required check then runs anything, and whoever merges reads `backend` and `backend-native`. Force pushes to `trunk` are refused by GitHub and by `.claude/settings.json`. `android`, `ai`, `backend`, `backend-native` and `vercel` are not required: review reads a red one, and a skipped `android`, `ai`, `backend` or `backend-native`, or a `vercel` skipped with `gate`, is not a failure.

## What CI does not do

CI publishes nothing: no image, no release, no tag, no package.
