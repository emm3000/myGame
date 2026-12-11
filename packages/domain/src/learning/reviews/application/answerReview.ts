import type { DomainError } from '#DomainError'
import type { BandStartRepository } from '#holdout/domain/BandStartRepository'
import { type ReleaseContent, releasedLessonsOf } from '#holdout/domain/releasedLessonsOf'
import type { MemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import { reviewMemoryCard } from '#memory/domain/reviewMemoryCard'
import type { Clock } from '#platform/domain/Clock'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { CardRepository } from '../../domain/CardRepository'
import type { HeldCard } from '../../domain/HeldCard'
import { heldCardsOf } from '../../domain/HeldCards'
import type { Lesson, WordId } from '../../domain/Lesson'
import { isLessonRetained } from '../../retention/domain/isLessonRetained'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import type { RetainedLessonRepository } from '../../retention/domain/RetainedLessonRepository'
import { type AnsweredReview, ratedReviewOf } from '../domain/AnsweredReview'
import type { AnswerReviewCommand } from '../domain/AnswerReviewCommand'
import { admitDueReview, type DueReview } from '../domain/admitDueReview'
import { answerGradeOf } from '../domain/answerGradeOf'
import { freshPendingReview } from '../domain/freshPendingReview'
import type { PendingReview } from '../domain/PendingReview'
import type { PendingReviewRepository } from '../domain/PendingReviewRepository'
import type { ReviewLog } from '../domain/ReviewLog'
import type { ReviewLogEntry } from '../domain/ReviewLogEntry'
import { ratingOf } from '../domain/ratingOf'
import { reviewLogEntryOf } from '../domain/reviewLogEntryOf'

export type AnswerReviewDependencies = ReleaseContent & {
  readonly cards: CardRepository
  readonly bandStarts: Pick<BandStartRepository, 'bandStartsOf'>
  readonly pendingReviews: PendingReviewRepository
  readonly reviewLog: ReviewLog
  readonly lessons: LessonCatalog
  readonly clock: Clock
  readonly terms: MemoryTerms
  readonly retainedLessons: RetainedLessonRepository
}

const storeRetainedLesson = async (
  playerId: PlayerId,
  lesson: Lesson,
  retainedAt: Instant,
  { retainedLessons }: AnswerReviewDependencies,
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
  review: DueReview,
  before: ReadonlyArray<HeldCard>,
  after: ReadonlyArray<HeldCard>,
  retainedAt: Instant,
  dependencies: AnswerReviewDependencies,
): Promise<Result<RetainedLesson | undefined, DomainError>> => {
  const { lesson } = review
  const starts = await dependencies.bandStarts.bandStartsOf(playerId)
  if (!starts.ok) {
    return starts
  }
  const released = releasedLessonsOf(starts.value, before, dependencies).flatMap(({ words }) =>
    words.map(({ id }) => id),
  )
  const afterReview = after.filter(({ wordId }) => !released.includes(wordId))
  if (released.includes(review.word.id) || !isLessonRetained(lesson, afterReview)) {
    return ok(undefined)
  }
  return storeRetainedLesson(playerId, lesson, retainedAt, dependencies)
}

const markNearMiss = async (
  { playerId, wordId, answer }: AnswerReviewCommand,
  pending: PendingReview | undefined,
  pendingReviews: PendingReviewRepository,
): Promise<Result<AnsweredReview, DomainError>> => {
  const marked = await pendingReviews.save(playerId, wordId, {
    ...(pending ?? freshPendingReview),
    nearMissAnswer: answer,
  })
  return marked.ok ? ok({ kind: 'nearMiss' }) : marked
}

const recordRating = async (
  command: AnswerReviewCommand,
  entry: ReviewLogEntry,
  card: MemoryCard,
  pending: PendingReview | undefined,
  { cards, pendingReviews, reviewLog }: AnswerReviewDependencies,
): Promise<Result<void, DomainError>> => {
  const saved = await cards.save(command.playerId, { wordId: command.wordId, card })
  if (!saved.ok) {
    return saved
  }
  if (pending !== undefined) {
    const cleared = await pendingReviews.delete(command.playerId, command.wordId)
    if (!cleared.ok) {
      return cleared
    }
  }
  return reviewLog.append(entry)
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
  const grade = answerGradeOf(review.value, answer, pending, heldCardsOf(held.value), lessons)
  if (!grade.ok) {
    return grade
  }
  if (grade.value === 'nearMiss') {
    return markNearMiss(command, pending, pendingReviews)
  }
  const rating = ratingOf(grade.value, pending)
  const next = reviewMemoryCard(review.value.held.card, rating, now, terms)
  if (!next.ok) {
    return next
  }
  const entry = reviewLogEntryOf(command, review.value, pending, rating, next.value, now)
  const recorded = await recordRating(command, entry, next.value, pending, dependencies)
  if (!recorded.ok) {
    return recorded
  }
  const after = cardsAfterAnswer(held.value, wordId, next.value)
  const retained = await lessonRetainedBy(
    playerId,
    review.value,
    held.value,
    after,
    now,
    dependencies,
  )
  if (!retained.ok) {
    return retained
  }
  return ok(ratedReviewOf(rating, next.value, retained.value, after))
}
