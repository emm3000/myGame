import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { HeldCards } from '../../domain/HeldCards'
import type { DueReview } from './admitDueReview'
import { gradeTypedAnswer } from './gradeTypedAnswer'
import type { PendingReview } from './PendingReview'
import { reviewFormatOf } from './ReviewFormat'
import type { AnswerGrade } from './ratingOf'
import { recognitionChoicesOf } from './recognitionChoicesOf'
import { isSameSentence } from './sentenceComparisonOf'
import { comparedFrameOf, type WordComparison, wordComparisonOf } from './wordComparisonOf'

export type GradedAnswer =
  | {
      readonly kind: 'graded'
      readonly grade: AnswerGrade
      readonly wholeFrame: string | null
    }
  | { readonly kind: 'nearMiss' }
  | { readonly kind: 'compared'; readonly comparison: WordComparison }

const recognitionGradeOf = (
  review: DueReview,
  answer: string,
  held: HeldCards,
): Result<GradedAnswer, DomainError> => {
  const chosen = recognitionChoicesOf(review.word.id, review.lesson, review.held.card, held).find(
    ({ choiceId }) => choiceId === answer,
  )
  if (chosen === undefined) {
    return err({ kind: 'UnknownChoice', wordId: review.word.id })
  }
  const grade = chosen.wordId === review.word.id ? 'correct' : 'wrong'
  return ok({ kind: 'graded', grade, wholeFrame: null })
}

const recallGradeOf = (
  { word }: DueReview,
  answer: string,
  pending: PendingReview | undefined,
  lessons: LessonCatalog,
): GradedAnswer => {
  const grade = gradeTypedAnswer(answer, word.acceptedForms, (typed) => lessons.isHeadword(typed))
  const wholeFrame = comparedFrameOf(word, pending?.shownFrame ?? null) ?? null
  if (grade !== 'nearMiss') {
    return { kind: 'graded', grade, wholeFrame }
  }
  return pending !== undefined && pending.nearMissAnswer !== null
    ? { kind: 'graded', grade: 'wrong', wholeFrame }
    : { kind: 'nearMiss' }
}

const sentenceGradeOf = (
  { word }: DueReview,
  answer: string,
  pending: PendingReview | undefined,
): Result<GradedAnswer, DomainError> => {
  if (pending !== undefined && pending.typedSentence !== null) {
    return err({ kind: 'SentenceAwaitingGrade', wordId: word.id })
  }
  const frame = comparedFrameOf(word, pending?.shownFrame ?? null)
  if (frame === undefined) {
    return err({ kind: 'FrameNotShown', wordId: word.id })
  }
  return isSameSentence(frame, answer)
    ? ok({ kind: 'graded', grade: 'correct', wholeFrame: frame })
    : ok({ kind: 'compared', comparison: wordComparisonOf(word, frame, answer) })
}

export const answerGradeOf = (
  review: DueReview,
  answer: string,
  pending: PendingReview | undefined,
  held: HeldCards,
  lessons: LessonCatalog,
): Result<GradedAnswer, DomainError> => {
  switch (reviewFormatOf(review.held.card)) {
    case 'recognition':
      return recognitionGradeOf(review, answer, held)
    case 'recall':
      return ok(recallGradeOf(review, answer, pending, lessons))
    case 'sentence':
      return sentenceGradeOf(review, answer, pending)
  }
}
