import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, cleanup, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { caughtUp, learnerAt } from './learnerAt.testSupport'
import { NextReviewLine } from './NextReviewLine'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const openWithNextReview = async (
  nextDueAt: string,
  overrides: Partial<LearnerOverview> = {},
): Promise<void> => {
  startFakeApi({ learner: learnerAt(caughtUp, { nextDueAt, ...overrides }) })
  await openSignedIn('/', async () => <NextReviewLine nextDueAt={nextDueAt} ground="paper" />)
}

const passSeconds = (seconds: number): Promise<unknown> =>
  act(() => vi.advanceTimersByTimeAsync(seconds * 1000))

const countdown = (): string | null => screen.getByRole('timer').textContent

it('says how long until the next review', async () => {
  await openWithNextReview(secondsAfterRead(540))

  expect(countdown()).toBe(`${es.reviewNextReview()}9 min`)
})

it('counts down between two reads', async () => {
  await openWithNextReview(secondsAfterRead(540))

  await passSeconds(120)

  expect(countdown()).toBe(`${es.reviewNextReview()}7 min`)
})

it('counts the last minute by the second', async () => {
  await openWithNextReview(secondsAfterRead(90))

  await passSeconds(40)

  expect(countdown()).toBe(`${es.reviewNextReview()}0:50`)
})

it('counts by the clock of the api when the one of the device is wrong', async () => {
  vi.setSystemTime(new Date('2030-01-01T00:00:00.000Z'))

  await openWithNextReview(secondsAfterRead(540))

  expect(countdown()).toBe(`${es.reviewNextReview()}9 min`)
})

it('is written in English over Spanish in the both phase', async () => {
  await openWithNextReview(secondsAfterRead(540), { chromePhase: 'both' })

  expect(countdown()).toContain(`${en.reviewNextReview()} ${es.reviewNextReview()}`)
})

it('goes on counting when Back draws its screen from an old read', async () => {
  const minute = 60
  const nextDueAt = secondsAfterRead(50 * minute)
  startFakeApi({ learner: learnerAt(caughtUp, { nextDueAt }) })
  const screenKeptByTheBrowser = <NextReviewLine nextDueAt={nextDueAt} ground="paper" />
  let openScreen = screenKeptByTheBrowser
  await openSignedIn('/', async () => openScreen)
  openScreen = <p>A text</p>
  await act(async () => fakeRouter.refresh())
  await passSeconds(20 * minute)

  openScreen = screenKeptByTheBrowser
  await act(async () => fakeRouter.refresh())

  expect(countdown()).toBe(`${es.reviewNextReview()}30 min`)
})

it('counts by a new read when the clock of the device changes', async () => {
  const nextDueAt = secondsAfterRead(540)
  await openWithNextReview(nextDueAt)
  vi.setSystemTime(new Date('2030-01-01T00:00:00.000Z'))
  startFakeApi({ learner: learnerAt(caughtUp, { nextDueAt, readAt: secondsAfterRead(60) }) })

  await act(async () => fakeRouter.refresh())

  expect(countdown()).toBe(`${es.reviewNextReview()}8 min`)
})

it('leaves no timer once its screen closes', async () => {
  await openWithNextReview(secondsAfterRead(540))

  cleanup()

  expect(vi.getTimerCount()).toBe(0)
})
