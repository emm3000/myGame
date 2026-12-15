import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { BandStart } from './BandStart'

export interface BandStartRepository {
  bandStartsOf(playerId: PlayerId): Promise<Result<ReadonlyArray<BandStart>, DomainError>>
  save(playerId: PlayerId, start: BandStart): Promise<Result<void, DomainError>>
}
