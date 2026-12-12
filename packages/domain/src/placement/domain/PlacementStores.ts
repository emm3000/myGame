import type { Accounts } from '#account/domain/Accounts'
import type { BandStartRepository } from '#holdout/domain/BandStartRepository'
import type { PlacementRepository } from './PlacementRepository'

export type PlacementStores = {
  readonly accounts: Accounts
  readonly placements: PlacementRepository
  readonly bandStarts: Pick<BandStartRepository, 'bandStartsOf'>
}
