import { Instant } from '#time/Instant'
import type { BuildingKind } from '../building/domain/BuildingKind'
import type { BuildingLevel } from '../building/domain/BuildingLevel'
import type { TownCatalog } from '../domain/TownCatalog'
import type { ProductionPercent, TownSettings } from '../domain/TownSettings'
import type { HireKind } from '../hiring/domain/HireKind'
import type { HireTerms } from '../hiring/domain/HireTerms'

const unscaled: ProductionPercent = { money: 100, food: 100, power: 100, material: 100 }

const noCost = { money: 0, food: 0, power: 0, material: 0 }

export const plainTownSettings: TownSettings = {
  startingStocks: { money: 400, food: 300, power: 200, material: 500 },
  taxRatePerHour: 12,
  basePeople: 10,
  cityPeople: 50,
  storageBaseCapacity: 1000,
  sitesPerArea: 15,
  terrainBonusPerHour: 5,
  waitingListCap: 2,
  feedbackBudget: { requestsPerPlayer: 20, requestsPerGame: 30 },
  awayAfterSeconds: 3600,
  wordNeed: { fromLevel: 3, perLevel: 10, retainedFromLevel: 7 },
  job: {
    secondsPerArea: 600,
    secondsPerSite: 60,
    maxHours: 8,
    payPerHour: {
      fields: { money: 0, food: 3, power: 0, material: 3 },
      river: { money: 0, food: 0, power: 3, material: 3 },
      hills: { money: 0, food: 3, power: 0, material: 3 },
    },
  },
  waste: {
    siteFraction: 0.2,
    moneyPerPoint: 2,
    materialPerPoint: 3,
    sizes: {
      1: { maxWaste: 6, regrowHours: 6 },
      2: { maxWaste: 15, regrowHours: 12 },
      3: { maxWaste: 40, regrowHours: 24 },
    },
  },
  seasons: {
    epoch: Instant.fromEpochMilliseconds(1_791_158_400_000),
    daysPerSeason: 7,
    productionPercent: { spring: unscaled, summer: unscaled, fall: unscaled, winter: unscaled },
    durationPercent: {
      spring: { build: 100, study: 100, hire: 100, road: 100 },
      summer: { build: 100, study: 100, hire: 100, road: 100 },
      fall: { build: 100, study: 100, hire: 100, road: 100 },
      winter: { build: 100, study: 100, hire: 100, road: 100 },
    },
  },
  goals: [],
  tips: [],
}

const levelTerms = (level: number): Pick<BuildingLevel, 'level' | 'cost' | 'durationSeconds'> => ({
  level,
  cost: noCost,
  durationSeconds: 60 * level,
})

export const plainTownLevels: ReadonlyArray<BuildingLevel> = [1, 2].flatMap((level) => [
  { ...levelTerms(level), building: 'homes', people: 0, peopleSupplied: 20 * level },
  { ...levelTerms(level), building: 'farm', people: 2 * level, ratePerHour: 30 * level },
  { ...levelTerms(level), building: 'factory', people: 3 * level, ratePerHour: 20 * level },
  { ...levelTerms(level), building: 'powerStation', people: 2 * level, ratePerHour: 25 * level },
  { ...levelTerms(level), building: 'storage', people: level, capacity: 1500 * level },
  {
    ...levelTerms(level),
    building: 'school',
    people: 4 * level,
    lessonPercent: 100 - 10 * (level - 1),
    learningCap: 15 + 5 * (level - 1),
  },
  { ...levelTerms(level), building: 'office', people: 5 * level, hires: ['worker'] },
])

export const plainHireTerms: Readonly<Record<HireKind, HireTerms>> = {
  worker: {
    cost: { money: 20, food: 10, power: 0, material: 0 },
    durationSeconds: 120,
    people: 1,
    strength: 1,
    carry: 50,
    roadPercent: 100,
  },
  truck: {
    cost: { money: 60, food: 0, power: 20, material: 40 },
    durationSeconds: 600,
    people: 2,
    strength: 3,
    carry: 200,
    roadPercent: 50,
  },
}

const keyOf = (building: BuildingKind, level: number): string => `${building}:${level}`

export const townCatalogOf = (
  settings: TownSettings = plainTownSettings,
  levels: ReadonlyArray<BuildingLevel> = plainTownLevels,
  hireTerms: Readonly<Record<HireKind, HireTerms>> = plainHireTerms,
): TownCatalog => {
  const byKey = new Map(levels.map((line) => [keyOf(line.building, line.level), line]))
  return {
    levelOf: (building, level) => byKey.get(keyOf(building, level)),
    hireTermsOf: (hire) => hireTerms[hire],
    townSettings: () => settings,
  }
}
