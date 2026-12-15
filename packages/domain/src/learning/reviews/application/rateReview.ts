import type { DomainError } from '#DomainError'
import type { MemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import { reviewMemoryCard } from '#memory/domain/reviewMemoryCard'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { CardRepository } from '../../domain/CardRepository'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson, WordId } from '../../domain/Lesson'
import { isLessonRetained } from '../../retention/domain/isLessonRetained'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import type { RetainedLessonRepository } from '../../retention/domain/RetainedLessonRepository'
import { type RatedReview, type ReviewRating, ratedReviewOf } from '../domain/AnsweredReview'
import type { AnswerReviewCommand } from '../domain/AnswerReviewCommand'
import type { DueReview } from '../domain/admitDueReview'
import type { PendingReview } from '../domain/PendingReview'
import type { PendingReviewRepository } from '../domain/PendingReviewRepository'
import type { ReviewLog } from '../domain/ReviewLog'
import type { ReviewLogEntry } from '../domain/ReviewLogEntry'
import { reviewLogEntryOf } from '../domain/reviewLogEntryOf'

export type RateReviewDependencies = {
  readonly cards: CardRepository
  readonly pendingReviews: PendingReviewRepository
  readonly reviewLog: ReviewLog
  readonly terms: MemoryTerms
  readonly retainedLessons: RetainedLessonRepository
}

export type AdmittedReview = {
  readonly review: DueReview
  readonly pending: PendingReview | undefined
  readonly held: ReadonlyArray<HeldCard>
  readonly now: Instant
}

const storeRetainedLesson = async (
  playerId: PlayerId,
  lesson: Lesson,
  retainedAt: Instant,
  { retainedLessons }: RateReviewDependencies,
): Promise<Result<RetainedLesson | undefined, DomainError>> => {
  const stored = await retainedLessons.retainedLessonsOf(playerId)
  if (!stored.ok) {
    return stored
  }
  if (stored.value.some(({ lessonId }) => lessonId === lesson.id)) {
    return ok(undefined)
  }
  const retained: RetainedLesson = { lessonId: lesson.id, retainedAt }
  const saved = await retainedLessons.save(playerId, retained)
  return saved.ok ? ok(retained) : saved
}

const cardsAfterAnswer = (
  held: ReadonlyArray<HeldCard>,
  wordId: WordId,
  card: MemoryCard,
): ReadonlyArray<HeldCard> =>
  held.map((heldCard) => (heldCard.wordId === wordId ? { wordId, card } : heldCard))

const lessonRetainedBy = async (
  playerId: PlayerId,
  { lesson }: DueReview,
  after: ReadonlyArray<HeldCard>,
  retainedAt: Instant,
  dependencies: RateReviewDependencies,
): Promise<Result<RetainedLesson | undefined, DomainError>> => {
  if (!isLessonRetained(lesson, after)) {
    return ok(undefined)
  }
  return storeRetainedLesson(playerId, lesson, retainedAt, dependencies)
}

const recordRating = async (
  { playerId, wordId }: AnswerReviewCommand,
  entry: ReviewLogEntry,
  card: MemoryCard,
  pending: PendingReview | undefined,
  { cards, pendingReviews, reviewLog }: RateReviewDependencies,
): Promise<Result<void, DomainError>> => {
  const saved = await cards.save(playerId, { wordId, card })
  if (!saved.ok) {
    return saved
  }
  if (pending !== undefined) {
    const cleared = await pendingReviews.delete(playerId, wordId)
    if (!cleared.ok) {
      return cleared
    }
  }
  return reviewLog.append(entry)
}

export const rateReview = async (
  command: AnswerReviewCommand,
  { review, pending, held, now }: AdmittedReview,
  rated: ReviewRating,
  dependencies: RateReviewDependencies,
): Promise<Result<RatedReview, DomainError>> => {
  const next = reviewMemoryCard(review.held.card, rated.rating, now, dependencies.terms)
  if (!next.ok) {
    return next
  }
  const entry = reviewLogEntryOf(command, review, pending, rated, next.value, now)
  const recorded = await recordRating(command, entry, next.value, pending, dependencies)
  if (!recorded.ok) {
    return recorded
  }
  const after = cardsAfterAnswer(held, command.wordId, next.value)
  const retained = await lessonRetainedBy(command.playerId, review, after, now, dependencies)
  return retained.ok ? ok(ratedReviewOf(rated, next.value, retained.value, after)) : retained
}
