import type { MemoryRating } from '#memory/domain/MemoryRating'
import type { PendingReview } from './PendingReview'
import type { ReviewFormat } from './ReviewFormat'
import type { SentenceGrade } from './SentenceGrade'

export type AnswerGrade = 'correct' | 'wrong'

const wasHelped = (pending: PendingReview | undefined, format: ReviewFormat): boolean =>
  pending !== undefined &&
  (pending.hintShown || (format === 'recall' && pending.nearMissAnswer !== null))

export const ratingOf = (
  grade: AnswerGrade | SentenceGrade,
  pending: PendingReview | undefined,
  format: ReviewFormat,
): MemoryRating => {
  switch (grade) {
    case 'wrong':
    case 'missed':
      return 'again'
    case 'close':
      return 'hard'
    case 'correct':
      return wasHelped(pending, format) ? 'hard' : 'good'
  }
}
