import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, cleanup, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { openToday } from '@/app/(signed-in)/(today)/openToday.testSupport'
import TodayPage from '@/app/(signed-in)/(today)/page'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { caughtUp, learnerAt } from './learnerAt.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const openCaughtUp = async (overrides: Partial<LearnerOverview>): Promise<void> => {
  startFakeApi({ learner: learnerAt(caughtUp, overrides) })
  await openToday()
}

const passSeconds = (seconds: number): Promise<unknown> =>
  act(() => vi.advanceTimersByTimeAsync(seconds * 1000))

const countdown = (): string | null => screen.getByRole('timer').textContent

it('says how long until the next review', async () => {
  await openCaughtUp({ nextDueAt: secondsAfterRead(540) })

  expect(countdown()).toBe(`${es.reviewNextReview()}9 min`)
})

it('counts down between two reads', async () => {
  await openCaughtUp({ nextDueAt: secondsAfterRead(540) })

  await passSeconds(120)

  expect(countdown()).toBe(`${es.reviewNextReview()}7 min`)
})

it('counts the last minute by the second', async () => {
  await openCaughtUp({ nextDueAt: secondsAfterRead(90) })

  await passSeconds(40)

  expect(countdown()).toBe(`${es.reviewNextReview()}0:50`)
})

it('counts by the clock of the api when the one of the device is wrong', async () => {
  vi.setSystemTime(new Date('2030-01-01T00:00:00.000Z'))

  await openCaughtUp({ nextDueAt: secondsAfterRead(540) })

  expect(countdown()).toBe(`${es.reviewNextReview()}9 min`)
})

it('is not drawn when no review is to come', async () => {
  await openCaughtUp({ nextDueAt: null })

  expect(screen.getByText(es.reviewNoneDue())).toBeDefined()
  expect(screen.queryByRole('timer')).toBeNull()
})

it('is written in English over Spanish in the both phase', async () => {
  await openCaughtUp({ nextDueAt: secondsAfterRead(540), chromePhase: 'both' })

  expect(countdown()).toContain(`${en.reviewNextReview()} ${es.reviewNextReview()}`)
})

it('goes on counting when Back draws Today from an old read', async () => {
  const minute = 60
  startFakeApi({ learner: learnerAt(caughtUp, { nextDueAt: secondsAfterRead(50 * minute) }) })
  const todayKeptByTheBrowser = await TodayPage()
  let openScreen = todayKeptByTheBrowser
  await openSignedIn('/', async () => openScreen)
  openScreen = <p>A text</p>
  await act(async () => fakeRouter.refresh())
  await passSeconds(20 * minute)

  openScreen = todayKeptByTheBrowser
  await act(async () => fakeRouter.refresh())

  expect(countdown()).toBe(`${es.reviewNextReview()}30 min`)
})

it('counts by a new read when the clock of the device changes', async () => {
  const nextDueAt = secondsAfterRead(540)
  await openCaughtUp({ nextDueAt })
  vi.setSystemTime(new Date('2030-01-01T00:00:00.000Z'))
  startFakeApi({ learner: learnerAt(caughtUp, { nextDueAt, readAt: secondsAfterRead(60) }) })

  await act(async () => fakeRouter.refresh())

  expect(countdown()).toBe(`${es.reviewNextReview()}8 min`)
})

it('leaves no timer once Today closes', async () => {
  await openCaughtUp({ nextDueAt: secondsAfterRead(540) })

  cleanup()

  expect(vi.getTimerCount()).toBe(0)
})
