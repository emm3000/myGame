import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson } from '../../domain/Lesson'
import { heldCardsOf } from './heldCardsOf'
import { isWordRetained } from './isWordRetained'
import type { RetainedLesson } from './RetainedLesson'

export type RetainedWords = {
  readonly count: number
  readonly total: number
}

export const retainedWordsOf = (
  lessons: ReadonlyArray<Lesson>,
  retainedLessons: ReadonlyArray<Pick<RetainedLesson, 'lessonId'>>,
  cards: ReadonlyArray<HeldCard>,
): RetainedWords | null => {
  const lesson = lessons.find(({ id }) => !retainedLessons.some(({ lessonId }) => lessonId === id))
  if (lesson === undefined) {
    return null
  }
  const held = heldCardsOf(lesson, cards)
  if (held.length === 0) {
    return null
  }
  return { count: held.filter(isWordRetained).length, total: held.length }
}
