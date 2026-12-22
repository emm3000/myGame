# The web on Next.js

The map of `apps/web-next`. The decision and its reasons are [ADR 070](../../docs/adr/070-the-web-moves-to-next-readable-first.md).

Open the address, and the screen is there: `/` is `src/app/(signed-in)/(today)/`. A name in parentheses groups folders and is not in the address.

## The folders of `src/`

| Folder | What it holds |
|---|---|
| `app/` | One folder per address. `layout.tsx` is the document, `error.tsx` is drawn when the session or the learner could not be read |
| `app/(signed-in)/` | `layout.tsx` reads the player and the learner and draws the shell. `error.tsx` is drawn inside the shell when a screen fails |
| `api/` | The only folder that calls `fetch` |
| `shell/` | What surrounds every signed-in screen: the header, the ring, the navigation bar, and `KeepFresh.tsx`, which reads again when the player comes back |
| `voice/` | Listen, record, play |
| `copy/` | The player's language |
| `time/` | Clocks and countdowns |
| `design-system/` | Tokens, controls, icons |
| `testing/` | What tests share |

## The files of a screen

| File | What it does |
|---|---|
| `page.tsx` | Reads the data and hands it to the screen. Nothing else |
| `<Name>Screen.tsx` | Draws the whole screen from that data |
| `<Name>.tsx` | Draws a piece of it: a card, a row, a button |
| `use<Name>.ts` | What the screen remembers while it is open |
| `<name>Of.ts` | A pure function: data in, what is shown out |
| `loading.tsx` | Shown while `page.tsx` reads |
| `error.tsx` | Shown when the screen fails, with *Try again*. A screen without one uses the one above it |
| `not-found.tsx` | Shown when the thing does not exist |

A test sits beside the file it covers and has its name.

## Where a new thing goes

- Used by one screen: in that screen's folder.
- Used by several screens under one address: in that address's folder.
- Used anywhere else: in the folder named for what it is, such as `voice/` or `design-system/`.

There is no `common`, `utils` or `hooks` folder.

## The data rule

> **The server reads. The browser sends.**

- **To read**, `page.tsx` calls a function of `api/readApi.ts`. A failed read draws `error.tsx`, unless the page catches it because the screen can do without that data.
- **To send**, a component calls a function of `api/sendApi.ts` through `api/useSend.ts`. When the api accepts, the server reads the screen again. When it refuses, the screen stays and says why.
- **To try again** after a failed read, a component uses `api/useTryAgain.ts`.

`page.tsx` and `layout.tsx` run on the server. The screen, `loading.tsx` and `error.tsx` start with `'use client'`; the pieces under them do not write it. What only the browser knows, such as the time zone, is drawn after the page opens.
