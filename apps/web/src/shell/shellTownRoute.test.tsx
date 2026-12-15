import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, assert, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import {
  knownLearner,
  knownPlayer,
  knownTown,
  stubApiClient,
} from '../auth/stubApiClient.testSupport'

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

const signedInClient = (overrides: Partial<ApiClient>): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, ...overrides })

const townLiveRegion = (): Element => {
  const regions = [...document.querySelectorAll('body > div [aria-live="polite"]')].filter(
    (region) => region.closest('main') === null,
  )
  const region = regions.at(-1)
  assert(region !== undefined)
  return region
}

it('reads the town once for the layout and the screen', async () => {
  const town = vi.fn<ApiClient['town']>(async () => ({ ok: true, value: knownTown }))
  const router = renderAppAt('/', signedInClient({ town }))
  await passSeconds(0)

  await act(() => router.navigate({ href: '/town' }))
  await passSeconds(0)
  await act(() => router.navigate({ href: '/reviews' }))
  await passSeconds(0)

  expect(town).toHaveBeenCalledTimes(1)
})

it('announces nothing with no town', async () => {
  renderAppAt(
    '/me',
    signedInClient({
      town: async () => ({ ok: false, refusal: 'TownNotFound', error: undefined }),
    }),
  )
  await passSeconds(0)

  expect(townLiveRegion().textContent).toBe('')
})

it('leaves no timer behind once the player signs out', async () => {
  let isSignedIn = true
  const town = vi.fn<ApiClient['town']>(async () => ({ ok: true, value: knownTown }))
  renderAppAt(
    '/me',
    stubApiClient({
      currentPlayer: async () => (isSignedIn ? knownPlayer : undefined),
      signOut: async () => {
        isSignedIn = false
        return { ok: true, value: undefined }
      },
      town,
      learner: async () => ({
        ok: true,
        value: { ...knownLearner, nextDueAt: new Date(readAt + 300_000).toISOString() },
      }),
    }),
  )
  await passSeconds(0)

  fireEvent.click(screen.getByRole('button', { name: es.shellSignOut() }))
  await passSeconds(0)
  town.mockClear()

  expect(vi.getTimerCount()).toBe(0)
  await passSeconds(600)
  expect(town).not.toHaveBeenCalled()
})

it('reads the town on no focus once the player signs out', async () => {
  let isSignedIn = true
  const town = vi.fn<ApiClient['town']>(async () => ({ ok: true, value: knownTown }))
  renderAppAt(
    '/me',
    stubApiClient({
      currentPlayer: async () => (isSignedIn ? knownPlayer : undefined),
      signOut: async () => {
        isSignedIn = false
        return { ok: true, value: undefined }
      },
      town,
    }),
  )
  await passSeconds(2)
  fireEvent.click(screen.getByRole('button', { name: es.shellSignOut() }))
  await passSeconds(2)
  town.mockClear()

  window.dispatchEvent(new Event('focus'))

  expect(town).not.toHaveBeenCalled()
})
