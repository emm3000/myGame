import type { MemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryRating } from '#memory/domain/MemoryRating'
import type { HeldCard } from '../../domain/HeldCard'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import { retainedWordCountOf } from '../../retention/domain/retainedWordCountOf'
import { stableWordCountOf } from '../../retention/domain/stableWordCountOf'
import type { SentenceGrade } from './SentenceGrade'
import type { WordComparison } from './wordComparisonOf'

export type ReviewRating = {
  readonly rating: MemoryRating
  readonly sentenceGrade: SentenceGrade | null
  readonly matchedFrame: string | null
}

export type RatedReview = ReviewRating & {
  readonly kind: 'rated'
  readonly card: MemoryCard
  readonly retainedLesson: RetainedLesson | undefined
  readonly stableWordCount: number
  readonly retainedWordCount: number
}

export type AnsweredReview =
  | { readonly kind: 'nearMiss' }
  | { readonly kind: 'compared'; readonly comparison: WordComparison }
  | RatedReview

export const ratedReviewOf = (
  { rating, sentenceGrade, matchedFrame }: ReviewRating,
  card: MemoryCard,
  retainedLesson: RetainedLesson | undefined,
  after: ReadonlyArray<HeldCard>,
): RatedReview => ({
  kind: 'rated',
  rating,
  sentenceGrade,
  matchedFrame,
  card,
  retainedLesson,
  stableWordCount: stableWordCountOf(after),
  retainedWordCount: retainedWordCountOf(after),
})
