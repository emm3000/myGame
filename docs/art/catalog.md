# Art catalog

Every family the game draws.

## The word drawings

Hand-written SVG under `apps/web-next/android-export/`, drawn to `art-bible.md` and checked by its rules (Model and size). The web draws the silhouette alone on a word's card. Android draws the VectorDrawables in `apps/android/core/designsystem/src/main/res/drawable/`, cut from each file by `pnpm --filter @mygame/web-next drawables`.

### Family: places

7 files, `places/<name>.svg`: a silhouette and ten windows each. Android: 7 drawables, `designsystem_word_<name>`, the name in snake case (`designsystem_word_power_station`). A word of `wordArtOf` draws its silhouette in `on-block`, with no windows, on the word's block; every other word has no art.

| File | Word | Silhouette | Hue |
|---|---|---|---|
| `homes` | *home* | two gabled houses side by side | `block-peach` |
| `farm` | *farm* | a barn with a hipped roof beside a round-topped silo | `block-mint` |
| `school` | *school* | a long hall under one roof, with a cupola | `block-periwinkle` |
| `office` | *office* | a tall block with a mast | `block-lavender` |
| `factory` | *factory* | a sawtooth hall beside a chimney | `block-peach` |
| `powerStation` | *station* | a low station beside a pylon with two arms | `block-mint` |
| `storage` | *storage* | a wide shed under one shallow gable | `block-periwinkle` |
