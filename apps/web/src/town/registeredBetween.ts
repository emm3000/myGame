import {
  type BuildingKind,
  BuildingKindSchema,
  type ResourceKind,
  type TownOverview,
} from '@mygame/contracts'

export interface RaisedPlace {
  readonly place: BuildingKind
  readonly levelBefore: number
  readonly level: number
}

export interface EarnedRate {
  readonly resource: ResourceKind
  readonly ratePerHourBefore: number
  readonly ratePerHourAfter: number
}

export interface Registered {
  readonly places: ReadonlyArray<RaisedPlace>
  readonly rates: ReadonlyArray<EarnedRate>
}

export function levelBeforeOf(
  raised: ReadonlyArray<RaisedPlace>,
  place: BuildingKind,
  level: number,
): number {
  return raised.find((entry) => entry.place === place)?.levelBefore ?? level
}

export const nothingRegistered: Registered = { places: [], rates: [] }

const raisedPlacesBetween = (
  previous: TownOverview,
  next: TownOverview,
): ReadonlyArray<RaisedPlace> =>
  BuildingKindSchema.options
    .map((place) => ({
      place,
      levelBefore: previous.buildings[place].level,
      level: next.buildings[place].level,
    }))
    .filter(({ levelBefore, level }) => level > levelBefore)

function earnedRatesBetween(previous: TownOverview, next: TownOverview): ReadonlyArray<EarnedRate> {
  const held = new Set(previous.skills.map(({ lessonId }) => lessonId))
  const resources = new Set(
    next.skills.filter(({ lessonId }) => !held.has(lessonId)).map(({ resource }) => resource),
  )
  return [...resources].map((resource) => ({
    resource,
    ratePerHourBefore: previous.stocks[resource].ratePerHour,
    ratePerHourAfter: next.stocks[resource].ratePerHour,
  }))
}

export function registeredBetween(previous: TownOverview, next: TownOverview): Registered {
  return {
    places: raisedPlacesBetween(previous, next),
    rates: earnedRatesBetween(previous, next),
  }
}
