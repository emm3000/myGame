import type { BuildingKind } from '@mygame/contracts'
import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { CardActionState } from '../design-system/CardAction'
import type { CardCost } from '../design-system/CostList'
import { formatDuration } from '../design-system/formatDuration'
import type { Label } from '../design-system/Label'
import { cardCostsOf } from './cardCostsOf'
import type { LiveTown } from './liveTown'
import { placeInWorkLabelOf, placeLevelLabelOf } from './placeLevelLabelOf'
import { placeNameOf } from './placeNameOf'
import { readyLineOf, readySecondsOf } from './readyLineOf'
import { shortfallLineOf, shortfallsOf } from './shortfallLineOf'
import { type WordsNeeded, wordNeedLineOf } from './wordNeedLineOf'

export interface PlaceAction {
  readonly label: Label
  readonly state: CardActionState
  readonly costs: ReadonlyArray<CardCost>
  readonly peopleAtWork: Label
}

export interface PlaceCardContent {
  readonly name: Label
  readonly levelLabel: Label
  readonly isInWork: boolean
  readonly action: PlaceAction | null
}

type NextLevel = NonNullable<LiveTown['overview']['buildings'][BuildingKind]['nextLevel']>

const isWaitingListFull = ({ work }: LiveTown['overview']): boolean =>
  work.slot !== null && work.waitingList.length >= work.cap

const isShortOfPeople = (nextLevel: NextLevel, { work, people }: LiveTown['overview']): boolean =>
  work.slot === null && work.waitingList.length === 0 && nextLevel.people > people.free

type PlaceBlock =
  | { readonly kind: 'waitingListFull' | 'peopleShort' | 'resources' }
  | { readonly kind: 'wordsShort'; readonly wordsNeeded: WordsNeeded }

function placeBlockOf(nextLevel: NextLevel, town: LiveTown): PlaceBlock | null {
  if (isWaitingListFull(town.overview)) {
    return { kind: 'waitingListFull' }
  }
  if (isShortOfPeople(nextLevel, town.overview)) {
    return { kind: 'peopleShort' }
  }
  if (nextLevel.wordsNeeded !== null) {
    return { kind: 'wordsShort', wordsNeeded: nextLevel.wordsNeeded }
  }
  return shortfallsOf(nextLevel.cost, town.stocks).length === 0 ? null : { kind: 'resources' }
}

export function nextLevelStateOf(
  copy: PlayerCopy,
  nextLevel: NextLevel,
  town: LiveTown,
): CardActionState {
  const { overview } = town
  const block = placeBlockOf(nextLevel, town)
  switch (block?.kind) {
    case 'waitingListFull': {
      const cap = overview.work.cap
      return {
        kind: 'blocked',
        reason: copy.fixedCopy((catalog) => catalog.refusalWaitingListFull({ cap })),
      }
    }
    case 'peopleShort': {
      const short = { needed: nextLevel.people, free: overview.people.free }
      return { kind: 'blocked', reason: copy.chrome((catalog) => catalog.townPeopleShort(short)) }
    }
    case 'wordsShort':
      return { kind: 'blocked', reason: wordNeedLineOf(copy, block.wordsNeeded, overview) }
    case 'resources': {
      const shortfalls = shortfallsOf(nextLevel.cost, town.stocks)
      return {
        kind: 'blocked',
        reason: copy.chrome((catalog) => shortfallLineOf(catalog, shortfalls)),
        ready: readyLineOf(copy, nextLevel.cost, town),
      }
    }
    case undefined:
      return { kind: 'affordable' }
  }
}

export function placeReadySecondsOf(place: BuildingKind, town: LiveTown): number | null {
  const { nextLevel } = town.overview.buildings[place]
  return nextLevel !== null && placeBlockOf(nextLevel, town)?.kind === 'resources'
    ? readySecondsOf(nextLevel.cost, town)
    : null
}

const isInWork = (place: BuildingKind, { slot, waitingList }: LiveTown): boolean =>
  slot?.building === place || waitingList.some(({ building }) => building === place)

function placeActionOf(copy: PlayerCopy, nextLevel: NextLevel, town: LiveTown): PlaceAction {
  const duration = formatDuration(nextLevel.durationSeconds)
  return {
    label: copy.chrome(
      (catalog) => `${catalog.townBuild({ level: nextLevel.level })} · ${duration}`,
    ),
    state: nextLevelStateOf(copy, nextLevel, town),
    costs: cardCostsOf(copy, nextLevel.cost, town.stocks),
    peopleAtWork: chromeWithFiguresOf(copy, (catalog, figure) =>
      catalog.townPeopleAtWork({ people: figure(String(nextLevel.people)) }),
    ),
  }
}

export function placeCardOf(
  copy: PlayerCopy,
  place: BuildingKind,
  town: LiveTown,
): PlaceCardContent {
  const { level, nextLevel } = town.overview.buildings[place]
  const isWorkedOn = isInWork(place, town)
  return {
    name: copy.chrome((catalog) => placeNameOf(catalog, place)),
    levelLabel: isWorkedOn ? placeInWorkLabelOf(copy, level) : placeLevelLabelOf(copy, level),
    isInWork: isWorkedOn,
    action: nextLevel === null ? null : placeActionOf(copy, nextLevel, town),
  }
}
