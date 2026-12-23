---
paths:
  - "apps/**"
  - "packages/**"
---
# Naming

English for every identifier, file, directory, branch, commit and doc. Player-facing text is American English; a scaffold language appears only in its catalog and glosses (ADR 035). A name is a sentence fragment a reader understands without opening the file. The per-language patterns live in `typescript-style.md`, `kotlin-style.md` and `java-style.md`.

## Booleans and collections

- Booleans read as predicates: `isBusy`, `hasDueCard`, `canSpeak`. No negated names (`isNotReady`).
- Collections are plural: `lessons`, never `lessonList`.
- Quantities carry their unit: `stabilityDays`, `wordCount`, `keptSecondsBeforeDue`.

## One word per concept

A name says what the thing is for, not how it is built. One concept has one word across the repo (`fetch` and `load` and `get` do not all mean read). TypeScript's role names by layer and its `*Of` grammar are in `typescript-style.md`.

## Content

Names players see come from `docs/setting/` and `CONTEXT.md`, never invented in code. The identifier stays English (`lesson`); the player-facing label lives only in `packages/catalog` (`en.json` and `es.json`), which generates the web's and the api's functions and the Android string resources (ADR 038).

## Rejected

Abbreviations (`cfg`, `repo`, `mgr`, `ctx`; Hono's own `c` is the exception), Hungarian prefixes (`ITownRepository`), `Impl` suffixes, `Helper` / `Util` / `Manager` classes, numbered variants (`lesson2`).
