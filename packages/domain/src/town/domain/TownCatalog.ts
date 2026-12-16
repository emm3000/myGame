import type { BuildingKind } from '../building/domain/BuildingKind'
import type { BuildingLevel } from '../building/domain/BuildingLevel'
import type { TownSettings } from './TownSettings'

export interface TownCatalog {
  levelOf(building: BuildingKind, level: number): BuildingLevel | undefined
  townSettings(): TownSettings
}
