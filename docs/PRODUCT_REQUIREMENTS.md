# Product requirements

Townword, a persistent trainer of the American English its learner uses every day: work talk, messages, phrasal verbs and speaking (ADR 063). A lesson, a review, a reading and an own sentence are the whole loop; nothing is produced, built, waited for or earned. Server-authoritative, resource-lean, English as the target with a scaffold language the player picks (ADR 035). A row whose slice has not shipped says so, and the slice that ships it removes the mark (ADR 041); a row superseded by an ADR keeps its id, which is never reused. Terms: `CONTEXT.md`. Setting: `docs/setting/`.

## Must have (MVP)

| Id | Requirement |
|---|---|
| M1 | A player creates an account, signs in and signs out; from ADR 038's step 4, sign-up also picks a scaffold language, `es` or `none`. At the first sign-in an account that has started no band and has neither taken nor skipped placement is offered it, only once band 1 is drafted and band 2 has a lesson (ADR 041, ADR 037), and may skip it to start at lesson 1; on Android the offer stands above Home's path while the server makes it (ADR 068): per band, 30 card words outside the chrome lessons, each recognized among 4 meanings; a band passed at 29 of 30 is placed out, its lessons still open, the check stops at the first band failed, and the score and its instant are stored per band (ADR 037, ADR 041). |
| M2 | Superseded by ADR 063. |
| M3 | Superseded by ADR 063. |
| M4 | Superseded by ADR 063. |
| M5 | Superseded by ADR 063. |
| M6 | Superseded by ADR 063. |
| M7 | Superseded by ADR 063. |
| M8 | Superseded by ADR 063. |

## Should have

| Id | Requirement |
|---|---|
| S1 | Lessons started and retained: a lesson starts at no cost and with no timer, needing no cap, and enters the cards of its words at once, once per player; it is refused only when the curriculum holds no such lesson or the learner holds a card for every word of it. A lesson is retained at the review after which every word of it the learner holds a card for, and at least one, is a retained word; that review stores the instant and never takes it back (ADR 035, ADR 036, ADR 039, ADR 045, ADR 063). |
| S2 | Superseded by ADR 063. |
| S3 | Superseded by ADR 063. |
| S4 | Superseded by ADR 063. |
| S5 | Superseded by ADR 063. |
| S6 | Superseded by ADR 063. |
| S7 | Password reset and email verification: single-use mailed links, a reset only to a verified email, an unverified email a notice with its resend and never a block, in Settings alone on Android and a banner on the web (ADR 015, ADR 068); each mail in the player's scaffold language (ADR 038). |
| S8 | Superseded by ADR 063. |
| S9 | Superseded by ADR 063. |
| S10 | Superseded by ADR 063. |
| S11 | Superseded by ADR 063. |
| S12 | Superseded by ADR 063. |
| S13 | Superseded by ADR 063. |
| S14 | Superseded by ADR 063. |
| S15 | Superseded by ADR 063. |
| S16 | Superseded by ADR 063. |
| S17 | Superseded by ADR 063. |
| S22 | The structure of the signed-in screens: the learner read feeds the next step, the lessons and the texts, and on the web the ring and the band lines too; on Android the tabs are Home, Review and Me: Home draws the lessons as a path for each topic, *At work* and *Day to day*, opens on what the next step names with its card open, and starts any lesson from its card, ahead of the next one too; the card of a studied lesson opens it again, its words and then Out loud, without the words kept for their review, whose number it says, and changes no card; Review, whose tab carries the count of reviews due, holds the reviews due, with more than five how many are heard, typed and written as whole sentences, with none when the next one is, then the words to work on, the first three each with how often it was missed, a button that practices all of them, ten at most, at Out loud, grading nothing and moving no review, and how many more are close to their review, and every open text, newest first; Me holds the last two words learned, each in its sentence as an achievement, then how many words the learner has to work on, can read, can name and has learned, each with what it means and a door to its list, where each word stands with its meaning, its sentence and *Listen*, the words to work on in the server's order and the others in the order of the lessons, and which says how many of its words are close to their review, a word kept for its review counted and never named, and Settings is one tap away in its header, with the email to confirm, the help language, the reminder, the theme and the sign-out; the end of the reviews, a lesson's own too, counts the words had at the first try, lists each missed word by its meaning and when it comes back, with its English word and its sentence unless it is due again or kept for its review, draws each word learned in the sitting as an achievement, and offers one way on, the practice of the missed words that may be shown or, with none, the next step, beside *Go home*; on the web the tabs are Today, Learn and Me; values repaint at most once a minute, except every second in the last minute of a countdown; every finish reads relative time plus the local clock when more than an hour away; a blocked action stays focusable, is announced with its reason and still sends (the api's answer is the verdict); the web's Today holds the next step as its first card, and *Keep going* while no review is due (ADR 027, ADR 042, ADR 063, ADR 068). |
| S23 | Multi-word units: phrasal verbs from the PHaVE List and phrases from the PHRASE List, each taught in one sense as a card like a word, in unit lessons of five once their words are taught, one after each run of four band lessons through lesson 67 and from lesson 68 one closing each round of a work lesson, a band lesson and a unit lesson, phrasal verbs first, with at least 2 lessons between two unit lessons (ADR 064); a unit counts in no band, placement never samples one; its recall types the whole unit into one gap per word, a slip inside one of its words is a near-miss, and a hint gives each word's first letter and letter count (ADR 044). |
| S24 | Later frames: a word or unit carries one to three frames; a word reading and a recognition show the anchor frame, and a recall shows a later frame once the player's stage reaches the lesson it is written for, chosen by the card's last review; the review log records the frame shown (ADR 044). |
| S25 | Texts and the band line: one running English text closes each run of four band lessons from lesson 31 through lesson 66 and every second round from lesson 68 (ADR 064), holds every card word of the last four lessons before it that are no unit lesson and no unknown token, and opens at `GET /texts/{textId}` once the player's stage reaches its lesson; the learner read lists the texts reached, newest first, the next step's `lessonToStudy` and `caughtUp` carry the newest, and its band lines give, for each started band, the words held of its card words outside the chrome lessons, which the web alone draws. On Android an open text is a node of the path, after the lesson it is written for and with no check, and a row of Review. A read advances nothing the server stores (ADR 049, ADR 068). |
| S26 | Sentence feedback, *not yet shipped (ADR 062)*: at *Out loud*, the second part of a lesson on Android, the player opens a link under a sentence just said and writes one of their own with its word, at most 200 characters, and a model answers through the AI service whether a fluent speaker would say it: `natural`, `corrected` with the sentence corrected, or `unclear`. A capital, the spacing of punctuation and the shape of a quote mark are not judged, and make no new sentence. The answer is stored once, changes no card, no review log line and no skill, and serves the same sentence from any player again without a new request to the model; a sentence is refused with a named reason when the service is unavailable or the day's feedback budget, 20 requests a player and 30 for all players together in any 24 hours, which `feedbackBudget` in `curriculum.json` holds, is spent. A line above the send control says each time that the sentence leaves the app for a model that can be wrong. No player sees an answer before the served candidate clears ADR 062's bar (ADR 062). |
| S27 | Sentence recall: a card in review at 7 days of stability or more is reviewed by its whole sentence, on Android: the learner reads the word's gloss and the gapped frame, puts the frame out of sight, says the whole sentence aloud and then types it; nothing records, requires or tracks the voice. The server compares the typed sentence with the frame, ignoring capitals and punctuation, except the apostrophe, which is spelling, and whose quote shape does not count. The same sentence is rated as a right recall is, Good, or Hard after a hint, and its verdict shows the frame, which the phone says at a tap; a different one comes back as a comparison with the differing words marked, which rates nothing, and the learner grades it `close`, rated Hard, or `missed`, rated Again, at `POST /reviews/{wordId}/grade`. The review log records the grade. The web skips a sentence recall and draws the other due reviews, and sends the learner to the phone only when nothing else is due (ADR 065, ADR 067). |

## Won't have (this phase)

| Id | Requirement | Reason |
|---|---|---|
| W1 | Armies, combat. The part ADR 035 re-cut into this row is superseded by ADR 063. | A game system; Townword trains everyday English and has no game (ADR 063). |
| W2 | Houses, messaging, diplomacy | Needs players. |
| W3 | Trade or market | A learner has nothing to trade; Townword has no goods and no money (ADR 063). |
| W4 | New land. The part ADR 035 re-cut into this row is superseded by ADR 063. | Multiplies every screen. |
| W5 | Real-money purchases | Free game. |
| W6 | Native mobile clients. ADR 034 admits a native client per platform beside the web: Jetpack Compose on Android first, then SwiftUI on iOS and macOS; Windows, Linux, a store listing before parity, push notifications and offline play stay out. Amended by ADR 046: one local study reminder on Android, at most once a day at a time the player picks, scheduled on the phone and never pushed, is admitted. | The web is responsive; a native client is a separate product. |
| W7 | Background job runner or scheduler | ADR 005; a job is admitted only with a measurement. |
| W8 | OAuth or magic-link sign-in | Email and password need no third party. |
| W9 | Superseded by ADR 063. | ADR 007, its ground, is superseded. |
| W10 | Daily streaks and consecutive-day bonuses, daily quests, appointment rewards, click-to-collect and season-only rewards | The Hooks to avoid of `docs/research/engaging-strategy-ui.md`: a streak becomes the game's goal instead of the player's, and a player away for a week comes back to more, never to a broken streak; an appointment or a season-only reward is Playing by Appointment; click-to-collect is Grinding; a daily quest list is what the note's fourth principle refuses for one goal derived from state (ADR 028). |

ADRs amend this table by row id.

## Non-functional

| Id | Requirement |
|---|---|
| N1 | The server is the only source of truth; the client never computes a value the server did not sign off on, except display interpolation, the Android study reminder's schedule, drawn from the instants the server sent (ADR 046), and the Android tally of a sitting's verdicts, which the end of the reviews draws and the phone never stores or sends, with the words learned in it, told by comparing two standings the server sent, the learner read held when the sitting opened and the one read after it (ADR 068). |
| N2 | Resource-lean: the api idles at zero CPU with no requests; a learner read, `GET /learner`, `GET /lessons/{lessonId}` or `GET /words`, is one call to the store and writes nothing; no process advances state on a timer. |
| N3 | A learner read, `GET /learner`, `GET /lessons/{lessonId}` or `GET /words`, answers in under 100 ms on the reference host, the production api function on Vercel with its Neon database (ADR 031), excluding network. |
| N4 | Every mutation of the learner is one transaction under the player's lock; two concurrent mutations serialize. |
| N5 | Content (the learning content: the lexicon of words with their frames, glosses and definitions, the lessons in their order, the grammar inventory and the texts) is data the domain reads, changeable without a code deploy. Learning content is drafted offline, never generated at runtime, and ships only through the content gate, a test in `pnpm gate` on order, frames, coverage, glosses and grammar, and the content review and merge (ADR 035, ADR 037). Amended by ADR 062: a model's answer to a sentence the player wrote is feedback, never learning content; the api asks the AI service for it at runtime, stores it once with the model and the prompt that gave it, and lets it decide no state. |
| N6 | Every learning text is American English, the target. The player's scaffold language, `es` or `none` at launch, supports each word by its stability: shown beside it under 7 days, on tap from 7, an English definition on tap from 30; under `none` the support is the English definition. Under `es` the chrome is Spanish until every chrome lesson is studied, both languages until every chrome lesson is retained, English after; under `none` it is English. Account screens, refusals, review verdicts, mail, the Android study reminder (ADR 046), the count and the missed words' title at the end of the Android reviews, a lesson's second part, *Out loud*, with the way on that leads to it, and a lesson's close button (ADR 068), the voice controls (ADR 060, ADR 061) and the Android sentence feedback, its controls, its notice, its kinds and its refusals (ADR 062), are always in the scaffold language. Spanish addresses the reader as tú, never vos. Every string a client or a mail shows comes from one message catalog per language, and refusals cross the wire as a kind and its parameters, never as prose (ADR 038); until those ship, the shipped copy is Spanish in one layer per client. Identifiers are English (ADR 035). |
| N7 | Every image ships with its source and complies with the art bible: an illustration of a word is hand-written SVG, so the file is its source (ADR 030, amendment of 2026-11-05). |
| N8 | Every signed-in screen meets WCAG 2.2 AA (ADR 027). |

## Acceptance criterion

A new learner signs up, starts lesson 1 with no town, reads its five words, answers their first reviews, closes the app, returns when the next reviews are due, and finds each one waiting at the instant ADR 036 predicts, on a server that made zero requests to itself while the app was closed.
