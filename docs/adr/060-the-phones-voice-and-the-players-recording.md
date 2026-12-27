---
status: accepted, the recording's file amended 2026-12-03, the web given a voice and a recording by ADR 061 on 2026-12-03, one sound at a time and its moving mark added 2026-12-08, one sentence at a time at Read more and on a text's screen added 2026-12-08, a recognition said before it is shown and a comparison's frame said by ADR 066, on the phone alone, the voice and the recording at a lesson's second part, the practice and the word lists on Android decided by ADR 068, a longer take that belongs to no frame admitted for a talk alone, on the phone alone, by ADR 071, the known gap of a recall's verdict closed by ADR 066, amendment of 2026-12-27, a caller's line said by the phone after the tap that answered or sent, and the text of what the learner said taken for a call alone and kept by nobody, by ADR 072, on the phone alone
date: 2026-12-03
---
# The phone's voice and the player's recording

## Context

The Android client is silent. Its manifest holds `INTERNET`,
`POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`, and no file of
`apps/android` speaks, plays or records. The owner wants to come out
able to use English in a job interview and in daily talk, and the game
has never let a word be heard. ADR 044 and ADR 049 left audio and
production out, for the owner to decide separately. On 2026-12-03 the
owner approved two slices, both on the phone alone: hear a word and
its frame, then record the frame and play it back. This ADR (#2404)
records what they may do before either ships.

The wire already carries every text there is to say, a frame and a
sentence as spans of `text` (`packages/contracts/src/learning/`):

- a word reading: `word` and `frame` (`../town/school/LessonState.ts`);
- a recognition: `word` and `frame` (`DueReview.ts`);
- a recall: `gloss` and `gappedFrame`, and no word. The word arrives
  only in the rated verdict, `correct` or `wrong` (`ReviewVerdict.ts`).
  A `nearMiss` verdict rates nothing and carries nothing;
- Read more: `frames` (`KeepGoingWord.ts`); a text: `sentences`
  (`OpenText.ts`).

## Decision

### The phone's voice

- **The phone says aloud only English the api sent**: a word, a frame,
  a text's sentence, exactly as sent. All of it is learning content,
  which ships only through the content gate (N5). The phone writes no
  text and decides no value, so N1 and N5 stand unamended. It never
  says a gloss, chrome or fixed copy.
- **It speaks only where the text is already on the screen.** The voice
  opens no new place to meet a word, so every rule on when a word is
  shown holds as written (ADR 042, ADR 057). A held-out word has no
  `reading`, so a word reading never says it.
- **No review speaks before its rated verdict, and a recall cannot.**
  The word a recall asks for is the answer, and the phone does not hold
  it until the verdict. A near-miss is not a verdict. A recognition
  waits too, so a review is answered from the page alone.
- **The voice is the phone's own `TextToSpeech` engine, in an en-US
  voice that needs no network**: its `isNetworkConnectionRequired()`
  is false and its features lack `KEY_FEATURE_NOT_INSTALLED`. No model,
  no key, no server, no new dependency, no request to the api.
- **A phone without such a voice says nothing and says why.** When the
  engine fails to start or holds no such voice, the control is drawn
  unavailable with its reason. It never falls back to another locale or
  to a network voice.
- **The manifest gains one `<queries>` entry**, the intent
  `android.intent.action.TTS_SERVICE`, which an app targeting Android
  11 or higher declares to reach the engine; the client targets SDK 37.
  Speech adds no permission.

### The player's recording

- **The player records a frame or a text's sentence the phone can say,
  and plays it back beside the phone's voice.** The player judges by
  ear. Nothing rates, transcribes or compares the recording.
- **It stays on the phone.** One take for each, in the app's no-backup
  files directory, replaced by the next take of that frame or sentence
  and all deleted at sign-out, tapped or ended. It is never sent, to
  the api or anywhere else. A take ends at 15 seconds.
- **A take is played only where its frame or sentence is on the
  screen**, as the phone's voice is. No screen lists takes.
- **It changes no card and no review log line.** It is practice, as a
  word reading is (ADR 042, *Reading changes nothing*), and the api
  never learns of it.
- **`RECORD_AUDIO` joins the manifest with this slice only**, asked at
  the first tap on the record control and never at launch. A denial
  leaves the control explaining itself, with a link to the phone's
  settings, as the study reminder does (ADR 046).

### The copy

- **The voice controls' labels and lines are fixed copy**, listed in
  `packages/catalog/src/fixedCopyKeys.ts`. The chrome list is closed
  (ADR 037, `docs/setting/chrome.md`).
- So the controls are always in the scaffold language, and **N6 is
  amended by row id** to name them. The ticket's copy reviewer settles
  the wording.

## Considered options

- **A network or cloud voice.** Rejected: a key, a cost and a third
  party that hears what the player studies, for a sentence the phone
  can say itself.
- **Recorded audio from a dictionary service.** Rejected: a third party
  at runtime, and a recording of a lemma alone, where the frame is what
  tells *read* from *read*.
- **Audio files shipped as content.** Not taken now: it needs a
  generator, storage and a content review that listens.
- **Chrome copy for the controls.** Rejected above.
- **Several takes per frame.** Rejected: the player judges by ear
  against the phone's voice, and older takes need a list to choose
  from, with controls and copy of its own.
- **A takes screen.** Rejected: a list of takes is a list of answers,
  and it would be a new place to meet a word.
- **One tap for the model and then the take.** Rejected: two taps
  suffice, and one tap needs a completion signal on `PhoneVoice`, a
  new state and a new key.

## Consequences

- No change to the api, the contracts, the domain or the database.
  `apps/android` gains a speaker and a recorder, each behind a port
  with a fake (`.claude/rules/android-testing.md`).
- `CONTEXT.md` gains **Phone's voice** and **Recording**. PRD W6 is
  untouched: both slices need the api's text, so offline play stays
  out.
- Known gap: the engine's pronunciation is not content. No gate and no
  content review hears it, and it differs by phone. This ADR picks no
  voice beyond en-US and offline.
- Known gap: after a recall's verdict the phone holds the word and the
  gapped frame, never the whole frame, so the voice says the word
  alone there. Saying the frame needs the verdict to carry it, a
  contract change its own ticket settles.
- A screenshot shows a control, not a sound: each slice's pull request
  names the phone the audio was heard on.

## Not decided

A transcript of what the player said and dialogue as a kind of text
(ADR 049) each need an ADR first; sentence feedback was decided by
ADR 062.

## References

- Issues #2404 and #2410; ADR 034, ADR 036, ADR 037, ADR 038, ADR 042,
  ADR 044, ADR 046, ADR 049, ADR 057, ADR 059; PRD N1, N5, N6, W6.
- Android Developers, read 2026-12-03:
  - `TextToSpeech`:
    https://developer.android.com/reference/android/speech/tts/TextToSpeech
  - `TextToSpeech.Engine` (`INTENT_ACTION_TTS_SERVICE`,
    `KEY_FEATURE_NOT_INSTALLED`):
    https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine
  - `Voice`:
    https://developer.android.com/reference/android/speech/tts/Voice
  - `Manifest.permission.RECORD_AUDIO`:
    https://developer.android.com/reference/android/Manifest.permission#RECORD_AUDIO
  - *Back up user data with Auto Backup*:
    https://developer.android.com/identity/data/autobackup
  - `Context.getNoBackupFilesDir()`:
    https://developer.android.com/reference/android/content/Context#getNoBackupFilesDir()

## Amendment (2026-12-03): the web speaks and records too (ADR 061)

This ADR decided for the phone alone. ADR 061, *The voice*, gives the
web both halves under the same rules, and holds what the browser
changes.

- **What is said, where, and when in a review are one rule for both
  clients.** So are one take for each frame or text's sentence, 15
  seconds, no list of takes, never sent, and deleted at sign-out,
  tapped or ended.
- **The engine, the manifest and the files above are the phone's.**
  The web's are ADR 061's: a `speechSynthesis` voice that is `en-US`
  and local, `MediaRecorder`, and the browser's own storage.
- **A take does not follow the player.** One recorded on the phone
  stays on the phone, and one recorded in a browser stays in that
  browser.
- **N6 names *the Android voice controls*.** ADR 061's Listen slice
  rewords the row to *the voice controls*.
- `CONTEXT.md` gains **Browser's voice**, and **Recording** names both
  devices.

## Amendment (2026-12-08): one sound at a time, and the button that makes it

On both clients one sound runs at a time; the button that sounds or
records shows a moving mark and stops it, and a take shows its time
left. *Listen* and *Play yours* each end and keep a running take before
they sound; *Play yours* stays drawn while a take records.

## Amendment (2026-12-08): one sentence at a time at Read more and on a text's screen

At *Read more* and on a text's screen, one sentence at a time holds the
voice controls, opened and closed by the link under it, on both clients.
