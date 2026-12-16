import { es } from '@mygame/catalog'
import type { Placement } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const showTodayWith = async (placement: Placement): Promise<void> => {
  renderAppAt(
    '/',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      placement: async () => ({ ok: true, value: placement }),
    }),
  )
  await act(() => vi.advanceTimersByTimeAsync(0))
}

const canDoNow = (): HTMLElement => screen.getByRole('region', { name: es.todayCanDoNow() })

it('offers the placement inside You can do now while the server offers it', async () => {
  await showTodayWith({ kind: 'offered' })

  const offer = within(canDoNow()).getByRole('link', { name: es.placementOfferLink() })

  expect(offer.getAttribute('href')).toBe('/placement')
})

it('adds no heading to You can do now for the placement offer', async () => {
  await showTodayWith({ kind: 'offered' })

  const headings = within(canDoNow()).getAllByRole('heading')

  expect(headings.map(({ textContent }) => textContent)).toEqual([es.todayCanDoNow()])
})

it('draws no You can do now once the placement is closed', async () => {
  await showTodayWith({ kind: 'closed', scores: [] })

  expect(screen.getByRole('region', { name: es.todayStartHere() })).toBeDefined()
  expect(screen.queryByRole('region', { name: es.todayCanDoNow() })).toBeNull()
})
