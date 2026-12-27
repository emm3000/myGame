import type { Call } from './Call'
import type { Story, StoryUnit } from './Story'

export const unitsAskedFor = (
  { phraseWordIds }: Pick<Call, 'phraseWordIds'>,
  { units }: Story,
): ReadonlyArray<StoryUnit> =>
  phraseWordIds.flatMap((asked) => units.filter(({ wordId }) => wordId === asked))
