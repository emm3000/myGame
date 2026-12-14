import { type BuildingKind, BuildingKindSchema } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { CardActionState } from '../design-system/CardAction'
import type { Label } from '../design-system/Label'
import { buildForLabelOf } from '../town/buildForLabelOf'
import type { LiveTown } from '../town/liveTown'
import { nextLevelStateOf } from '../town/placeCardOf'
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
  if (nextLevel === null) {
    return undefined
  }
  const { level, cost } = nextLevel
  return {
    building,
    title: copy.chrome((catalog) =>
      catalog.todayNextLevel({ place: placeNameOf(catalog, building), level }),
    ),
    build: buildForLabelOf(copy, cost),
    state: nextLevelStateOf(copy, nextLevel, town),
  }
}

export const nextLevelRowsOf = (copy: PlayerCopy, town: LiveTown): ReadonlyArray<NextLevelRow> =>
  BuildingKindSchema.options
    .map((building) => nextLevelRowOf(copy, building, town))
    .filter((row) => row !== undefined)
