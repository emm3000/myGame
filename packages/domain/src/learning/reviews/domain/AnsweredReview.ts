import type { MemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryRating } from '#memory/domain/MemoryRating'
import type { HeldCard } from '../../domain/HeldCard'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import { retainedWordCountOf } from '../../retention/domain/retainedWordCountOf'
import { stableWordCountOf } from '../../retention/domain/stableWordCountOf'

export type AnsweredReview =
  | { readonly kind: 'nearMiss' }
  | {
      readonly kind: 'rated'
      readonly rating: MemoryRating
      readonly card: MemoryCard
      readonly retainedLesson: RetainedLesson | undefined
      readonly stableWordCount: number
      readonly retainedWordCount: number
    }

export const ratedReviewOf = (
  rating: MemoryRating,
  card: MemoryCard,
  retainedLesson: RetainedLesson | undefined,
  after: ReadonlyArray<HeldCard>,
): AnsweredReview => ({
  kind: 'rated',
  rating,
  card,
  retainedLesson,
  stableWordCount: stableWordCountOf(after),
  retainedWordCount: retainedWordCountOf(after),
})
