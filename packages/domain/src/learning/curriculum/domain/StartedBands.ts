import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { StartedBand } from './StartedBand'

export interface StartedBands {
  save(playerId: PlayerId, started: StartedBand): Promise<Result<void, DomainError>>
}
