import type { StoredMemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryRating } from '#memory/domain/MemoryRating'
import type { PlayerId } from '#player/PlayerId'
import type { Instant } from '#time/Instant'
import type { WordId } from '../../domain/Lesson'
import type { ReviewFormat } from './ReviewFormat'
import type { SentenceGrade } from './SentenceGrade'

export type ReviewLogEntry = {
  readonly playerId: PlayerId
  readonly wordId: WordId
  readonly reviewedAt: Instant
  readonly format: ReviewFormat
  readonly answer: string
  readonly nearMissAnswer: string | null
  readonly hintShown: boolean
  readonly rating: MemoryRating
  readonly elapsedDays: number | null
  readonly shownFrame: string | null
  readonly sentenceGrade: SentenceGrade | null
  readonly before: StoredMemoryCard
  readonly after: StoredMemoryCard
}
