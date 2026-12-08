import { es } from '@mygame/catalog'
import type { BuildingKind, NextStep, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownTown.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownTown.readAt) + seconds * 1000).toISOString()

type Place = TownOverview['buildings'][BuildingKind]
type NextLevel = NonNullable<Place['nextLevel']>

const topPlace: Place = { level: 20, nextLevel: null }

const placeNeeding = (next: Partial<NextLevel> = {}): Place => ({
  level: 1,
  nextLevel: {
    level: 2,
    cost: { money: 60, food: 0, power: 0, material: 0 },
    durationSeconds: 300,
    people: 2,
    wordsNeeded: null,
    ...next,
  },
})

const unaffordable: Partial<NextLevel> = { cost: { money: 900, food: 0, power: 0, material: 0 } }

const placesOf = (places: Partial<TownOverview['buildings']>): Pick<TownOverview, 'buildings'> => ({
  buildings: {
    homes: topPlace,
    farm: topPlace,
    factory: topPlace,
    powerStation: topPlace,
    storage: topPlace,
    school: topPlace,
    office: topPlace,
    ...places,
  },
})

const reviewsStep: NextStep = { kind: 'reviews', count: 3, readFirst: [] }

const storageGoal = {
  position: 1,
  count: 9,
  building: 'storage' as const,
  level: 2,
  state: 'underway' as const,
}

const runningLesson: Pick<TownOverview, 'lessonSlot'> = {
  lessonSlot: {
    lessonId: 'lesson-1',
    startedAt: secondsAfterRead(-60),
    finishesAt: secondsAfterRead(240),
  },
}

const showToday = async (
  town: Partial<TownOverview>,
  overrides: Partial<ApiClient> = {},
): Promise<void> => {
  renderAppAt(
    '/',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: { ...knownTown, nextStep: reviewsStep, ...town } }),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

const section = (title: string): HTMLElement => screen.getByRole('region', { name: title })

const rowNamesIn = (title: string): ReadonlyArray<string | null> =>
  within(section(title))
    .getAllByRole('listitem')
    .map((row) => within(row).getByRole('heading').textContent)

const rowIn = (title: string, place: string): HTMLElement =>
  within(section(title)).getByRole('listitem', { name: levelTwoOf(place) })

const levelTwoOf = (place: string): string => es.todayNextLevel({ place, level: 2 })

const moneyOf = (amount: string): string =>
  es.townAmount({ amount, resource: es.namesTownResourcesMoney() })

it('lists each level the town can build in You can do now', async () => {
  await showToday(
    placesOf({ homes: placeNeeding(), farm: placeNeeding(), school: placeNeeding(unaffordable) }),
  )

  expect(rowNamesIn(es.todayCanDoNow())).toEqual([
    levelTwoOf(es.namesPlacesHomes()),
    levelTwoOf(es.namesPlacesFarm()),
  ])
})

it('titles the section While you wait while a lesson runs', async () => {
  await showToday({ ...placesOf({ farm: placeNeeding() }), ...runningLesson })

  expect(rowNamesIn(es.todayWhileYouWait())).toEqual([levelTwoOf(es.namesPlacesFarm())])
  expect(screen.queryByRole('region', { name: es.todayCanDoNow() })).toBeNull()
})

it.each<[string, NextStep, Partial<TownOverview>, string]>([
  [
    'You can do now at caughtUp',
    { kind: 'caughtUp', reason: 'lessonsDone', goal: storageGoal, text: null },
    {},
    es.todayCanDoNow(),
  ],
  [
    'While you wait at lessonRunning',
    { kind: 'lessonRunning', goal: storageGoal, text: null },
    runningLesson,
    es.todayWhileYouWait(),
  ],
])("puts the goal's building first in %s", async (_section, nextStep, town, title) => {
  await showToday({
    ...placesOf({ homes: placeNeeding(), storage: placeNeeding() }),
    ...town,
    nextStep,
  })

  expect(rowNamesIn(title)).toEqual([
    levelTwoOf(es.namesPlacesStorage()),
    levelTwoOf(es.namesPlacesHomes()),
  ])
})

it.each<[NextStep['kind'], NextStep]>([
  ['lessonToStudy', { kind: 'lessonToStudy', lessonId: 'lesson-1' }],
  ['releasedLesson', { kind: 'releasedLesson', lessonId: 'released-1-3', band: 1, position: 3 }],
  ['reviews', reviewsStep],
  ['holdoutCheck', { kind: 'holdoutCheck', band: 2, week: 8 }],
])("keeps the town's order of places at %s", async (_kind, nextStep) => {
  await showToday({
    ...placesOf({ storage: placeNeeding(), homes: placeNeeding() }),
    nextStep,
  })

  expect(rowNamesIn(es.todayCanDoNow())).toEqual([
    levelTwoOf(es.namesPlacesHomes()),
    levelTwoOf(es.namesPlacesStorage()),
  ])
})

it('draws no You can do now while the town can start nothing', async () => {
  await showToday(placesOf({ farm: placeNeeding(unaffordable) }))

  expect(screen.queryByRole('region', { name: es.todayCanDoNow() })).toBeNull()
})

it('draws no Locked while nothing is blocked', async () => {
  await showToday(placesOf({ farm: placeNeeding() }))

  expect(screen.queryByRole('region', { name: es.todayLocked() })).toBeNull()
})

const idleWork = {
  building: 'homes' as const,
  level: 2,
  cost: { money: 0, food: 0, power: 0, material: 0 },
  startsAt: knownTown.readAt,
  finishesAt: secondsAfterRead(1800),
}

it.each<[string, Partial<NextLevel>, Partial<TownOverview>, string]>([
  [
    'a full waiting list',
    {},
    { work: { slot: idleWork, waitingList: [idleWork], cap: 1 } },
    es.refusalWaitingListFull({ cap: 1 }),
  ],
  ['the people it needs', { people: 30 }, {}, es.townPeopleShort({ needed: 30, free: 24 })],
  [
    'the words it needs',
    { wordsNeeded: { count: 10, standing: 'stable' } },
    { stableWordCount: 7 },
    es.townWordsNeeded({ standing: 'stable', needed: 10, held: 7 }),
  ],
  [
    'the resources it needs with the time they arrive',
    unaffordable,
    {},
    `${es.townShortfall({ missing: moneyOf('400') })} ${es.townReadyAt({ time: '16:40' })}`,
  ],
])('gives a locked level its reason: %s', async (_reason, next, town, description) => {
  await showToday({ ...placesOf({ farm: placeNeeding(next) }), ...town })

  const row = within(rowIn(es.todayLocked(), es.namesPlacesFarm()))

  expect(row.getByRole('button', { description })).toBeDefined()
})

it('names what a level costs on its button', async () => {
  await showToday(
    placesOf({ farm: placeNeeding({ cost: { money: 60, food: 40, power: 0, material: 0 } }) }),
  )

  const food = es.townAmount({ amount: '40', resource: es.namesTownResourcesFood() })
  const build = within(rowIn(es.todayCanDoNow(), es.namesPlacesFarm())).getByRole('button')

  expect(build.textContent).toBe(es.todayBuildFor({ cost: `${moneyOf('60')} y ${food}` }))
})

const buildOf = (title: string, place: string): HTMLElement =>
  within(rowIn(title, place)).getByRole('button')

const farmInWork: TownOverview = {
  ...knownTown,
  ...placesOf({}),
  nextStep: reviewsStep,
  work: { ...knownTown.work, slot: { ...idleWork, building: 'farm' } },
}

it('draws the town the api answers when a level is started', async () => {
  const startBuildingWork = vi.fn<ApiClient['startBuildingWork']>(async () => ({
    ok: true,
    value: farmInWork,
  }))
  await showToday(placesOf({ farm: placeNeeding() }), { startBuildingWork })

  fireEvent.click(buildOf(es.todayCanDoNow(), es.namesPlacesFarm()))
  await passSeconds(0)

  expect(startBuildingWork.mock.calls).toEqual([['farm']])
  expect(within(section(es.todayInProgress())).getByRole('timer').textContent).toContain(
    es.todayWorkReadyIn({ place: es.namesPlacesFarm(), level: 2 }),
  )
})

it('sends a locked level too, so the api gives the verdict', async () => {
  const startBuildingWork = vi.fn<ApiClient['startBuildingWork']>(async () => ({
    ok: true,
    value: farmInWork,
  }))
  await showToday(placesOf({ farm: placeNeeding(unaffordable) }), { startBuildingWork })

  fireEvent.click(buildOf(es.todayLocked(), es.namesPlacesFarm()))
  await passSeconds(0)

  expect(startBuildingWork.mock.calls).toEqual([['farm']])
})

it('marks only the tapped level as working while it sends', async () => {
  await showToday(placesOf({ homes: placeNeeding(), farm: placeNeeding() }), {
    startBuildingWork: () => new Promise(() => undefined),
  })

  fireEvent.click(buildOf(es.todayCanDoNow(), es.namesPlacesFarm()))
  await passSeconds(0)

  expect(
    [es.namesPlacesHomes(), es.namesPlacesFarm()].map((place) =>
      buildOf(es.todayCanDoNow(), place).getAttribute('aria-busy'),
    ),
  ).toEqual([null, 'true'])
})

it('sends one start for a double click', async () => {
  const startBuildingWork = vi.fn<ApiClient['startBuildingWork']>(
    () => new Promise(() => undefined),
  )
  await showToday(placesOf({ farm: placeNeeding() }), { startBuildingWork })
  const build = buildOf(es.todayCanDoNow(), es.namesPlacesFarm())

  act(() => {
    build.click()
    build.click()
  })

  expect(startBuildingWork).toHaveBeenCalledTimes(1)
})

it('says a refused start inside the row that sent it', async () => {
  await showToday(placesOf({ homes: placeNeeding(), farm: placeNeeding() }), {
    startBuildingWork: async () => ({ ok: false, refusal: 'Unexpected' }),
  })

  fireEvent.click(buildOf(es.todayCanDoNow(), es.namesPlacesFarm()))
  await passSeconds(0)

  const farm = rowIn(es.todayCanDoNow(), es.namesPlacesFarm())
  expect(screen.getAllByText(es.refusalUnexpected()).map((line) => farm.contains(line))).toEqual([
    true,
  ])
})

it('moves a level out of Locked once its resources arrive between reads', async () => {
  const town = {
    ...knownTown,
    ...placesOf({
      farm: placeNeeding({ cost: { money: 501, food: 0, power: 0, material: 0 } }),
    }),
    nextStep: reviewsStep,
  }
  await showToday(
    {},
    {
      town: vi
        .fn<ApiClient['town']>()
        .mockResolvedValueOnce({ ok: true, value: town })
        .mockReturnValue(new Promise(() => undefined)),
    },
  )
  expect(rowNamesIn(es.todayLocked())).toEqual([levelTwoOf(es.namesPlacesFarm())])

  await passSeconds(60)

  expect(rowNamesIn(es.todayCanDoNow())).toEqual([levelTwoOf(es.namesPlacesFarm())])
})

const offeringPlacement: Partial<ApiClient> = {
  placement: async () => ({ ok: true, value: { kind: 'offered' } }),
}

it('offers the placement inside You can do now while the server offers it', async () => {
  await showToday(placesOf({}), offeringPlacement)

  const offer = within(section(es.todayCanDoNow())).getByRole('link', {
    name: es.placementOfferLink(),
  })

  expect(offer.getAttribute('href')).toBe('/placement')
})

it('adds no heading to You can do now for the placement offer', async () => {
  await showToday(placesOf({}), offeringPlacement)

  const headings = within(section(es.todayCanDoNow())).getAllByRole('heading')

  expect(headings.map(({ textContent }) => textContent)).toEqual([es.todayCanDoNow()])
})

it('draws the placement offer as the last row of the levels the town can build', async () => {
  await showToday(placesOf({ farm: placeNeeding() }), offeringPlacement)

  const rows = within(within(section(es.todayCanDoNow())).getByRole('list'))

  expect(rows.getAllByRole('listitem')).toEqual([
    rows.getByRole('listitem', { name: levelTwoOf(es.namesPlacesFarm()) }),
    rows.getByRole('listitem', { name: es.placementTitle() }),
  ])
})
