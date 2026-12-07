import { en, es } from '@mygame/catalog'
import type { NextStep, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import { linePatternOf } from '../copy/linePatternOf.testSupport'
import type { TownGoal } from '../town/TownGoal'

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

const lessonOf = (number: number, wordCount: number): TownOverview['lessons'][number] => ({
  id: `lesson-${number}`,
  theme: 'A day in town',
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  skill: { resource: 'food', ratePercent: 5 },
  isStudied: false,
  words: Array.from({ length: wordCount }, (_, index) => ({
    wordId: `word-${number}-${index}`,
    standing: 'notStarted',
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  })),
  enteringWordCount: wordCount,
})

const lessons = [lessonOf(1, 5), lessonOf(2, 1)]

const runningLessonTwo: TownOverview['lessonSlot'] = {
  lessonId: 'lesson-2',
  startedAt: secondsAfterRead(-60),
  finishesAt: secondsAfterRead(240),
}

const townAt = (nextStep: NextStep, overrides: Partial<TownOverview> = {}): TownOverview => ({
  ...knownTown,
  lessons,
  nextStep,
  ...overrides,
})

const serving = (town: TownOverview, overrides: Partial<ApiClient> = {}): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    town: async () => ({ ok: true, value: town }),
    ...overrides,
  })

const showToday = async (town: TownOverview, overrides: Partial<ApiClient> = {}): Promise<void> => {
  renderAppAt('/', serving(town, overrides))
  await passSeconds(0)
}

const card = (): HTMLElement => screen.getByRole('region', { name: es.todayStartHere() })

const controlsWithTone = (tone: string): ReadonlyArray<HTMLElement> =>
  [...screen.queryAllByRole('button'), ...screen.queryAllByRole('link')].filter(
    (control) => control.getAttribute('data-tone') === tone,
  )

const go = (name: string): HTMLElement => {
  const [control] = controlsWithTone('go').filter((candidate) => candidate.textContent === name)
  if (control === undefined) {
    throw new Error(`no go named ${name}`)
  }
  return control
}

const reviewsStep = (count: number, readFirst: ReadonlyArray<string>): NextStep => ({
  kind: 'reviews',
  count,
  readFirst: [...readFirst],
})

it('opens the unread lesson first from the reviews state', async () => {
  await showToday(townAt(reviewsStep(5, ['lesson-2', 'lesson-1'])))

  const link = go(es.schoolLessonReadWords())

  expect(link.getAttribute('href')).toBe('/learn/lessons/lesson-2')
  expect(screen.queryByRole('link', { name: es.reportStartReviews() })).toBeNull()
})

it('opens the reviews when no word is unread', async () => {
  await showToday(townAt(reviewsStep(5, [])))

  expect(go(es.reportStartReviews()).getAttribute('href')).toBe('/reviews')
})

it('counts the reviews due', async () => {
  await showToday(townAt(reviewsStep(3, [])))

  expect(within(card()).getByText(es.reportReviewsDue({ count: '3' }))).toBeDefined()
})

it('counts a single review due', async () => {
  await showToday(townAt(reviewsStep(1, [])))

  expect(within(card()).getByText(es.reportReviewsDue({ count: '1' }))).toBeDefined()
})

it('opens the words of the running lesson', async () => {
  await showToday(
    townAt({ kind: 'lessonRunning', goal: null, text: null }, { lessonSlot: runningLessonTwo }),
  )

  expect(within(card()).getByRole('timer').textContent).toBe(
    `${es.townNextLessonReadyIn({ number: 2 })}4 min`,
  )
  expect(go(es.schoolLessonReadWords()).getAttribute('href')).toBe('/learn/lessons/lesson-2')
})

const dueCheck: NextStep = { kind: 'holdoutCheck', band: 2, week: 8 }

const releasedSetThree: NextStep = {
  kind: 'releasedLesson',
  lessonId: 'released-1-3',
  band: 1,
  position: 3,
}

it('names a due check by its band', async () => {
  await showToday(townAt(dueCheck))

  expect(within(card()).getByText(es.townNextHoldoutCheck({ band: 2 }))).toBeDefined()
})

it('names a released lesson by its band and set', async () => {
  await showToday(townAt(releasedSetThree))

  expect(within(card()).getByText(es.townNextReleasedLesson({ band: 1, number: 3 }))).toBeDefined()
})

it('counts the next review down between reads', async () => {
  const dueLater = townAt(
    { kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: null },
    { nextDueAt: secondsAfterRead(540) },
  )
  await showToday(dueLater, {
    town: vi
      .fn<ApiClient['town']>()
      .mockResolvedValueOnce({ ok: true, value: dueLater })
      .mockReturnValue(new Promise(() => undefined)),
  })

  await passSeconds(120)

  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}7 min`)
})

it('counts the last minute of the next review by the second', async () => {
  await showToday(
    townAt(
      { kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: null },
      { nextDueAt: secondsAfterRead(45) },
    ),
  )

  await passSeconds(10)

  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}0:35`)
})

it('re-reads at nextDueAt', async () => {
  const dueSoon = townAt(
    { kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: null },
    { nextDueAt: secondsAfterRead(30) },
  )
  const town = vi.fn<ApiClient['town']>().mockResolvedValue({ ok: true, value: dueSoon })
  await showToday(dueSoon, { town })
  await passSeconds(29)
  const readsBefore = town.mock.calls.length

  await passSeconds(1)

  expect([readsBefore, town.mock.calls.length]).toEqual([1, 2])
})

const releasedSetTwoOfBandTwo = (isStudied: boolean): TownOverview['releasedLessons'][number] => ({
  id: 'released-2-2',
  band: 2,
  position: 2,
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  isStudied,
  words: [],
  enteringWordCount: 0,
})

const releasedRunning = townAt(
  { kind: 'lessonRunning', goal: null, text: null },
  {
    lessonSlot: {
      lessonId: 'released-2-2',
      startedAt: secondsAfterRead(-60),
      finishesAt: secondsAfterRead(240),
    },
    releasedLessons: [releasedSetTwoOfBandTwo(false)],
  },
)

const releasedFinished = townAt(reviewsStep(1, []), {
  releasedLessons: [releasedSetTwoOfBandTwo(true)],
  readAt: secondsAfterRead(240),
})

it('names a running released lesson by band and set', async () => {
  await showToday(releasedRunning)

  const readyIn = `${es.townNextReleasedReadyIn({ band: 2, number: 2 })}4 min`
  const timers = screen.getAllByRole('timer').map(({ textContent }) => textContent)

  expect(timers).toEqual([readyIn])
  expect(document.body.textContent).not.toContain(es.townNextLessonReadyIn({ number: 0 }))
})

it('opens the words of a running released lesson', async () => {
  await showToday(releasedRunning)

  expect(go(es.schoolLessonReadWords()).getAttribute('href')).toBe('/learn/lessons/released-2-2')
})

it.each<[string, NextStep, Partial<TownOverview>, () => string]>([
  ['the reviews', reviewsStep(3, []), {}, es.reportStartReviews],
  ['an unread lesson', reviewsStep(3, ['lesson-1']), {}, es.schoolLessonReadWords],
  [
    'the reviews beside a running lesson',
    reviewsStep(3, []),
    { lessonSlot: runningLessonTwo },
    es.reportStartReviews,
  ],
  [
    'a running lesson',
    { kind: 'lessonRunning', goal: null, text: null },
    { lessonSlot: runningLessonTwo },
    es.schoolLessonReadWords,
  ],
  [
    'a lesson to study',
    { kind: 'lessonToStudy', lessonId: 'lesson-1' },
    {},
    () => es.schoolLessonStudy({ number: 1 }),
  ],
  ['a due check', { kind: 'holdoutCheck', band: 2, week: 8 }, {}, es.schoolHoldoutCheckOpen],
  [
    'a released lesson',
    { kind: 'releasedLesson', lessonId: 'released-1-3', band: 1, position: 3 },
    {},
    es.schoolReleasedStudy,
  ],
])('holds one go on Today at %s, inside the first card', async (_state, step, overrides, label) => {
  await showToday(townAt(step, overrides))

  expect(controlsWithTone('go')).toEqual([go(label())])
  expect(card().contains(go(label()))).toBe(true)
})

it('shows the same card on a return visit, with no greeting', async () => {
  const town = townAt(
    { kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: null },
    { nextDueAt: secondsAfterRead(540) },
  )
  await showToday(town)
  const firstVisit = card().textContent

  await passSeconds(0)

  expect(card().textContent).toBe(firstVisit)
})

const newestText = { id: 'text-31', title: 'The New Shop' }

const newestTextLine = (): string => es.townNextText({ title: newestText.title })

const underwayFarm: TownGoal = {
  position: 1,
  count: 9,
  building: 'farm',
  level: 1,
  state: 'underway',
}

it('a caught-up next step names the newest text', async () => {
  const router = renderAppAt(
    '/',
    serving(townAt({ kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: newestText })),
  )
  await passSeconds(0)

  fireEvent.click(screen.getByRole('link', { name: newestTextLine() }))
  await passSeconds(0)

  expect(router.state.location.pathname).toBe('/learn/texts/text-31')
})

it('a running lesson names it beside the goal', async () => {
  await showToday(
    townAt(
      { kind: 'lessonRunning', goal: underwayFarm, text: newestText },
      { lessonSlot: runningLessonTwo },
    ),
  )

  const goalLine = es.townGoalLine({ position: 1, count: 9, place: 'Granja', level: 1 })

  expect(screen.getByText(goalLine)).toBeDefined()
  expect(screen.getByRole('link', { name: newestTextLine() }).getAttribute('href')).toBe(
    '/learn/texts/text-31',
  )
})

it('names no text while the next step carries none', async () => {
  await showToday(townAt({ kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: null }))

  const anyTextLine = linePatternOf(
    [en.townNextText({ title: 'TITLE' }), es.townNextText({ title: 'TITLE' })],
    ['TITLE'],
  )

  expect(screen.queryByRole('link', { name: anyTextLine })).toBeNull()
})

it('marks the newest text title in English inside the Spanish read line', async () => {
  await showToday(
    townAt(
      {
        kind: 'caughtUp',
        reason: 'lessonsDone',
        goal: null,
        text: { id: 'text-1', title: 'A New Course' },
      },
      { scaffold: 'es', chromePhase: 'scaffold' },
    ),
  )

  const link = screen.getByRole('link', { name: es.townNextText({ title: 'A New Course' }) })
  const english = [...link.querySelectorAll('[lang="en"]')].map(({ textContent }) => textContent)

  expect(english).toEqual(['A New Course'])
  expect(link.querySelector('[lang="en"]')?.parentElement?.getAttribute('lang')).toBe('es')
})

const caughtUp = (reason: 'learningCap' | 'schoolTooLow' | 'lessonsDone'): NextStep => ({
  kind: 'caughtUp',
  reason,
  goal: null,
  text: null,
})

it('draws the first card as paper while a step leads', async () => {
  await showToday(townAt(reviewsStep(3, [])))

  expect(card().dataset.hue).toBeUndefined()
})

it('draws a peach achievement while caught up', async () => {
  await showToday(townAt(caughtUp('lessonsDone')))

  expect(card().dataset.hue).toBe('peach')
})

it('opens the achievement with a seal', async () => {
  await showToday(townAt(caughtUp('lessonsDone')))

  expect(card().querySelector('[data-icon="seal"]')).not.toBeNull()
})

it('holds no control inside the achievement', async () => {
  await showToday(townAt(caughtUp('lessonsDone')))

  expect([
    ...within(card()).queryAllByRole('link'),
    ...within(card()).queryAllByRole('button'),
  ]).toEqual([])
})

it('says no review is due with the time of the next one', async () => {
  await showToday(townAt(caughtUp('lessonsDone'), { nextDueAt: secondsAfterRead(540) }))

  expect(within(card()).getByText(es.reportNoReviewsDue())).toBeDefined()
  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
})

it('gives the words in learning as the reason at the cap', async () => {
  const learning = { ...knownTown.learning, inLearning: 15, cap: 15 }
  await showToday(townAt(caughtUp('learningCap'), { learning }))

  expect(within(card()).getByText(es.schoolLearning({ inLearning: 15, cap: 15 }))).toBeDefined()
})

it.each<[string, NextStep]>([
  ['reviews', reviewsStep(3, [])],
  ['caught up', caughtUp('lessonsDone')],
])('holds one door to the Report at %s', async (_state, step) => {
  await showToday(townAt(step))

  const doors = within(screen.getByRole('main'))
    .getAllByRole('link')
    .filter((link) => link.getAttribute('href') === '/report')

  expect(doors.map(({ textContent }) => textContent)).toEqual([es.shellNavigationReport()])
})

it("titles the first card What is next after the player's first lesson", async () => {
  await showToday(townAt(reviewsStep(3, []), { lessons: [{ ...lessonOf(1, 5), isStudied: true }] }))

  expect(screen.getByRole('region', { name: es.townNextTitle() })).toBeDefined()
})

it('opens the due check', async () => {
  await showToday(townAt(dueCheck))

  expect(go(es.schoolHoldoutCheckOpen()).getAttribute('href')).toBe('/learn/check/2/8')
})

it.each<[string, NextStep, string, string]>([
  [
    'the lesson to study',
    { kind: 'lessonToStudy', lessonId: 'lesson-1' },
    es.schoolLessonStudy({ number: 1 }),
    'lesson-1',
  ],
  ['the released lesson', releasedSetThree, es.schoolReleasedStudy(), 'released-1-3'],
])('starts %s from the first card', async (_lesson, step, label, lessonId) => {
  const startLesson = vi.fn<ApiClient['startLesson']>(async () => ({
    ok: true,
    value: townAt(
      { kind: 'lessonRunning', goal: null, text: null },
      { lessonSlot: runningLessonTwo },
    ),
  }))
  await showToday(townAt(step), { startLesson })

  fireEvent.click(go(label))
  await passSeconds(0)

  expect(startLesson.mock.calls).toEqual([[lessonId]])
  expect(go(es.schoolLessonReadWords())).toBeDefined()
})

it('says a refused start inside the first card', async () => {
  await showToday(townAt({ kind: 'lessonToStudy', lessonId: 'lesson-1' }), {
    startLesson: async () => ({ ok: false, refusal: 'Unexpected' }),
  })

  fireEvent.click(go(es.schoolLessonStudy({ number: 1 })))
  await passSeconds(0)

  expect(within(card()).getByText(es.refusalUnexpected())).toBeDefined()
})

it('keeps a running lesson off the first card while the reviews lead', async () => {
  await showToday(townAt(reviewsStep(3, []), { lessonSlot: runningLessonTwo }))

  expect(within(card()).queryByRole('timer')).toBeNull()
})

it('names a finished released lesson by band and set', async () => {
  renderAppAt(
    '/',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({
        ok: true,
        value: Date.now() < Date.parse(secondsAfterRead(240)) ? releasedRunning : releasedFinished,
      }),
    }),
  )
  await passSeconds(0)

  await passSeconds(240)

  expect(screen.getByText(es.shellLessonFinishReleased({ band: 2, number: 2 }))).toBeDefined()
})
