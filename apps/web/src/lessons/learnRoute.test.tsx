import { es } from '@mygame/catalog'
import type { LearnerNextStep, LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { AppRouter } from '../router'
import { goControls } from './goControls.testSupport'
import { wordReadingOf } from './wordReadingOf.testSupport'

const readAt = Date.parse(knownLearner.readAt)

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

type Lesson = LearnerOverview['lessons'][number]
type LessonWord = Lesson['words'][number]

const readableWord = (word: string): LessonWord => ({
  wordId: `id-${word}`,
  word,
  standing: 'recognize',
  reading: wordReadingOf(word, `A frame of ${word}.`),
  support: { shown: 'beside', text: `gloss of ${word}`, language: 'es' },
})

const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  topic: 'dayToDay',
  isStudied: false,
  isRetained: false,
  words: [],
  enteringWordCount: 5,
  ...overrides,
})

const studiedLesson = lessonOf(1, { isStudied: true, enteringWordCount: 0 })

const learnerOf = (overrides: Partial<LearnerOverview>): LearnerOverview => ({
  ...knownLearner,
  lessons: [studiedLesson, lessonOf(2), lessonOf(3)],
  ...overrides,
})

const showLearn = async (
  overrides: Partial<LearnerOverview>,
  client: Partial<ApiClient> = {},
  path = '/learn',
): Promise<AppRouter> => {
  const router = renderAppAt(
    path,
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      learner: async () => ({ ok: true, value: learnerOf(overrides) }),
      ...client,
    }),
  )
  await settle()
  return router
}

const main = (): HTMLElement => screen.getByRole('main')

const lessonCard = (number: number): HTMLElement =>
  screen.getByRole('region', { name: es.lessonsLessonTitle({ number }) })

const lessonRow = (number: number): HTMLElement =>
  screen.getByRole('listitem', { name: es.lessonsLessonTitle({ number }) })

const reviewsStep = (readFirst: ReadonlyArray<string>, lessonId: string): LearnerNextStep => ({
  kind: 'reviews',
  count: 4,
  formats: { recognition: 2, recall: 1, sentence: 1 },
  readFirst: [...readFirst],
  lessonId,
})

it('starting a lesson opens its words to read at once, with no wait', async () => {
  const started = learnerOf({
    lessons: [
      studiedLesson,
      lessonOf(2, {
        isStudied: true,
        enteringWordCount: 0,
        words: [readableWord('deadline'), readableWord('follow up')],
      }),
      lessonOf(3),
    ],
    nextStep: reviewsStep(['lesson-2'], 'lesson-3'),
  })
  let held = learnerOf({})
  const router = await showLearn(
    {},
    {
      learner: async () => ({ ok: true, value: held }),
      startLesson: async () => {
        held = started
        return { ok: true, value: started }
      },
      reviews: async () => ({
        ok: true,
        value: { due: [], readFirst: ['lesson-2'], nextDueAt: null, readAt: started.readAt },
      }),
    },
  )

  fireEvent.click(within(lessonCard(2)).getByRole('button'))
  await settle()

  expect(router.state.location.pathname).toBe('/learn/lessons/lesson-2')
  expect(screen.getByRole('heading', { level: 2, name: 'deadline' })).toBeDefined()
  expect(within(main()).queryByRole('timer')).toBeNull()
})

it('starts the shown lesson by its id', async () => {
  const startedIds: string[] = []
  await showLearn(
    {},
    {
      startLesson: async (lessonId) => {
        startedIds.push(lessonId)
        return { ok: true, value: learnerOf({}) }
      },
    },
  )

  fireEvent.click(
    within(lessonCard(2)).getByRole('button', { name: es.lessonsLessonStudy({ number: 2 }) }),
  )
  await settle()

  expect(startedIds).toEqual(['lesson-2'])
})

it('draws a refused start under the lesson it refuses and stays on Learn', async () => {
  const router = await showLearn(
    {},
    {
      startLesson: async () => ({
        ok: false,
        refusal: 'LessonAlreadyStudied',
        error: { kind: 'LessonAlreadyStudied' },
      }),
    },
  )

  fireEvent.click(within(lessonCard(2)).getByRole('button'))
  await settle()

  expect(router.state.location.pathname).toBe('/learn')
  expect(within(lessonCard(2)).getByRole('alert')).toBeDefined()
})

it('offers no start once every lesson is studied', async () => {
  await showLearn({ lessons: [studiedLesson, lessonOf(2, { isStudied: true })] })

  expect(within(main()).queryByRole('button')).toBeNull()
  expect(within(lessonRow(2)).getByText(es.lessonsLessonStudied())).toBeDefined()
})

it('titles the screen by its tab', async () => {
  await showLearn({})

  expect(screen.getAllByRole('heading', { level: 1 }).map((h1) => h1.textContent)).toEqual([
    es.shellNavigationLearn(),
  ])
})

it('counts the reviews due with a way into them', async () => {
  await showLearn({ nextStep: reviewsStep([], 'lesson-2') })

  const reviews = screen.getByRole('region', { name: es.reviewDue({ count: '4' }) })

  expect(within(reviews).getByRole('link', { name: es.reviewStart() }).getAttribute('href')).toBe(
    '/reviews',
  )
})

it('leads the reviews due through the unread words first', async () => {
  await showLearn({ nextStep: reviewsStep(['lesson-1'], 'lesson-2') })

  const reviews = screen.getByRole('region', { name: es.reviewDue({ count: '4' }) })

  expect(within(reviews).getByRole('link').getAttribute('href')).toBe('/learn/lessons/lesson-1')
})

it('counts down to the next review while none is due', async () => {
  await showLearn({ nextDueAt: instantAfter(540) })

  const reviews = screen.getByRole('region', { name: es.reviewNoneDue() })

  expect(within(reviews).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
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

it.each<[string, Partial<LearnerOverview>]>([
  ['a lesson to study', {}],
  ['reviews due', { nextStep: reviewsStep([], 'lesson-2') }],
  ['nothing to study', { lessons: [studiedLesson] }],
])('leaves the one filled go to Today with %s', async (_state, overrides) => {
  await showLearn(overrides)

  expect(within(main()).getByText(es.lessonsLessons())).toBeDefined()
  expect(goControls()).toEqual([])
})

it.each<[string, Partial<LearnerOverview>]>([
  ['a lesson to study', {}],
  ['nothing to study', { lessons: [studiedLesson] }],
])('draws no color block with %s', async (_state, overrides) => {
  await showLearn(overrides)

  expect(within(main()).getByText(es.lessonsLessons())).toBeDefined()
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
