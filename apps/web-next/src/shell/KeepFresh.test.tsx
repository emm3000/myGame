import type { LearnerOverview } from '@mygame/contracts'
import { act, cleanup, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const instantAfter = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const passSeconds = (seconds: number): Promise<unknown> =>
  act(() => vi.advanceTimersByTimeAsync(seconds * 1000))

const focusTheTab = async (): Promise<void> => {
  window.dispatchEvent(new Event('focus'))
  await passSeconds(0)
}

const comeBackAfterASecond = async (): Promise<void> => {
  await passSeconds(1)
  await focusTheTab()
}

const learnerWith = (
  dueCount: number,
  retainedCount: number,
  overrides: Partial<LearnerOverview> = {},
): LearnerOverview => ({
  ...knownLearner,
  nextStep: dueCount === 0 ? knownLearner.nextStep : reviewsDue(dueCount),
  learning: { retainedWords: { count: retainedCount, total: 5 } },
  ...overrides,
})

const shownFigures = (): { readonly ring: string | null; readonly learnTab: string | null } => ({
  ring: screen.getByRole('img').getAttribute('aria-label'),
  learnTab: within(screen.getByRole('navigation')).getByRole('link', { name: /Aprender/ })
    .textContent,
})

const threeDue = {
  ring: '2 de 5 palabras aprendidas',
  learnTab: expect.stringContaining('Repasos pendientes: 3'),
}

const oneDue = {
  ring: '4 de 5 palabras aprendidas',
  learnTab: expect.stringContaining('Repasos pendientes: 1'),
}

it('reads the ring and the count again when the player comes back to the tab', async () => {
  const api = startFakeApi({ learner: learnerWith(3, 2) })
  await openSignedIn('/')
  api.learner = learnerWith(1, 4, { readAt: instantAfter(60) })

  await comeBackAfterASecond()

  expect(shownFigures()).toEqual(oneDue)
})

it('leaves the screen as it was when the player comes back and the api is stopped', async () => {
  const api = startFakeApi({ learner: learnerWith(3, 2) })
  await openSignedIn('/')
  api.isStopped = true

  await comeBackAfterASecond()

  expect(fakeRouter.refresh).not.toHaveBeenCalled()
  expect(shownFigures()).toEqual(threeDue)
})

it('leaves the screen as it was when the player comes back with no network', async () => {
  startFakeApi({ learner: learnerWith(3, 2) })
  await openSignedIn('/')
  vi.stubGlobal('fetch', () => Promise.reject(new TypeError('Failed to fetch')))

  await comeBackAfterASecond()

  expect(fakeRouter.refresh).not.toHaveBeenCalled()
  expect(shownFigures()).toEqual(threeDue)
})

it('reads the screen again for a player whose session ended, for the read to send them to sign in', async () => {
  const api = startFakeApi()
  await openSignedIn('/')
  fakeRouter.refresh.mockImplementation(() => undefined)
  api.player = 'signedOut'

  await comeBackAfterASecond()

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
})

it('asks the api for nothing at a focus within a second of the last read', async () => {
  const api = startFakeApi()
  await openSignedIn('/')
  api.asked.length = 0
  await passSeconds(0.9)

  await focusTheTab()

  expect(api.asked).toEqual([])
})

it('reads the ring and the count again at the next due review', async () => {
  const api = startFakeApi({ learner: learnerWith(0, 4, { nextDueAt: instantAfter(30) }) })
  await openSignedIn('/')
  api.learner = learnerWith(1, 4, { readAt: instantAfter(30) })
  await passSeconds(29)
  const readsBeforeTheReview = fakeRouter.refresh.mock.calls.length

  await passSeconds(1)

  expect(readsBeforeTheReview).toBe(0)
  expect(shownFigures()).toEqual(oneDue)
})

it('leaves the screen as it was when a review falls due and the api is stopped', async () => {
  const api = startFakeApi({ learner: learnerWith(3, 2, { nextDueAt: instantAfter(30) }) })
  await openSignedIn('/')
  api.isStopped = true

  await passSeconds(30)

  expect(shownFigures()).toEqual(threeDue)
})

it('reads nothing by itself while no review is to come', async () => {
  const api = startFakeApi()
  await openSignedIn('/')
  api.asked.length = 0

  await passSeconds(24 * 60 * 60)

  expect(api.asked).toEqual([])
})

it('waits for a review due in 30 days, longer than one browser timer can', async () => {
  const thirtyDays = 30 * 24 * 60 * 60
  const api = startFakeApi({ learner: learnerWith(0, 4, { nextDueAt: instantAfter(thirtyDays) }) })
  await openSignedIn('/')
  api.asked.length = 0

  await passSeconds(60)

  expect(api.asked).toEqual([])
})

it('reads nothing by itself when the next due review is not after the read', async () => {
  const api = startFakeApi({ learner: learnerWith(1, 4, { nextDueAt: knownLearner.readAt }) })
  await openSignedIn('/')
  api.asked.length = 0

  await passSeconds(60)

  expect(api.asked).toEqual([])
})

it('leaves no timer and reads on no focus once the shell closes', async () => {
  const api = startFakeApi({ learner: learnerWith(0, 4, { nextDueAt: instantAfter(30) }) })
  await openSignedIn('/')
  api.asked.length = 0

  cleanup()
  await comeBackAfterASecond()

  expect(vi.getTimerCount()).toBe(0)
  expect(api.asked).toEqual([])
})
