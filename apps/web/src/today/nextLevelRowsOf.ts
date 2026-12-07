import { type BuildingKind, BuildingKindSchema, type NextStep } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { CardActionState } from '../design-system/CardAction'
import { conjunctionOf } from '../design-system/conjunctionOf'
import type { Label } from '../design-system/Label'
import { amountLinesOf } from '../resources/amountLinesOf'
import type { LiveTown } from '../town/liveTown'
import { placeCardOf } from '../town/placeCardOf'
import { placeNameOf } from '../town/placeNameOf'

export interface NextLevelRow {
  readonly building: BuildingKind
  readonly title: Label
  readonly build: Label
  readonly state: CardActionState
}

function nextLevelRowOf(
  copy: PlayerCopy,
  building: BuildingKind,
  town: LiveTown,
): NextLevelRow | undefined {
  const { nextLevel } = town.overview.buildings[building]
  const { action } = placeCardOf(copy, building, town)
  if (nextLevel === null || action === null) {
    return undefined
  }
  const { level, cost } = nextLevel
  return {
    building,
    title: copy.chrome((catalog) =>
      catalog.todayNextLevel({ place: placeNameOf(catalog, building), level }),
    ),
    build: copy.chrome((catalog) =>
      catalog.todayBuildFor({ cost: conjunctionOf(catalog, amountLinesOf(catalog, cost)) }),
    ),
    state: action.state,
  }
}

const goalBuildingOf = (step: NextStep): BuildingKind | undefined =>
  step.kind === 'lessonRunning' || step.kind === 'caughtUp' ? step.goal?.building : undefined

const placesGoalFirstOf = (nextStep: NextStep): ReadonlyArray<BuildingKind> => {
  const goal = goalBuildingOf(nextStep)
  const places = BuildingKindSchema.options
  return goal === undefined ? places : [goal, ...places.filter((place) => place !== goal)]
}

export const nextLevelRowsOf = (copy: PlayerCopy, town: LiveTown): ReadonlyArray<NextLevelRow> =>
  placesGoalFirstOf(town.overview.nextStep)
    .map((building) => nextLevelRowOf(copy, building, town))
    .filter((row) => row !== undefined)
