import type { MemoryRating } from '#memory/domain/MemoryRating'
import type { PendingReview } from './PendingReview'
import type { SentenceGrade } from './SentenceGrade'

export type AnswerGrade = 'correct' | 'wrong'

const wasHelped = (pending: PendingReview | undefined): boolean =>
  pending !== undefined && (pending.hintShown || pending.nearMissAnswer !== null)

export const ratingOf = (
  grade: AnswerGrade | SentenceGrade,
  pending: PendingReview | undefined,
): MemoryRating => {
  switch (grade) {
    case 'wrong':
    case 'missed':
      return 'again'
    case 'close':
      return 'hard'
    case 'correct':
      return wasHelped(pending) ? 'hard' : 'good'
  }
}
