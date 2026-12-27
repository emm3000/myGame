import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { CallOffer } from '../domain/CallPhrase'
import type { CallStores } from '../domain/CallStores'
import { admitCall, type CallTerms } from './admitCall'

export type ReadCallOfferDependencies = CallTerms &
  Pick<CallStores, 'learners' | 'calls'> & {
    readonly clock: Clock
  }

export class ReadCallOffer {
  constructor(private readonly dependencies: ReadCallOfferDependencies) {}

  async execute(playerId: PlayerId): Promise<Result<CallOffer, DomainError>> {
    return admitCall(playerId, this.dependencies, this.dependencies, this.dependencies.clock.now())
  }
}
