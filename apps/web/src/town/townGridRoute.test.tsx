import { es } from '@mygame/catalog'
import type { TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, assert, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient, ApiOutcome } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import { isDrawnAlone } from './lineDrawnAlone.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownTown.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const showTown = async (town: TownOverview, overrides: Partial<ApiClient> = {}): Promise<void> => {
  renderAppAt(
    '/town',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: town }),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

it("holds a door to Town News in Town's header", async () => {
  await showTown(knownTown)

  const [header] = screen.getAllByRole('banner')
  assert(header !== undefined)
  const door = within(header).getByRole('link', { name: es.newsTitle() })
  expect(door.getAttribute('href')).toBe('/town/news')
})

it('draws the seven places under the stocks, each card a door to its page', async () => {
  await showTown(knownTown)

  const stocks = screen.getByRole('region', { name: es.townStocks() })
  const doors = within(screen.getByRole('main'))
    .getAllByRole('link')
    .filter(
      (link) =>
        stocks.compareDocumentPosition(link) === Node.DOCUMENT_POSITION_FOLLOWING &&
        link.closest('li') !== null,
    )
    .map((link) => [link.textContent, link.getAttribute('href')])

  expect(doors).toEqual([
    [es.namesPlacesHomes(), '/town/homes'],
    [es.namesPlacesFarm(), '/town/farm'],
    [es.namesPlacesSchool(), '/town/school'],
    [es.namesPlacesOffice(), '/town/office'],
    [es.namesPlacesFactory(), '/town/factory'],
    [es.namesPlacesPowerStation(), '/town/powerStation'],
    [es.namesPlacesStorage(), '/town/storage'],
  ])
})

const placeCard = (name: string): ReturnType<typeof within> =>
  within(screen.getByRole('listitem', { name }))

const farmCard = (): ReturnType<typeof within> => placeCard(es.namesPlacesFarm())

const farmNeeding = (
  next: Partial<NonNullable<TownOverview['buildings']['farm']['nextLevel']>>,
): TownOverview => ({
  ...knownTown,
  buildings: {
    ...knownTown.buildings,
    farm: {
      level: 3,
      nextLevel: {
        level: 4,
        cost: { money: 60, food: 0, power: 0, material: 80 },
        people: 2,
        durationSeconds: 60,
        wordsNeeded: null,
        ...next,
      },
    },
  },
})

const farmInWork: TownOverview['work'] = {
  slot: {
    building: 'farm',
    level: 1,
    cost: { money: 60, food: 40, power: 0, material: 80 },
    startsAt: '2026-11-10T08:59:00.000Z',
    finishesAt: '2026-11-10T09:04:00.000Z',
  },
  waitingList: [
    {
      building: 'homes',
      level: 2,
      cost: { money: 60, food: 40, power: 0, material: 80 },
      startsAt: '2026-11-10T09:04:00.000Z',
      finishesAt: '2026-11-10T09:09:00.000Z',
    },
  ],
  cap: 2,
}

it('says on the card the level a place is at', async () => {
  await showTown(farmNeeding({}))

  expect(farmCard().getByText(isDrawnAlone(es.townLevel({ level: 3 }), 'es'))).toBeDefined()
})

it('says on the card that a place is not built', async () => {
  await showTown(knownTown)

  expect(farmCard().getByText(es.townNotBuilt())).toBeDefined()
})

it('says on the card the level the town can build', async () => {
  await showTown(farmNeeding({}))

  expect(farmCard().getByText(isDrawnAlone(es.townCardReady({ level: 4 }), 'es'))).toBeDefined()
})

it('says on the card that a place is in work, in the slot or on the waiting list', async () => {
  await showTown({ ...knownTown, work: farmInWork })

  expect(farmCard().getByText(es.townInWork())).toBeDefined()
  expect(placeCard(es.namesPlacesHomes()).getByText(es.townInWork())).toBeDefined()
  expect(placeCard(es.namesPlacesSchool()).queryByText(es.townInWork())).toBeNull()
})

it('says on the card that a place is at its top level', async () => {
  await showTown({
    ...knownTown,
    buildings: { ...knownTown.buildings, farm: { level: 4, nextLevel: null } },
  })

  expect(farmCard().getByText(es.townTopLevel())).toBeDefined()
})

it('says on the card what a level is short of and the minute it arrives', async () => {
  await showTown(farmNeeding({ cost: { money: 900, food: 0, power: 0, material: 0 } }))

  expect(
    farmCard().getByText(
      es.townShortfall({
        missing: es.townAmount({ amount: '400', resource: es.namesTownResourcesMoney() }),
      }),
    ),
  ).toBeDefined()
  expect(farmCard().getByText(es.townReadyAt({ time: '16:40' }))).toBeDefined()
})

it('says on the card the people a level is short of', async () => {
  await showTown(farmNeeding({ people: 25 }))

  expect(farmCard().getByText(es.townPeopleShort({ needed: 25, free: 24 }))).toBeDefined()
})

it('says on the card the words a level is short of', async () => {
  await showTown({
    ...farmNeeding({ wordsNeeded: { count: 10, standing: 'stable' } }),
    stableWordCount: 7,
  })

  expect(
    farmCard().getByText(
      isDrawnAlone(es.townWordsNeeded({ standing: 'stable', needed: 10, held: 7 }), 'es'),
    ),
  ).toBeDefined()
})

const buildButton = (): HTMLElement =>
  farmCard().getByRole('button', { name: 'Construir por 60 de dinero y 80 de material' })

it('draws on the card the button of a work the town can start, with its cost', async () => {
  await showTown(farmNeeding({}))

  expect(buildButton().dataset.tone).toBe('goOutlined')
})

it('draws no button on the card of a work the town cannot start', async () => {
  await showTown(farmNeeding({ people: 25 }))

  expect(farmCard().queryByRole('button')).toBeNull()
})

it('starts the work from its card and draws the town the api returned', async () => {
  const startBuildingWork = vi.fn(
    async (): Promise<ApiOutcome<TownOverview>> => ({
      ok: true,
      value: { ...knownTown, work: farmInWork },
    }),
  )
  await showTown(farmNeeding({}), { startBuildingWork })

  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(startBuildingWork.mock.calls).toEqual([['farm']])
  expect(farmCard().getByText(es.townInWork())).toBeDefined()
})

const answeringStartWith = (work: TownOverview['work']): Partial<ApiClient> => ({
  startBuildingWork: async () => ({ ok: true, value: { ...farmNeeding({}), work } }),
})

const fullWaitingList: TownOverview['work'] = { ...farmInWork, cap: 1 }

it("moves the focus to the card's door once a start removes its button", async () => {
  await showTown(farmNeeding({}), answeringStartWith(fullWaitingList))

  buildButton().focus()
  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(farmCard().queryByRole('button')).toBeNull()
  expect(document.activeElement).toBe(farmCard().getByRole('link', { name: es.namesPlacesFarm() }))
})

it('keeps the focus on the build button a start leaves on the card', async () => {
  await showTown(farmNeeding({}), answeringStartWith(farmInWork))

  buildButton().focus()
  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(farmCard().getByText(es.townInWork())).toBeDefined()
  expect(document.activeElement).toBe(buildButton())
})

it('leaves the focus where the player moved it while the start was sent', async () => {
  await showTown(farmNeeding({}), answeringStartWith(fullWaitingList))
  const homesDoor = placeCard(es.namesPlacesHomes()).getByRole('link')

  buildButton().focus()
  fireEvent.click(buildButton())
  homesDoor.focus()
  await passSeconds(0)

  expect(farmCard().queryByRole('button')).toBeNull()
  expect(document.activeElement).toBe(homesDoor)
})

it('marks only the tapped card as working while it sends', async () => {
  await showTown(farmNeeding({}), { startBuildingWork: () => new Promise(() => undefined) })

  fireEvent.click(buildButton())
  await passSeconds(0)

  const busy = within(screen.getByRole('main'))
    .getAllByRole('button')
    .filter((button) => button.getAttribute('aria-busy') === 'true')
  expect(busy).toEqual([buildButton()])
  expect(buildButton().textContent).toContain(es.shellSending())
})

it('sends one start for a double click', async () => {
  const startBuildingWork = vi.fn(() => new Promise<ApiOutcome<TownOverview>>(() => undefined))
  await showTown(farmNeeding({}), { startBuildingWork })
  const build = buildButton()

  act(() => {
    fireEvent.click(build)
    fireEvent.click(build)
  })

  expect(startBuildingWork).toHaveBeenCalledTimes(1)
})

it('says a refused start inside the card that sent it', async () => {
  await showTown(farmNeeding({}), {
    startBuildingWork: async () => ({
      ok: false,
      refusal: 'NotEnoughResources',
      error: {
        kind: 'NotEnoughResources',
        params: { missing: { money: 0, food: 0, power: 0, material: 10 } },
      },
    }),
  })

  fireEvent.click(buildButton())
  await passSeconds(0)

  expect(farmCard().getByRole('alert').textContent).toBe(es.refusalNotEnoughResources())
  expect(screen.getAllByRole('alert')).toHaveLength(1)
})
