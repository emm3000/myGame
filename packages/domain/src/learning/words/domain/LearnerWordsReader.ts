import type { StoredScaffold } from '#account/domain/StoredScaffold'
import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { CardWithReviews } from './CardWithReviews'

export type StoredLearnerWords = Pick<StoredScaffold, 'scaffold'> & {
  readonly cards: ReadonlyArray<CardWithReviews>
}

export interface LearnerWordsReader {
  storedWordsOf(
    playerId: PlayerId,
    lastReviews: number,
  ): Promise<Result<StoredLearnerWords, DomainError>>
}
