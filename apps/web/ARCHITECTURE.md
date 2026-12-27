# The web on Next.js

The map of `apps/web`. The decision and its reasons are [ADR 070](../../docs/adr/070-the-web-moves-to-next-readable-first.md).

Open the address, and the screen is there: `/` is `src/app/(signed-in)/(today)/`. A name in parentheses groups folders and is not in the address.

## The folders of `src/`

| Folder | What it holds |
|---|---|
| `app/` | One folder per address. `layout.tsx` is the document, `error.tsx` is drawn when the session or the learner could not be read |
| `app/(signed-in)/` | `layout.tsx` reads the player and the learner and draws the shell. `error.tsx` is drawn inside the shell when a screen fails |
| `app/(signed-in)/learn/lessons/` | The words of a lesson. Next.js starts a page over when its address goes from one lesson to the next, but keeps the layout. So what must last, which lessons the player has left and the color, is in `LessonWalkProvider.tsx`, drawn by `layout.tsx` |
| `app/(signed-out)/` | Signing in, signing up and asking for a new password. `layout.tsx` sends a signed-in visitor to `/`. When there is no session, `ForgetLastPlayer.tsx` clears the pages Next.js kept and deletes the voice takes, both of the last player, before a form is drawn |
| `app/reset-password/` | The new password, opened from the mailed link. It is outside `(signed-out)/` because a signed-in visitor may open it too. Its address holds the token, so `referrer` in `page.tsx` tells the browser never to pass that address on |
| `app/verify-email/` | The link of the confirmation mail. It opens with a session or without one, so it is in neither group |
| `account/` | The panel, the form, the confirmation line and the language switch that the account screens share |
| `api/` | The only folder that calls `fetch` |
| `shell/` | What surrounds every signed-in screen: the header, the ring, the navigation bar, and `KeepFresh.tsx`, which reads again when the player comes back |
| `learner/` | What several screens draw or work out from the learner: the next review, the number of a lesson, the start of a lesson that opens its words |
| `voice/` | Listen, record, play |
| `copy/` | The player's language, before and after signing in, and the line for each refusal |
| `time/` | Clocks and countdowns |
| `design-system/` | Tokens, controls, icons. The script in `layout.tsx` puts the picked theme before the first paint. When the first read fails, Next.js draws the document in the browser and that script does not run, so `HoldPickedTheme.tsx` puts it |
| `testing/` | What tests share |

`android-export/`, beside `src/`, writes the colors and the drawings of the Android app.
The web itself never uses it.

Beside the folders, `instrumentation-client.ts` is a file Next.js names. Next.js calls it each time a change of screen starts, and it notes in `shell/screenVisit.ts` that the player left.

## The files of a screen

| File | What it does |
|---|---|
| `page.tsx` | Names the screen for the tab, reads the data and hands it to the screen. Nothing else |
| `<Name>Screen.tsx` | Draws the whole screen from that data |
| `<Name>.tsx` | Draws a piece of it: a card, a row, a button |
| `use<Name>.ts` | What the screen remembers while it is open |
| `<name>Of.ts` | A pure function: data in, what is shown out |
| `loading.tsx` | Shown while `page.tsx` reads |
| `error.tsx` | Shown when the screen fails, with *Try again*. Coming back to the tab tries again too. A screen without one uses the one above it |

A test sits beside the file it covers and has its name.

## The title

The title in the tab is also how a screen reader hears that the screen changed: Next.js announces it, and only when it is a new one. So each `page.tsx` gives its own name in `metadata`, and `app/layout.tsx` adds *· Townword*. `app/titles.test.ts` fails when two addresses share a name.

- **A lesson and a text** read their name in `generateMetadata`, with the same function the page reads with. Next.js sends one request for both when the read succeeds. When a page load cannot read the player or the learner, `app/(signed-in)/layout.tsx` fails too: Next.js draws the document again and asks for the title again, so the read of the lesson or the text is sent twice. A text that fails alone is still asked for once. A link to a lesson or a text that comes into view costs one more read: Next.js prepares the screen before the press, its title included. Without that read the change of screen would be silent. It changes nothing the player has learned, and a text prepared this way does not count as read. When there is nothing to read, or the read fails, the name is Learn's, and the page alone draws what went wrong.
- **The reviews** never read theirs: reading `/reviews` writes.
- **Titles are in English**, also with Spanish help. `<html lang="en">` says so to the screen reader, and the player's language would cost each page one more read.

## The animation

*Study* on Learn turns the card of the lesson into its screen. Both are drawn inside `learn/LessonTransition.tsx`, which gives them the same name, the id of the lesson. When one replaces the other in a single step, the browser moves the first into the second. Nothing else moves: the rest of the page changes at once. The time it takes, and that it takes none under reduced motion, are in `design-system/tailwindTheme.ts`.

If a `loading.tsx` is drawn between the card and the screen, nothing moves. That happened when the code of the lesson was not in the browser yet. So `learn/layout.tsx` imports the page of the lesson: the code a layout imports is loaded with every screen under it, and Learn is one. The same import in `learn/page.tsx` does not help, because Next.js gives each page its own copy of the code. Check again when Next.js is updated: it could start to drop an import that nothing uses.

## A review

`reviews/useReviewWalk.ts` decides which card is on screen. A card stays until the player presses *Next*, so a new read never takes away what was typed, also when that read fails. `useCardKeptUntilLeft.ts` keeps the card while the screen is drawn, because it arrives with a read, not with a press.

- **Check** sends the answer, in `useAnswer.ts`. The verdict comes with the reply, so it is drawn at once, and the reviews are read again behind it.
- **Next** draws the next card from the last read. That read may be older than the answer and still hold the answered card, so `useReviewWalk` leaves out each review it has seen answered. The word and the instant it was due name one review: a word that comes back has a new instant. Only when no other card is left does *Next* wait for the new read.
- **A refusal with a reason**, such as a review already answered on the phone, lets the card go: `leaveOnceReadAgain` reads again and leaves the card in the same transition, so React keeps the card, held as being checked, until the new read is drawn. With no reason, as when the api does not answer, nothing changes and the player can try again.
- **A lesson started since the reviews opened**, on the phone for example, has words the player has not read yet. When its first card is next, the screen sends the player to the lesson instead: `useLessonsStartedMeanwhile.ts`. When the first read failed, no lesson is announced: nothing tells a new one from one already read.

## The copy

A component takes its words from `usePlayerCopy()`. Each line of the catalog belongs to one of two kinds, and asking for it through the other does not compile.

- **`chrome`**: the ordinary words of the screens. With Spanish help they start in Spanish, then show both languages, then only English, as the player learns the words they use.
- **`fixedCopy`**: words the player must always understand, such as why something was refused. With Spanish help they are always in Spanish. The list is `packages/catalog/src/fixedCopyKeys.ts`.

Without Spanish help, both are in English.

Before signing in there is no player, so a component takes its words from `useSignedOutCopy()`: one language, picked with the switch or taken from the browser.

## Where a new thing goes

- Used by one screen: in that screen's folder.
- Used by several screens under one address: in that address's folder.
- Used anywhere else: in the folder named for what it is, such as `voice/` or `design-system/`.

There is no `common`, `utils` or `hooks` folder.

## The data rule

> **The server reads. The browser sends.**

- **To read**, `page.tsx` calls a function of `api/readApi.ts`. A failed read draws `error.tsx`, unless the page catches it because the screen can do without that data.
- **When the thing does not exist**, `page.tsx` returns `learn/NothingToReadScreen.tsx` in place of its own screen. For a text the player has not reached, the read gives `undefined`. A lesson has no read of its own: it is missing from the learner, or has no word to read. A page never calls Next.js's `notFound()`: Next.js would keep that screen until the address changes, even if a new read finds the thing.
- **To send**, a component calls a function of `api/sendApi.ts` through `api/useSend.ts`. When the api accepts, the server reads the screen again, unless the component passes its own next step, such as showing a confirmation. When it refuses, the screen stays and says why. The placement also reads again after a refusal, through `placement/usePlacementSend.ts`, because the api gives no reason. The reviews do it when the refusal has a reason: see *A review*.
- **To open another screen once the api accepts**, as `learner/useStartLesson.ts` does, the hook compares `currentVisit()` before and after the request. When the player left meanwhile, it opens nothing, even if they came back. The address alone does not tell: on a slow network it changes only when the next screen arrives, some time after the press. The server still reads the open screen again, so no screen offers a lesson already started.
- **To use what the api sends back**, such as the verdict of a review, the function returns `SendOutcomeWith` in place of `SendOutcome`, and the component reads `outcome.reply` once it is accepted.
- **To sign in or sign up**, a form uses `app/(signed-out)/useSendThenOpenToday.ts`. When the api accepts, it deletes the takes and loads `/` as a new page, not through the router: Next.js keeps the pages it has shown, and they belong to the previous player.
- **To sign out**, `app/(signed-in)/me/SignOutButton.tsx` deletes the takes at the press. When the api accepts, it loads `/sign-in` as a new page, not through the router: Next.js would keep the player's pages, and Back could show them if the api stopped answering just then.
- **To confirm an email** nobody presses a button: `app/verify-email/useVerifyEmail.ts` sends the token of the link once, when the page opens.
- **To try again** after a failed read, a component uses `api/useTryAgain.ts`. An `error.tsx` also uses `api/useTryAgainOnReturn.ts`, which does the same when the player comes back to the tab: Next.js keeps an error on screen even when `KeepFresh` reads well.

`page.tsx` and `layout.tsx` run on the server. The screen, `loading.tsx` and `error.tsx` start with `'use client'`; the pieces under them do not write it. What only the browser knows, such as the time zone, is drawn after the page opens.

Next.js can draw a screen again from an old read, for example after Back. A countdown therefore takes the time from `time/useServerNow.ts`, never from the `readAt` of its screen.

That clock is set when the signed-in layout is drawn, so the layout must come from a new read. The links of `app/verify-email/`, and the one of `app/reset-password/` that asks for a new link, can lead there with a session open. They therefore have `loadsPage`: the browser opens a new page, not Next.js, which could draw a layout it read minutes ago.
