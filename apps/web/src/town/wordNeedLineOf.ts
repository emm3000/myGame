import type { BuildingKind, TownOverview } from '@mygame/contracts'
import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'

type NextLevel = NonNullable<TownOverview['buildings'][BuildingKind]['nextLevel']>

export type WordsNeeded = NonNullable<NextLevel['wordsNeeded']>

export const heldWordsOf = (
  standing: WordsNeeded['standing'],
  { stableWordCount, retainedWordCount }: TownOverview,
): number => (standing === 'stable' ? stableWordCount : retainedWordCount)

export function wordNeedLineOf(
  copy: PlayerCopy,
  { count, standing }: WordsNeeded,
  overview: TownOverview,
): Label {
  const held = heldWordsOf(standing, overview)
  return chromeWithFiguresOf(copy, (catalog, figure) =>
    catalog.townWordsNeeded({
      standing,
      needed: figure(String(count)),
      held: figure(String(held)),
    }),
  )
}
