---
paths:
  - "apps/android/**"
---
# Android architecture

`apps/android` is a renderer (ADR 003, ADR 034). The api decides every game rule; the client draws what the api returned and asks for changes.

## The client never decides

- A request names what the player wants (`start lesson 3`), never an amount, a finish time or a verdict the client derived. The api's response is the new state.
- The client never withholds a request on its own arithmetic. The api's answer is the only verdict. One exception, as on the web: a recall card with an empty field sends nothing, since an empty answer is no attempt (#732).
- A refusal arrives as the error `kind` the contract declares and reaches the screen as that typed value.

## Modules

The modules, what each holds and the arrows between them are `apps/android/ARCHITECTURE.md`, the client's map. `./gradlew checkModuleBoundaries` fails on any edge the map's arrows do not draw, a feature-to-feature edge included, and on `core:testing`, `core:uitesting` or a module's `testFixtures(project(...))` through any configuration but a test one. Before adding an edge, check the arrows; if a `core` module needs to reach outward, invert it with an interface in that module.

## Layout

Feature first, then role (ADR 056, section 1), with the same feature word as `apps/api/src` and `packages/domain`: a reader who knows the word knows every path.

- A feature module names a screen or a sub-area by package and the role by the file's suffix (`LessonsRoute`, `LessonsViewModel`, `LessonsUiState`). A piece two screens of one feature draw lives in a package named for what it draws, never in `common`, `shared` or another screen's package.
- `core:model` and `core:network` hold one package per feature: its types, answers and ports in the first, its `Api*` adapter and `*Mapping` files in the second. What names no domain word goes in `core:network`'s `platform`.
- A new thing goes in its feature's package of the module for its role. A new feature word is a new package in every module that holds the feature.
- The package and file-name grammars are the map's, their reasons ADR 056, sections 4 and 5.

## The contract

- The api's OpenAPI spec generates the Kotlin types and client into `core:network`'s build directory. They are the only wire shapes: no hand-written DTO, no edit to a generated file, no raw HTTP call beside the client.
- A state-changing request the api would apply twice goes through a sent-once API (`sendingOnce()` in `core:network`'s `platform/ApiRepositories.kt`), never the resending client: OkHttp silently retries a request on a stale pooled connection (#2327).
- A generated type stops at the `core:network` adapter that implements a port, or at the ViewModel's mapper; it never reaches a `UiState`, and a `UiState` never reaches the wire.
- A use case exists only where there is client-side logic, which here means the projection and, beside it, the study reminder's rule (ADR 046). A read goes from the ViewModel to the port.

## Session

The api's opaque session token travels as `Authorization: Bearer <token>`, added in one place in `core:network`. It is stored encrypted under an Android Keystore key, read only by `core:network`, and never logged, never in a `UiState`, never in plain `SharedPreferences`.

## Time and the lazy projection

- Only `app` binds `kotlin.time.Clock.System`. A ViewModel and the projection read `clock.now()`, never `System.currentTimeMillis()`.
- Between reads, a ViewModel draws from the last answer the api gave and `clock.now()`: `core:projection` derives the countdown to the next review (`countdownTo`), the day it falls on (`finishClockOf`), the repaint delay (`repaintDelay`) and the study reminder's instant. The device clock is never compared with the server's raw: when a read arrives the ViewModel stores the gap `readAt - clock.now()` and draws at `clock.now() + gap`, both written once as `gapOf` and `serverNow` in `core:model`'s `learning/reads/ServerNow.kt`, beside the read loops `ReadFollower` and `readUntilReached`, so a skewed device neither counts down wrong nor re-reads in a loop. A mutation's answer keeps the gap of the last read. A derived value is for drawing only: it is never sent and never stored as truth.
- A mutation re-reads the api's answer; the projection restarts from it.

## MVI

- `<Feature>UiState`: a `data class` (or a `sealed interface` of data classes), every field `val`, immutable collections. The only screen state.
- `<Feature>Intent`: a `sealed interface` of what the player did (`StudyTapped`, `RetryTapped`), never what the ViewModel should do.
- `<Feature>Effect`: a `sealed interface` of one-shot outcomes (`LessonStarted`, `AskToRecord`), sent through a buffered `Channel` exposed as `Flow`, never a `SharedFlow`, never stored in state. A replay-0 `SharedFlow` drops an effect no collector is there to take.
- The ViewModel exposes `state: StateFlow<<Feature>UiState>`, `effects: Flow<<Feature>Effect>` and `onIntent(intent: <Feature>Intent)`, nothing else.
- State stores what the player chose (a lesson id), never the resolved object; the resolved object is a getter over the list the same state holds.
- A visibility flag (a sheet, a dialog, a confirmation) lives in `UiState`. So does a refusal that stays beside the card that asked for it until the next read: it is state, not an `Effect`. `remember` holds only pure UI mechanics: scroll, focus, animation.
- A ViewModel never switches dispatcher: no `withContext`, no `Dispatchers.`; `core:network` owns its threading.
- A ViewModel never holds user-facing copy; it emits a typed value the screen resolves with `stringResource`. A refusal with fields reaches `UiState` as a typed value carrying the api's `params` (`SentenceFeedbackResult.BudgetSpent` with its `nextAt`), and the screen renders its line from `strings.xml` (ADR 038).
- A ViewModel is Compose-free. `./gradlew checkComposeFreeViewModels` fails any `*ViewModel.kt` or `*UiState.kt` importing `androidx.compose`; review also runs, expecting nothing:

```
rg -e 'stringResource|painterResource' -e '\bR\.' -e 'BuildConfig' -e '@Preview' -g '*ViewModel.kt' -g '*UiState.kt' apps/android
```

- `<Feature>Route` obtains the ViewModel with `koinViewModel()`, the default of its `viewModel` parameter, and takes no port (ADR 058); it collects state and effects, and hands `onIntent` to `<Feature>Screen`, which is stateless and never touches a repository.
- Every destination is `@Serializable`, fields included. The back stack (`rememberBackStack`, over `SavedBackStackSerializer` and Navigation 3's `NavKeySerializer`) saves each destination's JVM class name, `com.emm.mygame.Destination$Home`, and after process death restores it by `Class.forName` and that class's serializer, so an unserializable destination crashes only there, and a saved stack that names a class since moved, renamed or removed opens as a cold start; an `@SerialName` does not keep it. `DestinationTest` pins each destination's class name and serial name as literals, so a move or a rename that changes either fails.

## Copy

UI copy lives in `res/values/strings.xml`, never as a literal in Kotlin. Every `strings.xml` is generated from `packages/catalog`, `values/` from `en.json` and `values-es/` from `es.json`, and never edited by hand; its strings are ICU MessageFormat with named arguments (`apps/android/CLAUDE.md`, Gotchas).

- Every screen outside `feature:account` reads every string through `core:ui`'s `PlayerCopy` (`rememberPlayerCopy()`), which holds a `CopyReader` in American English and one in the scaffold language, the phone's language until the api names the player's. `CopyReader` is the one formatter: `text` formats a string's MessageFormat in the reader's own locale, as its days, times and lists are.
- A key `packages/catalog/src/fixedCopyKeys.ts` lists is fixed copy: `fixedCopy` or `fixedCopyResource` reads it in the scaffold language as a `String`.
- Every other key is chrome: `chrome` or `chromeResource` reads it by the `ChromePhase` as a `MyGameLabel`, the scaffold line alone, then English over the scaffold line in the both phase, then English alone. A component draws a chrome line through its `MyGameLabel` overload, which styles the scaffold line as the translation and gives each of the two lines its language. A control, a text field aside, never copies its drawn label into a `contentDescription`, a plain string that carries no language. A slot that takes only a `String`, a text field's name among them, takes the label's `spoken`: both lines, English first. A control's busy description and blocked reason take the `MyGameLabel` itself, since the control draws them in view.
- `feature:account` reads `stringResource` in the context `app` wraps around it: the phone's language before sign-in, the scaffold language in the settings, the email notice among them.

A preview's sample text is a fixture, not UI copy, and stays in the preview (`kotlin-style.md`, Previews).
