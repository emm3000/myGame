import { levelWordNeedOf } from '@mygame/domain'
import type { GateContent } from '../GateContent'

export const checkWordNeed = ({
  lessons,
  topBuildingLevel,
  wordNeed,
}: GateContent): ReadonlyArray<string> => {
  const need = levelWordNeedOf(topBuildingLevel, wordNeed)
  const taught = lessons.reduce((count, { words }) => count + words.length, 0)
  if (need === null || taught >= need.count) {
    return []
  }
  return [
    `the lessons teach ${taught} words, short of the ${need.count} level ${topBuildingLevel} needs`,
  ]
}
