import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import { isLessonPlacedOut } from '../../curriculum/domain/isLessonPlacedOut'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { LessonId, LessonWord, WordId } from '../../domain/Lesson'
import { type KeptWordTerms, wordsKeptForReviewOf } from '../../reviews/domain/wordsKeptForReviewOf'
import type { WordSupport } from '../../scaffold/domain/WordSupport'
import { wordSupportOf } from '../../scaffold/domain/wordSupportOf'
import type { FrameLearner } from './FrameLearner'
import type { KeepGoingSpans } from './KeepGoingSpan'
import { readingFrameOf } from './readingFrameOf'

export type LessonReader = FrameLearner & {
  readonly lessons: Pick<LessonCatalog, 'lessonOf'>
}

export type ReadableWord = {
  readonly wordId: WordId
  readonly word: string
  readonly support: WordSupport
  readonly frame: KeepGoingSpans
}

export type LessonReading = {
  readonly lessonId: LessonId
  readonly words: ReadonlyArray<ReadableWord>
  readonly keptCount: number
}

const readableWordOf = (
  word: LessonWord,
  isPlacedOut: boolean,
  learner: LessonReader,
): ReadableWord => ({
  wordId: word.id,
  word: word.acceptedForms[0],
  support: wordSupportOf(word, learner.cards.get(word.id), isPlacedOut, learner.scaffold),
  frame: readingFrameOf(word, learner),
})

export const lessonReadingOf = (
  lessonId: LessonId,
  learner: LessonReader,
  readAt: Instant,
  terms: KeptWordTerms,
): Result<LessonReading, DomainError> => {
  const lesson = learner.lessons.lessonOf(lessonId)
  if (lesson === undefined) {
    return err({ kind: 'LessonNotFound', lessonId })
  }
  const kept = wordsKeptForReviewOf([...learner.cards.values()], readAt, terms)
  if (!kept.ok) {
    return kept
  }
  const isPlacedOut = isLessonPlacedOut(lesson, learner.placedOutBands, learner.lessons)
  const shown = lesson.words.filter(({ id }) => !kept.value.has(id))
  return ok({
    lessonId,
    words: shown.map((word) => readableWordOf(word, isPlacedOut, learner)),
    keptCount: lesson.words.length - shown.length,
  })
}
