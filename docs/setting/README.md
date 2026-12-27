# Setting

Townword's world: a present-day English-speaking place that the lessons' words and texts speak from (ADR 035, ADR 063). This directory replaced the medieval lore, written new and not adapted from it (`docs/research/english-pivot/decisions.md` §10.2).

## Structure

```
docs/setting/
  README.md      this file
  lessons.md     the lessons: their themes and items, each word with its NGSL 1.2 rank
  chrome.md      the chrome's closed word list, each word with its rank (ADR 040)
  workplace.md   the workplace the texts speak from since text-9, by role; a proposal (ADR 064); Dana, the one person with a name, in a call alone (ADR 072)
```

The Spanish chrome around the first lesson lives in `packages/catalog/es.json`.

## Rules

- Every name and every word a player reads is an NGSL 1.2 word where one exists, with its rank recorded beside it (ADR 035). *Mayor* and *storage* are words outside the first bands that the chrome lessons teach, never counted toward progress.
- American English; the season is *fall*.
- No real places, brands, politics or people, and no magic.
- One person has a name, Dana, the learner's boss, in a call alone (ADR 072); a text or a frame names nobody.
- A scaffold gloss in Spanish addresses the reader as tú, never vos.

## Authorship

The author writes or approves every page. A Claude session may draft one when a ticket asks for it and marks every invented fact as a proposal until the author accepts it.
