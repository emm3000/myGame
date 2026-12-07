import { es } from '@mygame/catalog'
import type { BuildingKind, BuildingWork, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient, ApiOutcome } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import { accessibleDescriptionOf } from '../design-system/accessibleDescriptionOf.testSupport'
import { tabularFiguresOf } from '../design-system/tabularFiguresOf.testSupport'
import type { AppRouter } from '../router'
import { isDrawnAlone } from './lineDrawnAlone.testSupport'

const readAt = Date.parse(knownTown.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const showPath = async (
  path: string,
  town: TownOverview = knownTown,
  overrides: Partial<ApiClient> = {},
): Promise<AppRouter> => {
  const router = renderAppAt(
    path,
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: town }),
      ...overrides,
    }),
  )
  await passSeconds(0)
  return router
}

type PlaceState = TownOverview['buildings'][BuildingKind]

const withPlace = (place: BuildingKind, state: Partial<PlaceState>): TownOverview => ({
  ...knownTown,
  buildings: { ...knownTown.buildings, [place]: { ...knownTown.buildings[place], ...state } },
})

const page = (): ReturnType<typeof within> => within(screen.getByRole('main'))

const drawnArt = (): ReadonlyArray<string> =>
  [...(screen.getByRole('main').querySelector('svg')?.children ?? [])].map(
    (shape) =>
      shape.getAttribute('points') ?? shape.getAttribute('cx') ?? shape.getAttribute('y') ?? '',
  )

it("titles a place's page with the place's name", async () => {
  await showPath('/town/farm')

  expect(page().getByRole('heading', { level: 1, name: es.namesPlacesFarm() })).toBeDefined()
})

it('answers an unknown building with the not-found screen', async () => {
  await showPath('/town/castle')

  expect(screen.getByText('Not Found')).toBeDefined()
})

it("draws the place's art with a window lit per level", async () => {
  await showPath('/town/farm', withPlace('farm', { level: 2 }))

  const farmSilhouette = ['10,140 10,96 22,76 44,64 66,76 78,96 78,140', '70', '89']
  expect(drawnArt()).toEqual([...farmSilhouette, '84', '102'])
})

it("says the place's level under its name", async () => {
  await showPath('/town/farm', withPlace('farm', { level: 2 }))

  expect(page().getByText(isDrawnAlone('Nivel 2', 'es'))).toBeDefined()
})

it('says a place with no next level is at the top one', async () => {
  await showPath('/town/farm', withPlace('farm', { level: 10, nextLevel: null }))

  expect(page().getByText(isDrawnAlone('Nivel máximo', 'es'))).toBeDefined()
})

const farmShortOfWords: TownOverview = {
  ...withPlace('farm', {
    level: 2,
    nextLevel: {
      level: 3,
      cost: { money: 60, food: 0, power: 0, material: 0 },
      people: 2,
      durationSeconds: 60,
      wordsNeeded: { count: 10, standing: 'stable' },
    },
  }),
  stableWordCount: 7,
}

it('draws the words the next level needs under the level', async () => {
  await showPath('/town/farm', farmShortOfWords)

  const needLine = page().getByText(
    isDrawnAlone('Necesita 10 palabras fuera de aprendizaje: 7 de 10', 'es'),
    { selector: 'p *' },
  )
  expect(needLine).toBeDefined()
})

const instantAfter = (seconds: number): string => new Date(readAt + seconds * 1000).toISOString()

const workOn = (
  building: BuildingKind,
  level: number,
  startsInSeconds: number,
  finishesInSeconds: number,
): BuildingWork => ({
  building,
  level,
  cost: { money: 60, food: 40, power: 0, material: 80 },
  startsAt: instantAfter(startsInSeconds),
  finishesAt: instantAfter(finishesInSeconds),
})

const withWork = (
  slot: BuildingWork,
  waitingList: ReadonlyArray<BuildingWork> = [],
): TownOverview => ({
  ...knownTown,
  work: { ...knownTown.work, slot, waitingList: [...waitingList] },
})

const farmInWork = withWork(workOn('farm', 1, -60, 240))

const buildButton = (): HTMLElement => page().getByRole('button', { name: /^Construir nivel/ })

const stopButtonOf = (place: string, level: number): HTMLElement =>
  page().getByRole('button', { name: es.townWorkStopOf({ place, level }) })

const neverAnswered = (): Promise<ApiOutcome<TownOverview>> => new Promise(() => undefined)

const noResources: Partial<ApiClient> = {
  startBuildingWork: async () => ({
    ok: false,
    refusal: 'NotEnoughResources',
    error: {
      kind: 'NotEnoughResources',
      params: { missing: { money: 0, food: 0, power: 0, material: 10 } },
    },
  }),
}

it('outlines in go the next level the town can build', async () => {
  await showPath('/town/farm')

  expect(buildButton().textContent).toBe('Construir nivel 1 · 5:00')
  expect(buildButton().getAttribute('data-tone')).toBe('goOutlined')
  expect(accessibleDescriptionOf(buildButton())).toBe('')
})

it('says no people at work for a level that takes none', async () => {
  const { nextLevel } = knownTown.buildings.homes
  await showPath(
    '/town/homes',
    withPlace('homes', { nextLevel: nextLevel === null ? null : { ...nextLevel, people: 0 } }),
  )

  expect(buildButton()).toBeDefined()
  expect(page().queryByText(isDrawnAlone(es.townPeopleAtWork({ people: 0 }), 'es'))).toBeNull()
})

it('blocks a level short of material with the shortfall and the time it is covered', async () => {
  await showPath('/town/farm', {
    ...knownTown,
    stocks: {
      ...knownTown.stocks,
      material: { amount: 30, ratePerHour: 100, capacity: 5000, fullAt: null },
    },
  })

  expect(accessibleDescriptionOf(buildButton())).toBe(
    'Necesitas 50 de material más. Lista en 30 min',
  )
})

it('blocks a level short of words with the count held against the count needed', async () => {
  await showPath('/town/farm', farmShortOfWords)

  expect(accessibleDescriptionOf(buildButton())).toBe(
    'Necesita 10 palabras fuera de aprendizaje: 7 de 10',
  )
})

it('says on the build button that the build is being sent', async () => {
  await showPath('/town/farm', knownTown, { startBuildingWork: neverAnswered })

  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(buildButton().getAttribute('aria-busy')).toBe('true')
  expect(buildButton().textContent).toContain(es.shellSending())
})

it('draws the work the start returned without reading the town again', async () => {
  const town = vi.fn(async () => ({ ok: true as const, value: knownTown }))
  const startBuildingWork = vi.fn(async () => ({ ok: true as const, value: farmInWork }))
  await showPath('/town/farm', knownTown, { town, startBuildingWork })

  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(startBuildingWork.mock.calls).toEqual([['farm']])
  expect(page().getByRole('timer').textContent).toBe('4 min')
  expect(town).toHaveBeenCalledTimes(1)
})

it('draws a refused start on the page', async () => {
  await showPath('/town/farm', knownTown, noResources)

  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(page().getByRole('alert').textContent).toBe(es.refusalNotEnoughResources())
})

it("draws the place's work with its stop", async () => {
  await showPath('/town/farm', farmInWork)

  expect(page().getByRole('timer').textContent).toBe('4 min')
  expect(stopButtonOf(es.namesPlacesFarm(), 1)).toBeDefined()
})

it("keeps another place's work off the page", async () => {
  await showPath('/town/homes', farmInWork)

  expect(buildButton()).toBeDefined()
  expect(page().queryByRole('timer')).toBeNull()
})

it("lists only the place's own work waiting", async () => {
  await showPath(
    '/town/homes',
    withWork(workOn('farm', 1, -60, 240), [
      workOn('school', 2, 240, 600),
      workOn('homes', 2, 600, 900),
    ]),
  )

  const waiting = page().getByRole('list', { name: es.townWorkWaitingList() })
  expect(within(waiting).getAllByRole('listitem')).toHaveLength(1)
  expect(stopButtonOf(es.namesPlacesHomes(), 2)).toBeDefined()
})

it('draws the level of a place in work as the whole text of its own tabular element', async () => {
  await showPath('/town/homes', withWork(workOn('homes', 2, -60, 240)))

  const levelLine = page().getByText(isDrawnAlone('Nivel 1 · En construcción', 'es'))
  expect(tabularFiguresOf(levelLine)).toEqual(['1'])
  expect(levelLine.closest('p')?.classList.contains('tabular-nums')).toBe(false)
})

it('draws the people a level puts to work as the whole text of its own tabular element', async () => {
  await showPath('/town/farm', farmShortOfWords)

  const peopleLine = page().getByText(isDrawnAlone('Gente trabajando: +2', 'es'))
  expect(tabularFiguresOf(peopleLine)).toEqual(['2'])
  expect(peopleLine.closest('.tabular-nums')).toBeNull()
})

it("keeps a cost's name for a screen reader", async () => {
  await showPath('/town/farm', farmShortOfWords)

  expect(page().getByRole('listitem').textContent).toContain(
    es.townCostName({ resource: es.namesTownResourcesMoney() }),
  )
})

it('draws the town the stop returned without reading it again', async () => {
  const town = vi.fn(async () => ({ ok: true as const, value: farmInWork }))
  const stopBuildingWork = vi.fn(async () => ({ ok: true as const, value: knownTown }))
  await showPath('/town/farm', farmInWork, { town, stopBuildingWork })

  fireEvent.click(stopButtonOf(es.namesPlacesFarm(), 1))
  await passSeconds(0)

  expect(stopBuildingWork.mock.calls).toEqual([[{ building: 'farm', level: 1 }]])
  expect(page().queryByRole('timer')).toBeNull()
  expect(town).toHaveBeenCalledTimes(1)
})

it("moves the focus to the place's name once its work stops", async () => {
  await showPath('/town/farm', farmInWork)

  fireEvent.click(stopButtonOf(es.namesPlacesFarm(), 1))
  await passSeconds(0)

  expect(document.activeElement).toBe(page().getByRole('heading', { level: 1 }))
})

it('stops the work once on a double click', async () => {
  const stopBuildingWork = vi.fn(neverAnswered)
  await showPath('/town/farm', farmInWork, { stopBuildingWork })

  const stop = stopButtonOf(es.namesPlacesFarm(), 1)
  act(() => {
    fireEvent.click(stop)
    fireEvent.click(stop)
  })

  expect(stopBuildingWork).toHaveBeenCalledTimes(1)
})

it('draws a refused stop on the page', async () => {
  await showPath('/town/farm', farmInWork, {
    stopBuildingWork: async () => ({ ok: false, refusal: 'Unexpected', error: undefined }),
  })

  fireEvent.click(stopButtonOf(es.namesPlacesFarm(), 1))
  await passSeconds(0)

  expect(page().getByRole('alert')).toBeDefined()
})

const builtOffice = withPlace('office', { level: 1 })

const hiringWorkers: TownOverview = {
  ...builtOffice,
  hiring: {
    ...builtOffice.hiring,
    order: {
      hire: 'worker',
      count: 3,
      delivered: 0,
      secondsPerHire: 60,
      startedAt: instantAfter(0),
      endsAt: instantAfter(180),
    },
  },
}

it("hires from the office's page and draws the order the api returned", async () => {
  const town = vi.fn(async () => ({ ok: true as const, value: builtOffice }))
  const placeHiringOrder = vi.fn(async () => ({ ok: true as const, value: hiringWorkers }))
  await showPath('/town/office', builtOffice, { town, placeHiringOrder })

  fireEvent.click(page().getByRole('button', { name: /^Contratar 1 trabajador/ }))
  await passSeconds(0)

  expect(placeHiringOrder.mock.calls).toEqual([[{ hire: 'worker', count: 1 }]])
  expect(page().getByRole('button', { name: es.townOfficeStopOfWorker() })).toBeDefined()
  expect(town).toHaveBeenCalledTimes(1)
})

it("opens the region map from the office's page", async () => {
  const router = await showPath('/town/office')

  fireEvent.click(page().getByRole('link', { name: es.mapRowLink() }))
  await passSeconds(0)

  expect(router.state.location.pathname).toBe('/town/map')
})

it("opens the lessons from the school's page", async () => {
  const router = await showPath('/town/school')

  fireEvent.click(page().getByRole('link', { name: 'Ir a tus lecciones' }))
  await passSeconds(0)

  expect(router.state.location.pathname).toBe('/learn')
})

it("keeps the hiring and the doors off another place's page", async () => {
  await showPath('/town/farm')

  expect(page().queryByText(es.townOfficeHiring())).toBeNull()
  expect(page().queryByRole('link')).toBeNull()
})

it("marks Town as the open tab on a place's page", async () => {
  await showPath('/town/farm')

  const bar = within(screen.getByRole('navigation', { name: es.shellTitle() }))
  expect(bar.getByRole('link', { current: 'page' }).textContent).toBe(es.shellNavigationTown())
})

it('sends a player with no town to the naming', async () => {
  const router = await showPath('/town/farm', knownTown, {
    town: async () => ({ ok: false, refusal: 'TownNotFound' }),
  })

  expect(router.state.location.pathname).toBe('/')
})

it('offers the retry of a town read that failed', async () => {
  await showPath('/town/farm', knownTown, {
    town: async () => ({ ok: false, refusal: 'Unexpected' }),
  })

  expect(page().getByRole('button', { name: es.townTryAgain() })).toBeDefined()
})
