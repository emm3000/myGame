import type { LessonReading } from '@mygame/contracts'
import type {
  DomainError,
  LearnerSnapshot,
  LessonId,
  LessonLibrary,
  MemoryTerms,
  Result,
} from '@mygame/domain'
import { heldCardsOf, lessonReadingOf, ok, placedOutBandsOf } from '@mygame/domain'

export const presentLessonReading = (
  lessonId: LessonId,
  { cards, placementScores, scaffold, at }: LearnerSnapshot,
  lessons: LessonLibrary,
  memoryTerms: MemoryTerms,
): Result<LessonReading, DomainError> => {
  const placedOutBands = placedOutBandsOf(placementScores)
  const learner = { cards: heldCardsOf(cards), placedOutBands, scaffold, lessons }
  const reading = lessonReadingOf(lessonId, learner, at, {
    memory: memoryTerms,
    keptSecondsBeforeDue: lessons.keptSecondsBeforeDue(),
  })
  if (!reading.ok) {
    return reading
  }
  const { words, keptCount } = reading.value
  return ok({
    lessonId,
    words: words.map(({ wordId, word, support, frame }) => ({
      wordId,
      word,
      support,
      frame: [...frame],
    })),
    keptCount,
  })
}
