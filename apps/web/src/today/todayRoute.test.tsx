import { es } from '@mygame/catalog'
import type { LearnerNextStep, LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const showToday = async (overrides: Partial<ApiClient>): Promise<void> => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => knownPlayer, ...overrides }))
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

const reviewsStep = (
  count: number,
  readFirst: ReadonlyArray<string>,
): Extract<LearnerNextStep, { readonly kind: 'reviews' }> => ({
  kind: 'reviews',
  count,
  formats: { recognition: count, recall: 0, sentence: 0 },
  readFirst: [...readFirst],
  lessonId: 'lesson-1',
})

const learnerLessonOf = (number: number): LearnerOverview['lessons'][number] => ({
  id: `lesson-${number}`,
  theme: 'A day in town',
  topic: 'dayToDay',
  isStudied: false,
  isRetained: false,
  words: [],
  enteringWordCount: 5,
})

const learnerToStudyLessonTwo: LearnerOverview = {
  ...knownLearner,
  lessons: [learnerLessonOf(1), learnerLessonOf(2)],
  nextStep: {
    kind: 'lessonToStudy',
    lessonId: 'lesson-2',
    text: { id: 'text-1', title: 'A walk in the park', fromLessonId: 'lesson-1' },
  },
}

const readingLearner = (learner: LearnerOverview): Partial<ApiClient> => ({
  learner: async () => ({ ok: true, value: learner }),
})

it('renders its next step and learning rows from the learner read', async () => {
  await showToday(readingLearner(learnerToStudyLessonTwo))

  expect(go(es.lessonsLessonStudy({ number: 2 }))).toBeDefined()
  expect(screen.getByRole('link', { name: 'A walk in the park' }).getAttribute('href')).toBe(
    '/learn/texts/text-1',
  )
})

const learnerAt = (
  nextStep: LearnerNextStep,
  overrides: Partial<LearnerOverview> = {},
): LearnerOverview => ({
  ...knownLearner,
  lessons: [learnerLessonOf(1), learnerLessonOf(2)],
  nextStep,
  ...overrides,
})

const showTodayOf = async (
  learner: LearnerOverview,
  overrides: Partial<ApiClient> = {},
): Promise<void> => {
  await showToday({ ...readingLearner(learner), ...overrides })
}

const caughtUpStep: LearnerNextStep = { kind: 'caughtUp', reason: 'lessonsDone', text: null }

const lessonOneToStudy: LearnerNextStep = {
  kind: 'lessonToStudy',
  lessonId: 'lesson-1',
  text: null,
}

it('opens the unread lesson first from the reviews state', async () => {
  await showTodayOf(learnerAt(reviewsStep(5, ['lesson-2', 'lesson-1'])))

  const link = go(es.lessonsLessonReadWords())

  expect(link.getAttribute('href')).toBe('/learn/lessons/lesson-2')
  expect(screen.queryByRole('link', { name: es.reviewStart() })).toBeNull()
})

it('groups the thousands of the reviews due', async () => {
  await showTodayOf(learnerAt(reviewsStep(1200, [])))

  expect(within(card()).getByText('Repasos pendientes: 1 200')).toBeDefined()
})

it('opens the reviews when no word is unread', async () => {
  await showTodayOf(learnerAt(reviewsStep(5, [])))

  expect(go(es.reviewStart()).getAttribute('href')).toBe('/reviews')
})

it('counts the reviews due', async () => {
  await showTodayOf(learnerAt(reviewsStep(3, [])))

  expect(within(card()).getByText(es.reviewDue({ count: '3' }))).toBeDefined()
})

it('counts a single review due', async () => {
  await showTodayOf(learnerAt(reviewsStep(1, [])))

  expect(within(card()).getByText(es.reviewDue({ count: '1' }))).toBeDefined()
})

it('counts the next review down between reads', async () => {
  const dueLater = learnerAt(caughtUpStep, { nextDueAt: secondsAfterRead(540) })
  await showTodayOf(dueLater, {
    learner: vi
      .fn<ApiClient['learner']>()
      .mockResolvedValueOnce({ ok: true, value: dueLater })
      .mockReturnValue(new Promise(() => undefined)),
  })

  await passSeconds(120)

  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}7 min`)
})

it('counts the last minute of the next review by the second', async () => {
  await showTodayOf(learnerAt(caughtUpStep, { nextDueAt: secondsAfterRead(45) }))

  await passSeconds(10)

  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}0:35`)
})

it('starts counting the next review by the second as its last minute starts', async () => {
  await showTodayOf(learnerAt(caughtUpStep, { nextDueAt: secondsAfterRead(90) }))

  await passSeconds(40)

  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}0:50`)
})

it('re-reads the learner at its nextDueAt', async () => {
  const dueSoon = learnerAt(caughtUpStep, { nextDueAt: secondsAfterRead(30) })
  const learner = vi.fn<ApiClient['learner']>().mockResolvedValue({ ok: true, value: dueSoon })
  await showTodayOf(dueSoon, { learner })
  await passSeconds(29)
  const readsBefore = learner.mock.calls.length

  await passSeconds(1)

  expect([readsBefore, learner.mock.calls.length]).toEqual([1, 2])
})

it.each<[string, LearnerNextStep, () => string]>([
  ['the reviews', reviewsStep(3, []), es.reviewStart],
  ['an unread lesson', reviewsStep(3, ['lesson-1']), es.lessonsLessonReadWords],
  ['a lesson to study', lessonOneToStudy, () => es.lessonsLessonStudy({ number: 1 })],
])('holds one go on Today at %s, inside the first card', async (_state, step, label) => {
  await showTodayOf(learnerAt(step))

  expect(controlsWithTone('go')).toEqual([go(label())])
  expect(card().contains(go(label()))).toBe(true)
})

it('shows the same card on a return visit, with no greeting', async () => {
  await showTodayOf(learnerAt(caughtUpStep, { nextDueAt: secondsAfterRead(540) }))
  const firstVisit = card().textContent

  await passSeconds(0)

  expect(card().textContent).toBe(firstVisit)
})

it('draws the first card as paper while a step leads', async () => {
  await showTodayOf(learnerAt(reviewsStep(3, [])))

  expect(card().dataset.hue).toBeUndefined()
})

it('draws a peach achievement while caught up', async () => {
  await showTodayOf(learnerAt(caughtUpStep))

  expect(card().dataset.hue).toBe('peach')
})

it('opens the achievement with a seal', async () => {
  await showTodayOf(learnerAt(caughtUpStep))

  expect(card().querySelector('[data-icon="seal"]')).not.toBeNull()
})

it('holds no control inside the achievement', async () => {
  await showTodayOf(learnerAt(caughtUpStep))

  expect([
    ...within(card()).queryAllByRole('link'),
    ...within(card()).queryAllByRole('button'),
  ]).toEqual([])
})

it('says no review is due with the time of the next one', async () => {
  await showTodayOf(learnerAt(caughtUpStep, { nextDueAt: secondsAfterRead(540) }))

  expect(within(card()).getByText(es.reviewNoneDue())).toBeDefined()
  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
})

it("titles the first card What is next after the player's first lesson", async () => {
  await showTodayOf(
    learnerAt(reviewsStep(3, []), { lessons: [{ ...learnerLessonOf(1), isStudied: true }] }),
  )

  expect(screen.getByRole('region', { name: es.todayNextTitle() })).toBeDefined()
})

it('starts the lesson to study from the first card', async () => {
  const startLesson = vi.fn<ApiClient['startLesson']>(async () => ({
    ok: true,
    value: learnerAt(reviewsStep(1, ['lesson-1'])),
  }))
  await showTodayOf(learnerAt(lessonOneToStudy), { startLesson })

  fireEvent.click(go(es.lessonsLessonStudy({ number: 1 })))
  await passSeconds(0)

  expect(startLesson.mock.calls).toEqual([['lesson-1']])
})

it('draws the next step of the learner the lesson start answers', async () => {
  await showTodayOf(learnerAt(lessonOneToStudy), {
    startLesson: async () => ({ ok: true, value: learnerAt(reviewsStep(1, ['lesson-1'])) }),
  })

  fireEvent.click(go(es.lessonsLessonStudy({ number: 1 })))
  await passSeconds(0)

  expect(go(es.lessonsLessonReadWords()).getAttribute('href')).toBe('/learn/lessons/lesson-1')
})

it("says the learner read failed in Today's own words and reads it again from the retry", async () => {
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: false, refusal: 'Unexpected' })
    .mockResolvedValue({ ok: true, value: learnerAt(lessonOneToStudy) })
  await showToday({ learner })

  expect(screen.getByText(es.todayFailed())).toBeDefined()
  fireEvent.click(screen.getByRole('button', { name: es.lessonsTryAgain() }))
  await passSeconds(0)

  expect(go(es.lessonsLessonStudy({ number: 1 }))).toBeDefined()
})

it('says a refused start inside the first card', async () => {
  await showTodayOf(learnerAt(lessonOneToStudy), {
    startLesson: async () => ({ ok: false, refusal: 'Unexpected' }),
  })

  fireEvent.click(go(es.lessonsLessonStudy({ number: 1 })))
  await passSeconds(0)

  expect(within(card()).getByText(es.refusalUnexpected())).toBeDefined()
})
