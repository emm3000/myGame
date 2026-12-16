import type { DomainError } from '#DomainError'
import { err, type Result } from '#Result'
import type { RatedReview } from '../domain/AnsweredReview'
import { admitDueReview } from '../domain/admitDueReview'
import { ratingOf } from '../domain/ratingOf'
import type { GradeSentenceCommand } from '../domain/SentenceGrade'
import type { AnswerReviewDependencies } from './answerReview'
import { rateReview } from './rateReview'

export const gradeSentence = async (
  { playerId, wordId, grade }: GradeSentenceCommand,
  dependencies: AnswerReviewDependencies,
): Promise<Result<RatedReview, DomainError>> => {
  const { cards, pendingReviews, lessons, clock, terms } = dependencies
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
  if (pending === undefined || pending.typedSentence === null) {
    return err({ kind: 'NoSentenceToGrade', wordId })
  }
  return rateReview(
    { playerId, wordId, answer: pending.typedSentence },
    { review: review.value, pending, held: held.value, now },
    { rating: ratingOf(grade, pending, 'sentence'), sentenceGrade: grade, matchedFrame: null },
    dependencies,
  )
}
