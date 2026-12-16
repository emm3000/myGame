import { es } from '@mygame/catalog'
import type { DueReview, Reviews, ReviewVerdict } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { formatQuantity } from '../design-system/formatQuantity'
import { markedLinesOf } from '../design-system/markedLinesOf.testSupport'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'
import { correctVerdictOf, wrongVerdictOf } from './verdicts.testSupport'

const readAt = knownLearner.readAt

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const recognitionOf = (word: string, gloss: string): DueReview => ({
  wordId: `word-${word}`,
  lessonId: 'lesson-1',
  dueAt: readAt,
  mode: 'recognition',
  word,
  frame: [{ text: `We have a ${word} in this town.`, support: null }],
  choices: [
    { choiceId: `choice-${word}`, gloss },
    { choiceId: 'choice-other', gloss: 'dinero' },
  ],
})

const home = recognitionOf('home', 'hogar')
const school = recognitionOf('school', 'escuela')
const farm = recognitionOf('farm', 'granja')

const dueOf = (...due: ReadonlyArray<DueReview>): Reviews => ({
  due: [...due],
  readFirst: [],
  nextDueAt: null,
  readAt,
})

const correctHome = correctVerdictOf({
  word: 'home',
  gloss: 'hogar',
  dueAt: readAt,
  stableWordCount: 0,
  retainedWordCount: 0,
  retainedLesson: null,
})

const wrongHome = wrongVerdictOf({
  word: 'home',
  gloss: 'hogar',
  dueAt: readAt,
  stableWordCount: 0,
  retainedWordCount: 0,
})

const showReview = async (
  before: Reviews,
  after: Reviews,
  verdict: ReviewVerdict,
  learner: Partial<ApiClient> = {},
): Promise<void> => {
  let isAnswered = false
  const apiClient: ApiClient = stubApiClient({
    currentPlayer: async () => knownPlayer,
    ...learner,
    reviews: async () => ({ ok: true, value: isAnswered ? after : before }),
    answerReview: async () => {
      isAnswered = true
      return { ok: true, value: { verdict } }
    },
  })
  renderAppAt('/reviews', apiClient)
  await passSeconds(0)
}

const answerHome = async (): Promise<void> => {
  fireEvent.click(screen.getByRole('radio', { name: 'hogar' }))
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)
}

const pressNext = async (): Promise<void> => {
  fireEvent.click(screen.getByRole('button', { name: es.reviewNext() }))
  await passSeconds(0)
}

const dealt = (): ReadonlyArray<Element> => [
  ...document.querySelectorAll('main [data-registers="deal"]'),
]

const stackHues = (): ReadonlyArray<string | undefined> =>
  [...document.querySelectorAll<HTMLElement>('main [data-stacked-hue]')].map(
    (block) => block.dataset.stackedHue,
  )

const reviewLiveRegion = (): Element | null => document.querySelector('main [aria-live="polite"]')

it('deals the next card on a right answer', async () => {
  await showReview(dueOf(home, school), dueOf(school), correctHome)

  await answerHome()
  await pressNext()

  expect(dealt()).toHaveLength(1)
  expect(dealt()[0]?.contains(screen.getByRole('region', { name: 'school' }))).toBe(true)
})

it('changes the card in place after a wrong answer', async () => {
  await showReview(dueOf(home, school), dueOf(school, home), wrongHome)

  await answerHome()
  await pressNext()

  expect(screen.getByRole('region', { name: 'school' })).toBeDefined()
  expect(dealt()).toHaveLength(0)
})

it('deals nothing on the first card', async () => {
  await showReview(dueOf(home, school), dueOf(school), correctHome)

  expect(dealt()).toHaveLength(0)
})

it('stacks the next hues behind the card', async () => {
  await showReview(dueOf(home, school, farm), dueOf(school, farm), correctHome)

  expect(stackHues()).toEqual(['periwinkle', 'mint'])
})

it('stacks no more cards than are due after this one', async () => {
  await showReview(dueOf(home, school), dueOf(school), correctHome)

  await answerHome()
  await pressNext()

  expect(stackHues()).toEqual([])
})

it('speaks the due count when it deals the next card', async () => {
  await showReview(dueOf(home, school), dueOf(school), correctHome)

  await answerHome()
  expect(reviewLiveRegion()?.textContent).toBe('')
  await pressNext()

  expect(reviewLiveRegion()?.textContent).toBe(es.reviewDueCount({ count: formatQuantity(1) }))
})

it('marks the spoken due count as Spanish in the Spanish phase', async () => {
  await showReview(dueOf(home, school), dueOf(school), correctHome)

  await answerHome()
  await pressNext()

  expect(markedLinesOf(reviewLiveRegion())).toEqual([['es', 'Por repasar: 1']])
})

it('marks each language of the spoken due count in the both phase', async () => {
  const bilingualLearner = { learner: learnerReadIn({ scaffold: 'es', chromePhase: 'both' }) }
  await showReview(dueOf(home, school), dueOf(school), correctHome, bilingualLearner)

  await answerHome()
  await pressNext()

  expect(markedLinesOf(reviewLiveRegion())).toEqual([
    ['en', 'Reviews due: 1'],
    ['es', 'Por repasar: 1'],
  ])
})

const motionClassesOf = (row: string): ReadonlyArray<string> =>
  [...document.querySelectorAll(`main [data-registers="${row}"]`)].flatMap((element) =>
    element.className
      .split(' ')
      .filter((name) => name.includes('transition-') || name.includes('starting:')),
  )

it('lands the next card at once under reduced motion', async () => {
  await showReview(dueOf(home, school), dueOf(school), correctHome)

  await answerHome()
  await pressNext()
  const dealClasses = motionClassesOf('deal')

  expect(dealClasses.length).toBeGreaterThan(0)
  expect(dealClasses.filter((name) => !name.startsWith('motion-safe:'))).toEqual([])
})
