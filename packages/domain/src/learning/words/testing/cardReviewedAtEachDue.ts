import { assert } from 'vitest'
import { dueInstantOf } from '#memory/domain/dueInstantOf'
import { MemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryRating } from '#memory/domain/MemoryRating'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { reviewMemoryCard } from '#memory/domain/reviewMemoryCard'
import type { Instant } from '#time/Instant'
import type { WordId } from '../../domain/Lesson'
import type { CardWithReviews } from '../domain/CardWithReviews'

export const cardReviewedAtEachDue = (
  wordId: WordId,
  enteredAt: Instant,
  ratings: ReadonlyArray<MemoryRating>,
): CardWithReviews =>
  ratings.reduce<CardWithReviews>(
    ({ card, latestReviews }, rating) => {
      const dueAt = dueInstantOf(card, defaultMemoryTerms)
      assert(dueAt.ok)
      const reviewed = reviewMemoryCard(card, rating, dueAt.value, defaultMemoryTerms)
      assert(reviewed.ok)
      return {
        wordId,
        card: reviewed.value,
        latestReviews: [{ rating, reviewedAt: dueAt.value }, ...latestReviews],
      }
    },
    { wordId, card: MemoryCard.entered(enteredAt), latestReviews: [] },
  )
