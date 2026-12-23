---
status: accepted, slice 10 shipped, so going back is no longer the revert of one commit but of the four commits of pull request 3197 (#3184) and then the four of pull request 3192 (#3181), and Today reads /frames on every read (#3070)
date: 2026-12-22
---
# The web moves to Next.js, readable by a person first

## Context

On 2026-12-22 the owner reopened the move of `apps/web` to Next.js,
closed on 2026-12-03 (#2386). The goal, in this order:

1. A person can read, change and grow the code with no AI.
2. The code follows Next.js's good practices.
3. The web feels fluid.

When 1 and 2 disagree, 1 wins, and this ADR says where.

What makes today's web hard to read, checked on trunk at `60b8de9d8`:

- **A screen is spread over many folders.** `src` has 21 folders. The
  text screen is a route in `routes/_signedIn/` and six files in
  `lessons/`.
- **Each read is written by hand.** Seven hooks read the api inside a
  `useEffect` and keep their own loading, refused and read states. Five
  routes then repeat a `switch` over them.
- **`useLearner.ts` does six jobs in 170 lines**: the read, the retry,
  the read on focus, the read at the next due review, the clock, and
  the count of newly learned words.
- **The browser waits three times in a row.** It asks for the session,
  then for the learner, then for what the screen needs. No signed-in
  screen is drawn on the server (`ssr: false` in `_signedIn.tsx`).

## What the owner decided, 2026-12-22

1. **Next.js**, not the same shape on TanStack Start: its conventions
   are known outside this repo.
2. **A screen lives beside its page**, not in a feature folder outside
   `app/`: the address finds the code.
3. **The screens move as they are**, not redrawn first as Android's path
   (ADR 068): a known screen shows whether the move broke something.

## What it costs, what the learner gains

- **Cost**: 10 pull requests, 120 files placed or written again, 43
  route tests set up again, and no new feature on the web meanwhile.
- **Gain, the first load**: the browser makes one trip instead of three
  in a row. The server makes the reads together, beside the api.
- **The same, a tab change**: with `prefetch`, a nearly empty Learn
  opened in about 60 ms with no new read. Other links wait for the
  server and show `loading.tsx`.
- **Worse**: coming back to the tab reads the whole screen again, and
  the tabs it prefetches. On a text that was eight requests to the api;
  today it is one. On Today it is seven, counted in slice 2, and would
  be five without `prefetch`.

The learner gains a faster start and nothing else. This is work for the
person who reads the code.

## What TanStack Start could do as well

Almost all of it. It has loaders on the server, `pendingComponent`,
`errorComponent`, `notFoundComponent` and typed links; today's web uses
none of the first four. **Most of the readability comes from the new
shape, not from Next.js.** Staying would keep the router and the test
setup, so it would cost clearly less.

What only Next.js gives is a convention known outside this repo. A
person who knows Next.js knows what `page.tsx` and `loading.tsx` are
before opening them.

## Decision

### 1. The map

One folder per address. Open the address, and the screen is there.

```
apps/web/src/
  app/
    layout.tsx                 the document: <html>, the font, the theme
    error.tsx                  the session or the learner could not be read
    (signed-in)/
      layout.tsx               reads the player and the learner, draws the shell
      error.tsx                a read failed in a screen with no error.tsx of its own
      (today)/                 /
      learn/                   /learn
      learn/texts/[textId]/    /learn/texts/...
      learn/lessons/[lessonId]/
      reviews/  placement/  me/
    (signed-out)/
      sign-in/  sign-up/  forgot-password/
    reset-password/  verify-email/
  api/             the only folder that calls fetch
  account/         the panel and the form of the screens before signing in
  shell/           the header, the ring, the navigation bar
  learner/         what several screens work out from the learner
  voice/           listen, record, play
  copy/            the player's language
  time/            clocks and countdowns
  design-system/   tokens, controls, icons
  testing/         what tests share
```

A name in parentheses groups folders and is not in the address.

A screen's folder holds these files and no other kind:

| File | What it is for |
|---|---|
| `page.tsx` | Reads the data and hands it to the screen. Nothing else. |
| `<Name>Screen.tsx` | Draws the whole screen from that data. |
| `<Name>.tsx` | A piece of the screen: a card, a row, a button. |
| `use<Name>.ts` | What the screen remembers while it is open. |
| `<name>Of.ts` | A pure function: data in, what is shown out. |
| `loading.tsx` | Shown while `page.tsx` reads. |
| `error.tsx` | Shown when the read fails, with *Try again*. |

**Where a new thing goes.** Used by one screen: in that screen's folder.
Used by screens under one address: in that address's folder, such as
`learn/`. Used anywhere else: in the folder named for what it is
(`learner/`, `voice/`, `design-system/`). There is no `common`, `utils`
or `hooks` folder.

This is Android's map in the web's words: ADR 056 also puts a screen's
files together and lets the end of the name say the role.

### 2. The data rule

> **The server reads. The browser sends.**

- **To read**, `page.tsx` calls a function of `api/readApi.ts`:
  `const text = await readText(textId)`. That file passes on the
  player's cookie, checks the answer against the schema of
  `packages/contracts`, and goes to `/sign-in` on a 401. A failed read
  throws, and `error.tsx` is drawn. A page may catch the failure of a
  read the screen can do without: on Today, failed frames show their
  own *Try again* and a failed placement hides its offer, while the
  rest of the screen stays.
- **To send**, a button calls a function of `api/sendApi.ts` through
  `useSend`. The browser posts to `/api/...`, as today. When the api
  accepts, `router.refresh()` makes the server read the screen again.
  Signing in and signing up open `/` as a new page instead, because the
  pages Next.js kept belong to the previous player. Asking for a new
  password and setting it show a confirmation instead.
  When it refuses or does not answer, nothing is read again: the screen,
  the typed text and the reason stay.
- **The api's address** is in one file, `api/apiUrl.ts`. The reads and
  the `/api/*` rewrite, which moves from `vercel.json` to
  `next.config.ts`, both take it from there.

The api stays the only source of truth. Next.js adds no endpoint, no
cache and no rule of its own.

Sends stay in the browser because sign-in needs the api's `Set-Cookie`
to reach it.

**One thing to know about the session.** The api renews the 30-day
cookie on every request (`requirePlayer.ts`), but a page cannot pass the
new one on: **a server read does not renew the browser's cookie**. Every
send does, and so does coming back to the tab (section 4). A player who
does neither for 30 days signs in again.

### 3. Server or client

> **`page.tsx` and `layout.tsx` run on the server. Everything they draw
> is a client component.**

So `<Name>Screen.tsx`, `loading.tsx`, `error.tsx` and the few providers
and shell parts a layout draws start with `'use client'`. The pieces
under them do not write it. Nobody has to think about it for each
component.

A client component is still drawn on the server for the first load, so
the text is in the first HTML. But the server does not know the
player's time zone, saved language or voices. **What only the browser
knows is drawn after the page opens.**

**The first load is blank until the reads answer.** The layout itself
reads, so no `loading.tsx` can show yet. In the test the first byte came
at 0.25 s with an api that answers in 150 ms, and at 1.02 s with one that
takes a second. Today the page is blank until the session is read, and
then shows the loading dots.

### 4. What replaces `useLearner.ts`

| Today | Tomorrow |
|---|---|
| The read and its states | `await readLearner()`, `loading.tsx`, `error.tsx` |
| Handing the learner to every screen | Dropped. Each page asks for it; Next.js sends one request, not two |
| Read again on focus and at the next due review | `shell/KeepFresh.tsx`, once, in the layout |
| The ticking clock | `time/ServerClockProvider.tsx`, in the layout, measures how far ahead the server is once per read. `time/useServerNow.ts` ticks from it, used only by the line that shows a countdown |
| Putting late answers in order | Dropped. The browser no longer keeps answers of its own |
| Which words were learned since the last read: the ring moves and a line is spoken | Kept. `shell/useRetainedRise.ts`, 15 lines, in the shell, holds the last learner and compares |
| Retry every 60 seconds | Dropped. *Try again*, or coming back to the tab |

`KeepFresh` asks the api one small question before it refreshes. Tested
without it: with the api down, coming back to the tab replaced the
screen with an error, and with no network it opened the browser's
offline page. With the question, the screen stayed in both cases.

**An error and *Nothing to read* recover on coming back to the tab too**
(#3157). `KeepFresh` alone cannot do it: Next.js keeps an `error.tsx` or
a `not-found.tsx` on screen until the address changes, even after a new
read succeeds.

- Each `error.tsx` tries again by itself when the player comes back,
  through `api/useTryAgainOnReturn.ts`. With the api down, the error and the
  focus stay as they were.
- A text or a lesson that cannot be read yet returns
  `learn/NothingToReadScreen.tsx` as its screen. No page calls
  `notFound()`.

**The ring and the due count can lag.** They live in the layout, and
opening another screen reads only that screen, not the layout. Three
things read both again: a send the api accepts, the next due review, and
coming back to the tab. What stays late is study done on the phone while
this tab is in front.

### 5. Kept, moved, deleted

`apps/web/src` has 263 files that are not tests:

- **119 are copied**: the design system and tokens (62), voice (33),
  time (13), copy (5), focus (2), and four files of `art/` and
  `design/android/` that components use. Two clock files are then
  deleted, `LoadingSkeleton.tsx` gets shorter, and three link components
  change their link.
- **24 leave `src/`** for `apps/web/android-export/`: they only write
  Android's tokens and drawings.
- **120 are the screens, their hooks and the api client.** The
  components are moved, and the reading code is written again. All
  seven reading hooks and the two layout contexts are deleted.

`packages/contracts`, `packages/catalog` and `apps/api` do not change.

**The tests are the largest cost.** 43 route tests, 9,387 of the suite's
14,199 lines, draw the whole app through TanStack's router. Their cases
stay and their setup is written again: a test calls `await TodayPage()`
as a function, with a fake `fetch`. Three such tests passed: an accepted
send, a refused one, and a second try after a refusal. They are in the
prototype's `apps/web-next/check/today.test.tsx`. The refresh itself
needs a real browser, so each slice also shows its screen working in
one.

### 6. The version, the host and the gate

- **Next.js 16.5.3**, published 2026-12-17. pnpm refuses a version
  younger than one day; this one has five. 16.5.2 is the first 16.x
  with the December security fixes. React stays at 19.3.0 and
  TypeScript at 7.0.2; both built.
- **The same Vercel project**, `mygame-web`, in `iad1` beside the api.
  `vercel.json` gains `"framework": "nextjs"`.
- **The gate keeps its command.** The web's `typecheck` becomes
  `next typegen && tsc --noEmit`.
- **`scripts/mygame-structure-check` covers `apps/web-next` from slice
  1.** It gains two checks: `fetch(` only in `api/`, and no
  `'use client'` in a `page.tsx` or a `layout.tsx`. Biome gives the new
  app the backend's limits, 250 lines a file and 50 a function (ADR 052).
- **CI builds the new app from slice 1.** Its gate job already runs
  `pnpm -r build`, which will include it. The `vercel` job gains a second
  build, for `apps/web-next`, with the root folder changed only in the
  runner's copy of the settings. `vercel build` was **not run** for this
  ADR, so slice 1 is where it is first tested.

### 7. The order

The new app grows in `apps/web-next`, beside the old one. Production
stays on `apps/web`, which takes only urgent fixes. No app ever holds
both frameworks. The last slice deletes the old folder and gives its
name to the new one. To go back, revert that one commit. Until then
`tokens.ts` exists twice, and `apps/web`'s copy is the source.

| | Slice | Size |
|---|---|---|
| 1 | The empty app: config, document, `api/`, the 119 copied files, CI and the structure check | L, mostly copies |
| 2 | **Today, whole**, with the shell. The model. **The owner reads it before slice 3** | M, about 30 files |
| 3 | Sign in, sign up, password reset, email verification. **Then the trial deploy** | M, about 20 |
| 4 | Learn, the list of lessons | S, about 10 |
| 5 | A text | S, 4 |
| 6 | A lesson's words | M, about 12 |
| 7 | Reviews | L, about 15 |
| 8 | Placement | S, about 7 |
| 9 | Me: the language and the theme | S, about 9 |
| 10 | The switch: delete `apps/web`, rename, move the Android writers, change CI and the docs | M |

Slices 3 to 9 do not wait for each other. Today goes first because it
holds every pattern: a read, a send, a countdown and a failure.

**The risk of the switch** is the cookie. Without a trial, the first page
to read with a real cookie on Vercel would be in production. So after
slice 3, `apps/web-next` is deployed once as a
[preview](https://vercel.com/docs/deployments/environments): its own
address, with the production domain untouched. The owner signs in there
and opens Today. That proves the whole path: the api sets the cookie
through the rewrite, and the page passes it back. It uses the real api
and the real account. Slice 10 waits for it, and repeats it with every
screen. The owner approves each deploy and any Vercel setting it needs.

Slice 6 has one known trap: `placeSilhouetteOf.ts` imports seven
drawings with `?raw`, which only Vite understands.

## One screen, before and after

The screen of a text, `/learn/texts/$textId`. The *before* is trunk's
code. The *after* was built with Next.js 16.5.3 outside the repo, in a
prototype that slices 1 and 2 start from. It uses copies of our packages
and our strict `tsconfig.base.json`, and was opened in a browser over a
fake api.

| | Screens that use it | Before | After |
|---|---|---|---|
| **This screen's own files** | 1 | **125 lines**, 3 files | **67 lines**, 4 files |
| The message when a read fails | 2 | 21 | 14 |
| *Nothing to read* | 2 | 21 | 22 |
| The title *Learn* | 2 | 25, 2 files | 15 |
| The loading blocks | 6 | 121 | 86 |
| **Shared, in all** | | **188 lines**, 5 files | **137 lines**, 4 files |

The api client is left out: today's holds 20 calls and the example's
only 8. **So the screen's own code is about half, and the shared code
about a quarter less.** The screen's own files are one more, and the
shared ones one fewer.

The screen looks the same. Three things behave differently:

- The loading blocks no longer stay for at least 250 ms once shown.
- When the session has expired, a read goes to `/sign-in`. Today the
  screen says the read failed.
- Coming back to the tab reads the text again. Today only the learner is
  read again.

<details>
<summary><b>Before</b>: the route, the hook, the screen, and four shared files</summary>

`routes/_signedIn/learn.texts.$textId.tsx`

```tsx
import { createFileRoute } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import type { TextRead } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { LessonsColumnTitled } from '../../lessons/LessonsColumnTitled'
import { LessonsReadFailed } from '../../lessons/LessonsReadFailed'
import { LessonsTextScreen } from '../../lessons/LessonsTextScreen'
import { LessonsTitled } from '../../lessons/LessonsTitled'
import { NothingToRead } from '../../lessons/NothingToRead'
import { type OpenTextHandle, useOpenText } from '../../lessons/useOpenText'

function TextPage({ read }: { readonly read: TextRead }): ReactElement {
  switch (read.kind) {
    case 'notOpen':
      return <NothingToRead />
    case 'open':
      return <LessonsTextScreen key={read.text.id} text={read.text} />
    default: {
      const unreachable: never = read
      return unreachable
    }
  }
}

const textSkeletonGroups: LoadingSkeletonProps['groups'] = [['control', 'place-card', 'action']]

function TextAnswer({ text }: { readonly text: OpenTextHandle }): ReactElement | null {
  const { state, reread } = text
  switch (state.kind) {
    case 'loading':
      return null
    case 'refused':
      return (
        <LessonsTitled>
          <LessonsReadFailed refusal={state.refusal} onRetry={reread} />
        </LessonsTitled>
      )
    case 'read':
      return <TextPage read={state.read} />
    default: {
      const unreachable: never = state
      return unreachable
    }
  }
}

function TextRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const { textId } = Route.useParams()
  const text = useOpenText(apiClient, textId)
  const copy = usePlayerCopy()
  return (
    <LoadingSkeleton
      isLoading={text.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.lessonsLoading())}
      groups={textSkeletonGroups}
      Frame={LessonsColumnTitled}
    >
      <TextAnswer text={text} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/learn/texts/$textId')({
  component: TextRoute,
})
```

`lessons/useOpenText.ts`

```tsx
import { useCallback, useEffect, useState } from 'react'
import type { ApiClient, ApiRefusal, TextRead } from '../api/apiClient'

export type OpenTextState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | { readonly kind: 'read'; readonly read: TextRead }

export interface OpenTextHandle {
  readonly state: OpenTextState
  readonly reread: () => void
}

export function useOpenText(apiClient: ApiClient, textId: string): OpenTextHandle {
  const [state, setState] = useState<OpenTextState>({ kind: 'loading' })

  const reread = useCallback((): void => {
    void apiClient.text(textId).then((outcome) => {
      setState(
        outcome.ok
          ? { kind: 'read', read: outcome.value }
          : { kind: 'refused', refusal: outcome.refusal },
      )
    })
  }, [apiClient, textId])

  useEffect(() => {
    reread()
  }, [reread])

  return { state, reread }
}
```

`lessons/LessonsTextScreen.tsx`

```tsx
import type { OpenText } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { VoicedSentences } from '../voice/VoicedSentences'

export interface LessonsTextScreenProps {
  readonly text: OpenText
}

export function LessonsTextScreen({ text }: LessonsTextScreenProps): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <div className="mx-auto flex w-full max-w-form flex-col gap-4">
      <h1 id={titleId} lang="en" className="m-0 font-sans text-title text-ink">
        {text.title}
      </h1>
      <VoicedSentences sentences={text.sentences} labelledBy={titleId} />
      <ButtonLink tone="door" to="/learn">
        <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
      </ButtonLink>
    </div>
  )
}
```

`lessons/LessonsReadFailed.tsx`

```tsx
import type { ReactElement } from 'react'
import type { ApiRefusal } from '../api/apiClient'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ReadFailed } from '../design-system/ReadFailed'
import { refusalLineOf } from '../refusals/refusalLineOf'

interface LessonsReadFailedProps {
  readonly refusal: ApiRefusal
  readonly onRetry: () => void
}

export function LessonsReadFailed({ refusal, onRetry }: LessonsReadFailedProps): ReactElement {
  const copy = usePlayerCopy()
  return (
    <ReadFailed
      message={copy.fixedCopy((catalog) => refusalLineOf(catalog, refusal))}
      retryLabel={copy.chrome((catalog) => catalog.lessonsTryAgain())}
      onRetry={onRetry}
    />
  )
}
```

`lessons/NothingToRead.tsx`

```tsx
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { LessonsTitled } from './LessonsTitled'

export function NothingToRead(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <LessonsTitled>
      <div className="flex max-w-form flex-col gap-3 rounded-md bg-surface-raised p-5">
        <p className="m-0 font-sans text-body text-ink">
          <LabelText label={chrome((catalog) => catalog.lessonsLessonNothingToRead())} />
        </p>
        <ButtonLink tone="door" to="/learn">
          <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
        </ButtonLink>
      </div>
    </LessonsTitled>
  )
}
```

`lessons/LessonsTitled.tsx`

```tsx
import type { ReactElement, ReactNode } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { LabelText } from '../design-system/LabelText'

export function LessonsTitled({ children }: { readonly children: ReactNode }): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <div className="flex flex-col gap-4">
      <h1 className="m-0 font-sans text-display text-ink">
        <LabelText label={chrome((catalog) => catalog.shellNavigationLearn())} />
      </h1>
      {children}
    </div>
  )
}
```

`lessons/LessonsColumnTitled.tsx`

```tsx
import type { ReactElement, ReactNode } from 'react'
import { LessonsTitled } from './LessonsTitled'

export function LessonsColumnTitled({ children }: { readonly children: ReactNode }): ReactElement {
  return (
    <div className="mx-auto w-full max-w-form">
      <LessonsTitled>{children}</LessonsTitled>
    </div>
  )
}
```

`design-system/LoadingSkeleton.tsx`, 121 lines, is on trunk.

</details>

### After

`app/(signed-in)/learn/texts/[textId]/page.tsx`

```tsx
import type { ReactElement } from 'react'
import { readText } from '@/api/readApi'
import { NothingToReadScreen } from '../../NothingToReadScreen'
import { TextScreen } from './TextScreen'

export default async function TextPage({
  params,
}: PageProps<'/learn/texts/[textId]'>): Promise<ReactElement> {
  const { textId } = await params
  const text = await readText(textId)
  if (text === undefined) {
    return <NothingToReadScreen />
  }
  return <TextScreen text={text} />
}
```

`app/(signed-in)/learn/texts/[textId]/TextScreen.tsx`

```tsx
'use client'
import type { OpenText } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import { VoicedSentences } from '@/voice/VoicedSentences'

export function TextScreen({ text }: { readonly text: OpenText }): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <div className="flex flex-col gap-4">
      <h1 id={titleId} lang="en" className="m-0 font-sans text-title text-ink">
        {text.title}
      </h1>
      <VoicedSentences sentences={text.sentences} labelledBy={titleId} />
      <ButtonLink tone="door" href="/learn">
        <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
      </ButtonLink>
    </div>
  )
}
```

`app/(signed-in)/learn/texts/[textId]/loading.tsx`

```tsx
'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LoadingSkeleton } from '@/design-system/LoadingSkeleton'
import { LearnTitled } from '../../LearnTitled'

export default function TextLoading(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <LearnTitled>
      <LoadingSkeleton
        line={chrome((catalog) => catalog.lessonsLoading())}
        groups={[['control', 'place-card', 'action']]}
      />
    </LearnTitled>
  )
}
```

`app/(signed-in)/learn/texts/[textId]/error.tsx`

```tsx
'use client'
import type { ReactElement } from 'react'
import { LearnReadFailed } from '../../LearnReadFailed'
import { LearnTitled } from '../../LearnTitled'

export default function TextFailed({ retry }: { readonly retry: () => void }): ReactElement {
  return (
    <LearnTitled>
      <LearnReadFailed retry={retry} />
    </LearnTitled>
  )
}
```

`api/readApi.ts`, the two helpers every read uses, and this read

```ts
async function ask(path: string): Promise<Response> {
  const playerCookies = await cookies()
  return fetch(`${apiUrl}${path}`, { headers: { cookie: playerCookies.toString() } })
}

async function readBody(response: Response, path: string): Promise<unknown> {
  if (response.status === 401) {
    redirect('/sign-in')
  }
  if (!response.ok) {
    throw new Error(`the api answered ${response.status} to ${path}`)
  }
  return response.json()
}

export async function readText(textId: string): Promise<OpenText | undefined> {
  const path = `/texts/${encodeURIComponent(textId)}`
  const response = await ask(path)
  if (response.status === 404) {
    return undefined
  }
  return OpenTextSchema.parse(await readBody(response, path))
}
```

<details>
<summary>The files it shares</summary>

`app/(signed-in)/learn/NothingToReadScreen.tsx`

```tsx
'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import { LearnTitled } from './LearnTitled'

export function NothingToReadScreen(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <LearnTitled>
      <div className="flex max-w-form flex-col gap-3 rounded-md bg-surface-raised p-5">
        <p className="m-0 font-sans text-body text-ink">
          <LabelText label={chrome((catalog) => catalog.lessonsLessonNothingToRead())} />
        </p>
        <ButtonLink tone="door" href="/learn">
          <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
        </ButtonLink>
      </div>
    </LearnTitled>
  )
}
```

`app/(signed-in)/learn/LearnReadFailed.tsx`

```tsx
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'

export function LearnReadFailed({ retry }: { readonly retry: () => void }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  return (
    <ReadFailed
      message={fixedCopy((catalog) => catalog.refusalUnexpected())}
      retryLabel={chrome((catalog) => catalog.lessonsTryAgain())}
      onRetry={retry}
    />
  )
}
```

`app/(signed-in)/learn/LearnTitled.tsx`

```tsx
import type { ReactElement, ReactNode } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'

export function LearnTitled({ children }: { readonly children: ReactNode }): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <div className="flex flex-col gap-4">
      <h1 className="m-0 font-sans text-display text-ink">
        <LabelText label={chrome((catalog) => catalog.shellNavigationLearn())} />
      </h1>
      {children}
    </div>
  )
}
```

`design-system/LoadingSkeleton.tsx`

```tsx
import { type ReactElement, useEffect, useState } from 'react'
import { numberBefore } from '../design/android/numberBefore'
import { durations } from '../design/tokens'
import type { Label } from './Label'
import { LabelText } from './LabelText'
import { WorkingDots } from './WorkingDots'

export type SkeletonBlock = 'control' | 'secondary' | 'action' | 'thumbnail' | 'place-card'

export interface LoadingSkeletonProps {
  readonly line: Label
  readonly groups: ReadonlyArray<ReadonlyArray<SkeletonBlock>>
}

const revealMs = numberBefore('ms', durations.reveal)

const blockHeightClasses: Readonly<Record<SkeletonBlock, string>> = {
  control: 'min-h-control',
  secondary: 'min-h-secondary',
  action: 'min-h-action',
  thumbnail: 'size-thumbnail',
  'place-card': 'size-place-card',
}

function useIsRevealed(): boolean {
  const [isRevealed, setIsRevealed] = useState(false)

  useEffect(() => {
    const reveal = setTimeout(() => setIsRevealed(true), revealMs)
    return () => clearTimeout(reveal)
  }, [])

  return isRevealed
}

function SkeletonBlocks({
  groups,
}: {
  readonly groups: LoadingSkeletonProps['groups']
}): ReactElement {
  const columnsClass = groups.length > 1 ? 'lg:grid-cols-2' : ''
  return (
    <div aria-hidden="true" className={`grid items-start gap-6 ${columnsClass}`}>
      {groups.map((blocks, groupIndex) => (
        // biome-ignore lint/suspicious/noArrayIndexKey: a fixed shape that never reorders
        <div key={groupIndex} className="flex min-w-0 flex-col gap-6">
          {blocks.map((block, blockIndex) => (
            <div
              // biome-ignore lint/suspicious/noArrayIndexKey: a fixed shape that never reorders
              key={blockIndex}
              data-skeleton-block=""
              className={`w-full rounded-lg bg-surface-sunken motion-safe:animate-skeleton-pulse ${blockHeightClasses[block]}`}
            />
          ))}
        </div>
      ))}
    </div>
  )
}

function LoadingLine({
  line,
  isDrawn,
}: {
  readonly line: Label
  readonly isDrawn: boolean
}): ReactElement {
  return (
    <div className="flex items-start gap-2 text-ink-muted">
      <WorkingDots />
      <p role="status" className={isDrawn ? 'm-0 min-w-0 font-sans text-caption' : 'sr-only'}>
        <LabelText label={line} />
      </p>
    </div>
  )
}

export function LoadingSkeleton({ line, groups }: LoadingSkeletonProps): ReactElement {
  const isRevealed = useIsRevealed()
  return (
    <section aria-busy="true" className="flex flex-col gap-6">
      <LoadingLine line={line} isDrawn={isRevealed} />
      {isRevealed && <SkeletonBlocks groups={groups} />}
    </section>
  )
}
```

</details>

### Sending, once for the whole app

Today five hooks each write their own "one at a time" guard. This
replaces it:

`api/useSend.ts`

```ts
import { useRouter } from 'next/navigation'
import { useRef, useState, useTransition } from 'react'
import type { SendOutcome } from './sendApi'

export interface Send {
  readonly isSending: boolean
  readonly outcome: SendOutcome | undefined
  readonly send: () => void
}

export function useSend(request: () => Promise<SendOutcome>, onAccepted?: () => void): Send {
  const router = useRouter()
  const [isWaiting, setIsWaiting] = useState(false)
  const [isReadingAgain, startReadingAgain] = useTransition()
  const [outcome, setOutcome] = useState<SendOutcome>()
  const isRequestInFlight = useRef(false)

  const readScreenAgain = (): void => startReadingAgain(() => router.refresh())
  const goOn = onAccepted ?? readScreenAgain

  const send = async (): Promise<void> => {
    if (isRequestInFlight.current) {
      return
    }
    isRequestInFlight.current = true
    setIsWaiting(true)
    setOutcome(undefined)
    const answered = await request()
    isRequestInFlight.current = false
    setIsWaiting(false)
    setOutcome(answered)
    if (answered.kind === 'accepted') {
      goOn()
    }
  }

  return { isSending: isWaiting || isReadingAgain, outcome, send: () => void send() }
}
```

The wait for the api is plain state, not a transition: React holds every
later transition until an async one ends, and Next.js opens links in
transitions, so a tab would not answer while the api is slow.

A button that needs only "done" says:

```tsx
const { isSending, outcome, send } = useSend(() => startLesson(lessonId))
```

and hands `send` to `onClick`. `outcome` says whether the api accepted or refused, and why.

Signing in does not read the screen again. It opens `/` as a new page, so it passes what comes next (`app/(signed-out)/useSendThenOpenToday.ts`):

```tsx
useSend(requestAndDeleteTakes, openToday)
```

A review needs what the api sends back, the verdict. Its send returns
`SendOutcomeWith<ReviewAnswer>`: once accepted, the verdict is in
`outcome.reply`.

The screen keeps the answered card and its verdict until *Next*, while
the server reads the due reviews and the learner again. Tested in the
browser with the prototype's `useSend`, which took the request in `send`
and handed over the answer:

- An accepted answer showed its verdict before the new read ended, and
  the ring and the spoken line moved.
- With the api down, with a refusal and with no network, the typed text
  and the reason stayed, and nothing was read again.
- A second try cleared the old reason while it waited.
- A double click sent one request.

## Next.js's practices

Read on nextjs.org on 2026-12-22.

<details>
<summary><b>Taken</b>: nine, each with its source</summary>

| Practice | Source |
|---|---|
| Read in an `async` page with `fetch` | [Fetching data](https://nextjs.org/docs/app/getting-started/fetching-data) |
| Keep calling an existing api from the server | [Data security](https://nextjs.org/docs/app/guides/data-security) |
| Ask for several things at once with `Promise.all` | [Fetching data](https://nextjs.org/docs/app/getting-started/fetching-data) |
| `loading` and `error` files | [loading](https://nextjs.org/docs/app/api-reference/file-conventions/loading), [error](https://nextjs.org/docs/app/api-reference/file-conventions/error) |
| A screen's files beside its page | [Project structure](https://nextjs.org/docs/app/getting-started/project-structure) |
| `server-only`, so a read cannot reach the browser | [Server and Client Components](https://nextjs.org/docs/app/getting-started/server-and-client-components) |
| `prefetch` on the three tabs | [Link](https://nextjs.org/docs/app/api-reference/components/link) |
| `typedRoutes`: a wrong address does not compile | [typedRoutes](https://nextjs.org/docs/app/api-reference/config/next-config-js/typedRoutes) |
| The font served from our own domain | [Fonts](https://nextjs.org/docs/app/getting-started/fonts) |

</details>

**Refused**

| Practice | Why |
|---|---|
| `'use client'` only on the small interactive parts ([source](https://nextjs.org/docs/app/getting-started/server-and-client-components)) | **Readability.** Outside the routes and the design system, 53 of 62 `.tsx` files already use a hook or pass a handler. Marking them one by one is a question on every file. The cost: the browser downloads the drawing code, as it does today |
| Server Actions to send ([source](https://nextjs.org/docs/app/getting-started/mutating-data)) | **Readability.** Each would be a second public endpoint in front of the api's own, and sign-in would copy cookies by hand |
| Several `<Suspense>` parts in one page ([source](https://nextjs.org/docs/app/getting-started/fetching-data)) | **Readability.** One screen, one loading state. The cost: a page waits for its slowest read |
| Cache Components ([source](https://nextjs.org/docs/app/api-reference/config/next-config-js/cacheComponents)) | Every screen belongs to one player, so there is little to cache |
| `proxy.ts` to check the session ([source](https://nextjs.org/docs/app/guides/authentication)) | The api checks it on every read |

## What this would change

Nothing below is edited by this ADR. Slice 10 edits it.

<details>
<summary>Eleven places: four ADRs, three lines of <code>CLAUDE.md</code>, <code>apps/web/CLAUDE.md</code> and three rules files</summary>

| Where | It says | It would say |
|---|---|---|
| ADR 031, *Two Vercel projects* | framework TanStack Start; the web builds through Nitro; the rewrite is in `vercel.json` | Next.js; `next build`, with no Nitro and no `NITRO_PRESET` in `ci.yml` and `deploy.yml`; the rewrite is in `next.config.ts` |
| ADR 034, line 27 | the existing TanStack Start client | the Next.js client (ADR 070) |
| ADR 061, lines 11 to 13 | on TanStack Start; the move not planned | a note: moved by ADR 070. Its shell and look stand |
| ADR 068, section 14 | the web stays parked | the web moves to Next.js; its shell stays |
| `CLAUDE.md`, line 28 | `apps/web` — TanStack Start | Next.js, with the data rule |
| `CLAUDE.md`, line 79 | Web: TanStack Start | Web: Next.js |
| `CLAUDE.md`, line 93 | the `vercel` job catches the web's Nitro output | it catches the web's Next.js build |
| `apps/web/CLAUDE.md` | Vite, Nitro and router traps | rewritten |
| `.claude/rules/architecture.md`, line 99 | a route or a hook owns the data | the server reads, the browser sends |
| `.claude/rules/typescript-style.md`, lines 27 and 61 | named exports only; the web route's name | default exports in the files Next.js names; `page.tsx` |
| `.claude/rules/github-workflows.md`, lines 24 and 31 | Nitro's Vercel output; `NITRO_PRESET=vercel` | the Next.js build; no preset |

</details>

The map of section 1 becomes `apps/web/ARCHITECTURE.md`, as Android has.

## References

- #3123, #2386, #1745. The audit in #1745 is older than ADR 063; every
  count here was taken again on trunk.
- ADR 001, 005, 031, 034, 052, 056, 061, 063, 068.
- [Next.js security release, 2026-12-15](https://nextjs.org/blog/december-2026-security-release);
  [`minimumReleaseAge`](https://pnpm.io/settings/dependency-resolution#minimumreleaseage),
  1440 minutes by default; `npm view next time`; Vercel's
  [`framework`](https://vercel.com/docs/project-configuration/vercel-json#framework).
  All read 2026-12-22.
