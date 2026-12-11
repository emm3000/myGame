import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson, LessonWord } from '../../domain/Lesson'

export const wordsWithoutCardOf = (
  lesson: Pick<Lesson, 'words'>,
  cards: ReadonlyArray<Pick<HeldCard, 'wordId'>>,
): ReadonlyArray<LessonWord> =>
  lesson.words.filter(({ id }) => !cards.some(({ wordId }) => wordId === id))
