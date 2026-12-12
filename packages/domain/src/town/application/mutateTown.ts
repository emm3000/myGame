import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import { readInstantOf } from '../domain/readInstantOf'
import type { TownStores } from '../domain/TownStores'

export type TownMutation<T> = (stores: TownStores, clock: Clock) => Promise<Result<T, DomainError>>

export type MutateTownDependencies = {
  readonly unitOfWork: UnitOfWork<TownStores>
  readonly clock: Clock
}

export const mutateTown = <T>(
  playerId: PlayerId,
  mutation: TownMutation<T>,
  { unitOfWork, clock }: MutateTownDependencies,
): Promise<Result<T, DomainError>> =>
  unitOfWork.transact(async (stores) => {
    await stores.accounts.lockPlayer(playerId)
    const locked = await stores.towns.townOf(playerId)
    if (!locked.ok) {
      return locked
    }
    const mutatedAt = readInstantOf(clock.now(), locked.value?.storedAt)
    return mutation(stores, { now: () => mutatedAt })
  })
