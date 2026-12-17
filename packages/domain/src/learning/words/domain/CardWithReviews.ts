import type { MemoryRating } from '#memory/domain/MemoryRating'
import type { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'

export type LoggedRating = {
  readonly rating: MemoryRating
  readonly reviewedAt: Instant
}

export type CardWithReviews = HeldCard & {
  readonly latestReviews: ReadonlyArray<LoggedRating>
}
