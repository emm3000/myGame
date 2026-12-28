# Android architecture

The map of the Android client, `apps/android`. The decision and its reasons are ADR 056 (`docs/adr/056-the-android-client-reads-by-feature-then-by-role.md`), the shell's are ADR 057; the laws are `.claude/rules/android-architecture.md`, the commands and traps `apps/android/CLAUDE.md`. This file holds the layout only. The tree is the inventory.

## The modules

One row for each module of `apps/android/settings.gradle.kts`. A new module adds its row in the same commit: `checkStructure` fails when this table and the settings name different modules.

| Module | What it holds |
|---|---|
| `app` | The composition root: six files at the root (`MainActivity`, `MyGameApplication`, `StudyReminderReceiver`, `Destination`, `AppGraph`, `AppBindings`), the entry points the system starts, `Destination`, which the back stack saves, and the Koin graph (ADR 058): `AppGraph`, the interface every application object implements, whose one member is the graph, which `MyGameApplication` builds from `appBindings`, and `AppBindings`, the root bindings, which include `ScreenBindings`, `ReminderBindings`, `ThemeBindings`, `VoiceBindings`, `TalkBindings` and `CallBindings` and bind the clock, the session's token store and its cipher, `SessionEnds`, the player's languages, `ApiRepositories` and the repositories it builds; and seven packages: `navigation` (`AppNavigation`, `Navigator`, `rememberBackStack` and its `SavedBackStackSerializer`, which opens a saved back stack that names a removed destination as a cold start does, one `*Entries` file per feature module with destinations, `ScreenBindings`, which includes each feature's bindings and binds `ShellReadsViewModel` and `PlayerLanguageViewModel`, and `ShellReadsIntent`, `ShellReadsViewModel` and `LearnerFollow`, which only `AppNavigation` drives), `account` (the player's language around every screen), `reminder` (the study reminder's alarm, store, sink, notifications and bindings), `theme` (the picked theme, its store and its bindings), `talk` (`FinishedTalksFile`, the file outside any backup that keeps each finished talk and the start of its 30 days, which a sign-out leaves, and its bindings), `call` (`FinishedCallsFile`, the file outside any backup that keeps the instant of each finished call, which a sign-out leaves too, and its bindings) and `voice` (the phone's voice, the phone's ear and the player's recorder, their `TextToSpeech`, on-device `SpeechRecognizer` and `MediaRecorder` adapters, the `MicrophoneHold` that lets either the ear or a take have the microphone, the microphone ask, the app's settings opener and their bindings) |
| `core:model` | Pure Kotlin, JVM only: one package per feature, holding its types, the `*Result` and `*Refusal` an api answer is read into, and its ports (`TextRepository`, `LearnerRepository`) |
| `core:network` | The client generated from `apps/api/openapi.json`, in its build directory; one package per feature, named as in `core:model`, holding the `Api*` adapters that implement its ports and their `*Mapping` files; and `platform`, what names no game word: the endpoint, the bearer, the token store and `ApiRepositories`, which builds every `Api*` repository and which `AppBindings` binds, since the adapters stay `internal` and no `core` module names Koin |
| `core:projection` | Pure Kotlin, JVM only: the countdowns the screens draw and the study reminder's rule |
| `core:designsystem` | The tokens and components of `.claude/rules/ui-components.md`, in `art`, `control`, `field`, `frame`, `navigation`, `text` and `theme` |
| `core:ui` | Composables shared by features that read the model, and the copy they draw (`android.ui.*`), with `voice` for Listen, Record and Play yours: the controls and `FrameVoice`, the flow of sounds and takes behind them; and `LessonBar`, the close button and the bar of the three `LessonPart`s, which a lesson's words and its reviews draw; its `testFixtures` hold the matchers task screens' tests share |
| `core:testing` | Pure Kotlin, JVM only: the `Fake*` of every port, the `*Fixtures` and the test clock |
| `core:uitesting` | Android, read only by a test configuration: the Compose test helpers features' tests share |
| `feature:account` | Sign in, sign up, the password reset, the verification and the settings, one package each, with `auth` and `scaffold` for what several draw |
| `feature:learning` | The due reviews, in `reviews`, all of them or one lesson's (`DealtReviews`), with the steps of a sentence recall in `reviews/sentence` and a sitting's tally, its end and what the end reads, the learner, their words and the finished talks, in `reviews/sitting`; the Review tab, with the reviews due, the words to work on and the open texts, in `tab`; Me, with the words counted by standing and the last two learned, in `me`; the list of one of Me's counts, one screen for the four, in `wordlist`; a talk, its three takes and its end, in `talk`, opened from the Review tab and the end of the reviews; a call from Dana, in `call`, which nothing opens yet (#3424): the page before it, with the three phrases it asks for, its notice, *Answer* and its two refusals, and its turns, with her line said by the phone's voice (`CallerVoice`), the typed reply and the phrases said, up to her goodbye; a learned word as an achievement, drawn by the end of the reviews and by Me, and the four groups of words with the words each holds, read by Me and by a list, and `keepWordsCurrent`, which reads the words again at each due instant and at least hourly for both, in `words` |
| `feature:lessons` | Home, the path of lessons for each topic, at its root, a lesson's first two parts in `words`, the second, *Out loud*, drawn by `words/aloud`, which is also the practice of the words to work on, a text in `text` |
| `feature:placement` | The placement offer and its run |
| `feature:shell` | What signed-in screens are drawn in: the frame at its root and the navigation bar in `bar`; only `app` reads it |

The arrows, held by `checkModuleBoundaries` as `allowedCoreEdges` and `allowedFeatureEdges` in `apps/android/build-logic/convention/src/main/kotlin/com/emm/mygame/buildlogic/ModuleChecksConventionPlugin.kt`:

```
app               -> feature:*, core:*
feature:*         -> core:model, core:projection, core:ui, core:designsystem
core:ui           -> core:model, core:projection, core:designsystem
core:testing      -> core:model
core:uitesting    -> core:designsystem
core:network      -> core:model
core:projection   -> nothing in the project
core:model        -> nothing in the project
core:designsystem -> nothing in the project
```

## The features

A feature's word is its directory under `apps/api/src`, the same in every column (ADR 056, section 3).

| Feature | `core:model` and `core:network` | Drawn in |
|---|---|---|
| `account` | `account` | `feature:account`; the player's language in `app`'s `account` |
| `learning` | `learning`, with the port `FinishedTalks`, a talk's six tasks and the 30 days its count covers (`talkPeriodOf`) in `core:model`'s `learning/talk` only, and a call's three requests, each sent once, in `learning/call` of both, with the port `FinishedCalls` in `core:model`'s only | `feature:learning`; the lessons in `feature:lessons`; the count of finished talks in `feature:account`'s settings |
| `placement` | `placement` | `feature:placement` |
| `platform` | `core:network` only | `app`: the composition root and `navigation` |
| `shell` | none: no api directory | `feature:shell` |
| `reminder`, `theme` | `reminder` in both, `theme` in `core:model` only | `app`'s `reminder` and `theme`; their rows in `feature:account`'s settings |
| `voice` | `voice` in `core:model` only | `app`'s `voice`; the phone's ear (`PhoneEar`), which no screen reads yet (#3425); a caller's lines, said by `feature:learning`'s `call`; Listen, Record and Play yours in `core:ui`'s `voice`, drawn by `feature:lessons`'s `words/aloud` and `text`, with Record alone drawn by `feature:learning`'s `talk`, whose unfinished takes it deletes through `TalkTakes` as it opens and as it is left, keeping the first and the last of each task's latest finished talk until the learner deletes them, and Listen alone drawn by `feature:lessons`'s `words` at a word, by `feature:learning`'s `reviews` at a recognition and by its `wordlist` at each word; the takes, a kept talk's included, deleted by `app`'s `Navigator` at sign-out and by `feature:account`'s `password` after a reset and its `signin` at an opening that finds no session token, or one the api refuses, never one the phone cannot decrypt |

## The grammars

A feature module: the package names a screen or a sub-area, the file's suffix the role. The screen a module is named for sits at its root; another screen, or a sub-area drawn inside a screen, is a package. A piece two screens draw sits in a package named for what it draws, never in a third screen's.

```
feature/lessons/src/main/kotlin/com/emm/mygame/feature/lessons/
  LessonsRoute.kt  LessonsScreen.kt  LessonsViewModel.kt  LessonsUiState.kt   the root screen's set
  LessonsIntent.kt  LessonsEffect.kt  LessonsUiStateMapping.kt  LessonsScreenPreview.kt
  LessonsPath.kt  LessonCard.kt                                             a composable, named for it
  words/  text/                                                             another screen, its own set
```

`core:model` and `core:network` hold `<feature>/` and `<feature>/<sub-area>/`, a port beside what it reads; no `ports/`, `common` or `shared` package anywhere.

A file is named for the one declaration it holds, or carries a suffix (ADR 056, section 5):

| Suffix | Role |
|---|---|
| `Route`, `Screen`, `ViewModel`, `UiState`, `Intent`, `Effect` | the MVI set of `.claude/rules/android-architecture.md` |
| `ScreenPreview` | a screen's previews and the states they build by hand |
| `UiStateMapping` | pure functions from the model and the clock to a `UiState` |
| `Mapping`, in `core:network` | pure functions from a wire shape to the model |
| `Copy` | functions that choose a catalog string |
| `Requests` | what a ViewModel remembers of its requests in flight |
| `Entries`, in `app`'s `navigation` | one feature module's navigation entries |
| `Bindings` | the Koin bindings of the module that owns what they build (ADR 058) |
| `Fixtures`, and the `Fake` prefix, in `core:testing` | test data and the fakes of ports |

## One intent, end to end

Starting a lesson:

1. `apps/android/feature/lessons/src/main/kotlin/com/emm/mygame/feature/lessons/LessonsScreen.kt` draws `LessonsPath.kt`, where the open card of a lesson, `LessonCard.kt`, has the Study button that sends `LessonsIntent.StudyTapped` through the `onIntent` that `LessonsRoute.kt` hands it.
2. `apps/android/feature/lessons/src/main/kotlin/com/emm/mygame/feature/lessons/LessonsViewModel.kt`, which `LessonsRoute.kt` opens with `koinViewModel()` from the line of `LessonsBindings.kt` that builds it with the graph's `LearnerRepository` and clock, marks the start waiting and asks the port `startLesson` of `apps/android/core/model/src/main/kotlin/com/emm/mygame/core/model/learning/overview/LearnerRepository.kt`.
3. `apps/android/core/network/src/main/kotlin/com/emm/mygame/core/network/learning/overview/ApiLearnerRepository.kt`, built once by `ApiRepositories`, which `AppBindings` binds, posts a `StartLessonRequest` through the generated client, off the main thread.
4. The `LearnerOverview` it answers passes `apps/android/core/network/src/main/kotlin/com/emm/mygame/core/network/learning/overview/LearnerMapping.kt` into a `LearnerSnapshot`, held as the `learner` every screen that reads `LearnerRepository.learner` sees, and the repository answers a `LessonStartResult`: started, already studied, not found or unreachable.
5. The ViewModel draws the answered learner through `apps/android/feature/lessons/src/main/kotlin/com/emm/mygame/feature/lessons/LessonsUiStateMapping.kt` into a `LessonsUiState`, then sends `LessonsEffect.LessonStarted`, which `LessonsRoute.kt` hands to `app` as `onLessonStart`.

## The shell

- `FramedScreen`, in `feature:shell`, draws every signed-in screen in a `FrameKind`: `Home`, a tab's root, and `Lesson`, a part of a lesson, which draws its own close button, with no header; `Door` and `Task`, a header with the link back.
- A lesson's third part is a destination of its own, `LessonReviews`, which `Navigator.openLessonReviews` puts in the place of `LessonWords`: no feature reads a feature, and closing either returns to the tab underneath, through `Navigator.close`, which pops only the task it names, so a second tap during the exit transition pops nothing more.
- A studied lesson opened again is the destination `StudyAgain`, drawn by the same `LessonWordsRoute` with a `LessonVisit.Again`: the two parts over the words `LessonReadingRepository` answers, and no third part. It and either practice are followed by `LessonWordsReads`, which emits a `LessonWordsRead`: `Opened` with the first part, then `StillShown` with the words still sent, once the learner is read and at each due instant while a word is ahead. `LessonVisit.Study` is read once.
- The practice of the words to work on is the destination `Practice`, drawn by the same `LessonWordsRoute` with `LessonVisit.Practice`: *Out loud* alone, over the words `LearnerWordsRepository` answers as it opens, never the ones Review holds, with no own sentence. Review opens it through `Navigator.openAbove`, so closing it, or its last sentence, returns there. Either practice, and a lesson studied again, reads its words again when its screen returns from the background, draws none until the answer, and goes on where it was left.
- The practice of a sitting's missed words is the destination `PracticeMissed`, which carries their ids, drawn by the same route with `LessonVisit.PracticeMissed`. The end of the reviews opens it above itself, and its last sentence goes back there. `Practice` keeps its name and no field, so a back stack saved before this destination existed still opens.
- A talk is the destination `Talk`, with no field: which task it opens on is read from `FinishedTalks`, and another one picked there lives in the screen's state alone, so it is never stored before the talk is finished. The Review tab and the end of the reviews each open it above themselves, and it follows no learner read, since it sends nothing and changes no word.
- The page before a call is the destination `Call`, with no field and no way in yet (#3424). It reads the offer once as it opens, again only at its retry, and only *Answer* stores a call, which opens the call on the same destination. The view model holds the conversation in memory alone (`Conversation`), and no type that carries its text prints it. A reply whose line failed stays on the page, and only a tap sends it again, with its turn's number; the api's answer says whether a resend is left. A line cut short, by leaving the app, by a real call answered with the app in sight (`onRealCall`, from Android 12 on) or by a voice that fails, or one that arrives while the app is away or a real call goes on (`RealCall`), waits with *Listen*, and a rebuilt screen changes nothing (`ScreenPresence`). A call that reached the goodbye is added to `FinishedCalls` as that line arrives; the end, drawn on the same destination, holds the phrases and none of the text. It follows no learner read, and names the day of the next call by the server's time `ShellReadsViewModel.now()` knows from the learner already held, or names none.
- The end of the reviews gives its place to the next step: `Navigator.openInPlaceOf` puts `LessonWords` or `Review` where `Review` or `LessonReviews` stood, so back never returns to an ended sitting.
- Settings draws nothing until `FinishedTalks` has answered, so its line of the finished talks moves no row.
- Settings is a screen off the Me tab: Me opens it through `Navigator.openAbove`, so the bar stays, back returns to Me and a tab change closes it. A back stack saved while Settings was the tab's root is restored with Me under it (`SavedBackStackSerializer`).
- The header's back link returns to the root of the tab underneath (`ShellNavigation.tabUnder`), and is gone on a tab's root.
- `app`'s `apps/android/app/src/main/kotlin/com/emm/mygame/navigation/SignedInFrame.kt` wraps the frame in the player's language and builds its `ShellNavigation` from `Navigator`.
- `AppNavigationBar`, in `bar`, draws the three `Tab`s (Home, Review, Me) under the screens while a tab is open; `OpenTab.kt` names each tab's root destination.
- The bar reads the held learner, `LearnerRepository.learner`, never a screen's state.
- The bar's count follows the next due review on every tab: one `GET /learner` at the `nextDueAt` the api answered. Home and Review send it themselves; over every other screen under the bar `ShellReadsViewModel` does, and `LearnerFollow` names which. It also reads the learner when such a screen opens with none held or past that instant.

## Where a new thing goes

A new thing goes in its feature's package of the module for its role. A new feature word is a new package in every module that holds the feature.

A new signed-in screen adds, in order:

1. Its `UiState`, `Intent`, `Effect`, `ViewModel` and their test, in its feature's package.
2. Its `UiStateMapping` beside them, when it maps the model.
3. Its `Screen`, `ScreenPreview` and `Route`, beside them; the route opens its ViewModel with `koinViewModel()` and takes no port.
4. Its ViewModel's line in its feature module's `<Feature>Bindings.kt`, which `app`'s `ScreenBindings.kt` includes.
5. Its strings under `android.<module>.*` in `packages/catalog/en.json` and `packages/catalog/es.json`, then `pnpm --filter @mygame/catalog generate`.
6. Its member of `apps/android/app/src/main/kotlin/com/emm/mygame/Destination.kt`, pinned in `apps/android/app/src/test/kotlin/com/emm/mygame/DestinationTest.kt`.
7. Its entry in its feature's `*Entries.kt`, in a `SignedInFrame` of its `FrameKind`.
8. The way to open it, in `apps/android/app/src/main/kotlin/com/emm/mygame/navigation/Navigator.kt`.

A new feature module also adds its `include` to `settings.gradle.kts`, its row above, its `robolectric.properties` and its `<Feature>Bindings.kt` at its root package, which `ScreenBindings.kt` includes.

A new port adds, in order:

1. The port, in its feature's package of `core:model`, and its `Fake*` in `core:testing`.
2. Its `Api*` adapter in `core:network`, `internal`, built by `ApiRepositories`.
3. Its line in `apps/android/app/src/main/kotlin/com/emm/mygame/AppBindings.kt`, bound to the port's type.
4. Its fake's line in `apps/android/app/src/test/kotlin/com/emm/mygame/FakePortBindings.kt`, the test graph's ports.

A new field of the api touches, in order:

1. `apps/api/openapi.json`, written by `pnpm --filter @mygame/api openapi:write`; `core:network`'s `openApiGenerate` task regenerates the client from it on the next build.
2. The field's type, in its feature's package of `core:model`.
3. The `*Mapping.kt` of `core:network` that reads it.
4. The `*Fixtures.kt` of `core:testing` that build the type.
5. The `UiStateMapping`, `UiState` and screen that draw it.

## The checks

The Android leg of the gate runs them; its command is in `apps/android/CLAUDE.md`. None has a baseline: a finding is fixed by shape.

- `detekt`: formatting, the Compose rules and the complexity limits, its thresholds in `apps/android/config/detekt/detekt.yml`.
- `checkModuleBoundaries`: the arrows above; `core:testing`, `core:uitesting` and a `testFixtures` only through a test configuration; a JVM-only module applies no Android plugin.
- `checkComposeFreeViewModels`: no `*ViewModel.kt` or `*UiState.kt` names `androidx.compose`.
- `checkStructure`: the limits of `apps/android/build-logic/convention/src/main/kotlin/com/emm/mygame/buildlogic/StructureLimits.kt` on a file's lines, a test's lines, a package's files and a class's private `var`s; `app` imports no feature's ViewModel or state; the projection's gap is written in one file; no two production files, and no two test files, share a name; a `*Screen.kt` declares its screen; a file is named for a declaration or carries a suffix above; and the module table above names the modules of `settings.gradle.kts`.
- `lintDebug`: Android Lint over each Android module's main sources, every warning an error, its disabled ids held only in `configureKotlinAndroid` of `apps/android/build-logic/convention/src/main/kotlin/com/emm/mygame/buildlogic/KotlinAndroid.kt`. The JVM modules `:core:model`, `:core:projection` and `:core:testing` have no lint task.
- `testDebugUnitTest` and `assembleDebug`: every module's tests, and the app builds.
