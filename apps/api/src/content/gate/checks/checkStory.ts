import { isUnitSaid } from '@mygame/domain'
import type { GateContent } from '../GateContent'

export const checkStory = ({ story, lexicon }: GateContent): ReadonlyArray<string> => {
  const lemmas = new Map(lexicon.map(({ id, lemma }) => [id, lemma]))
  const failures = story.units.flatMap((unit) => {
    const { wordId, forms } = unit
    const lemma = lemmas.get(wordId)
    if (lemma === undefined) {
      return [`${wordId} is not in the lexicon`]
    }
    return [
      ...(forms[0] === lemma ? [] : [`${wordId} lists ${forms[0]} first, not its lemma ${lemma}`]),
      ...(isUnitSaid(unit, story.firstLine) ? [`its first line holds ${lemma}`] : []),
    ]
  })
  return failures.map((failure) => `story ${story.id}: ${failure}`)
}
