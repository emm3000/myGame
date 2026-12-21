import type { DomainError } from '#DomainError'
import { ok, type Result } from '#Result'
import { Instant } from '#time/Instant'
import { dueInstantOf } from '../domain/dueInstantOf'
import { MemoryCard, type StoredMemoryCard } from '../domain/MemoryCard'
import type { MemoryRating } from '../domain/MemoryRating'
import type { MemoryTerms } from '../domain/MemoryTerms'
import { retrievabilityOf } from '../domain/retrievabilityOf'
import { reviewMemoryCard } from '../domain/reviewMemoryCard'

const MILLISECONDS_PER_DAY = 86_400_000

export type PlannedReview = {
  readonly rating: MemoryRating
  readonly waitMilliseconds: number | 'untilDue'
}

export type FsrsChainPlan = {
  readonly name: string
  readonly terms: MemoryTerms
  readonly reviews: ReadonlyArray<PlannedReview>
}

export type FsrsStep = {
  readonly rating: MemoryRating
  readonly reviewedAt: Instant
  readonly state: StoredMemoryCard['state']
  readonly step: number | null
  readonly stability: number | null
  readonly difficulty: number | null
  readonly dueAt: Instant
  readonly retainedAt: Instant | null
  readonly retrievabilityAt: Instant
  readonly retrievability: number
}

export type FsrsChain = {
  readonly name: string
  readonly terms: MemoryTerms
  readonly enteredAt: Instant
  readonly steps: ReadonlyArray<FsrsStep>
}

const millisecondsAfter = (from: Instant, milliseconds: number): Instant =>
  Instant.fromEpochMilliseconds(from.epochMilliseconds + milliseconds)

const reviewInstantOf = (
  card: MemoryCard,
  { waitMilliseconds }: PlannedReview,
  terms: MemoryTerms,
): Result<Instant, DomainError> =>
  waitMilliseconds === 'untilDue'
    ? dueInstantOf(card, terms)
    : ok(millisecondsAfter(card.stored.lastReviewAt ?? card.stored.enteredAt, waitMilliseconds))

export const fsrsChainOf = (
  { name, terms, reviews }: FsrsChainPlan,
  enteredAt: Instant,
): Result<FsrsChain, DomainError> => {
  let card = MemoryCard.entered(enteredAt)
  const steps: FsrsStep[] = []
  for (const review of reviews) {
    const reviewedAt = reviewInstantOf(card, review, terms)
    if (!reviewedAt.ok) {
      return reviewedAt
    }
    const reviewed = reviewMemoryCard(card, review.rating, reviewedAt.value, terms)
    if (!reviewed.ok) {
      return reviewed
    }
    card = reviewed.value
    const dueAt = dueInstantOf(card, terms)
    if (!dueAt.ok) {
      return dueAt
    }
    const { state, step, stability, difficulty, retainedAt } = card.stored
    const retrievabilityAt = millisecondsAfter(dueAt.value, MILLISECONDS_PER_DAY)
    steps.push({
      rating: review.rating,
      reviewedAt: reviewedAt.value,
      state,
      step,
      stability,
      difficulty,
      dueAt: dueAt.value,
      retainedAt,
      retrievabilityAt,
      retrievability: retrievabilityOf(card, retrievabilityAt, terms),
    })
  }
  return ok({ name, terms, enteredAt, steps })
}
