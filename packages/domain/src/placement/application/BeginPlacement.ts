import { readScaffold } from '#account/application/readScaffold'
import type { DomainError } from '#DomainError'
import { mutateLearner } from '#learning/application/mutateLearner'
import type { BandCatalog } from '#learning/curriculum/domain/BandCatalog'
import type { Clock } from '#platform/domain/Clock'
import type { RandomSource } from '#platform/domain/RandomSource'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { TakenPlacement } from '../domain/Placement'
import type { PlacementRepository } from '../domain/PlacementRepository'
import type { PlacementStores } from '../domain/PlacementStores'
import type { PlacementView } from '../domain/PlacementView'
import type { PlacementWordCatalog } from '../domain/PlacementWordCatalog'
import { placementSamplesDrawn } from '../domain/placementSamplesDrawn'
import { admitPlacementOffer, type PlacementOfferDependencies } from './admitPlacementOffer'
import { readPlacementView } from './readPlacementView'

export type BeginPlacementCommand = {
  readonly playerId: PlayerId
}

type BeginPorts = PlacementOfferDependencies & {
  readonly placements: PlacementRepository
  readonly random: RandomSource
  readonly clock: Clock
}

const beginPlacementIn = async (
  { playerId }: BeginPlacementCommand,
  dependencies: BeginPorts,
): Promise<Result<TakenPlacement, DomainError>> => {
  const admitted = await admitPlacementOffer(playerId, dependencies)
  if (!admitted.ok) {
    return admitted
  }
  const placement: TakenPlacement = {
    kind: 'taken',
    begunAt: dependencies.clock.now(),
    samples: placementSamplesDrawn(dependencies, dependencies.random),
    scores: [],
  }
  const saved = await dependencies.placements.save(playerId, placement)
  if (!saved.ok) {
    return saved
  }
  return ok(placement)
}

export type BeginPlacementDependencies = {
  readonly unitOfWork: UnitOfWork<PlacementStores>
  readonly clock: Clock
  readonly lessons: PlacementWordCatalog & Pick<BandCatalog, 'wordsOfBand' | 'hasLessons'>
  readonly random: RandomSource
}

export class BeginPlacement {
  constructor(private readonly dependencies: BeginPlacementDependencies) {}

  async execute({ playerId }: BeginPlacementCommand): Promise<Result<PlacementView, DomainError>> {
    const { unitOfWork, clock, lessons, random } = this.dependencies
    return mutateLearner(
      playerId,
      async (stores) => {
        const begun = await beginPlacementIn(
          { playerId },
          {
            placements: stores.placements,
            bandStarts: stores.bandStarts,
            words: lessons,
            bands: lessons,
            random,
            clock,
          },
        )
        const scaffold = await readScaffold(playerId, stores.accounts)
        if (!scaffold.ok) {
          return scaffold
        }
        return begun.ok
          ? readPlacementView(
              { playerId, scaffold: scaffold.value },
              {
                placements: stores.placements,
                bandStarts: stores.bandStarts,
                words: lessons,
                bands: lessons,
              },
            )
          : begun
      },
      unitOfWork,
    )
  }
}
