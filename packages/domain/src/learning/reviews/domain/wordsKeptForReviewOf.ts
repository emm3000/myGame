import type { DomainError } from '#DomainError'
import { dueInstantOf } from '#memory/domain/dueInstantOf'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import type { WordId } from '../../domain/Lesson'

export type KeptWordTerms = {
  readonly memory: MemoryTerms
  readonly keptSecondsBeforeDue: number
}

export const wordsKeptForReviewOf = (
  cards: ReadonlyArray<HeldCard>,
  readAt: Instant,
  terms: KeptWordTerms,
): Result<ReadonlySet<WordId>, DomainError> => {
  const kept = new Set<WordId>()
  for (const { wordId, card } of cards) {
    const { lastReviewAt, lastRating } = card.stored
    const dueAt = dueInstantOf(card, terms.memory)
    if (!dueAt.ok) {
      return dueAt
    }
    const secondsToDue = dueAt.value.secondsSince(readAt)
    const isMissedAndWaiting = lastRating === 'again' && secondsToDue > 0
    const isNearReview = secondsToDue < terms.keptSecondsBeforeDue
    if (lastReviewAt !== null && isNearReview && !isMissedAndWaiting) {
      kept.add(wordId)
    }
  }
  return ok(kept)
}
