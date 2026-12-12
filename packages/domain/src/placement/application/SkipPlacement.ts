import { readScaffold } from '#account/application/readScaffold'
import type { DomainError } from '#DomainError'
import { mutateLearner } from '#learning/application/mutateLearner'
import type { BandCatalog } from '#learning/curriculum/domain/BandCatalog'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { SkippedPlacement } from '../domain/Placement'
import type { PlacementRepository } from '../domain/PlacementRepository'
import type { PlacementStores } from '../domain/PlacementStores'
import type { PlacementView } from '../domain/PlacementView'
import type { PlacementWordCatalog } from '../domain/PlacementWordCatalog'
import { admitPlacementOffer, type PlacementOfferDependencies } from './admitPlacementOffer'
import { readPlacementView } from './readPlacementView'

export type SkipPlacementCommand = {
  readonly playerId: PlayerId
}

type SkipPorts = PlacementOfferDependencies & {
  readonly placements: PlacementRepository
  readonly clock: Clock
}

const skipPlacementIn = async (
  { playerId }: SkipPlacementCommand,
  dependencies: SkipPorts,
): Promise<Result<SkippedPlacement, DomainError>> => {
  const admitted = await admitPlacementOffer(playerId, dependencies)
  if (!admitted.ok) {
    return admitted
  }
  const placement: SkippedPlacement = { kind: 'skipped', skippedAt: dependencies.clock.now() }
  const saved = await dependencies.placements.save(playerId, placement)
  if (!saved.ok) {
    return saved
  }
  return ok(placement)
}

export type SkipPlacementDependencies = {
  readonly unitOfWork: UnitOfWork<PlacementStores>
  readonly clock: Clock
  readonly lessons: PlacementWordCatalog & Pick<BandCatalog, 'wordsOfBand' | 'hasLessons'>
}

export class SkipPlacement {
  constructor(private readonly dependencies: SkipPlacementDependencies) {}

  async execute({ playerId }: SkipPlacementCommand): Promise<Result<PlacementView, DomainError>> {
    const { unitOfWork, clock, lessons } = this.dependencies
    return mutateLearner(
      playerId,
      async (stores) => {
        const skipped = await skipPlacementIn(
          { playerId },
          {
            placements: stores.placements,
            bandStarts: stores.bandStarts,
            words: lessons,
            bands: lessons,
            clock,
          },
        )
        const scaffold = await readScaffold(playerId, stores.accounts)
        if (!scaffold.ok) {
          return scaffold
        }
        return skipped.ok
          ? readPlacementView(
              { playerId, scaffold: scaffold.value },
              {
                placements: stores.placements,
                bandStarts: stores.bandStarts,
                words: lessons,
                bands: lessons,
              },
            )
          : skipped
      },
      unitOfWork,
    )
  }
}
