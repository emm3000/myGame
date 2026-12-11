import { es } from '@mygame/catalog'
import type { Reviews, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, assert, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'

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

const instantAfter = (seconds: number): string => new Date(readAt + seconds * 1000).toISOString()

const signedInClient = (overrides: Partial<ApiClient>): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, ...overrides })

const dueTown = (count: number): TownOverview => ({
  ...knownTown,
  nextStep: { kind: 'reviews', count, readFirst: [] },
})

const learnTabDue = (count: number): HTMLElement =>
  screen.getByRole('link', {
    name: `${es.shellNavigationLearn()} ${es.reportReviewsDue({ count: String(count) })}`,
  })

const shellLiveRegion = (): Element => {
  const region = document.querySelector('body > div [aria-live="polite"]')
  assert(region !== null)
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

it('lowers the due count once a review is answered', async () => {
  const dueReview: Reviews['due'][number] = {
    wordId: 'word-2',
    lessonId: 'lesson-2',
    dueAt: instantAfter(-60),
    mode: 'recall',
    gloss: 'río',
    gappedFrame: [{ text: 'The ____ is cold.', support: null }],
  }
  let answers = 0
  const client = signedInClient({
    town: async () => ({ ok: true, value: dueTown(2 - answers) }),
    reviews: async () => ({
      ok: true,
      value: { due: [dueReview], readFirst: [], nextDueAt: null, readAt: knownTown.readAt },
    }),
    answerReview: async () => {
      answers += 1
      return { ok: true, value: { verdict: { kind: 'nearMiss' } } }
    },
  })
  const router = renderAppAt('/reviews', client)
  await passSeconds(0)

  fireEvent.change(screen.getByRole('textbox'), { target: { value: 'lake' } })
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)
  await act(() => router.navigate({ href: '/' }))
  await passSeconds(0)

  expect(learnTabDue(1)).toBeDefined()
})

it('announces nothing with no town', async () => {
  renderAppAt(
    '/me',
    signedInClient({
      town: async () => ({ ok: false, refusal: 'TownNotFound', error: undefined }),
    }),
  )
  await passSeconds(0)

  expect(shellLiveRegion().textContent).toBe('')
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
