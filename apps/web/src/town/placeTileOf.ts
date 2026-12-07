import type { BuildingKind } from '@mygame/contracts'
import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { buildForLabelOf } from './buildForLabelOf'
import type { LiveTown } from './liveTown'
import { type PlaceCardContent, placeCardOf } from './placeCardOf'
import { placeLevelLabelOf } from './placeLevelLabelOf'

export interface PlaceTileContent {
  readonly name: Label
  readonly level: Label
  readonly stateLines: ReadonlyArray<Label>
  readonly build: Label | null
}

type NextLevel = LiveTown['overview']['buildings'][BuildingKind]['nextLevel']

function stateLinesOf(
  copy: PlayerCopy,
  { isInWork, action }: PlaceCardContent,
  nextLevel: NextLevel,
): ReadonlyArray<Label> {
  if (isInWork) {
    return [copy.chrome((catalog) => catalog.townInWork())]
  }
  if (nextLevel === null) {
    return [copy.chrome((catalog) => catalog.townTopLevel())]
  }
  if (action?.state.kind === 'blocked') {
    const { reason, ready } = action.state
    return ready === undefined ? [reason] : [reason, ready]
  }
  return [
    chromeWithFiguresOf(copy, (catalog, figure) =>
      catalog.townCardReady({ level: figure(String(nextLevel.level)) }),
    ),
  ]
}

export function placeTileOf(
  copy: PlayerCopy,
  place: BuildingKind,
  town: LiveTown,
): PlaceTileContent {
  const { level, nextLevel } = town.overview.buildings[place]
  const card = placeCardOf(copy, place, town)
  const canStart = nextLevel !== null && card.action?.state.kind === 'affordable'
  return {
    name: card.name,
    level: placeLevelLabelOf(copy, level),
    stateLines: stateLinesOf(copy, card, nextLevel),
    build: canStart ? buildForLabelOf(copy, nextLevel.cost) : null,
  }
}
