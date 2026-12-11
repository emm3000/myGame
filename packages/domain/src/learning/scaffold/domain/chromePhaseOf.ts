import type { HeldCard } from '../../domain/HeldCard'
import { holdsLessonCards } from '../../domain/holdsLessonCards'
import type { Lesson } from '../../domain/Lesson'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import type { Scaffold } from './Scaffold'

export type ChromePhase = 'scaffold' | 'both' | 'english'

export const chromePhaseOf = (
  scaffold: Scaffold,
  chromeLessons: ReadonlyArray<Pick<Lesson, 'id' | 'words'>>,
  cards: ReadonlyArray<Pick<HeldCard, 'wordId'>>,
  retainedLessons: ReadonlyArray<Pick<RetainedLesson, 'lessonId'>>,
): ChromePhase => {
  if (scaffold === 'none') {
    return 'english'
  }
  if (!chromeLessons.every((lesson) => holdsLessonCards(lesson, cards))) {
    return 'scaffold'
  }
  const isEveryChromeLessonRetained = chromeLessons.every(({ id }) =>
    retainedLessons.some(({ lessonId }) => lessonId === id),
  )
  return isEveryChromeLessonRetained ? 'english' : 'both'
}
