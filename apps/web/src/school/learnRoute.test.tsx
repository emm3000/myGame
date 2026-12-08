import { es } from '@mygame/catalog'
import type { NextStep, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import { accessibleDescriptionOf } from '../design-system/accessibleDescriptionOf.testSupport'
import type { AppRouter } from '../router'
import { isDrawnAlone } from '../town/lineDrawnAlone.testSupport'
import { goControls } from './goControls.testSupport'

const readAt = Date.parse(knownTown.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const settle = async (): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(0))
}

const instantAfter = (seconds: number): string => new Date(readAt + seconds * 1000).toISOString()

type Lesson = TownOverview['lessons'][number]

const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  skill: { resource: 'food', ratePercent: 5 },
  isStudied: false,
  words: [],
  enteringWordCount: 5,
  ...overrides,
})

const studiedLesson = lessonOf(1, { isStudied: true })

const releasedSet: TownOverview['releasedLessons'][number] = {
  id: 'released-2-1',
  band: 2,
  position: 1,
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  isStudied: false,
  words: [],
  enteringWordCount: 3,
}

const studying = (lessonId: string): TownOverview['lessonSlot'] => ({
  lessonId,
  startedAt: instantAfter(-60),
  finishesAt: instantAfter(240),
})

const townOf = (overrides: Partial<TownOverview>): TownOverview => ({
  ...knownTown,
  lessons: [studiedLesson, lessonOf(2), lessonOf(3)],
  ...overrides,
})

const showLearn = async (
  overrides: Partial<TownOverview>,
  client: Partial<ApiClient> = {},
  path = '/learn',
): Promise<AppRouter> => {
  const router = renderAppAt(
    path,
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: townOf(overrides) }),
      ...client,
    }),
  )
  await settle()
  return router
}

const main = (): HTMLElement => screen.getByRole('main')

const lessonCard = (number: number): HTMLElement =>
  screen.getByRole('region', { name: es.schoolLessonTitle({ number }) })

const lessonRow = (number: number): HTMLElement =>
  screen.getByRole('listitem', { name: es.schoolLessonTitle({ number }) })

const stopButton = (): HTMLElement =>
  screen.getByRole('button', { name: es.schoolSlotStopOf({ number: 2 }) })

const isBefore = (earlier: Element, later: Element): boolean =>
  (earlier.compareDocumentPosition(later) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0

const reviewsStep = (readFirst: ReadonlyArray<string>): NextStep => ({
  kind: 'reviews',
  count: 4,
  readFirst: [...readFirst],
})

it('titles the screen by its tab', async () => {
  await showLearn({})

  expect(screen.getAllByRole('heading', { level: 1 }).map((h1) => h1.textContent)).toEqual([
    es.shellNavigationLearn(),
  ])
})

it('draws no building level', async () => {
  await showLearn({})

  expect(lessonCard(2)).toBeDefined()
  expect(screen.queryByText(es.townLevel({ level: knownTown.buildings.school.level }))).toBeNull()
})

it('draws no building work while the school is in work', async () => {
  await showLearn({
    work: {
      slot: {
        building: 'school',
        level: 2,
        cost: { money: 0, food: 0, power: 0, material: 0 },
        startsAt: instantAfter(-60),
        finishesAt: instantAfter(600),
      },
      waitingList: [],
      cap: knownTown.work.cap,
    },
  })

  expect(lessonCard(2)).toBeDefined()
  expect(within(main()).queryByRole('timer')).toBeNull()
  expect(within(main()).queryByText(es.namesPlacesSchool())).toBeNull()
})

it('draws the running lesson above the lessons with its countdown', async () => {
  await showLearn({ lessonSlot: studying('lesson-2') })

  const countdown = within(main()).getByRole('timer')

  expect(countdown.textContent).toBe('4 min')
  expect(isBefore(countdown, lessonCard(2))).toBe(true)
})

it('draws no study row while no lesson runs', async () => {
  await showLearn({})

  expect(lessonCard(2)).toBeDefined()
  expect(screen.queryByText(es.schoolSlotTitle())).toBeNull()
})

it('shows the running lesson before the next open one', async () => {
  await showLearn({ lessonSlot: studying('lesson-2') })

  expect(within(lessonCard(2)).getByText(es.schoolLessonStudying())).toBeDefined()
  expect(lessonRow(3)).toBeDefined()
})

it('keeps the focus on the screen once the running lesson is stopped', async () => {
  await showLearn(
    { lessonSlot: studying('lesson-2') },
    { stopLesson: async () => ({ ok: true, value: townOf({}) }) },
  )

  fireEvent.click(stopButton())
  await settle()

  expect(document.activeElement?.textContent).toBe(es.schoolLearning(knownTown.learning))
})

it('counts the reviews due with a way into them', async () => {
  await showLearn({ nextStep: reviewsStep([]) })

  const reviews = screen.getByRole('region', { name: es.reportReviewsDue({ count: '4' }) })

  expect(
    within(reviews).getByRole('link', { name: es.reportStartReviews() }).getAttribute('href'),
  ).toBe('/reviews')
})

it('leads the reviews due through the unread words first', async () => {
  await showLearn({ nextStep: reviewsStep(['lesson-1']) })

  const reviews = screen.getByRole('region', { name: es.reportReviewsDue({ count: '4' }) })

  expect(within(reviews).getByRole('link').getAttribute('href')).toBe('/learn/lessons/lesson-1')
})

it('counts down to the next review while none is due', async () => {
  await showLearn({ nextDueAt: instantAfter(540) })

  const reviews = screen.getByRole('region', { name: es.reportNoReviewsDue() })

  expect(within(reviews).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
})

it('never says no review is due under a check that hides a due one', async () => {
  await showLearn({
    nextStep: { kind: 'holdoutCheck', band: 1, week: 8 },
    nextDueAt: instantAfter(-60),
  })

  expect(lessonRow(2)).toBeDefined()
  expect(screen.queryByRole('region', { name: es.reportNoReviewsDue() })).toBeNull()
})

it.each<[string, 'offered' | 'asking', () => string]>([
  ['offered', 'offered', es.placementOfferLink],
  ['begun', 'asking', es.placementOfferResumeLink],
])('draws the placement as a row while it is %s', async (_state, kind, label) => {
  const placement: ApiClient['placement'] = async () => ({
    ok: true,
    value: kind === 'offered' ? { kind } : { kind, band: 1, items: [], scores: [] },
  })
  await showLearn({}, { placement })

  expect(screen.getByRole('link', { name: label() }).getAttribute('href')).toBe('/placement')
})

it('keeps the heading of the placement offer on Learn', async () => {
  await showLearn({}, { placement: async () => ({ ok: true, value: { kind: 'offered' } }) })

  const offer = within(screen.getByRole('region', { name: es.placementTitle() }))

  expect(offer.getByRole('heading', { level: 2 }).textContent).toBe(es.placementTitle())
})

it('draws no placement row once the placement is closed', async () => {
  await showLearn({})

  expect(lessonCard(2)).toBeDefined()
  expect(screen.queryByRole('region', { name: es.placementTitle() })).toBeNull()
})

it.each<[string, Partial<TownOverview>]>([
  ['a lesson to study', {}],
  ['a running lesson', { lessonSlot: studying('lesson-2') }],
  ['reviews due', { nextStep: reviewsStep([]) }],
  ['nothing to study', { lessons: [studiedLesson] }],
])('leaves the one filled go to Today with %s', async (_state, overrides) => {
  await showLearn(overrides)

  expect(within(main()).getByText(es.schoolLearning(knownTown.learning))).toBeDefined()
  expect(goControls()).toEqual([])
})

it.each<[string, Partial<TownOverview>]>([
  ['a lesson to study', {}],
  ['nothing to study', { lessons: [studiedLesson] }],
  [
    'a released lesson ahead',
    {
      releasedLessons: [releasedSet],
      nextStep: { kind: 'releasedLesson', lessonId: 'released-2-1', band: 2, position: 1 },
    },
  ],
])('draws no color block with %s', async (_state, overrides) => {
  await showLearn(overrides)

  expect(within(main()).getByText(es.schoolLearning(knownTown.learning))).toBeDefined()
  expect(main().querySelector('[data-hue]')).toBeNull()
})

it('names the lesson a row shows in the address', async () => {
  const router = await showLearn({})

  fireEvent.click(within(lessonRow(3)).getByRole('link'))
  await settle()

  expect(router.state.location.href).toBe('/learn?lesson=lesson-3')
  expect(lessonCard(3)).toBeDefined()
})

it('shows the lesson its address names without taking the focus', async () => {
  await showLearn({}, {}, '/learn?lesson=lesson-3')

  expect(lessonCard(3)).toBeDefined()
  expect(document.activeElement).toBe(document.body)
})

it('says when the school frees up on a lesson that waits for it', async () => {
  await showLearn({ lessonSlot: studying('lesson-2') }, {}, '/learn?lesson=lesson-3')

  const study = within(lessonCard(3)).getByRole('button')

  expect(accessibleDescriptionOf(study)).toBe(
    'La escuela está estudiando la lección 2. Queda libre en 4 min.',
  )
})

it("counts the featured lesson's entering words in the past-cap line", async () => {
  await showLearn(
    {
      lessons: [lessonOf(1, { enteringWordCount: 5 }), lessonOf(2, { enteringWordCount: 4 })],
      learning: { cap: 15, inLearning: 14, retainedWords: null, nextInLearningDueAt: null },
    },
    {},
    '/learn?lesson=lesson-2',
  )

  expect(
    screen.getByText(isDrawnAlone(es.schoolLearningFull({ count: 4, wordCount: 4 }), 'es')),
  ).toBeDefined()
})

it('counts the first open lesson in the past-cap line while the featured one runs', async () => {
  await showLearn({
    lessons: [lessonOf(1, { enteringWordCount: 5 }), lessonOf(2, { enteringWordCount: 4 })],
    lessonSlot: studying('lesson-1'),
    learning: { cap: 15, inLearning: 14, retainedWords: null, nextInLearningDueAt: null },
  })

  expect(lessonCard(1)).toBeDefined()
  expect(
    screen.getByText(isDrawnAlone(es.schoolLearningFull({ count: 4, wordCount: 4 }), 'es')),
  ).toBeDefined()
})
