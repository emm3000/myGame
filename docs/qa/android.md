# Android QA plan

A QA peer walks the short written cases below on its own emulator, with Google's Android CLI as its hands, and reports each run as one comment on the pinned issue *QA runs: Android*. This plan adds no test framework and no code. It comes from the recommendation on #1183 and from run 0, #1179, whose table seeded the cases and whose setup became the recipes.

## Scope

The gate already drives every screen on Robolectric (`apps/android/CLAUDE.md`). A case here covers only what the gate cannot see:

- **The real api and database, end to end**: the acceptance criterion (`docs/PRODUCT_REQUIREMENTS.md`) and every verdict the server gives.
- **System services**: the alarm, the notification, the permission dialog, a reboot, a time or time zone change (ADR 046, *How Android schedules it*).
- **The real lifecycle**: background and return, rotation, process death, the real keyboard.
- **The phone's voice and the network**: an engine with no voice (ADR 060, ADR 066), and a send that never leaves the phone.
- **Real rendering**: dark theme, font scale 2.0, landscape and Spanish. These cases sit in *Rendering*.
- **TalkBack**, which is checked on the owner's phone only, because the emulator could not drive it (#1112). *Only a phone proves* lists what else the emulator cannot.

## Admission

- A case is admitted only if it cites a PRD row or an ADR section that exists on trunk, and only if it needs a device. A check a Robolectric test can make becomes a ticket for a gate test instead (`.claude/rules/android-testing.md`).
- The plan holds at most 30 cases, and 6 to 8 of them are the smoke suite. It holds 30 today, 7 of them smoke. A new case replaces one, and the id of a case that leaves is never used again.
- Edge cases come from the numbers the ADRs already hold: the levels on each side of 3 and of 7 (ADR 045), the 7 days of stability where a recall becomes a sentence recall (ADR 065), and midnight for the reminder's time (ADR 046).
- **Main Street.** ADR 057 replaced the old home screen with the Today and Town tabs (*One back stack, Today at its base*) and draws the review's and the word reading's way on and verdict in flow at the foot of their content, with no dock (#2003, #2004). A case outside *Rendering* checks only what the server answers and the catalog line drawn for it, never where a control sits, so it survives those tickets. A case about the layout they move waits in *Rendering*.
- Every expected result below was checked against trunk's code, the catalog keys in `packages/catalog/en.json` and `es.json`, and the ADRs, never against a comment.

## The case format

A case is written as steps and `Verify` lines, in the player's terms, never as taps. The step names the action, and the peer finds the control. Each case has:

- an id, a priority from P0 to P2 and its suites, `smoke`, `full` or `learning` (*The suites*);
- its **Source**, a PRD row or an ADR section;
- its **Setup**, which names a recipe below or says *none*.

A `Verify` line names the catalog key it reads, with its full namespace (`android.town.town_words_needed`), and gives the text in the account's scaffold language. A line in braces, such as `{count}`, is an ICU argument the server's answer fills.

### The suites

| Suite | Its cases | Its box |
|---|---|---|
| `smoke` | the 7 SMK cases | 50 min |
| `full` | the smoke cases and every case marked `full` | 90 min |
| `learning`, *Lessons and reviews* | SMK-03, SMK-04, LES-03, REV-01, REV-02, REV-03, NET-01 | 90 min |
| `learning`, *Layouts, bar and reminder* | RND-02, BAR-01, SMK-06, SMK-07, REM-01, REM-02, REM-04 to REM-09 | 90 min |

A run takes one row, its charter inside the box. The two `learning` halves are two runs, since together they pass one box:

- ***Lessons and reviews*** runs at the default scale, every case on an `es` account and again on a `none` one, with a verdict for each. A case here quotes the English of `none`; the `es` run reads the same keys in `es.json`. Once an `es` account holds a card of each of the 16 chrome lessons, its chrome is drawn in both languages (`chromePhaseOf`), so LES-03 from its step 3 and RND-02 read both.
- ***Layouts, bar and reminder*** runs RND-02 at font scale 2.0, in portrait and in landscape, on an `es` and a `none` account, and every other case once, at the default scale, on the account its Setup names.

## Setup

### The environment

- **The api** runs from the peer's worktree on the dispatch's `API_PORT`, over the peer's own Postgres and Mailpit containers, as `apps/api/CLAUDE.md` (*Local database*, *Local mail*) and `docs/agents/multi-session.md` (*Isolation*) describe. Never on Neon. On a fresh container, run `pnpm --filter @mygame/api db:migrate` before `pnpm --filter @mygame/api dev`.
- **The app** is the debug APK pointed at that api: `taskpolicy -c utility ./gradlew assembleDebug -Pmygame.apiBaseUrl=http://10.0.2.2:<API_PORT>/` in `apps/android`, then `adb -s emulator-<port> install -r app/build/outputs/apk/debug/app-debug.apk`.
- **The emulator** is the peer's own AVD, `mygame-<name>`, on API 36 (`apps/android/CLAUDE.md`, *Commands*). Every `adb` command carries `-s emulator-<port>`.
- **Accounts.** Each case that changes state starts on a fresh account, `qa-<scaffold>-<case>@qa.test` with the password `qa-password-1`, signed up in the app, or by the shortcut in **Shortcuts that keep the box** when the case only needs the account in its Setup. `<scaffold>` is `es` or `none`, as the case's Setup says. `<town name>` is any name that is not blank, as `FoundTown` takes it.
- **A bearer for the api**, when a Verify line reads the api: `curl -s -X POST http://localhost:<API_PORT>/auth/sign-in/native -H 'content-type: application/json' -d '{"email":"…","password":"qa-password-1"}' | jq -r .token`. That opens a second session and leaves the phone's alone.
- **Typing.** The recall and the sentence recall fields ask the keyboard to leave an answer as typed (ADR 036, rule 9); the own-sentence field and every other field do not, so the keyboard may still correct there. What was seen on an emulator is in PR #2721: Gboard 15.1.08 on API 36, with the keys tapped on those two fields, never `adb shell input text`, so tap a string that must stay misspelled; no other keyboard was tried. The whole sentences of REV-02, NET-01 and WRD-03 need `%s` for each space and `\'` for an apostrophe, the command in double quotes: `adb -s emulator-<port> shell "input text we\'re%sat%sschool"` types `we're at school`.
- **The database**: `docker exec -i mygame-<name>-pg psql -U postgres -d mygame_<name>`. Every SQL below runs there.

### Recipe: an account and a town by the api

The shortcut in **Shortcuts that keep the box**. An account that only learns needs no town: it stops after the first call (ADR 063, section 4). `SignUpRequestSchema` requires `scaffold`, `es` or `none`, beside the email and the password. `POST /town` is signed in: native sign-up sets no cookie and answers the session token, which the second call sends as an `Authorization` bearer. The first call prints `201`, the second `200`:

```sh
answer=$(mktemp)
curl -s -o "$answer" -w '%{http_code}\n' -X POST http://localhost:<API_PORT>/auth/sign-up/native \
  -H 'content-type: application/json' \
  -d '{"email":"qa-<scaffold>-<case>@qa.test","password":"qa-password-1","scaffold":"<scaffold>"}'
curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:<API_PORT>/town \
  -H "authorization: Bearer $(jq -r .token "$answer")" \
  -H 'content-type: application/json' -d '{"name":"<town name>"}'
```

A sign-up body without `scaffold` answers `400` with an empty body, and a taken email `409`. The token in `$answer` is a session of its own, so it also serves as the case's bearer for the api.

### Recipe: find the player and the town

```sql
SELECT p.id AS player_id, t.id AS town_id
FROM players p LEFT JOIN towns t ON t.player_id = p.id
WHERE lower(p.email) = lower('qa-none-wrd02@qa.test');
```

### Recipe: seed levels and stocks

Storage level 3 holds 3400 of each stock (`content/town/storage.json`), so the stocks never bind a word case. Replace `<homes_level>` with the level the case's Setup names: SMK-05 needs 1, WRD-01 needs 2, WRD-02 needs 6 and WRD-03 needs 7.

```sql
INSERT INTO town_buildings (town_id, building, level)
VALUES ('<town_id>', 'homes', <homes_level>), ('<town_id>', 'storage', 3)
ON CONFLICT (town_id, building) DO UPDATE SET level = excluded.level;
UPDATE towns SET money = 3000, food = 3000, power = 3000, material = 3000, stored_at = now()
WHERE id = '<town_id>';
```

### Recipe: seed cards

A word counts only as a card, and a lesson reads as studied once any of its words is a card (`holdsLessonCards` in `packages/domain`, the rule behind `isStudied`). A **stable word** has a stability of 7 or more. A **retained word** also has a `retained_at`, which the schema holds equal to `last_review_at` (ADR 045, *The words a town holds*). Take the words of the 70 lessons in curriculum order:

```sh
words=$(jq -rn '[inputs.wordIds[]] | map(@sh) | join(",")' apps/api/content/lessons/lesson-{1..70}.json)
```

On trunk `60f3fc465` it holds 350 words, 5 for each lesson, so lesson `k` ends at position `5k`. It starts `'lesson-1-1','lesson-1-2','lesson-1-3','lesson-1-4','lesson-1-5','word-1','word-2',…`, ready for `ARRAY[$words]`.

The first `<n>` of them as retained words, stability 30, last reviewed 20 days ago, so none is due:

```sql
INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at, retained_at)
SELECT '<player_id>', word_id, 'review', NULL, 30, 5, now() - interval '20 days', 'good', now() - interval '40 days', now() - interval '20 days'
FROM unnest(ARRAY[<words>]) WITH ORDINALITY AS w(word_id, position)
WHERE position <= <n>;
```

Change the selected values for the other kinds, and the `position` range for the words they take:

| Kind | `state`, `step` | `stability` | `last_review_at` | `retained_at` | Due | Reviewed by |
|---|---|---|---|---|---|---|
| Retained, not due | `review`, NULL | 30 | now − 20 days | `last_review_at` | no | |
| Stable, not retained, not due | `review`, NULL | 10 | now − 1 day | NULL | no | |
| In learning, due for its second recognition | `learning`, 1 | 2.3065 | now − 1 hour | NULL | yes | a recognition |
| Not yet stable, due for the day-2 recall | `review`, NULL | 2.3065 | now − 2 days 1 hour | NULL | yes | a recall, the word typed |
| Stable, not retained, due for the review that retains it | `review`, NULL | 8 | now − 9 days | NULL | yes | a sentence recall |
| Retained, due | `review`, NULL | 8 | now − 9 days | `last_review_at` | yes | a sentence recall |

The day-2 figures come from ADR 045's *Context*. A review rated Good 7 or more whole days after the last one retains the word (`retainedAtOf`). The due cards come in the order of their due instants (`dueCardsAt`). After seeding, open Today. A card the table marks due must be counted in `android.today.today_reviews_due`, *Reviews due: {count}*. If it is not, move its `last_review_at` back by one more day and look again.

**The format follows the card alone** (`reviewFormatOf`): a recognition in `learning`, a sentence recall in `review` at 7 days of stability or more, and a recall otherwise. What to type:

- **A recall** takes the word itself. Find it with `rg -n '"<word_id>"' apps/api/content/lessons/words.json`.
- **A sentence recall** takes the whole sentence of the gapped frame it shows. A capital and a mark do not count, and an apostrophe does. Find it by the gapped frame:

```sh
jq -r --arg gapped 'This is my ____.' '.. | objects | select(.gappedFrame? == $gapped) | .frame' apps/api/content/lessons/words.json
```

It prints `This is my home.`

### Recipe: a card in review at 7 days or more, due

Four sentence recalls, on the words at positions 1 to 4, due in that order. `position` keeps the order:

```sql
INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at, retained_at)
SELECT '<player_id>', word_id, 'review', NULL, 10.971, 2.1, now() - interval '15 days' + position * interval '1 minute', 'good', now() - interval '20 days', NULL
FROM unnest(ARRAY[<words>]) WITH ORDINALITY AS w(word_id, position)
WHERE position <= 4;
```

Read them with the account's bearer:

```sh
curl -s http://localhost:<API_PORT>/reviews -H "authorization: Bearer <token>" \
  | jq -c '.due[] | {wordId, mode, gapped: ([.gappedFrame[].text] | join("")), comparison}'
```

The first line it prints is `{"wordId":"lesson-1-1","mode":"sentence","gapped":"This is my ____.","comparison":null}`. With no other card held, the four sentences are *This is my home.*, *We're at school.*, *They work for us.* and *I don't have much money.*

### Recipe: a waiting comparison

A sentence that is not the same waits on the server for its grade, so a case can start at the comparison. The review must have been read once, since the read stores the frame the sentence is compared with (`FrameNotShown` otherwise). After the read above:

```sh
curl -s -X POST http://localhost:<API_PORT>/reviews/lesson-1-3/answer \
  -H "authorization: Bearer <token>" -H 'content-type: application/json' -d '{"answer":"they work us"}'
```

It answers the verdict `"kind":"comparison"`, with `for` marked `"isMissed":true`. The same read of `GET /reviews` now prints that comparison in place of `null`. Nothing is rated yet.

### Recipe: a near-miss

Only a recall has one. Seed the word at position 2 as *Not yet stable, due for the day-2 recall*, then send its two middle letters swapped:

```sh
curl -s -X POST http://localhost:<API_PORT>/reviews/lesson-1-2/answer \
  -H "authorization: Bearer <token>" -H 'content-type: application/json' -d '{"answer":"shcool"}'
```

It answers `{"verdict":{"kind":"nearMiss"}}`. The card is not rated, `pending_reviews.near_miss_answer` holds `shcool`, and a second near-miss is wrong. A typed string that is itself a word of the list is wrong at once, and so is a slip in a word of 3 letters or fewer (`gradeTypedAnswer`).

### Recipe: every lesson entered, with nothing due

No lesson is ready only when every word of the 70 lessons has a card, since no cap refuses a start (ADR 063, *Amendment of 2026-12-11*, section 1). Every word stable, none due, and the first review 2 days from now:

```sql
INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at, retained_at)
SELECT '<player_id>', word_id, 'review', NULL, 30, 5,
       now() - CASE position WHEN 1 THEN interval '28 days' ELSE interval '20 days' END,
       'good', now() - interval '40 days', NULL
FROM unnest(ARRAY[<words>]) WITH ORDINALITY AS w(word_id, position);
```

`GET /learner` then answers `nextStep.kind` `caughtUp`, with the reason `lessonsDone`, and a `nextDueAt` 2 days after its `readAt`.

### Recipe: what was rated

```sql
SELECT word_id, format, rating, sentence_grade, hint_shown, near_miss_answer
FROM review_log WHERE player_id = '<player_id>' ORDER BY id;
```

### Recipe: shift the server's time

The api reads `Date.now()` alone, so server time is made to pass by moving every stored instant back by the same interval. The state then matches a real wait. This shifts **every account in the database**, so seed before shifting, and shift only while the app is in the background with no request in flight. A shift past 30 days ends every session (`sessionLifetimeSeconds`), and the player signs in again. One statement per table keeps each row's instants in order under its checks:

```sql
DO $$
DECLARE t record;
BEGIN
  FOR t IN
    SELECT table_name,
           string_agg(format('%1$I = %1$I - interval %2$L', column_name, '2 days 10 minutes'), ', ') AS assignments
    FROM information_schema.columns
    WHERE table_schema = 'public' AND data_type = 'timestamp with time zone'
    GROUP BY table_name
  LOOP
    EXECUTE format('UPDATE %I SET %s', t.table_name, t.assignments);
  END LOOP;
END $$;
```

Edit the interval to suit the case. The season calendar is content (`town.json`'s `seasons.epoch`), so the shift does not move it. The state is that of a wait that ends now: it began one interval ago, under the seasons that ran then.

**Risk: a shift can be silently incomplete.** #1179's shift listed its 14 tables by hand, so a migration that added a timestamp column would have left that column unshifted, with no error. This recipe reads the columns from `information_schema`, but it still misses any instant that is not stored as `timestamp with time zone`: a `date`, a timestamp without a zone, an epoch number or text. Before each run, `rg -n 'timestamp\(|date\(|bigint\(|integer\(' apps/api/src -g '*Tables.ts'` must show every instant column as `timestamp(…, { withTimezone: true })`. Today the only `bigint` columns are identity ids. A shift that misses a column still runs cleanly and gives a state no real wait can reach. So a case that fails right after a shift is first checked against this rule before it is filed.

### Recipe: a phone with a voice, and one with none

The API 36 image has a US English voice in Google's engine, `com.google.android.tts`. A phone has a voice when a first recognition draws *Listen. What does the word mean?*; if a fresh AVD draws the page instead, wait for the engine to finish its own setup and open the app again.

To take the voice away, disable the engine and start the app again:

```sh
adb -s emulator-<port> shell pm disable-user --user 0 com.google.android.tts
adb -s emulator-<port> shell am force-stop com.emm.mygame
adb -s emulator-<port> shell am start -n com.emm.mygame/.MainActivity
```

To give it back, enable the engine, then stop and start the app with the same last two lines:

```sh
adb -s emulator-<port> shell pm enable com.google.android.tts
```

### Recipe: a cut network

Airplane mode cuts the emulator from the api and leaves `adb` connected. Type first, cut, then tap, so that the send is what fails. The second command ends once the phone has no network, since the api can still answer for an instant after the first:

```sh
adb -s emulator-<port> shell cmd connectivity airplane-mode enable
/usr/bin/timeout -k 1 10 sh -c 'until adb -s emulator-<port> shell nc -z -w 1 10.0.2.2 <API_PORT> 2>&1 | rg -q "Network is unreachable"; do sleep 1; done'
```

To put the network back, and wait at most 60 seconds until the phone connects to the run's own api:

```sh
adb -s emulator-<port> shell cmd connectivity airplane-mode disable
/usr/bin/timeout -k 1 60 sh -c 'until adb -s emulator-<port> shell nc -z -w 1 10.0.2.2 <API_PORT> 2>/dev/null; do sleep 1; done'
```

An exit of `124` means the wait ran out: after the cut, the phone never lost its network; after the return, it never reached the api. `137` means the same, the loop killed by `-k`. Never wait on `IS_VALIDATED` in `dumpsys connectivity`: it matches with the network cut too.

`adb -s emulator-<port> shell settings get global airplane_mode_on` answers `0` when the case ends.

### Recipe: the device clock and the alarm

- Read the reminder's alarm: `adb shell dumpsys alarm | rg -A4 'com.emm.mygame'`. The alarm is `RTC_WAKEUP`, and its pending intent carries `com.emm.mygame.STUDY_REMINDER_FIRED`.
- Read the posted notification: `adb shell dumpsys notification --noredact | rg -A12 'pkg=com.emm.mygame'`.
- Fire the alarm: set the clock to one or two minutes **before** it, `adb shell cmd alarm set-time <alarm epoch-ms minus 90000>`, then wait. Never set it past the alarm: that sends `TIME_SET`, and the app reschedules to the first chosen time after now, which is tomorrow, so no post can come that day (ADR 046, *When it fires*). Setting it before the alarm leaves the alarm where it was. The alarm is inexact (ADR 046): it fires within one hour of its time, the bound outside Doze and battery saver, and run 1 saw it fire at +1 minute. Wait up to that hour before marking the post missing in `dumpsys notification`.
- Change the time zone: `adb shell cmd alarm set-timezone <zone>`.
- Put the clock back when a case that moved it ends: `adb shell cmd alarm set-time $(($(date +%s) * 1000))`. A reboot returns the emulator to host time, so a clock left moved into a reboot makes the next case measure a different instant.

## Run rules

- **The hands are the Android CLI.** Read a screen with `android layout --device=emulator-<port>`, as every `adb` command carries `-s emulator-<port>`, and pass `--no-metrics` on every call, since the CLI sends usage data otherwise. While the CLI's device helper runs, `uiautomator dump` writes no file, so use one or the other. `android input`, a tap by text, needs 1.0.16625370 or later; with an older CLI, tap the `center` the layout gives. Read `~/.claude/skills/android-cli/references/interact.md` before the first `android layout`.
- **The journey rules** of the android-cli skill (`~/.claude/skills/android-cli/references/journeys.md`) apply to every case. Do each step exactly as written, and on its own. When the app disagrees with a `Verify` line, the app is wrong, and the case fails. Keep debugging to a minimum and report the failure. A crash, an exit or a freeze fails the case.
- **A count is read from the layout text**, never from a screenshot, since Google lists counting as inconsistent for agents.
- **A screenshot waits for the frame to settle.** After a rotation or a font-scale change, wait about 1 s, or read `android layout` first and shoot only once it shows the new orientation or scale: #1248's shot was likely a frame of the rotation, since trunk did not reproduce it. A fail that rests on one screenshot is backed by a second shot, or by a screenrecord (`adb -s emulator-<port> shell screenrecord --time-limit 10 /sdcard/<case>.mp4`, then `adb -s emulator-<port> pull /sdcard/<case>.mp4`), before it is filed.
- **The time box.** Smoke takes 50 minutes; full, and each half of `learning`, takes 90; the exploratory charter is included. Smoke's own server waits (the farm and homes 2) take about 5 minutes before any tapping; run 13 walked the 7 cases in 27 minutes, and the 15-minute charter comes on top, so the box holds them, rather than seeding them. Run 12 walked 27 cases of the full suite in 70 minutes, about 2.5 minutes a case, and its accounts and seeds took 15 minutes before the walk. Run 14 walked *Lessons and reviews* on both accounts in 38 minutes, before NET-01 held the session check; the other half of `learning` has not run yet. At run 12's rate:
  - *Lessons and reviews* is about 70 minutes of walk and 15 of charter: NET-01 is worth five cases, REV-02 three, LES-03 two and the other four one each, 14 for each of the two accounts.
  - *Layouts, bar and reminder* is about 60 minutes of walk and 15 of charter: 11 cases, and RND-02's 12 screens in two positions on two accounts, 48 looks at about 40 seconds each.
- **Shortcuts that keep the box.** A Setup-only account (one the case does not sign up itself) may be made with `POST /auth/sign-up/native` and, when the case needs a town, `POST /town`, as **Recipe: an account and a town by the api** runs them; SMK-01, whose steps sign up, signs up in the app. Accounts and seeds are made before the walk starts. SES-01 may use REM-09's sign-out.
- **Every run ends with one 15-minute exploratory charter** on what changed since the last run, which `git log --oneline <last run's SHA>..HEAD -- apps/android apps/api packages` lists. Repeated cases stop finding bugs. Record the charter in one line, and file what it finds as for any fail.

## Recording a run

One comment per run on the pinned issue *QA runs: Android*. If no such issue is open, the run's peer opens it with that title and pins it (`gh issue pin`). The comment follows this template:

```
Run <n> · <smoke|full|learning: lessons and reviews|learning: layouts, bar and reminder> · trunk <sha> · android-36 · <es|none> · <minutes> min · <tokens in> in / <tokens out> out
| Case | Verdict | Note |
|---|---|---|
| SMK-01 | pass | |
| REM-02 | fail | #<bug> |
| REM-08 | not run | the time box ran out |
Explored: <the charter, one line>. <What it found, or "Nothing found.">
Screenshots: tag qa-run-<n>
```

- **A `learning` run** has a verdict for `es` and one for `none` on each case that runs on both, in two columns, `es` and `none`, in place of *Verdict*.
- **Verdicts** are `pass`, `fail` and `not run`. A minor goes in the Note column only, with no issue, as #1179 does.
- **Entry:** CI's gate is green on that SHA (`gh run list --commit <sha>`). A local `pnpm gate` is not the entry check.
- **Exit:** every case has a verdict, or the time box ran out and the rest are marked `not run`.

### Screenshots

A screenshot is kept only for a fail. Never push one to a branch: `scripts/mygame-orphans` reports every remote branch but `trunk`, a live peer's and the single `assets` screenshot branch, which holds a PR's evidence. A tag, `qa-run-<n>`, holding only that run's failed cases' images, avoids that, since `scripts/mygame-orphans` and `scripts/mygame-wave-close` read only branches, never tags. Build it from the images in the scratchpad, against the peer's worktree, without touching a branch. The scratchpad is not a repository, so every command names the worktree:

```sh
blob=$(git -C <worktree> hash-object -w "$PWD/<file>.png")
tree=$(printf '100644 blob %s\t%s\n' "$blob" "<case>-<file>.png" | git -C <worktree> mktree)
commit=$(git -C <worktree> commit-tree "$tree" -m "qa: run <n> screenshots")
git -C <worktree> tag "qa-run-<n>" "$commit" && git -C <worktree> push origin "qa-run-<n>" && git -C <worktree> tag -d "qa-run-<n>"
```

For more than one image, write one `mktree` line per file. Link an image as `https://raw.githubusercontent.com/emm3000/myGame/qa-run-<n>/<case>-<file>.png`.

## Filing a bug

- One issue per bug, labelled `bug` and `needs-triage`.
- **Before filing**, repeat the case once on a fresh account, and search the open issues (`gh issue list --label bug --search "<words>"`). A fail that does not repeat is still filed as a bug, with *did not repeat* in the body.
- **The body** holds the case id, the run comment's link, the trunk SHA, the Setup, the steps, the expected result with its PRD or ADR source, the actual result and the screenshot's link.
- **The fix ticket writes the failing gate test first**, so a bug found by hand never needs finding by hand again.

## Cases

### Sessions

#### SMK-01 Sign up with Spanish help, then name the town · P0 · smoke

Source: PRD M1, M2; ADR 038, *The setting*; ADR 063, section 4
Setup: none; the app signed out, the phone in English

1. Create an account, choosing Spanish as the help language.
2. Verify the app opens on Today, its first card reading `android.today.today_study`, *Study lesson 1*, with no row of a town and no naming screen (ADR 063, section 4).
3. Open the Town tab. Verify the naming screen reads `android.town.town_naming_title`, *Ponle nombre a tu pueblo*, over the navigation bar. Press system Back, verify Today shows, and open the Town tab again (ADR 057, *The navigation bar*).
4. Name the town `Qaville` and start it. Verify the Town tab opens the town.
5. Verify it shows `Qaville`, with money, food, power and material at or just above 400, 300, 200 and 500 (`town.json`'s `startingStocks`), read on the Storage place (`android.town.town_place_storage`), the only place that draws all four.
6. Verify `players.scaffold` is `es` for that email.

#### SES-01 Sign out, then sign in to the same town · P1 · full

Source: PRD M1; ADR 046, *What the reminder is*
Setup: SMK-01's account, the reminder on (REM-01)

1. Open Me and sign out from its foot.
2. Verify the sign-in screen shows, with no `android.account.sign_in_session_ended` line.
3. Verify `dumpsys alarm` holds no alarm for `com.emm.mygame`.
4. Sign in with the same email and password.
5. Open the Town tab. Verify it shows the same town, with its levels kept.
6. Open Me. Verify the study reminder is off, so signing out cleared the switch.

#### SES-02 A scaffold change redraws the frame and keeps the words · P1 · full

Source: ADR 038, *The setting*; PRD N6
Setup: a `none` account with lesson 1 studied

1. Open Me and choose Spanish as the help language.
2. Verify `android.account.settings_saved`, *Guardado.*, and `android.account.settings_cards_kept`, *Tus palabras y tu progreso no cambian.*, both in Spanish.
3. Go back to the town. Verify its frame is drawn in Spanish.
4. Verify `players.scaffold_version` went up by 1 and the player's card count did not change.
5. Choose None again. Verify `android.account.settings_saved`, *Saved.*, and the frame back in English.

#### SES-03 Process death returns to the same screen, signed in · P1 · full

Source: PRD M1
Setup: any account with a town

1. Open Me.
2. Send the app to the background, then kill its process: `adb shell am kill com.emm.mygame`.
3. Reopen the app from Recents.
4. Verify Me shows, with no sign-in screen in between.
5. Go back. Verify Today shows.

### The acceptance criterion

#### SMK-02 Building work finishes while the app is closed · P0 · smoke

Source: PRD acceptance criterion; PRD M3, M6
Setup: a fresh `none` account with a named town, and a bearer for it

1. Start building work on the farm.
2. Note the countdown's finish, then close the app and swipe it out of Recents.
3. Wait until the finish has passed, plus one minute.
4. Open the app.
5. Verify the farm reads level 1, and the food rate is higher than it was before the work.
6. Verify each of the four stocks drawn matches `GET /town`'s `amount` for that resource, read with the bearer in the same minute, to within one minute's `ratePerHour`.
7. Open Today. Verify *Town News* (`android.today.today_news_title`) holds `android.ui.ui_news_building_work_finished`, *Farm: now level 1.* (the place's name as the catalog writes it).

### Lessons

#### SMK-03 Lesson 1 starts with no town, and its reviews are due at once · P0 · smoke, learning

Source: PRD S1; ADR 063, section 4; ADR 042, *A lesson's minutes teach its words*
Setup: a fresh `none` account with no town

1. Open Learn. Verify lesson 1 reads `android.school.school_lesson_words`, *5 words*, over `android.school.school_lesson_study`, *Study lesson 1*.
2. Open Today and tap `android.today.today_study`, *Study lesson 1*, on its first card. Verify the lesson's words open at once, one at a time, with `android.school.school_lesson_word_position`, *Word 1 of 5*, and no countdown.
3. Walk to the fifth word, scrolling down to `android.school.school_lesson_word_next`, *Next word*, where it is out of view. Verify each new word opens at its top, *Word 2 of 5* in view with no scroll, and the way on at the fifth reads `android.school.school_start_reviews`, *Start the reviews*.
4. Go back without starting them. Verify Today shows, its first card `android.today.today_reviews_due`, *Reviews due: 5*, over `android.today.today_read_words`, *Read the words*.
5. Open Learn. Verify it reads `android.school.school_reviews_due`, *Reviews due: 5*, and lesson 1 `android.school.school_lesson_studied`, *Studied*.
6. Open the Town tab. Verify it is still the naming screen, `android.town.town_naming_title`, *Name your town*.

#### LES-03 Read more, a text and a lesson's words can be read · P1 · learning

Source: PRD S25; ADR 049, *Texts*; ADR 057, *What Keep going offers*; ADR 060, *Amendment (2026-12-08): one sentence at a time at Read more and on a text's screen*
Setup: a fresh `none` account with no town; the words of lessons 1 and 2, positions 1 to 10, stable and not due (*Recipe: seed cards*)

1. Open Today. Verify its first card is *Study lesson 3* and, under `android.today.today_keep_going`, *Read more*, sentences are drawn, each with `android.ui.ui_voice_sentence_say`, *Say it*.
2. Tap *Say it* under one sentence. Verify `android.ui.ui_voice_listen`, *Listen*, and `android.ui.ui_voice_record`, *Record*, are drawn under it. Tap *Say it* under another. Verify the controls are under that one alone.
3. Close the app, seed positions 11 to 155 the same way, so the stage reaches lesson 31, and open it again. Coming back from the background reads nothing new. Verify *Read more* now holds one door, *A New Course*, and no sentence.
4. Open it. Verify the text's title and its sentences are drawn. Tap the word *live*. Verify its support is drawn: *to have your home in a place*, and on the `es` account *vivir* in its place.
5. Follow `android.school.school_go_to_lessons`, *Go to your lessons*, at the text's foot. Verify Learn lists *A New Course* under `android.school.school_texts`, *Read*, below the lessons.
6. At the top of Learn, study lesson 32. Verify *Word 1 of 5* with the word, its sentence and its support, then `android.school.school_lesson_word_next`, *Next word*, to the fifth.

### Reviews

#### SMK-04 The first recognitions are heard first, and Learn has none due after them · P0 · smoke, learning

Source: ADR 066, section 2; ADR 036, *The rules*, rules 2 and 5; PRD S22
Setup: SMK-03's account, with its 5 reviews due; a phone with a voice (*Recipe: a phone with a voice, and one with none*)

1. On Today, read the words and, at the fifth, start the reviews.
2. Verify the first review reads `android.learning.review_heard_prompt`, *Listen. What does the word mean?*, with the meanings, `android.ui.ui_voice_listen`, *Listen*, and `android.learning.review_show_sentence`, *Show the sentence*, and that neither the word nor its sentence is in the layout.
3. Choose the right meaning and check it without showing the sentence. Verify `android.learning.review_correct`, *Correct.*, and that the word and its sentence are now drawn, with *Listen* still there.
4. On the second review, tap *Show the sentence* before choosing. Verify the word and its sentence are drawn over `android.learning.review_recognition_prompt`, *What does it mean?*, with *Listen* kept and the link gone. Choose the right meaning. Verify *Correct.*
5. Answer the other three with their right meanings. Verify the round ends on `android.learning.review_nothing_due`, *No reviews due now.*
6. Go back to Today. Verify its first card is `android.today.today_study`, *Study lesson 2* (ADR 057, first card table).
7. Open Learn. Verify `android.school.school_no_reviews_due`, *No reviews due now.*, with `android.school.school_next_review`, *Next review:*, within 10 minutes (the learning step).

#### REV-01 A recall takes the keyboard as typed, and a near-miss gets a second try · P1 · full, learning

Source: ADR 036, *The rules*, rules 4, 5 and 9
Setup: a fresh `none` account with two cards due for their day-2 recall, the word at position 2, *school*, then the word at position 6, *town*, its `last_review_at` one minute later (*Recipe: seed cards*); no town is needed

1. Open the review. Verify `android.learning.review_recall_prompt`, *How do you say it in English?*, over the gloss and the sentence with its gap, and no *Listen*. Tap the answer field.
2. Verify the keyboard opens with its shift off, so the first letter would be lowercase.
3. Type `shcool` followed by a space, by tapping the keyboard's own keys, and submit with its *Done* key. Before #2721, Gboard turned `shcool ` into `school ` in this field.
4. Verify the field still holds `shcool` with its trailing space, and the verdict is `android.learning.review_near_miss`, *Almost. Check the spelling and try again.*
5. With the keyboard closed, ask for a hint. Verify the keyboard stays closed, `android.learning.review_hint_line`, *It starts with “s” and has 6 letters.*, is in view with no scroll, and the field is unchanged.
6. Correct the word and check it. Verify `android.learning.review_correct`, *Correct.*
7. Go on to the second recall, *We have a school in our ____.* It opens with the keyboard closed: tap the field, then type `twon` on the keyboard's keys, hide the keyboard with back and send it with *Check*. Verify the same near-miss line, in view, and the keyboard still closed.
8. Tap the field, and with the keyboard open scroll to *Ask for a hint* and tap it. Verify the keyboard stays open, *It starts with “t” and has 4 letters.* is in view above it, and a letter tapped next is typed with no other tap. Correct the word and check it. Verify *Correct.*
9. Verify `review_log` holds two rows, `recall` and `hard`, the first with `near_miss_answer = 'shcool '`, the space kept, since nothing trims the answer before it is stored (`answerReview.ts`), and the second with `twon`. Check it between brackets, `'[' || near_miss_answer || ']'`, so the space shows (*Recipe: what was rated*).

#### REV-02 A whole sentence: the same, after a hint, close and missed · P0 · learning

Source: PRD S27; ADR 065, sections 1 and 3; ADR 066, section 3; ADR 067, section 1
Setup: a fresh `none` account with no town and four sentence recalls due (*Recipe: a card in review at 7 days or more, due*); a phone with a voice

1. Start the reviews. Verify the first shows the gloss, *This is my ____.* and `android.learning.review_sentence_read_prompt`, *Read the sentence and think of the missing word. Then write the whole sentence without looking.*, with no *Listen*.
2. Go on with `android.learning.review_sentence_start`, *Write the sentence*. Verify the gloss stays, the sentence with its gap is gone, and `android.learning.review_sentence_write_prompt` reads *Say the whole sentence out loud, with the missing word in it. Then write it.* Say it, or say nothing: the field answers either way. Type `this is my home`, follow `android.learning.review_sentence_read_again`, *Read the sentence again*, and come back. Verify the typed sentence is still there. Verify there is no *Listen* yet. Check it. Verify *Correct.*, with the whole sentence *This is my home.* under `android.learning.review_comparison_frame`, *The sentence*. Tap *Listen*. Verify the voice says the sentence, and go on while it sounds: it stops at the next card.
3. On the second, ask for a hint. Verify *It starts with “s” and has 6 letters.* Write `we're at school`. Verify *Correct.*, with *We're at school.* under *The sentence* and *Listen* below it.
4. On the third, write `they work us`. Verify `android.learning.review_comparison_title`, *Your sentence is not the same.*, the whole sentence *They work for us.* under `android.learning.review_comparison_frame`, *The sentence*, `android.learning.review_comparison_missed`, *Missing from yours: for*, no `android.learning.review_comparison_extra` line, and `android.learning.review_grade_prompt`, *Did you have the word “work”?*
5. Send the app to the background, kill its process (`adb shell am kill com.emm.mygame`) and reopen it from Recents. Verify the same comparison waits, with its two choices and no field.
6. Tap *Listen*. Verify it reads `android.ui.ui_voice_record_stop`, *Stop*, while the voice sounds. Choose `android.learning.review_grade_close`, *I had the word*. Verify `android.learning.review_close`, *Close. You had the word.*, over `android.learning.review_close_returns`, *This word will come back in a whole sentence again.* Tap *Listen* again. Verify it sounds again.
7. On the fourth, write `I don't have much cash`. Verify *Missing from yours: money* and `android.learning.review_comparison_extra`, *Not in the sentence: cash*. Choose `android.learning.review_grade_missed`, *I didn't have the word*. Verify `android.learning.review_missed`, *You didn't have the word.*, `android.learning.review_correct_form`, *The right answer: money*, and `android.learning.review_returns`, *This word will come back in a few minutes.*
8. Verify `review_log` holds four `sentence` rows, in order: `good`; `hard` with `hint_shown`; `hard` with the grade `close`; `again` with the grade `missed` (*Recipe: what was rated*).

#### REV-03 With no voice a recognition is a page, and every review can still be answered · P1 · learning

Source: ADR 066, section 5; ADR 060, *The phone's voice*
Setup: a fresh `none` account with no town; the word at position 1 a sentence recall due, and the word at position 2 in learning, due for its second recognition (*Recipe: seed cards*); a phone with no voice

1. Start the reviews. On the sentence recall, write `this is home`. Verify the comparison, with *Listen* blocked over its reason, `android.ui.ui_voice_listen_blocked`, *Townword can't use a US English voice on your phone right now.* Read the reason on a screenshot: `android layout` does not print it.
2. Choose *I had the word*. Verify *Close. You had the word.*
3. Go on to the recognition. Verify the word *school*, its sentence and *What does it mean?* are drawn at once, with no *Show the sentence*, and *Listen* blocked with the same reason.
4. Choose the right meaning. Verify *Correct.*
5. Put the voice back (*Recipe: a phone with a voice, and one with none*).

#### BAR-01 A review falling due raises the bar's count while the Town tab is open · P1 · learning

Source: ADR 057, *The navigation bar*; PRD S22
Setup: a fresh `none` account with a named town; the words at positions 2 to 5 stable and not due, and the word at position 1 in learning, its `last_review_at` 7 minutes ago, so it falls due in 3 minutes (*Recipe: seed cards*)
Until #2700 merges, step 3 fails: the count does not rise until Learn is opened. That fail is expected. Record it with `#2700` in the Note column and file nothing.

1. Open Learn. Verify *No reviews due now.*, and no count on the bar's Learn tab.
2. Open the Town tab and stay on it, with no tap, until the review has fallen due, plus one minute.
3. Verify the Learn tab now carries `android.shell.shell_navigation_reviews_due`, *Reviews due: 1*.
4. Open Learn. Verify it reads *Reviews due: 1*.

### The network

#### NET-01 Each send cut before it leaves says so, and its retry counts once · P0 · learning

Source: PRD M1, S1, S26, S27; ADR 036, *The rules*, rule 8
Setup: a fresh `none` account with no town; the word at position 7, *people*, a sentence recall due, and the word at position 6, *town*, due for its day-2 recall (*Recipe: seed cards*). Every cut and every return is *Recipe: a cut network*

1. **Lesson start.** Open Learn, cut the network and study lesson 1. Verify `android.school.school_refusal_unexpected`, *We could not reach the server. Try again in a moment.*, under the lesson. Put the network back and study it again. Verify *Word 1 of 5*, and 5 cards more for the player in `cards`.
2. **Own sentence.** Type `I go home at five.` under the word, cut the network and tap `android.school.school_sentence_check`, *Check my sentence*. Verify `android.school.school_sentence_unavailable`, *The check is not available now. Your sentence was not checked. Try again later.*, the sentence still in its field, and no row in `sentence_feedback_requests`. Put the network back and check again. Verify one row there; the line is the same, since the run's api has no AI service.
3. **Hint.** Walk to the fifth word and start the reviews. On *Many ____ work at the school.*, drawn with the meanings of *work* and *school* inside it, cut the network and ask for a hint. Verify `android.learning.review_unreachable`, *We could not reach the server. Try again in a moment.*, in view with no scroll. Put the network back and ask again. Verify *It starts with “p” and has 6 letters.* This is a sentence's hint; step 6 cuts a recall's.
4. **Answer, a sentence.** Write `many people work at school`, cut the network and check it. Verify the same line and the sentence still in its field. Put the network back and check again. Verify the comparison, *Missing from yours: the*.
5. **Grade.** Cut the network and choose *I had the word*. Verify the same line, with the comparison and its two choices still there. Put the network back and choose it again. Verify *Close. You had the word.*
6. **Hint, then an answer, a word.** On *We have a school in our ____.*, cut the network and ask for a hint. Verify the same line. Put the network back, type `twon` and send it with *Check*. Verify `android.learning.review_near_miss`, *Almost. Check the spelling and try again.*, and the word still in its field: a cut hint sent no answer, so the word is sent at once.
7. Correct the word to `town`, hide the keyboard with back, cut the network and send it with *Check*, never with the keyboard's *Done*. Verify the same line, the keyboard still closed, and the word still in its field. Put the network back and ask for a hint. Verify *It starts with “t” and has 4 letters.* Check again. Verify the reviews are read again and the same review comes back with an empty field: the phone never resends a word it cannot know the fate of, whatever was asked since. Type it again and check it. Verify *Correct.*
8. Verify `review_log` holds one row for *people*, `hard` with the grade `close`, and one for *town*, `hard`, with `near_miss_answer = 'twon'`.
9. **Session check.** Stop the app (`adb -s emulator-<port> shell am force-stop com.emm.mygame`), cut the network and open the app (`adb -s emulator-<port> shell am start -n com.emm.mygame/.MainActivity`). It may read `android.account.sign_in_checking_session`, *Checking your session…*, for a moment. Verify it then shows `android.account.sign_in_brand`, *Townword*, over `android.account.sign_in_unreachable`, *We could not reach the server. Try again in a moment.*, and `android.account.sign_in_retry`, *Try again*, with no field and no `android.account.sign_in_title`, *Sign in to your town*. These lines are in the phone's language on both accounts, since the player's is not read yet. Put the network back and tap *Try again*. Verify Today opens, still signed in.

### Words open the town

The word cases run on `none` accounts, so that every line is in English whatever the chrome phase.

#### SMK-05 Level 2 needs no words, and level 3 is refused with none · P0 · smoke

Source: ADR 045, *Words open building levels from 3*; PRD M4, M5
Setup: a fresh `none` account; homes at level 1 and storage at 3, with 3000 of each stock (*Recipe: seed levels and stocks*)

1. On the Town tab, verify the homes' next level shows no `android.town.town_words_needed` line for level 2.
2. Start homes 2. Verify it is admitted, and let it finish.
3. Verify the homes' next level now reads `android.town.town_words_needed`, *Needs 10 words out of learning: 0 of 10*.
4. Verify the town reads `android.town.town_words_reviewed`, *Words out of learning: 0*, and `android.town.town_words_learned`, *Learned words: 0*.
5. Start homes 3. Verify the refusal `android.town.town_refusal_not_enough_words`, *This level needs 10 words out of learning and you have 0. Study new lessons and review the words that are due.*
6. Verify the money drawn is unchanged and the build slot is still empty.

#### WRD-01 The recall that holds the 10th stable word opens level 3 · P0 · full

Source: ADR 045, *What the player sees*
Setup: a fresh `none` account; homes at 2; 9 stable cards not due, and 1 card due for its day-2 recall (*Recipe: seed levels and stocks*, *Recipe: seed cards*)

1. Verify the homes' next level reads *Needs 10 words out of learning: 9 of 10*.
2. Start homes 3. Verify the refusal says *…needs 10 words out of learning and you have 9…*.
3. Answer the due recall with its word, unaided.
4. Verify `android.learning.review_correct`, *Correct.*, and no `android.learning.review_lesson_retained` line.
5. Go to the town. Verify *Words out of learning: 10*, and no `android.town.town_words_needed` line on the homes' next level.
6. Start homes 3. Verify it is admitted.

#### WRD-02 The standing switches at level 7, and the 50th retained word opens it · P0 · full

Source: ADR 045, *Words open building levels from 3*, *What the player sees*; ADR 065, section 1
Setup: a fresh `none` account; homes at 6; 49 retained cards not due, and the word at position 50, *tomorrow*, stable and due for the sentence recall that retains it (*Recipe: seed levels and stocks*, *Recipe: seed cards*)

1. Verify the homes' next level reads `android.town.town_words_needed` with the retained standing, *Needs 50 learned words: 49 of 50*.
2. Verify the town reads *Words out of learning: 50* and *Learned words: 49*.
3. Start homes 7. Verify the refusal *This level needs 50 learned words and you have 49. Study new lessons and review the words that are due.*
4. Answer the due review with its whole sentence, *The mayor will come tomorrow.*, unaided.
5. Verify `android.learning.review_correct`, then `android.learning.review_lesson_retained`, *You know every word of lesson 10 now:*, with the words of lesson 10.
6. Go to the town. Verify *Learned words: 50*. Start homes 7. Verify it is admitted.

#### WRD-03 A hint keeps a word from being learned, and a miss takes one out and keeps the level · P1 · full

Source: ADR 045, *Considered options* (*The decision, together*), *The words a town holds*, *Words open building levels from 3*; ADR 036, *The rules*, rule 5; ADR 065, section 3
Setup: a fresh `none` account; homes at 7; 48 retained cards not due; the word at position 49, *level*, retained and due, and the word at position 50, *tomorrow*, stable, not retained and due, its `last_review_at` one minute later (*Recipe: seed levels and stocks*, *Recipe: seed cards*)

1. Verify *Learned words: 49*, and the homes' next level reading *Needs 60 learned words: 49 of 60*.
2. On the first due review, *What ____ is your team?*, write `What thing is your team?`. Verify the comparison, *Missing from yours: level*. Choose *I didn't have the word*. Verify `android.learning.review_missed`, *You didn't have the word.*, *The right answer: level* and `android.learning.review_returns`, *This word will come back in a few minutes.*
3. On the second, *The mayor will come ____.*, ask for a hint. Verify `android.learning.review_hint_line`, *It starts with “t” and has 8 letters.* Write the whole sentence. Verify `android.learning.review_correct` and no `android.learning.review_lesson_retained` line.
4. Go to the town. Verify *Learned words: 48*: the missed word left the count and the helped one did not enter it. Verify the homes are still at level 7, reading *Needs 60 learned words: 48 of 60*.

### The study reminder

#### SMK-06 The switch is off, and turning it on asks for the permission then · P0 · smoke, learning

Source: ADR 046, *What the reminder is*
Setup: SMK-01's `es` account, or a fresh one by the api; nothing due, notifications never asked (on a used emulator, `adb -s emulator-<port> shell pm clear com.emm.mygame` resets it, and signs the player out)

1. Open Me while nothing is due. Verify the link `android.account.settings_reminder_offer`, *Activa un recordatorio de estudio*.
2. Verify the study reminder, `android.account.settings_reminder_title`, *Recordatorio de estudio*, is off, and no permission dialog showed before this step.
3. Turn the reminder on. Verify the system dialog asks for permission to send notifications.
4. Allow it. Verify the switch is on and the time reads *19:00*. On a `none` account it reads *7:00 PM*.
5. Verify the offer link is gone.

#### REM-01 A denied permission leaves the switch off, with the way to the phone's settings · P0 · full, learning

Source: ADR 046, *What the reminder is*
Setup: a fresh `es` account, notifications never asked (on a used emulator, `adb -s emulator-<port> shell pm clear com.emm.mygame` resets it, and signs the player out)

1. Open Me and turn the reminder on.
2. Deny the permission.
3. Verify the switch is off, with `android.account.settings_reminder_denied`, *Las notificaciones de Townword están desactivadas en los ajustes del teléfono.*, and the link `android.account.settings_reminder_open_settings`, *Abrir los ajustes de notificaciones*.
4. Follow the link. Verify the phone's notification settings for Townword open.
5. Allow notifications there and come back. Verify the denied line is gone.
6. Turn the reminder on. Verify it turns on with no dialog.

#### SMK-07 It fires with words waiting, and the tap opens Today · P0 · smoke, learning

Source: ADR 046, *When it fires*, *How Android schedules it*, *What it says*
Setup: an `es` account with the reminder on and reviews due (SMK-03 and SMK-06's steps, in Spanish)

1. Read the alarm. Verify one `RTC_WAKEUP` alarm for `com.emm.mygame` at the chosen time today, or tomorrow if that has passed.
2. Send the app to the background, set the device clock 90 seconds before the alarm and wait for it to fire (*Recipe: the device clock and the alarm*).
3. Verify one notification is posted: `android.app.reminder_cards_title`, *Tus palabras están listas.*, over `android.app.reminder_cards_text`, *Abre Hoy para repasarlas.*, on the channel `android.app.reminder_channel`, *Recordatorios de estudio*.
4. Verify the next alarm is at the chosen time on the following day.
5. Tap the notification. Verify Today opens alone with `android.today.today_reviews_due`, *Repasos pendientes: {count}*, and the notification is gone.
6. Go back. Verify the app closes, since Today is the only screen.
7. Put the clock back (*Recipe: the device clock and the alarm*).

#### REM-02 A lesson ready, with nothing due, fires that day with the lesson line · P1 · full, learning

Source: ADR 046, *When it fires*, *Worked examples* (*Reviews done, a lesson to start*)
Setup: a `none` account with the reminder on and lesson 1's five words stable and not due (*Recipe: seed cards*), so lesson 2 is ready to start and no review falls due before the coming chosen time

1. Verify the alarm is at the coming chosen time (today's, or tomorrow's once today's has passed), not at the next review's day.
2. Set the device clock 90 seconds before it and wait for it to fire.
3. Verify the post `android.app.reminder_lesson_title`, *A lesson is ready.*, over `android.app.reminder_lesson_text`, *Open Today to start it.*
4. Tap it. Verify Today shows alone, and back leaves the app.
5. Put the clock back (*Recipe: the device clock and the alarm*).

#### REM-04 Nothing to study by the chosen time posts nothing that day · P1 · full, learning

Source: ADR 046, *When it fires*, *Worked examples* (*Reviews done, nothing waiting*); ADR 063, *Amendment of 2026-12-11*, section 1
Setup: a `none` account with the reminder on, every lesson entered and the next review 2 days away (*Recipe: every lesson entered, with nothing due*)

1. Open Today. Verify its first card reads `android.today.today_no_reviews_due`, *No reviews due now.*, with `android.today.today_next_review`, *Next review:*, and offers no lesson. Verify the alarm is at the first chosen time at or after that review's instant, not today.
2. Set the device clock 90 seconds before the coming chosen time (today's, or tomorrow's once today's has passed) and wait past it.
3. Verify no notification is posted.
4. Put the clock back (*Recipe: the device clock and the alarm*).

#### REM-05 The alarm survives a reboot · P0 · full, learning

Source: ADR 046, *How Android schedules it*
Setup: SMK-07's account, the reminder on, an alarm set; the device clock on host time (put the clock back after SMK-07, since a reboot returns it to host time and the alarm would be measured at a different instant)

1. Note the alarm's instant.
2. Reboot the emulator (`adb reboot`), and wait for `sys.boot_completed` to read 1. Do not open the app.
3. Verify the alarm for `com.emm.mygame` is back at the same instant.

#### REM-06 A time zone change keeps the chosen local time · P1 · full, learning

Source: ADR 046, *How Android schedules it*
Setup: SMK-07's account, the reminder on, the zone America/Lima

1. Note the alarm's UTC instant.
2. Change the time zone to Europe/Madrid.
3. Verify the alarm moved to the chosen local time in Madrid's zone.

#### REM-07 A reminder at midnight is set for the coming midnight · P1 · full, learning

Source: ADR 046, *What the reminder is*, *When it fires*
Setup: a `none` account with the reminder on and reviews due

1. In Me, set the time to *12:00 AM*.
2. Verify the alarm is at the coming local midnight, the start of tomorrow's date.

#### REM-08 A revoked permission shows the switch off and posts nothing · P1 · full, learning

Source: ADR 046, *How Android schedules it*, *What the reminder is*
Setup: SMK-07's account, the reminder on, reviews due

1. Revoke the permission: `adb shell pm revoke com.emm.mygame android.permission.POST_NOTIFICATIONS`.
2. Open the app, then Me. Verify the switch is off, with `android.account.settings_reminder_denied` and its link.
3. Set the device clock 90 seconds before the alarm and wait for it to fire.
4. Verify no notification is posted, and that the alarm moved to the chosen time on the following day, which shows it fired.
5. Put the clock back (*Recipe: the device clock and the alarm*).

#### REM-09 Signing out cancels the alarm and removes the reminder · P1 · full, learning

Source: ADR 046, *What the reminder is*
Setup: SMK-07's account, the reminder posted and still in the shade

1. Open Me and sign out.
2. Verify the posted reminder is gone and `dumpsys alarm` holds no alarm for `com.emm.mygame`.
3. Reboot. Verify no alarm comes back.

## Rendering

Each one owes its checks in light, in dark and at font scale 2.0 (`adb shell settings put system font_scale 2.0`, then 1.0 to restore it), with one run in Spanish.

#### RND-01 At font scale 2.0 the screens keep every label whole · P1 · full

Source: ADR 057, *What the slices still owe*
Setup: a fresh `none` account with a town; dark theme (`adb shell cmd uimode night yes`); font scale 2.0

1. Walk Today, Town and a place's page.
2. Verify no text is cut, and the place page's art is no larger than at font scale 1.0.
3. Verify the navigation bar's four labels and the button on Today's first card, which a fresh account's setup makes the lesson 1 offer (`FirstCard.Study`), show whole.
4. Turn the phone to landscape. Verify the same.

#### RND-02 At font scale 2.0 every learning screen keeps its labels whole, upright and on its side · P1 · learning

Source: ADR 057, *What the slices still owe*; ADR 065, section 3; ADR 066, section 2
Setup: a fresh account with no town, once `es` and once `none`; the words at positions 1, 2 and 3 due for a recognition, a day-2 recall and a sentence recall, and positions 4 to 155 stable and not due (*Recipe: seed cards*); a phone with a voice; font scale 2.0

Walk the screens below. At each one, look in portrait, then in landscape, then turn back (`adb shell settings put system accelerometer_rotation 0`, then `user_rotation 1` for landscape and `0` for portrait). Verify in both that no label is cut and every control can be reached by scrolling. The typed sentence and the typed word survive the turn. A turn closes the keyboard, so tap the field again in landscape. The word *work* shows a later frame at this stage, not lesson 1's.

| Screen | How to reach it |
|---|---|
| Today | open the app |
| Learn | its tab |
| A text | Learn, *A New Course* |
| The sentence recall, to read | start the reviews |
| The sentence recall, to write | *Write the sentence*, the keyboard up, any sentence typed that is not the same |
| A send that was cut | cut the network and check the sentence (*Recipe: a cut network*) |
| The comparison | put the network back and check it again |
| A verdict | *I had the word* |
| The recall, the keyboard up | the next review, its word typed |
| The recognition, heard first | the next review |
| The recognition, shown | *Show the sentence* |
| A lesson's words | Learn, *Study lesson 32* |

When the case ends, put `font_scale` back to 1.0 and `accelerometer_rotation` back to 1.

#### TB-01 TalkBack meets the next step first · P1 · full · owner's phone

Source: ADR 057, *The navigation bar*; #1112
Setup: the owner's phone with TalkBack on

1. Open Today and swipe forward from the top.
2. Verify the order is the header, Today's first card, the rest of the screen, then the navigation bar.
3. Verify the Learn tab reads its label and, while reviews are due, how many.
4. Run a review. Verify the card comes before the way on, and the verdict is spoken once.

## Only a phone proves

The emulator starts with `-no-audio` (`apps/android/CLAUDE.md`, *Commands*), and it could not drive TalkBack (#1112). A run that reaches one of these on the emulator says in its comment what it left unproven:

- **How *Listen* sounds**: the word and then its sentence at a recognition, the sentence alone at a comparison, in a clear US English voice. The emulator proves only that the button turns to *Stop* and back.
- **A recording**: *Record*, then *Play yours*, gives back the learner's own voice.
- **TalkBack**: TB-01.

## Not covered

- **Android 12 and lower**, where no runtime permission is asked, so a phone with notifications off reads the denied line at once. Covering it needs a second AVD, on API 31.
- **Doze and battery saver.** ADR 046 sets no bound on how late the reminder comes there, so no `Verify` line could fail.
- **A 25-hour day**, when the clocks go back. Covering it needs a time zone with DST, crossing the fold.
- **Placement's own screens.** The gate drives them, and their server answers are covered by the api suite.
- **A sentence feedback's answer.** The run's api has no AI service, so every check of an own sentence answers that it is not available (`apps/api/CLAUDE.md`, *Local AI service*). NET-01 covers the send.
