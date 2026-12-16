import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import { ok, type Result } from '#Result'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import { heldCardsOf } from '../../domain/HeldCards'
import type { AnsweredReview } from '../domain/AnsweredReview'
import type { AnswerReviewCommand } from '../domain/AnswerReviewCommand'
import { admitDueReview } from '../domain/admitDueReview'
import { answerGradeOf } from '../domain/answerGradeOf'
import { freshPendingReview } from '../domain/freshPendingReview'
import type { PendingReview } from '../domain/PendingReview'
import { reviewFormatOf } from '../domain/ReviewFormat'
import { ratingOf } from '../domain/ratingOf'
import { type RateReviewDependencies, rateReview } from './rateReview'

export type AnswerReviewDependencies = RateReviewDependencies & {
  readonly lessons: LessonCatalog
  readonly clock: Clock
}

const keepPending = async (
  { playerId, wordId }: AnswerReviewCommand,
  pending: PendingReview | undefined,
  kept: Partial<Pick<PendingReview, 'nearMissAnswer' | 'typedSentence'>>,
  answered: AnsweredReview,
  { pendingReviews }: AnswerReviewDependencies,
): Promise<Result<AnsweredReview, DomainError>> => {
  const saved = await pendingReviews.save(playerId, wordId, {
    ...(pending ?? freshPendingReview),
    ...kept,
  })
  return saved.ok ? ok(answered) : saved
}

export const answerReview = async (
  command: AnswerReviewCommand,
  dependencies: AnswerReviewDependencies,
): Promise<Result<AnsweredReview, DomainError>> => {
  const { cards, pendingReviews, lessons, clock, terms } = dependencies
  const { playerId, wordId, answer } = command
  const now = clock.now()
  const held = await cards.cardsOf(playerId)
  if (!held.ok) {
    return held
  }
  const review = admitDueReview(wordId, lessons.lessonOfWord(wordId), held.value, now, terms)
  if (!review.ok) {
    return review
  }
  const pending = await pendingReviews.pendingReviewOf(playerId, wordId)
  const graded = answerGradeOf(review.value, answer, pending, heldCardsOf(held.value), lessons)
  if (!graded.ok) {
    return graded
  }
  switch (graded.value.kind) {
    case 'nearMiss':
      return keepPending(command, pending, { nearMissAnswer: answer }, graded.value, dependencies)
    case 'compared':
      return keepPending(command, pending, { typedSentence: answer }, graded.value, dependencies)
    case 'graded': {
      const { grade, matchedFrame } = graded.value
      const format = reviewFormatOf(review.value.held.card)
      return rateReview(
        command,
        { review: review.value, pending, held: held.value, now },
        { rating: ratingOf(grade, pending, format), sentenceGrade: null, matchedFrame },
        dependencies,
      )
    }
  }
}
