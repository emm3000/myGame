# Licence of the datasets

Everything in `apps/ai/datasets/` but the folder `sentence-feedback/` is shared under the Creative Commons Attribution-ShareAlike 4.0 International licence (CC BY-SA 4.0), https://creativecommons.org/licenses/by-sa/4.0/. `sentence-feedback/` carries its own licence, `sentence-feedback/LICENSE.md`. The rest of the repository is not covered by this licence.

## The source

An example of a dataset copies a row of the frame worksheet: a card word of Townword's learning content with its frame, its gloss, its definition, its anchor frame and the frame filled with the other words of its lesson. That content comes from `apps/api/content/lessons/`, which is Adapted Material of the New General Service List 1.2 (NGSL 1.2) by Charles Browne, Brent Culligan and Joseph Phillips, licensed CC BY-SA 4.0, and is shared under the same licence; `apps/api/content/lessons/LICENSE.md` gives its sources and what Townword changed.

The folder `call/` copies no row: its scripted calls were written for Townword, and only the units its phrases name come from that content.

## What Townword added

Each example adds its id, the commit its row was copied from and the owner's label, `ok` or one of the five causes of the content review. A seeded defect is a row Townword rewrote to carry a cause; it is written here and never into `apps/api/content/`.

These additions are shared under the same licence: anyone may reuse them with attribution to the NGSL's authors and to Townword.
