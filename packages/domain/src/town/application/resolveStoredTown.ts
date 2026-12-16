import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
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
  const finished = finishBuildingWork(stored.value, catalog, now)
  if (!finished.ok) {
    return finished
  }
  const town = finished.value.town
  const closed = town.hiring.close(now)
  return ok({
    town: town.changedBy(closed.state),
    events: [...finished.value.events, ...closed.events],
  })
}
