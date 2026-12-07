import type { BuildingKind } from '@mygame/contracts'
import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { ChromeCatalog, PlayerCopy } from '../copy/PlayerCopy'
import type { CardActionState } from '../design-system/CardAction'
import type { CardCost } from '../design-system/CostList'
import { formatDuration } from '../design-system/formatDuration'
import type { Label } from '../design-system/Label'
import { cardCostsOf } from './cardCostsOf'
import type { LiveTown } from './liveTown'
import { placeNameOf } from './placeNameOf'
import { readyLineOf, readySecondsOf } from './readyLineOf'
import { shortfallLineOf, shortfallsOf } from './shortfallLineOf'

export interface PlaceAction {
  readonly label: Label
  readonly state: CardActionState
}

export interface PlaceCardContent {
  readonly name: Label
  readonly levelLabel: Label
  readonly effect: Label
  readonly costs: ReadonlyArray<CardCost>
  readonly wordsLine: Label | null
  readonly action: PlaceAction | null
}

type NextLevel = NonNullable<LiveTown['overview']['buildings'][BuildingKind]['nextLevel']>

type WordsNeeded = NonNullable<NextLevel['wordsNeeded']>

const heldWordsOf = (
  standing: WordsNeeded['standing'],
  { stableWordCount, retainedWordCount }: LiveTown['overview'],
): number => (standing === 'stable' ? stableWordCount : retainedWordCount)

function wordNeedLineOf(
  copy: PlayerCopy,
  { count, standing }: WordsNeeded,
  overview: LiveTown['overview'],
): Label {
  const held = heldWordsOf(standing, overview)
  return chromeWithFiguresOf(copy, (catalog, figure) =>
    catalog.townWordsNeeded({
      standing,
      needed: figure(String(count)),
      held: figure(String(held)),
    }),
  )
}

export const wordsLineOf = (
  copy: PlayerCopy,
  { wordsNeeded }: NextLevel,
  overview: LiveTown['overview'],
): Label | null => (wordsNeeded === null ? null : wordNeedLineOf(copy, wordsNeeded, overview))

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

function stateOf(copy: PlayerCopy, nextLevel: NextLevel, town: LiveTown): CardActionState {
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

function levelLineOf(
  catalog: ChromeCatalog,
  figure: (text: string) => string,
  level: number,
  isWorkedOn: boolean,
): string {
  if (level === 0) {
    return isWorkedOn ? catalog.townInWork() : catalog.townNotBuilt()
  }
  const levelLine = catalog.townLevel({ level: figure(String(level)) })
  return isWorkedOn ? `${levelLine} · ${catalog.townInWork()}` : levelLine
}

export function placeCardOf(
  copy: PlayerCopy,
  place: BuildingKind,
  town: LiveTown,
): PlaceCardContent {
  const { level, nextLevel } = town.overview.buildings[place]
  const isWorkedOn = isInWork(place, town)
  const common = {
    name: copy.chrome((catalog) => placeNameOf(catalog, place)),
    levelLabel: chromeWithFiguresOf(copy, (catalog, figure) =>
      levelLineOf(catalog, figure, level, isWorkedOn),
    ),
  }
  if (nextLevel === null) {
    return {
      ...common,
      effect: copy.chrome((catalog) => catalog.townAtTopLevel()),
      costs: [],
      wordsLine: null,
      action: null,
    }
  }
  const duration = formatDuration(nextLevel.durationSeconds)
  return {
    ...common,
    effect: chromeWithFiguresOf(copy, (catalog, figure) =>
      catalog.townPeopleAtWork({ people: figure(String(nextLevel.people)) }),
    ),
    costs: cardCostsOf(copy, nextLevel.cost, town.stocks),
    wordsLine:
      placeBlockOf(nextLevel, town)?.kind === 'wordsShort'
        ? null
        : wordsLineOf(copy, nextLevel, town.overview),
    action: {
      label: copy.chrome(
        (catalog) => `${catalog.townBuild({ level: nextLevel.level })} · ${duration}`,
      ),
      state: stateOf(copy, nextLevel, town),
    },
  }
}
