# The town

Status: proposal. Every row whose source reads *proposal* is invented here and waits on the owner's acceptance on the pull request; every other row restates the ADR or the code it names (`docs/setting/README.md`, Authorship).

The player is the new **mayor** (2779) of a small present-day **town** (364) in a neutral, unnamed English-speaking country, and grows it into a **city** (269) (ADR 035). The country is never named; the town carries the name the player gives it, shown as written in every language (ADR 040, `decisions.md` §10.4). No real place, brand, politics or person appears, and nothing is magic (`docs/setting/README.md`, Rules).

Every rank is the `SFI Rank` of `apps/api/content/lessons/ngsl-1.2.csv`. *Mayor*, *storage* and *truck* are ADR 035's game nouns. A word marked **graded reading only** is on no screen: it is not in `docs/setting/chrome.md`, so it waits for the graded texts of `decisions.md` §14, order 2, and is taught by the band lesson that holds it, never by a chrome lesson (ADR 037).

## The town

| Name | Rank | What the player sees | Source |
|---|---|---|---|
| town | 364 | The header's label beside the name the player gives the town; *Name your town* founds it on the first signed-in visit. | ADR 040 |
| city | 269 | The header reads *city* once the town's supplied people reach the content's count; nothing else changes. | ADR 040 |
| mayor | 2779 | The player, met once as *You are the mayor.* on the naming screen and addressed as *you* everywhere else; never given a name. | ADR 040, `chrome.md` |
| people | 57 | *People: 24 free, 96 at work*: supplied by a base count and the homes, occupied by every building level and every hire. | ADR 040 |

## The seven places

A new town starts with homes and the school at level 1 (ADR 040). Each place is one flat silhouette that gains a window at each of its ten levels, with no people in it (ADR 043, `docs/art/art-bible.md`). The rows below describe the place in words, never a picture.

| Content id | Label | Rank | What the player sees | Source |
|---|---|---|---|---|
| `homes` | *Homes* | home 161 | A short row of brick houses; each level raises the people the town supplies. | ADR 040 |
| `farm` | *Farm* | 1083 | A red barn beside rows of crops; produces food. | ADR 040 |
| `factory` | *Factory* | 1530 | A low brick works with one chimney; produces material. | ADR 040 |
| `powerStation` | *Power station* | power 331, station 709 | A small station with steel poles and power lines; produces power. | ADR 040 |
| `storage` | *Storage* | 2707 | A wide shed with large doors; one capacity for all four stocks. | ADR 040 |
| `school` | *School* | 146 | A two-floor school with tall windows; runs one lesson at a time, shortens it and raises the learning cap with its level. | ADR 040 |
| `office` | *Office* | 343 | An office block with a glass front; hires workers from level 1 and trucks from level 3. | ADR 040 |

Money has no place: it comes from **tax** (787, graded reading only), a base rate in content (ADR 040, `decisions.md` §9). The money card shows *Money* alone.

## The address

A town's address is region : area : site (ADR 040). No screen draws it.

| Name | Rank | What the player sees | Source |
|---|---|---|---|
| region | 677 | The one region every town is founded in, at its lowest free site, as `lowestFreeCell` places it. | ADR 040, `packages/domain/src/grid/lowestFreeCell.ts` |
| area | 204 | A numbered part of the region with one terrain. | ADR 040 |
| site | 494 | Free or holding a town. How many sites an area holds is the town's content: 15 today (`apps/api/content/town/town.json`, `sitesPerArea`). | ADR 040 |

### The three terrains

An area's terrain is set by its number (ADR 040). The rotation below is the one `terrainOf` returns (`packages/domain/src/town/domain/terrainOf.ts`).

| Terrain | Rank | Areas | What the player sees | Source |
|---|---|---|---|---|
| *Fields* | field 540 | 1, 4, 7 … | Flat green ground with crop rows; a town here gains food. | ADR 040; areas: `terrainOf` |
| *River* | 1176 | 2, 5, 8 … | A river across the ground; a town here gains power. | ADR 040; areas: `terrainOf` |
| *Hills* | hill 1670 | 3, 6, 9 … | Low rolling hills; a town here gains material. | ADR 040; areas: `terrainOf` |

The gain is the bonus to the town's own site (ADR 040).

## The hires

| Name | Rank | What the player sees | Source |
|---|---|---|---|
| worker | 673 | *Hire 5 workers*: the cheap, quick hire, hired from office level 1. | ADR 040 |
| truck | 2113 | The dearer, slower hire, hired from office level 3. | ADR 040 |
| team | 407 | *Your team: 5 workers*: the hires of one kind the town holds. | ADR 040, `chrome.md` |

## The people in the news

Characters exist only to carry language, each with one fixed voice and kept within the curriculum (`decisions.md` §10.5). None has a text yet: until graded reading ships, every Town News item is a chrome template (ADR 040), and this page names the speakers, not their lines.

| Name | Rank | Who they are | Source |
|---|---|---|---|
| the writer | writer 1024, graded reading only | The one person who writes Town News once its items are graded texts: short, plain reports in the past tense, the town's events and each season's weather news. | `decisions.md` §1.3, §9, §10.5; voice: proposal |
| a visitor | visitor 1398, graded reading only | Later, someone who comes to the town and asks for something in English, the first place for writing and interaction. Out of the rebuild. | `decisions.md` §9, §10.5 |

**No character has a proper name** (proposal). A proper name is a token outside the lexicon, and check 4 admits an unknown token in a graded text only when it is a lexicon word with its glosses (ADR 037); among names, check 9 exempts only *Townword* and the player's town name (ADR 040). Each person is named by a role word instead, which is itself a headword the band lessons teach. Short proper names, the same in every language, are the alternative `decisions.md` §10.4 allows; they would need an ADR that exempts them from check 4, as ADR 040 exempts the town's name from check 9.
