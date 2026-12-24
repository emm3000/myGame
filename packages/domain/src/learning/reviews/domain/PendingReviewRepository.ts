import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { WordId } from '../../domain/Lesson'
import type { PendingReview } from './PendingReview'

export interface PendingReviewRepository {
  pendingReviewOf(playerId: PlayerId, wordId: WordId): Promise<PendingReview | undefined>
  pendingReviewsOf(playerId: PlayerId): Promise<ReadonlyMap<WordId, PendingReview>>
  save(
    playerId: PlayerId,
    wordId: WordId,
    pending: PendingReview,
  ): Promise<Result<void, DomainError>>
  saveAll(
    playerId: PlayerId,
    pending: ReadonlyMap<WordId, PendingReview>,
  ): Promise<Result<void, DomainError>>
  delete(playerId: PlayerId, wordId: WordId): Promise<Result<void, DomainError>>
  deleteShown(
    playerId: PlayerId,
    wordId: WordId,
    shownFrame: string,
  ): Promise<Result<void, DomainError>>
}
