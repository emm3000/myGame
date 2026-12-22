# CLAUDE.md

Operating manifest for this repo. Loaded in every session.

## Mandatory state

The product is **Townword**, a **server-authoritative** trainer of the American English its learner uses every day: work talk, messages, phrasal verbs and speaking. The owner dropped the game on 2026-12-11 (ADR 063), and its code is deleted. The server is the only source of truth for every card, lesson and review; the clients render and ask. Memory is derived by **lazy evaluation** (ADR 005, ADR 036): state is derived on read from stored timestamps, never advanced by a background timer. The repo, the packages and every identifier keep `myGame`.

No third-party users yet, but the author uses it from day one, so a schema change is a migration and never a reset, with one signed exception, already spent: the one-time reset of the game state for the Townword pivot, accounts kept, which migration `0035_the_reset.sql` ran (ADR 035). ADR 063 opened no second one: the learner's state survived each step by migration, and the game's state went with its tables.

## Workspace

One pnpm workspace (ADR 001). The packages and the only allowed dependency direction:

```
apps/web           -> packages/contracts, packages/domain, packages/catalog
apps/web-next      -> packages/contracts, packages/domain, packages/catalog
apps/api           -> packages/contracts, packages/domain, packages/catalog
packages/contracts -> packages/domain
packages/domain    -> nothing
packages/catalog   -> nothing
```

`apps/ai` imports nothing of the workspace and nothing imports it; it reads files the api prints.

- `packages/domain` — **pure TypeScript**, zero runtime dependencies: entities, value objects, use cases, the port interfaces, `DomainError`. No `node:` imports, no framework.
- `packages/contracts` — the wire vocabulary web and api share: zod schemas and the types inferred from them. Never a function with behavior.
- `apps/api` — Hono on Node: HTTP adapters, the persistence adapters that implement the domain ports, auth, the composition root.
- `apps/web` — TanStack Start: routes, the design system, the game screens. Reads the api through `packages/contracts`, never a raw `fetch` with an ad-hoc shape.
- `apps/web-next` — the web on Next.js, replacing `apps/web` at slice 10 of ADR 070. Not deployed.
- `packages/catalog` — the message catalog (ADR 038): one ICU MessageFormat file per language, the checks, and the generator of the typed functions `apps/web` and `apps/api` import and of the Android `strings.xml` files. No runtime dependency, no ICU runtime shipped.

Every package defines `typecheck` and `test` scripts, because `pnpm -r` fails on a package that lacks the script it was asked to run. Versions shared by more than one package are written once in the `catalog` of `pnpm-workspace.yaml`, never repeated per package. Every version, in a `package.json` or in the catalog, is exact: no caret, no tilde, no range; `saveExact: true` in `pnpm-workspace.yaml` makes `pnpm add` write it that way.

Each of the six packages carries its own `CLAUDE.md`. `packages/catalog` is the only source of copy: `en.json` and `es.json`, one key set (ADR 038 step 4), ICU MessageFormat, generating the typed functions the web and the api import and every Android `strings.xml`. Beside them, `apps/android`, `apps/ai` and `apps/backend` are Gradle projects outside the pnpm workspace (no `package.json`, ADR 034), each with its own `CLAUDE.md`. `apps/ai` is the AI service (ADR 059); `apps/backend` is the api written again in Spring Boot and Java, the owner's practice: no client calls it, `apps/api` stays in production with no end date, and it is kept ready for a switch (ADR 069).

## Product

A learner studies lessons of words and multi-word units, reviews them on FSRS's schedule and reads them in frames and texts. Every player-facing text is American English; the player picks a scaffold language, `es` or `none` at launch, which fades per word. A PRD row whose slice has not shipped is marked *not yet shipped (ADR 041)*; the slice that ships it removes the mark. The Won't-have rows, the NFRs and the acceptance criterion: `docs/PRODUCT_REQUIREMENTS.md`. Learning content comes from `docs/setting/`.

## Non-negotiable rules

These bind on every change, including a new file created before any TypeScript has been read.

- **No comments.** No JSDoc, no `//`, no banners, no commented-out code. The code explains itself or it gets renamed. Narrow exceptions in `.claude/rules/typescript-style.md`, `.claude/rules/kotlin-style.md` and `.claude/rules/java-style.md`.
- **Explicit return types on every exported function and method.** Locals infer in TypeScript; Kotlin types them too (`kotlin-style.md`); Java types them too, except where `java-style.md` allows `var`.
- **`packages/domain` stays pure.** If it needs to reach outward, invert with a port interface in `packages/domain`. Failure modes are members of the sealed `DomainError` union, never a thrown `Error`.
- **Time is injected.** A use case takes a `Clock` port; nothing in `packages/domain` or a use case calls `Date.now()` or `new Date()`.
- **Lazy evaluation.** A card's retrievability and due instant are computed from its stored state and `now`. No cron, no `setInterval`, no worker advancing state.
- **Rebuild, never adapt.** When existing code, config or structure does not fit the target architecture, replace it with a clean implementation. No shims, wrappers or compatibility patches over legacy.
- **`pnpm gate` green** before every push, except of a change whose every path is one `.github/scripts/code-changed.sh` prints `false` for. Its definition is the `gate` script in the root `package.json`, never a prose copy.
- **English for every identifier, file name, commit and doc. Player-facing text is American English; scaffold copy lives only in the scaffold language's catalog and glosses**, and Spanish scaffold copy addresses the reader as tú, never vos.
- **Never add `Co-Authored-By`** from Claude, Anthropic or any AI assistant to a commit message; a hook blocks it. Conventional commits, linear history. Never push `trunk` without being asked, with one exception: the orchestrator pushes the one docs-only commit that closes a sprint (the dispatch log, `docs/agents/multi-session.md`) on its own. Never one log commit per wave.

## Detailed rules

Path-scoped, loaded when matching files are touched:

| File | Covers |
|---|---|
| `.claude/rules/architecture.md` | Api, web and shared TS packages: layer boundaries, ports and adapters, use-case admission, `DomainError`, the contracts boundary, the leak check |
| `.claude/rules/typescript-style.md` | Explicit return types, comment policy, idioms, complexity limits, naming patterns by layer, file names |
| `.claude/rules/naming.md` | Language-neutral naming for all code: English identifiers, predicates, plurals, units, game content names |
| `.claude/rules/principles.md` | All code: YAGNI, KISS, SOLID with its tests, DRY with its caveat, what is rejected |
| `.claude/rules/testing.md` | Vitest, behavior tests, fixtures, what a test may not do |
| `.claude/rules/github-workflows.md` | CI, the gate's definition, pinned actions |
| `.claude/rules/kotlin-style.md` | Kotlin in `apps/android` and `apps/ai`: comment policy, explicit types, idioms, names, detekt |
| `.claude/rules/ai-architecture.md` | `apps/ai`: modules, the drafting run, the sentence feedback, failures, vendors, the key, the cap |
| `.claude/rules/android-architecture.md` | `apps/android`: the client as renderer, modules and `checkModuleBoundaries`, the generated contract, the bearer session, time and the projection, MVI |
| `.claude/rules/android-testing.md` | Android tests: sentence names, Turbine, fakes over mocks |
| `.claude/rules/java-style.md` | Java in `apps/backend`: comment policy, `var`, idioms, names by layer, file names, structure limits, each with its source |
| `.claude/rules/backend-architecture.md` | `apps/backend`: the two modules, the layers, use cases, persistence, the sealed refusals and their advice, Hono's wire, the player's lock, events, time |
| `.claude/rules/backend-testing.md` | Backend tests: sentence names, fakes over mocks, a fixed `Clock`, Testcontainers, the record and the FSRS cases |
| `.claude/rules/ui-components.md` | Every client's UI: one token-defined design system, touch targets, states, accessibility floor, icons |
| `.claude/rules/verification.md` | Required evidence per changed area and how to report it |

Each package carries a `CLAUDE.md` with its build and test facts and its gotchas.

## Stack

TypeScript strict, pnpm workspaces, Node 24 (`.node-version`), Vitest, Biome. Web: TanStack Start. Api: Hono on Node. Persistence: Postgres with Drizzle (ADR 006). Production: four Vercel projects, `mygame-web` and `mygame-api`, the web rewriting `/api/*` to the api, on Postgres at Neon (ADR 031), `mygame-ai`, deployed from `trunk` by `deploy.yml`, the service first, and `mygame-backend`, which no client calls, deployed by hand with `gh workflow run deploy-backend.yml`, never by a push. AI service: Spring Boot on Kotlin, deployed as `mygame-ai`, a third Vercel project on the Container runtime, from `apps/ai/Dockerfile` (ADR 062). Java backend, practice beside Hono: Spring Boot on Java 25, Gradle with Spotless and google-java-format, deployed as `mygame-backend`, the fourth Vercel project, on the Container runtime, from `apps/backend/Dockerfile` (ADR 069).

pnpm refuses a package younger than its minimum release age: pin the newest version old enough, never add a `minimumReleaseAgeExclude` entry.

## Commands

- `pnpm gate` — the gate CI runs; its steps are the `gate` script in the root `package.json`.
- `pnpm -r typecheck`, `pnpm -r test` — every package; `pnpm --filter <pkg> test` for one.
- While iterating, run only the tests the change touches; the full gate and the emulator flows only before the PR. The one-file and one-module commands: `docs/agents/peer.md`, Inner loop.
- `pnpm lint`, `pnpm format` — Biome check and write.
- `pnpm install --frozen-lockfile` — what CI runs; a lockfile drift fails there, not locally.
- `taskpolicy -c utility ./gradlew detekt checkModuleBoundaries checkComposeFreeViewModels checkStructure lintDebug testDebugUnitTest assembleDebug`, run in `apps/android` — the Android leg of the gate, CI's `android` job (`apps/android/CLAUDE.md`). The `taskpolicy` prefix keeps other work at priority, and a Gradle daemon keeps the priority it started with, so every run carries it; CI runs plain `./gradlew`, since Linux has no `taskpolicy`.
- `taskpolicy -c utility ./gradlew detekt checkStructure test bootJar`, run in `apps/ai` — the AI leg of the gate, CI's `ai` job (`apps/ai/CLAUDE.md`). Its row in `.claude/rules/verification.md` owns the command; a run that calls a model is never part of it.
- `taskpolicy -c utility ./gradlew check bootJar`, run in `apps/backend` — the backend leg (`apps/backend/CLAUDE.md`). Its row in `.claude/rules/verification.md` owns the command.
- CI's `vercel` job, on every pull request but one whose every path is one `.github/scripts/code-changed.sh` prints `false` for: `vercel pull --environment=preview` and `vercel build` for `mygame-api`, `mygame-web` and `apps/web-next`, never a deploy. It catches what the gate misses: the api's Hono detection, Vercel's type check of a TypeScript entry, the web's Nitro output (ADR 031, `.claude/rules/github-workflows.md`).

## Test stack

Vitest, plain assertions from `vitest`, no mocking library until a ticket proves the need. Test names are sentences naming the rule (`it('refuses a lesson whose every word holds a card')`). Fixture locals are named by role. A test that waits observes the transition, never samples the state. A getter whose deletion leaves the suite green is not covered. No snapshot tests of UI markup.

## Custom slash commands

- `/checks` — `pnpm gate`, failures grouped by package.
- `/wave <issues>` — boot one peer session per ticket and dispatch.

## Models and effort

Every model and effort comes from `.claude/skills/wave/SKILL.md`: its two rows for a ticket, its roles table for every other job. Only the owner changes them, with the agents' frontmatter, in one `chore(agents):` commit.

## Final rule

If a doc contradicts the current code, the code wins and the doc gets updated afterwards.

## Agent skills

### Skill routing

The `mattpocock-skills` plugin is enabled for this repo (`.claude/settings.json`). One skill per kind of work, loaded before the work starts:

- `mattpocock-skills:grilling` stress-tests a plan or design before it is ticketed.
- `mattpocock-skills:to-tickets` splits a plan or spec into tracer-bullet tickets with their blocking edges.
- `mattpocock-skills:tdd` on every ticket that adds or changes behavior: red, green, refactor.
- `mattpocock-skills:code-review` inside `pr-reviewer`, for the Standards and Spec axes.
- `mattpocock-skills:domain-modeling` for `CONTEXT.md`, a new term or an ADR.
- `mattpocock-skills:diagnosing-bugs` first on any bug whose cause is unknown.
- `mattpocock-skills:research` for reading legwork against primary sources.
- `mattpocock-skills:writing-for-agents` when editing a skill, a rule, an agent or this file.

### Issue tracker

Issues and specs live in GitHub Issues via the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Design and reference docs

- `gh issue list --label ready-for-agent` — the committed work. No doc holds a work list.
- `docs/PRODUCT_REQUIREMENTS.md` — the Won't-have rows (ADRs amend them by row id), the NFRs, the acceptance criterion. Read before scoping a feature.
- `docs/setting/` — the world; read before naming anything a player sees. `docs/art/art-bible.md` before generating any image.

### Domain docs

Single-context: `CONTEXT.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

### Multi-session orchestration

Playbook for the writer/reviewer loop and for dispatching to parallel peer sessions. Read it before dispatching any ticket. See `docs/agents/multi-session.md`.
