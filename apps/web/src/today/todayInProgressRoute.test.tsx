import { es } from '@mygame/catalog'
import type { NextStep, TownOverview } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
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

const nothing = { money: 0, food: 0, power: 0, material: 0 }

const lessonOne: TownOverview['lessons'][number] = {
  id: 'lesson-1',
  theme: 'A day in town',
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  skill: { resource: 'food', ratePercent: 5 },
  isStudied: false,
  words: [],
  enteringWordCount: 0,
}

const runningLesson: Pick<TownOverview, 'lessons' | 'lessonSlot'> = {
  lessons: [lessonOne],
  lessonSlot: {
    lessonId: 'lesson-1',
    startedAt: secondsAfterRead(-60),
    finishesAt: secondsAfterRead(240),
  },
}

const farmWorkEndingIn = (seconds: number): Pick<TownOverview, 'work'> => ({
  work: {
    ...knownTown.work,
    slot: {
      building: 'farm',
      level: 1,
      cost: nothing,
      startsAt: secondsAfterRead(-60),
      finishesAt: secondsAfterRead(seconds),
    },
  },
})

const hiringTwoOfThreeTrucks: Pick<TownOverview, 'hiring'> = {
  hiring: {
    ...knownTown.hiring,
    order: {
      hire: 'truck',
      count: 3,
      delivered: 2,
      secondsPerHire: 180,
      startedAt: secondsAfterRead(-420),
      endsAt: secondsAfterRead(120),
    },
  },
}

const jobIn = (phase: NonNullable<TownOverview['job']>['phase']): Pick<TownOverview, 'job'> => ({
  job: {
    kind: 'job',
    site: { region: 1, area: 1, site: 2 },
    team: { worker: 1, truck: 0 },
    pay: nothing,
    phase,
    sentAt: secondsAfterRead(-60),
    arrivesAt: secondsAfterRead(180),
    leavesAt: secondsAfterRead(360),
    returnsAt: secondsAfterRead(540),
    calledBackAt: null,
    hours: 1,
  },
})

const reviewsStep: NextStep = { kind: 'reviews', count: 3, readFirst: [] }
const dueCheck: NextStep = { kind: 'holdoutCheck', band: 2, week: 8 }
const lessonRunningStep: NextStep = { kind: 'lessonRunning', goal: null, text: null }

const showToday = async (
  nextStep: NextStep,
  town: Partial<TownOverview>,
  overrides: Partial<ApiClient> = {},
): Promise<void> => {
  renderAppAt(
    '/',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: { ...knownTown, nextStep, ...town } }),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

const inProgress = (): HTMLElement => screen.getByRole('region', { name: es.todayInProgress() })

const countdowns = (): ReadonlyArray<string | null> =>
  within(inProgress())
    .getAllByRole('timer')
    .map(({ textContent }) => textContent)

const farmReadyIn = es.todayWorkReadyIn({ place: es.namesPlacesFarm(), level: 1 })

it('counts the building work down in In progress', async () => {
  await showToday(reviewsStep, farmWorkEndingIn(300))

  expect(countdowns()).toEqual([`${farmReadyIn}5 min`])
})

it('draws no In progress while nothing runs', async () => {
  await showToday(reviewsStep, {})

  expect(screen.queryByRole('region', { name: es.todayInProgress() })).toBeNull()
})

it.each<[string, NextStep]>([
  ['the reviews lead', reviewsStep],
  ['a holdout check leads', dueCheck],
])('counts the running lesson down in In progress while %s', async (_step, nextStep) => {
  await showToday(nextStep, runningLesson)

  expect(countdowns()).toEqual([`${es.townNextLessonReadyIn({ number: 1 })}4 min`])
})

it("opens the running lesson's words from its row", async () => {
  await showToday(reviewsStep, runningLesson)

  expect(within(inProgress()).getByRole('link').getAttribute('href')).toBe(
    '/learn/lessons/lesson-1',
  )
})

it('keeps the running lesson out of In progress while it is the first card', async () => {
  await showToday(lessonRunningStep, { ...runningLesson, ...farmWorkEndingIn(300) })

  expect(countdowns()).toEqual([`${farmReadyIn}5 min`])
})

it('draws no row of In progress for a hiring order', async () => {
  await showToday(reviewsStep, { ...farmWorkEndingIn(300), ...hiringTwoOfThreeTrucks })

  expect(countdowns()).toEqual([`${farmReadyIn}5 min`])
})

it('draws no In progress while only a hiring order runs', async () => {
  await showToday(reviewsStep, hiringTwoOfThreeTrucks)

  expect(screen.queryByRole('region', { name: es.todayInProgress() })).toBeNull()
})

it.each<[NonNullable<TownOverview['job']>['phase'], string]>([
  ['outbound', `${es.todayJobOnTheWay()}3 min`],
  ['working', `${es.todayJobWorking()}6 min`],
  ['returning', `${es.todayJobComingBack()}9 min`],
])('counts the %s job down in In progress', async (phase, countdown) => {
  await showToday(reviewsStep, jobIn(phase))

  expect(countdowns()).toEqual([countdown])
})

it("opens the region map from the job's row", async () => {
  await showToday(reviewsStep, jobIn('outbound'))

  expect(within(inProgress()).getByRole('link').getAttribute('href')).toBe('/town/map')
})

const unansweredAfter = (
  town: Partial<TownOverview>,
): ReturnType<typeof vi.fn<ApiClient['town']>> =>
  vi
    .fn<ApiClient['town']>()
    .mockResolvedValueOnce({
      ok: true,
      value: { ...knownTown, nextStep: reviewsStep, ...town },
    })
    .mockReturnValue(new Promise(() => undefined))

it('repaints a row once a minute before its last minute', async () => {
  const farmWork = farmWorkEndingIn(290)
  await showToday(reviewsStep, farmWork, { town: unansweredAfter(farmWork) })
  const painted = [countdowns()]

  await passSeconds(59)
  painted.push(countdowns())
  await passSeconds(1)
  painted.push(countdowns())

  expect(painted).toEqual([
    [`${farmReadyIn}4 min`],
    [`${farmReadyIn}4 min`],
    [`${farmReadyIn}3 min`],
  ])
})

it('repaints a row every second in its last minute', async () => {
  await showToday(reviewsStep, farmWorkEndingIn(45))
  const painted = [countdowns()]

  await passSeconds(1)
  painted.push(countdowns())

  expect(painted).toEqual([[`${farmReadyIn}0:45`], [`${farmReadyIn}0:44`]])
})

it('reads the town again when a row finishes', async () => {
  const town = unansweredAfter(farmWorkEndingIn(30))
  await showToday(reviewsStep, {}, { town })
  await passSeconds(29)
  const readsBefore = town.mock.calls.length

  await passSeconds(1)

  expect([readsBefore, town.mock.calls.length]).toEqual([1, 2])
})

it('keeps a finished row until the town answers', async () => {
  await showToday(reviewsStep, {}, { town: unansweredAfter(farmWorkEndingIn(30)) })

  await passSeconds(40)

  expect(countdowns()).toEqual([`${farmReadyIn}0:00`])
})
