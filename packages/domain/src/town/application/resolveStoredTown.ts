import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import { err, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import { finishBuildingWork } from '../building/domain/finishBuildingWork'
import type { ChangedTown } from '../domain/Town'
import type { TownCatalog } from '../domain/TownCatalog'
import type { TownRepository } from '../domain/TownRepository'

export const resolveStoredTown = async (
  playerId: PlayerId,
  towns: Pick<TownRepository, 'townOf'>,
  catalog: TownCatalog,
  now: Instant,
): Promise<Result<ChangedTown, DomainError>> => {
  const stored = await towns.townOf(playerId)
  if (!stored.ok) {
    return stored
  }
  if (stored.value === undefined) {
    return err({ kind: 'TownNotFound', playerId })
  }
  return finishBuildingWork(stored.value, catalog, now)
}
