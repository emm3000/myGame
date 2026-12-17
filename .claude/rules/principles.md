---
paths:
  - "apps/**"
  - "packages/**"
---
# Principles

Applied in this order when they conflict: correctness, then the architecture rules, then these.

## YAGNI

Build what the current ticket's `Done when` needs. No configuration flag for a case that does not exist, no abstraction for a second implementation that is not scheduled, no "while I am here" widening. A second implementation is the moment to extract, not before. A `Done when` item that demands a guard for a state no caller reaches is refused at scoping.

## KISS

The simplest structure that passes the criteria and respects the layers. A plain function beats a class with one method, except a use case and a controller, which are classes by ADR 054. A discriminated union (a `sealed interface` in Kotlin and Java) beats a class hierarchy; the backend's sealed refusal exceptions are the one hierarchy, since Java throws only a class (`backend-architecture.md`). A hand-written mapper beats a reflection-based one. Complexity has to buy something the reviewer can name.

## SOLID, with its tests

- **Single responsibility**: a module has one reason to change. Test: can you name what it does without "and". A god file or class fails it; the size limits and caps are in `typescript-style.md`, `kotlin-style.md` and `java-style.md`.
- **Open/closed**: a new review format or refusal is a new data entry or union member, not an edit to a `switch` or `when` in five files. Test: adding a fourth review format touches how many files.
- **Liskov**: an adapter is substitutable for its port in every test the port has. Test: the port's contract test passes against every adapter.
- **Interface segregation**: a port exposes what one use case needs. Test: is any method unused by every caller.
- **Dependency inversion**: the domain declares the port, the app implements it. Test: the leak check and `scripts/mygame-structure-check` in `architecture.md` are empty, `checkModuleBoundaries` in `android-architecture.md` is green, and in the backend the ArchUnit rules of #2822 pass.

## DRY, with its caveat

Duplicate knowledge is a defect: a memory formula written twice diverges. Duplicate code that encodes different knowledge is fine: two mappers that look alike today and will not change together stay apart. Extract on the third occurrence, or on the first when the knowledge is a learning rule.

## Flat control flow

A function reads top to bottom, its happy path at the lowest indentation.

- **Guards first.** Each precondition, refusal and empty case leaves the function at the top; the happy path comes last.
- **A branch that leaves stands alone.** After a branch that returns, throws, breaks or continues, the code that follows sits at the same indentation as the branch, outside any `else`.
- **A two-way choice of a value is one expression.** A single ternary in TypeScript and Java, `if (...) a else b` in Kotlin, on one line when it fits the line width, with no nested choice. An `if` / `else` block whose branches only pick that value collapses into the expression; a choice among more values is a named step with guards, a lookup, or a `switch` / `when`.
- **A closed union is matched exhaustively.** An exhaustive `switch` over `kind` in TypeScript, a `when` over a `sealed interface` in Kotlin, a `switch` expression with no `default` over a sealed type or an enum in Java (`java-style.md`), in place of an `if` chain over the same cases.
- **A named step instead of nesting.** When nesting hides the happy path, the inner block becomes a function named for what it does, and the outer one calls it.
- **Chains stay flat.** `async` / `await` in sequence over nested `.then()` callbacks; a `Result` passes through early returns or a flat pipeline of steps.

## Readability

The goal, in the owner's words: a human with no AI opens a tree and finds where a thing lives, what a file is for and where a new thing goes. Clean Code, Clean and Screaming Architecture, SOLID, names that say the thing, no god files.

- **The reader-first test.** A name, a file's role or a placement that would make a reader hesitate is a defect, not a taste.
- A review treats that hesitation as blocking, never as polish. A minor that hurts legibility is fixed in its own ticket, never dropped.
- The layouts: ADR 052 and ADR 054 for the backend, read in Java by ADR 069, section 2; ADR 056 for Android. This file does not restate them.

## Rebuild, never adapt

A structure that does not fit is replaced. No shims, no adapters over legacy, no `Legacy*` names, no feature flags to keep two paths alive. `architecture.md` defines a shim.

## Rejected

- Speculative generality: generics, plugin systems, event buses without two concrete users.
- Utility dumping grounds (`utils.ts`, `helpers.ts`, `Utils.kt`, `Utils.java`).
- Defensive checks against states the type system already forbids.
- Silent fallbacks: a missing value is an error member, not a default zero.
- Premature performance work not backed by a measurement in the ticket.
