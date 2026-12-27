---
status: accepted, the pick of the browser's voice and its rate amended 2026-12-08, the Town tab removed by ADR 063, the web's shell kept while Android leaves it, and a new place for the voice on the phone alone, decided by ADR 068, the web moved from TanStack Start to Next.js by ADR 070, its shell and look standing
date: 2026-12-03
---
# The web takes Android's shell and look

## Context

On 2026-12-03 the owner reopened the web client, parked since
mid-November (ADR 047, *One source while the web is parked*), and asked
for it to be brought to what the Android client ships, on TanStack
Start (#2414; the move to another framework, #2386, was closed as not
planned). The web still draws ADR 043's town home, a Report
screen and a status line. ADR 047 and ADR 050 each left the web for a
ticket of its own, ADR 057 left it parked, and ADR 046 and ADR 060
were written for the phone. This ADR says what the web takes from
each, and in which order, so the web's slices can be ticketed.

One goal rules every call below. The owner wants to come out able to
use American English in a job interview and in daily talk (ADR 060).

What trunk holds, checked at `87a15c717`:

- **The web's shell has no bar.** `_signedIn.tsx` wraps every signed-in
  screen in `AppShell`: a header with the town's name on `/` and a back
  link to `/` everywhere else, the ring, then `TownStatus`, the
  content, and the verification banner (`AppShell.tsx`). Sign-out is a
  text button under the Report, the settings, the placement, the
  town's naming and a failed town read (`SignOutColumn.tsx`).
- **The status line is `TownStatus`.** It draws a sunken strip with a
  running lesson's countdown and a finish notice with a link, on every
  signed-in screen (`TownStatus.tsx`, mounted in `_signedIn.tsx`).
- **The home is the town.** `/` draws `TownHome`: the next step as a
  peach block over two rotated blocks (`NextStepCard`), two doors,
  *School* and *Report* with the due count (`TownDoors`), then the
  skyline, the stocks, the build slot, the places, the office and the
  map's row. It turns to two columns at `lg`, 64rem
  (`TownHome.tsx:224`), and so does the school (`SchoolScreen.tsx:201`).
  No width holds the whole shell: each screen sets its own, most of
  them `max-w-form`, 640 px.
- **The Report is a screen.** `/report` draws the reviews due, the Town
  News since the last close with its close button and a link to
  `/news`, from `GET /report` and `POST /report/close`
  (`ReportScreen.tsx`, `apiClient.ts:349-352`). The Android client
  reads the same two routes for Today's Town News (`TodayNews.kt:26`,
  `:38`), so both have a reader besides the web's Report.
- **The web's buttons are ADR 043's.** `Button`'s `primary` is an ink
  pill, `bg-action` and `rounded-pill`, and `quiet` is a hairline
  `line-strong` pill (`Button.tsx:49-58`). No file of `apps/web/src`
  but `tokens.ts` and its test reads `go`. The web has no nav row, no
  chevron door and no working dots. A waiting button is a sunken pill;
  a blocked one is dashed, with no lock (`Button.tsx:72-82`).
  `LoadingSkeleton` draws no blocks for `durations.reveal`.
- **The bar needs no new size.** Android's `MyGameNavigationBar` draws
  a hairline over `surface-raised`, each tab at least `secondary` tall
  and `control` wide, and the open tab's bar at `track`
  (`MyGameNavigationBar.kt:70-133`). `tokens.ts` holds all three: 52,
  48 and 3 px.
- **One value of the working dots is no token.** `MyGameWorkingDots`
  staggers its three dots by a literal 160 ms and peaks at
  `CALM_MILLIS`, which is `durations.calm` (`MyGameWorkingDots.kt:50-58`).
- **The web follows the system's theme and offers no choice.**
  `tailwindTheme.ts:88-89` writes the light values on `:root` and the
  dark ones under `prefers-color-scheme: dark`. Android offers system,
  light and dark on Me and keeps the pick on the phone
  (`ThemeStore.kt`, `ThemeChoiceScreen.kt`).
- **The web reads neither `away` nor the frames of *Read more*.**
  `rg -n "\.away\b|townFrames|KeepGoingFrames" apps/web/src` returns
  nothing. Both are on the wire: `TownOverview.away`
  (`TownOverview.ts:157`) and `GET /town/frames`
  (`ReadKeepGoingFramesController.ts`).
- **The web is silent and posts no notification.** `rg
  "speechSynthesis|MediaRecorder|getUserMedia|Notification|serviceWorker"`
  over `apps/web/src` returns nothing. The one choice the web keeps in
  the browser is the signed-out language, in `localStorage`
  (`useSignedOutCopy.ts:8`).
- **The web's session is a cookie on its own origin.** The client
  fetches `/api` with `credentials: 'same-origin'`
  (`apiClient.ts:191`), and `vercel.json` rewrites `/api/*` to the api.
- **Android's bar reads the back stack.** `openTab()` answers the tab
  under a stack that starts at Today and does not end in a task screen:
  the review, the placement, a holdout check or a lesson's words
  (`OpenTab.kt:15-27`). No file of `apps/android` reads a window size
  class or draws a rail, so the bar stands at the foot at every width.
  `TownGrid` draws its places in two columns, and in one when it is
  narrow (`TownGrid.kt:61-73`).
- **Android speaks and records at one place.** `ReadingWordBlock` draws
  Listen, Record and *Play yours* at the lesson's word reading, behind
  the ports `PhoneVoice` and `PhoneRecorder`. Trunk's recorder still
  keeps one file for every frame, `take.m4a` in the cache, and nothing
  deletes it (`MediaPhoneRecorder.kt:19`). ADR 060's amendment, one
  take per frame until sign-out, is #2411's, and Read more's controls
  are #2412's. Both are open.
- **The study reminder is the phone's alone.** `StudyReminderAlarm`
  sets an `AlarmManager` alarm, and `rg -il reminder apps/api/src`
  returns nothing.
- **The two clients share no key of the catalog.** Android's copy is
  under `android.<module>.*`, which never reaches the TypeScript
  output (`packages/catalog/CLAUDE.md`).

What a browser gives, read 2026-12-03 (*References*):

- `speechSynthesis` lists voices, each with a language tag and a
  `localService` flag, true when "the voice is supplied by a local
  speech synthesizer service". The list can be empty until
  `voiceschanged` fires. Chrome speaks only after a user activation.
- `getUserMedia` exists only in a secure context, asks the player for
  the microphone, and rejects with `NotAllowedError` on a denial and
  `NotFoundError` with no microphone. `MediaRecorder` records the
  stream in a format the browser picks.
- A page cannot open the browser's settings for a permission it was
  denied.
- No page can schedule a notification for a later time with its tab
  closed. The Notification Triggers API ended without a launch.
  Periodic Background Sync runs in Chrome and Edge alone, for an
  installed app, at times the page does not control. The Push API
  needs a server that sends each message.

## Decision

### 1. The shell

**The web draws ADR 057's shell as written.** The navigation bar holds
Today, Town, Learn and Me. Today is the signed-in home. No Report
screen and no status line are drawn. Every rule of ADR 057 binds the
web, with its three amendments: the bar's rules, Today's six sections
and its first card, what *Read more* offers, what the away card says,
Town's grid and a place's page, the three states of a control and the
color rules. The web changes only what a browser forces:

- **The address names the open tab.** A browser has no back stack to
  cut, and its history is the player's. So each tab's root, and each
  place screen under it, lives under the tab's path. The open tab is
  read from the path and never stored, and a reload or a bookmark
  opens the same tab. A task screen is told by its route, never by a
  flag.

  | Screen | Path today | Path | Open tab |
  |---|---|---|---|
  | Today | none | `/` | Today |
  | Town | `/` | `/town` | Town |
  | A place's page | none | `/town/$building` | Town |
  | Town News | `/news` | `/town/news` | Town |
  | The region map | `/map`, `/map/$area` | `/town/map`, `/town/map/$area` | Town |
  | Learn | `/school` | `/learn` | Learn |
  | A text | `/school/texts/$textId` | `/learn/texts/$textId` | Learn |
  | Me | `/settings` | `/me` | Me |
  | A lesson's words | `/school/$lessonId` | `/learn/lessons/$lessonId` | none, a task |
  | A holdout check | `/school/check/$band/$week` | `/learn/check/$band/$week` | none, a task |
  | The reviews, the placement | `/reviews`, `/placement` | the same | none, a task |
  | The Report | `/report` | deleted | |

  An old path is deleted, not redirected. The game mails two links,
  `/verify-email` and `/reset-password`, and neither moves.
- **A tab is a link.** The bar is a `nav` landmark of four anchors, the
  open one marked `aria-current="page"`. A tab adds an entry to the
  browser's history and the browser's back button undoes it. Today is
  never pushed under a tab.
- **The bar stands at the foot at every width.** It is fixed to the
  foot of the window, its ground runs the window's width, and its four
  tabs sit over the content's column. It is drawn as Android draws it:
  the hairline, `surface-raised`, a tab at least `secondary` tall, the
  open tab's `track` bar on its top edge and its label at weight 600.
- **The content is one column at every width**, at most
  `maxWidths.form`, 640 px, centered. The two columns of the town home
  and the school leave with those screens. Town's grid fits as many
  place cards as the column holds, and one when it is narrow.
- **The town's naming keeps its place and its sign-out.** A player with
  no town meets the naming at `/`, with no bar, and Today follows it.
  Sign-out is drawn on Me and on the naming. A town read that fails
  keeps the bar, so Me stays in reach.
- **The status line is deleted, not the spoken lines.** `TownStatus`,
  its strip and its finish notice go. The live region that says what a
  read registered stays in the layout, and the one that says a lesson
  finished moves there from `TownStatus`.
- **The Report is folded away as ADR 057 folds it.** Its reviews due
  are the first card and Learn's count, its time of the next review
  the caught-up card's, its Town News *What happened*, read and closed
  through the two routes it uses today, and its settings link and
  sign-out Me's. The api does not change.

**The measure the shell's slice owes** is ADR 057's, at the web's
floor: the bar's height and Today's tallest state at 320 CSS px wide,
in both languages, before its screenshots.

### 2. The look

**ADR 047's accent and corners, ADR 050's five roles and type
hierarchy, and ADR 057's three control states, loading rule and color
rules apply to the web as written.** No color token enters, and no
value changes.

| The web today | It becomes |
|---|---|
| `Button` `primary`: `action`, `on-action`, `rounded-pill` | the go: `go`, `on-go`, radius `md`, height `action` |
| `Button` `quiet`: a hairline `line-strong` pill | a local action: an `ink` outline at `strokeWidths.control`, radius `md`, height `secondary`; a `go` outline for an action the town can take |
| `ButtonLink` `quiet` to another screen, `TownDoors` | a door: the outline with a trailing chevron, or a nav row |
| `TextLink`: `button` in `action` | a link: `label` in `ink`, underlined |
| `Panel`'s border | no closed frame on a static container |
| a waiting button: a sunken pill | working: the three dots and, in view, what is happening |
| a blocked button: a dashed frame | blocked: the dashed frame, a lock, and in view the reason and what lifts it |
| `LoadingSkeleton`: no blocks for 400 ms | the dots at once, the blocks after the reveal |
| the next step: a peach block over two rotated blocks | Today's first card, paper; peach means an achievement |

What a browser adds:

- **The element follows what the tap does.** A door, a tab and a nav
  row are anchors with an `href`. A go and a local action that send
  are buttons. The role is the look, and the look never picks the
  element.
- **Hover and focus keep the shape.** Neither adds or removes a fill,
  a closed frame, a chevron or an underline, so a role is read the
  same at rest and under the pointer. The focus ring is drawn outside
  the control's edge, on its ground, and never on `go` (ADR 047).
- **`tokens.ts` gains one duration, the dots' stagger of 160 ms.** The
  generator writes it into `MyGameTransitions`, and
  `MyGameWorkingDots` reads it in place of its literal. The wave's
  other time is `durations.calm` already. The dots stand still under
  `prefers-reduced-motion`.
- **`pill` stays.** Android's switch track and the count on a tab read
  it. The web's buttons stop reading it.
- **`tokens.test.ts` names what is drawn.** Its pairs keep their
  figures. *The go button on the dock* and *the next step's dot on the
  strip* are reworded for the first card's button and the `go`
  outline.

### 3. The voice

**The web takes both halves of ADR 060: it says a word and its frame
aloud, and it records the player saying the frame.** Every rule of ADR
060 on what is said, where, and when in a review holds for the web.
The browser stands where the phone stands:

- **The browser's voice is a `speechSynthesis` voice whose language is
  `en-US` and whose `localService` is true.** A browser that lists no
  such voice says nothing and says why, on a control drawn blocked. It
  never falls back to another English, another language or a remote
  voice. Until the list arrives the control is blocked, and a list
  that arrives late opens it.
- **A take is recorded with `MediaRecorder` and stays in the
  browser.** One take for each frame or text's sentence, in the
  browser's IndexedDB, replaced by the next take of that frame or
  sentence. It is never sent, to the api or anywhere else. A take ends
  at 15 seconds.
- **Every take is deleted at sign-out, tapped or ended.** A load that
  finds no session deletes them before it draws a sign-in form, so a
  session that ended with the browser closed leaves no voice behind
  for the next player on that browser. A load that cannot read the
  session deletes nothing and, at a signed-in address, draws the failed
  read with its retry, never the sign-in form. A sign-out in one tab
  takes the takes out of every open tab.
- **The microphone is asked for at the first tap on Record**, never at
  a load, and held only while a take runs. A denial leaves the control
  blocked with its reason. The line says where the browser keeps the
  permission, since no page can open that setting.
- **A take is played only where its frame or sentence is on the
  screen**, and the take made at a lesson's word reading is the one
  *Read more* plays for that frame. No screen lists takes.
- **The controls are drawn where Android draws them.** That is the
  lesson's word reading, *Read more* and a text's screen (ADR 060,
  amendment of 2026-12-08). A new place for the voice comes to both
  clients by one decision.
- **The web ships a take for each frame from its first Record.** It follows
  ADR 060 as amended, never trunk's one file for every frame.
- **The copy is fixed copy**, as ADR 060 rules, under the web's own
  keys in `fixedCopyKeys.ts`. The Listen slice amends N6 by row id:
  *the Android voice controls* becomes *the voice controls*.

A take recorded on the phone is not on the web, and one recorded on
the web is not on the phone. That is what *never sent* costs.

### 4. The study reminder

**The web has no study reminder.** ADR 046's reminder brings back a
player whose game is closed, from instants the phone already holds. A
browser can post a notification with its tab closed only when a server
pushes it, and PRD W7, N2 and ADR 046 refuse that server. The phone
keeps the reminder. On the web, Me draws no offer, no switch and no
time, and every rule ADR 046 holds for the phone stands.

One gap ADR 046 named opens once the web is played again: a review
answered there is unknown to the phone until the phone's next read, so
a reminder can fire with nothing left due. Opening the app reads again
and clears it.

### 5. The theme

**The web offers the picked theme on Me: the system's, light or
dark.** The pick is kept in the browser's `localStorage` and set on
the document's root before the first paint, so no load flashes the
other theme. The system's is the default and stores nothing: the
`prefers-color-scheme` rule the web has today answers it. The pick is
never a cookie. The web's cookies ride on every request to `/api`, and
the api never learns the theme.

### 6. The order

Each row is one slice and one ticket. A slice starts once the slices
it is blocked by are merged.

| | Slice | Blocked by |
|---|---|---|
| 1 | **The tokens and the controls.** The stagger, the generator and `MyGameWorkingDots`; the go, the local action, the door, the nav row, the link, the card with no frame, the three states, the dots on a loading screen | none |
| 2 | **The shell.** The paths, the bar with Learn's count, Today at `/` with the first card and a door to the Report, sign-out on Me; `TownStatus` and `TownDoors` deleted | 1 |
| 3 | **Listen** at the lesson's word reading | 1 |
| 4 | **Record** and *Play yours* at the lesson's word reading | 3 |
| 5 | **Today.** *In progress*, *You can do now* or *While you wait*, *Locked* | 2 |
| 6 | **Town.** The grid, a place's page, the door to Town News | 2 |
| 7 | **What happened.** The away gains, the Town News not yet closed, the achievements; then the Report's screen and its route are deleted | 5, 6 |
| 8 | **Learn**, the school without the building's level and work | 2 |
| 9 | **Read more.** The newest open text, else the frames of `GET /town/frames` | 5 |
| 10 | **The picked theme** on Me | 2 |
| 11 | **The voice at *Read more*** | 4, 9, #2412 |

- **Listen and Record go right after the controls.** They are the only
  slices that add speaking. A lesson's words are a task screen the bar
  never touches, and slice 2 changes only that screen's path.
- **No slice leaves a screen out of reach.** Slice 2 deletes the two
  doors, so until slice 7 Today draws one door to the Report, which
  leaves with the Report. Town News is reached through the Report
  alone (`ReportScreen.tsx:144`) until slice 6 gives Town its door, so
  slice 7 waits on slice 6. Until slice 6 Town draws the
  town home trunk has, under its new path, and until slice 8 Learn
  draws the school, and Me the settings with sign-out.
- **Slice 1 is on the trap list** (ADR 050, *The slices*): its
  defaults reach every screen, so it owes a screenshot of each. It
  also owes the Android leg, since the generator writes
  `core:designsystem`.
- **Each web slice adds its copy under web keys**, in the English and
  the Spanish the Android key already ships, wherever that line names
  no phone. The chrome among it passed check 9 there. A line that
  differs for any other reason is a defect, not a choice.
- **Each slice owes** the web's row of `verification.md`, and its
  screenshots at 320 px and at 1280 px, in light and in dark, with one
  in Spanish.

## Considered options

**The shell.**

- **Keep the web's home, doors and Report, and restyle them.** The
  cheapest. But it keeps the web's places behind two doors and a back
  link, where ADR 057 put four tabs that are always in view, and two
  shells are two games to learn.
- **A rail at the side from `lg`.** It is what a wide window usually
  gets. It is also a second structure for the shell to pick by width,
  with its own measures and screenshots, for four tabs and screens
  that are lists. Android draws no rail at any width. A bar at the
  foot keeps the tabs in one spot on the phone and at the desk.
- **The tabs in the header on a wide window.** The same second
  structure, and it moves the open tab's mark to another edge.
- **Two columns from `lg`,** as ADR 043 drew the town home. Today's
  order is its meaning: the first card comes first. Two columns have
  two firsts.
- **Cut the browser's history at each tab change,** to copy Android's
  stack. It breaks the back button a browser's user relies on, and
  the address already says the tab.
- **Keep today's paths and store the open tab.** A stored tab and an
  address can disagree after a reload, the defect ADR 057 refused in
  four saved stacks.
- **Redirect the old paths.** No link outside the game points at one,
  and a redirect is code kept for a visitor who does not exist.

**The look.**

- **Keep the ink pill on the web.** Two looks from one token source,
  and `go` would stay a pair the web never draws.
- **The dots' timing copied into the web's component.** A second list
  kept by hand, which ADR 043 refused when it chose the generator.
- **Every value of the dots' drawing as a token.** The grid, the
  radius and the rise are a drawing, as an icon's path is. Only its
  time is shared with the rest of the motion.
- **A hover fill on an outlined button.** A filled button is the go,
  so the pointer would change a control's role.

**The voice.**

- **No voice on the web.** The phone already speaks. But speaking is
  the goal, a desk has a speaker, a microphone and a quiet room, and
  both halves cost no server and no dependency.
- **Listen without Record.** Hearing a frame is half of saying it.
  The owner asked to hear himself again (#2410).
- **A remote voice where no local one is listed.** ADR 060 refused a
  third party that hears what the player studies. A blocked control
  with its reason is the same answer the phone gives.
- **Takes held in memory, gone at a reload.** The simplest, and it
  leaves nothing on a disk. But the take made at a word reading must
  be there when *Read more* shows that frame a day or more later.
- **Takes sent to the api,** to follow the player across devices.
  ADR 060 rules it out: the recording is never sent.
- **Asking the browser to keep its storage for good.** A second
  permission prompt for a file that costs one tap to record again.

**The study reminder.**

- **Web Push.** A server that wakes for every player on a timer, and
  a store of push subscriptions: PRD W7 and N2, and ADR 046's refusal
  of FCM.
- **A notification while a tab is open.** It reminds a player who is
  already there, where Today's first card says the same.
- **A reminder by mail.** The same process on a timer.

**The theme.**

- **The system's theme alone.** It is what trunk does and costs
  nothing. But the owner picks a look on the phone, and the same
  player at the desk would be held to the system's.
- **The pick in a cookie,** read by the server to draw the first
  paint. It reaches the api on every request.
- **The pick stored on the player.** A server field no rule reads, and
  a phone and a desk may want different looks, as ADR 046 found for
  the reminder's time.

**The order.**

- **The audit's order with the voice last.** The web would gain the
  one thing the goal asks for after every screen was redrawn.
- **Today before the shell.** Today would be drawn inside a shell the
  next slice deletes, and its tests rewritten.
- **One slice for the shell and Today.** One pull request over every
  signed-in route and a new home.

## Consequences

- **Expensive to reverse.** Every signed-in path but two changes, the
  town home and the Report are deleted, not adapted, and their tests
  go with them. Each slice lists a deleted test with the rule it
  covered (`docs/agents/peer.md`).
- The api, the contracts, the domain and the database do not change.
  The web reads two things it does not read today: `away` on the
  overview and `GET /town/frames`.
- `tokens.ts` gains one duration and no color. `apps/android` changes
  in the generated `MyGameTransitions.kt`, in
  `MyGameWorkingDots.kt`, which reads the stagger from it, and in the dots'
  tests (`MyGameWorkingDotsTest.kt`,
  `MyGameWorkingDotsAtScaleZeroTest.kt`).
- The web keeps two more things in the browser, beside the signed-out
  language: the takes in IndexedDB and the theme in `localStorage`.
  The api learns neither.
- **Known gap: a browser's voices are not content.** Which voices a
  browser lists, and which it calls local, is the browser's and the
  system's. No gate and no content review hears them. A browser whose
  only English voices are remote says nothing.
- **Known gap: a browser may delete what it stores.** An origin's
  storage is best-effort and can be evicted under pressure. Safari
  deletes a site's script-written storage after seven days of Safari
  use without user interaction on the site, and a private window usually
  deletes it when it closes. A lost take costs one tap to record
  again, and a lost pick falls back to the system's theme.
- **Known gap: after a recall's verdict the browser says nothing.** A
  review on the web has no *Listen*, while the phone shows and says the
  whole frame there (ADR 066, amendment of 2026-12-27).
- A screenshot shows a control, not a sound. Each voice slice's pull
  request names the browser and the system the audio was heard on.
- `CONTEXT.md` gains **Browser's voice**. **Today**, **Navigation
  bar**, **Next step**, **The Report**, **Study reminder**, **Picked
  theme**, **Phone's voice** and **Recording** are reworded for two
  clients, each saying what the web does not draw yet. The slice that
  ships a piece removes that clause.
- The PRD is untouched by this ADR. The slices reword it by row id:
  slice 2 rewords the path S3 names, slice 7 rewords S3, S22 and the
  acceptance criterion, which name the Report, and slice 3 rewords N6.
- The five open tickets titled *Web (parked)*, #1677, #1678, #1681,
  #1745 and #1865, are read against this ADR before any is dispatched.
  #1681 names the Report this ADR deletes.
- `apps/web/CLAUDE.md` is amended by the slice that ships each change.

### What this ADR amends

| ADR | It says | It becomes |
|---|---|---|
| 042 | the Report stays; `caughtUp` leads to the Report | the web's Report is folded away by slice 7; until then Today's door leads to it |
| 042 | the shell shows the lesson's time on every signed-in screen, the due count on *Report* and a notice at a lesson's finish | slice 2 deletes all three on the web: the time is Today's first card and Learn's own row, and from slice 5 a row of *In progress*; the count is Learn's; the finish is Learn's count and Today's first card, and its spoken line stays |
| 043 | the web's lines stand until the web adopts ADR 047 | each line is amended by the slice above that ships its change |
| 046 | the web takes its own decision when it is worked on | the web has no study reminder; the gap of a review answered on the web is open |
| 047 | the web adopts Main Street in its own ticket; `pill` stays for the web | slice 1; `pill` stays for the switch track and the tab's count |
| 050 | the web is untouched; its controls owe the roles in a ticket of their own | slice 1, and slice 2 for `TownDoors` |
| 057 | the web stays parked; the Android client draws no Report; the api's Report routes stay for the web | the web takes the shell; no client draws a Report after slice 7; the routes stay for *What happened* on both |
| 060 | the phone speaks and records | the browser does too, under section 3 |

A title names a client only while the decision is that client's
alone. ADR 047, ADR 050 and ADR 057 drop *Android* from theirs. ADR
046 and ADR 060 keep theirs: the reminder is the phone's, and ADR
060's engine, manifest and files are the phone's, with the browser's
here.

## References

- Issue #2414; #2386, the framework move not planned; #2410, #2411
  and #2412, the take per frame and the voice at *Read more*.
- ADR 005, ADR 027 (a notice kept in the browser), ADR 034, ADR 038,
  ADR 042, ADR 043, ADR 046, ADR 047, ADR 050, ADR 057, ADR 060;
  PRD W6, W7, W10, N1, N2, N6, N8, S3, S22.
- `.claude/rules/ui-components.md`: one token source, targets of 44
  CSS px on the web, the four states of a screen, reduced motion.
- Read 2026-12-03:
  - MDN, `SpeechSynthesisVoice`:
    https://developer.mozilla.org/en-US/docs/Web/API/SpeechSynthesisVoice
  - MDN, `voiceschanged`:
    https://developer.mozilla.org/en-US/docs/Web/API/SpeechSynthesis/voiceschanged_event
  - Web Speech API, the voice list of length zero:
    https://webaudio.github.io/web-speech-api/
  - Chrome 71, speech needs a user activation:
    https://developer.chrome.com/blog/new-in-chrome-71
  - MDN, `MediaDevices.getUserMedia()`:
    https://developer.mozilla.org/en-US/docs/Web/API/MediaDevices/getUserMedia
  - MDN, `MediaRecorder` and its `mimeType`:
    https://developer.mozilla.org/en-US/docs/Web/API/MediaRecorder
  - Chrome, a site cannot open a permission's setting:
    https://developer.chrome.com/blog/permission-element-origin-trial
  - Chrome, Notification Triggers ended:
    https://developer.chrome.com/docs/web-platform/notification-triggers
  - MDN, Web Periodic Background Synchronization API:
    https://developer.mozilla.org/en-US/docs/Web/API/Web_Periodic_Background_Synchronization_API
  - W3C, Push API:
    https://www.w3.org/TR/push-api/
  - MDN, cookies are sent with every request:
    https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Cookies
  - MDN, the structured clone algorithm stores a `Blob` in IndexedDB:
    https://developer.mozilla.org/en-US/docs/Web/API/Web_Workers_API/Structured_clone_algorithm
  - MDN, storage quotas and eviction criteria:
    https://developer.mozilla.org/en-US/docs/Web/API/Storage_API/Storage_quotas_and_eviction_criteria
  - WebKit, the seven-day cap on script-writable storage:
    https://webkit.org/blog/10218/full-third-party-cookie-blocking-and-more/

## Amendment (2026-12-08): which browser voice speaks, and how fast

*The voice* says which voices are allowed and not which of them
speaks. `createSpeechSynthesisVoice.ts` holds both answers.

- **Among the allowed voices, the browser's default one speaks, else
  the one named `Samantha`, else the first listed.** The reason for
  `Samantha`: macOS lists its novelty voices first, so the first listed
  would be one of them.
- **Every line is said at a rate of 0.8,** a learner's pace.
