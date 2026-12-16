import type { SeasonDates } from '#season/domain/SeasonDates'
import type { SeasonKind } from '#season/domain/SeasonKind'
import type { WordNeed } from '../building/domain/WordNeed'
import type { ResourceKind } from '../resources/domain/ResourceKind'
import type { Stocks } from '../resources/domain/Stocks'

export type ProductionPercent = Readonly<Record<ResourceKind, number>>

export type TownDurationPercent = {
  readonly build: number
}

export type TownSeasons = SeasonDates & {
  readonly productionPercent: Readonly<Record<SeasonKind, ProductionPercent>>
  readonly durationPercent: Readonly<Record<SeasonKind, TownDurationPercent>>
}

export type TownSettings = {
  readonly startingStocks: Stocks
  readonly taxRatePerHour: number
  readonly basePeople: number
  readonly cityPeople: number
  readonly storageBaseCapacity: number
  readonly sitesPerArea: number
  readonly terrainBonusPerHour: number
  readonly waitingListCap: number
  readonly wordNeed: WordNeed
  readonly seasons: TownSeasons
}
