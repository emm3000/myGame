import { en, es } from '@mygame/catalog'
import type { ResourceAmounts, TownOverview } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { type RenderOptions, renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'
import type { AppRouter } from '../router'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownTown.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const nothingGained: ResourceAmounts = { money: 0, food: 0, power: 0, material: 0 }

const townAfter = (gained: Partial<ResourceAmounts>): TownOverview => ({
  ...knownTown,
  away: { gained: { ...nothingGained, ...gained } },
})

const readingInTurn = (
  first: TownOverview,
  ...later: ReadonlyArray<TownOverview>
): ApiClient['town'] => {
  const town = vi.fn<ApiClient['town']>().mockResolvedValueOnce({ ok: true, value: first })
  for (const overview of later) {
    town.mockResolvedValueOnce({ ok: true, value: overview })
  }
  return town.mockResolvedValue({ ok: true, value: knownTown })
}

const showAt = async (
  path: string,
  town: ApiClient['town'],
  {
    learner = learnerReadIn(knownPlayer),
    ...options
  }: RenderOptions & Partial<Pick<ApiClient, 'learner'>> = {},
): Promise<AppRouter> => {
  const router = renderAppAt(
    path,
    stubApiClient({ currentPlayer: async () => knownPlayer, town, learner }),
    options,
  )
  await passSeconds(0)
  return router
}

const open = async (router: AppRouter, href: string): Promise<void> => {
  await act(() => router.navigate({ href }))
  await passSeconds(0)
}

const gains = (): HTMLElement | null => screen.queryByRole('region', { name: es.todayGained() })

const gainLines = (): ReadonlyArray<string | null> => {
  const section = gains()
  return section === null
    ? []
    : within(section)
        .getAllByRole('listitem')
        .map(({ textContent }) => textContent)
}

it("draws each stock's away gain under What your town earned", async () => {
  await showAt('/', readingInTurn(townAfter({ money: 1200, food: 40, power: 7, material: 90 })))

  expect(gainLines()).toEqual(['1 200 de dinero', '40 de comida', '7 de energía', '90 de material'])
})

it('draws no gain of a stock that did not rise', async () => {
  await showAt('/', readingInTurn(townAfter({ food: 40 })))

  expect(gainLines()).toEqual(['40 de comida'])
})

it('draws no What your town earned when away is null', async () => {
  await showAt('/', readingInTurn(knownTown))

  expect(screen.getByRole('region', { name: es.todayStartHere() })).toBeDefined()
  expect(gains()).toBeNull()
})

it('draws no What your town earned when no stock rose', async () => {
  await showAt('/', readingInTurn(townAfter({})))

  expect(screen.getByRole('region', { name: es.todayStartHere() })).toBeDefined()
  expect(gains()).toBeNull()
})

it('holds the gains across the next reads of the town', async () => {
  await showAt('/', readingInTurn(townAfter({ food: 40 }), knownTown))

  await passSeconds(60)

  expect(gainLines()).toEqual(['40 de comida'])
})

it('draws the newer gains when a later read answers some', async () => {
  await showAt('/', readingInTurn(townAfter({ food: 40 }), townAfter({ food: 95 })))

  await passSeconds(60)

  expect(gainLines()).toEqual(['95 de comida'])
})

it('drops the gains once the player leaves Today', async () => {
  const router = await showAt('/', readingInTurn(townAfter({ food: 40 })))

  await open(router, '/learn')
  await open(router, '/')

  expect(screen.getByRole('region', { name: es.todayStartHere() })).toBeDefined()
  expect(gains()).toBeNull()
})

it('keeps for Today the gains a read on another screen answered', async () => {
  const router = await showAt('/learn', readingInTurn(townAfter({ food: 40 })))
  await passSeconds(60)

  await open(router, '/')

  expect(gainLines()).toEqual(['40 de comida'])
})

it('holds the gains when an effect runs twice', async () => {
  await showAt('/', async () => ({ ok: true, value: townAfter({ food: 40 }) }), { isStrict: true })

  expect(gainLines()).toEqual(['40 de comida'])
})

it('titles the gains in English under none', async () => {
  const english = { scaffold: 'none', chromePhase: 'english' } as const
  await showAt('/', async () => ({ ok: true, value: townAfter({ food: 40 }) }), {
    learner: learnerReadIn(english),
  })

  expect(screen.getByRole('region', { name: en.todayGained() })).toBeDefined()
})
