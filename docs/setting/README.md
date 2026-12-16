# Setting

Townword's world: a present-day town the player grows into a city (ADR 035). This directory replaced the medieval lore, written new and not adapted from it (`docs/research/english-pivot/decisions.md` §10.2).

## Structure

```
docs/setting/
  README.md      this file
  lessons.md     the lessons: their themes and items, each word with its NGSL 1.2 rank
  chrome.md      the chrome's closed word list, each word with its rank (ADR 040)
  town.md        the town, its seven places, its address and the people in the news
  workplace.md   the workplace the texts speak from since text-9, by role; a proposal (ADR 064)
```

`town.md` names the town, the region and the people in the news. The Spanish chrome around the first lesson lives in `packages/catalog/es.json`.

## Rules

- Every name and every word a player reads is an NGSL 1.2 word where one exists, with its rank recorded beside it (ADR 035). *Mayor*, *storage* and *truck* are the accepted game nouns outside the first bands, taught and never counted toward progress.
- American English; the season is *fall*.
- No real places, brands, politics or people, and no magic.
- A scaffold gloss in Spanish addresses the reader as tú, never vos.

## Authorship

The author writes or approves every page. A Claude session may draft one when a ticket asks for it and marks every invented fact as a proposal until the author accepts it.
