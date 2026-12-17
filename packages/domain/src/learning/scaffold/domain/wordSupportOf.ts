import type { HeldCard } from '../../domain/HeldCard'
import type { LessonWord } from '../../domain/Lesson'
import type { Scaffold } from './Scaffold'
import { supportLevelOf } from './supportLevelOf'
import { supportTextOf } from './supportTextOf'
import type { WordSupport } from './WordSupport'

export const wordSupportOf = (
  word: LessonWord,
  held: HeldCard | undefined,
  isPlacedOut: boolean,
  scaffold: Scaffold,
): WordSupport => {
  const level = supportLevelOf(held, isPlacedOut, scaffold)
  return { shown: level.shown, ...supportTextOf(word, level) }
}
