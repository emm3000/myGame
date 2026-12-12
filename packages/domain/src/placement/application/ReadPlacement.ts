import { readScaffold } from '#account/application/readScaffold'
import type { DomainError } from '#DomainError'
import { mutateLearner } from '#learning/application/mutateLearner'
import type { BandCatalog } from '#learning/curriculum/domain/BandCatalog'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { PlacementStores } from '../domain/PlacementStores'
import type { PlacementView } from '../domain/PlacementView'
import type { PlacementWordCatalog } from '../domain/PlacementWordCatalog'
import { readPlacementView } from './readPlacementView'

export type ReadPlacementQuery = {
  readonly playerId: PlayerId
}

export type ReadPlacementDependencies = {
  readonly unitOfWork: UnitOfWork<PlacementStores>
  readonly lessons: PlacementWordCatalog & Pick<BandCatalog, 'wordsOfBand' | 'hasLessons'>
}

export class ReadPlacement {
  constructor(private readonly dependencies: ReadPlacementDependencies) {}

  async execute({ playerId }: ReadPlacementQuery): Promise<Result<PlacementView, DomainError>> {
    const { unitOfWork, lessons } = this.dependencies
    return mutateLearner(
      playerId,
      async (stores) => {
        const scaffold = await readScaffold(playerId, stores.accounts)
        if (!scaffold.ok) {
          return scaffold
        }
        return readPlacementView(
          { playerId, scaffold: scaffold.value },
          {
            placements: stores.placements,
            bandStarts: stores.bandStarts,
            words: lessons,
            bands: lessons,
          },
        )
      },
      unitOfWork,
    )
  }
}
