import { es } from '@mygame/catalog'
import type { DueReview, LearnerOverview, ReviewVerdict } from '@mygame/contracts'
import { act, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { formatQuantity } from '@/design-system/formatQuantity'
import { markedLinesOf } from '@/design-system/markedLinesOf.testSupport'
import { goTo } from '@/testing/fakeNavigation.testSupport'
import {
  type FakeApi,
  knownLearner,
  refusedWith,
  reviewsDue,
  startFakeApi,
} from '@/testing/startFakeApi.testSupport'
import {
  answersOnce,
  chooseAndCheck,
  farmDue,
  graded,
  holdNextRead,
  homeDue,
  openReviews,
  press,
  recallDue,
  reviewsOf,
  right,
  roadDue,
  sentenceDue,
  typeAndCheck,
  wrong,
} from './openReviews.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const openWith = async (
  due: ReadonlyArray<DueReview>,
  learner: Partial<LearnerOverview> = {},
): Promise<FakeApi> => {
  const api = startFakeApi({
    learner: { ...knownLearner, ...learner },
    reviews: reviewsOf(...due),
  })
  await openReviews()
  return api
}

const answerHome = async (
  api: FakeApi,
  verdict: ReviewVerdict,
  ...dueAfter: ReadonlyArray<DueReview>
): Promise<void> => {
  answersOnce(api, verdict, ...dueAfter)
  await chooseAndCheck('hogar')
}

const countShown = (): string | null | undefined =>
  screen.getAllByText(/^Por repasar/)[0]?.textContent

const dealt = (): ReadonlyArray<Element> => [
  ...document.querySelectorAll('main [data-registers="deal"]'),
]

const huesBehind = (): ReadonlyArray<string | undefined> =>
  [...document.querySelectorAll<HTMLElement>('main [data-stacked-hue]')].map(
    ({ dataset }) => dataset.stackedHue,
  )

const spokenCount = (): Element | null => document.querySelector('main [aria-live="polite"]')

const progressLine = (): HTMLElement => screen.getByRole('progressbar', { hidden: true })

const percentDone = (): string | null => progressLine().getAttribute('aria-valuenow')

const isBefore = (earlier: Element, later: Element): boolean =>
  (earlier.compareDocumentPosition(later) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0

const goButtons = (): number => document.querySelectorAll('main [data-tone="go"]').length

it('counts every review due, the sentences too', async () => {
  await openWith([sentenceDue, homeDue])

  expect(screen.getByText(es.reviewDueCount({ count: 2 }))).toBeDefined()
})

it('groups the thousands of the reviews due', async () => {
  await openWith(
    Array.from({ length: 1200 }, (_, index) => ({ ...recallDue, wordId: `word-${index}` })),
  )

  expect(screen.getByText('Por repasar: 1 200')).toBeDefined()
})

it('keeps the count of the card on screen until the next card', async () => {
  const api = await openWith([homeDue, farmDue])

  await answerHome(api, right, farmDue)
  const countWithVerdict = countShown()
  await press(es.reviewNext())

  expect([countWithVerdict, countShown()]).toEqual(['Por repasar: 2', 'Por repasar: 1'])
})

it('counts one less on the next card before the reviews are read again', async () => {
  const api = await openWith([homeDue, farmDue])
  const finishRead = holdNextRead()

  await answerHome(api, right, farmDue)
  await press(es.reviewNext())

  expect(countShown()).toBe('Por repasar: 1')
  await finishRead()
})

it.each([
  { mode: 'recognition', due: homeDue, cue: 'home' },
  { mode: 'recall', due: recallDue, cue: 'escuela' },
])('draws the progress line above the block of a $mode review', async ({ due, cue }) => {
  await openWith([due])

  expect(isBefore(progressLine(), screen.getByRole('region', { name: cue }))).toBe(true)
})

it('moves the line of progress with the answer, not with the next card', async () => {
  const api = await openWith([homeDue, farmDue])
  const atFirst = percentDone()

  await answerHome(api, right, farmDue)
  const answered = percentDone()
  await press(es.reviewNext())

  expect([atFirst, answered, percentDone()]).toEqual(['0', '50', '50'])
})

it('deals nothing on the first card', async () => {
  await openWith([homeDue, farmDue])

  expect(dealt()).toHaveLength(0)
})

it('deals the next card on a right answer', async () => {
  const api = await openWith([homeDue, farmDue])

  await answerHome(api, right, farmDue)
  await press(es.reviewNext())

  expect(dealt()).toHaveLength(1)
  expect(dealt()[0]?.contains(screen.getByRole('region', { name: 'farm' }))).toBe(true)
})

it('changes the card in place after a wrong answer', async () => {
  const api = await openWith([homeDue, farmDue])

  await answerHome(api, wrong, farmDue)
  await press(es.reviewNext())

  expect(screen.getByRole('region', { name: 'farm' })).toBeDefined()
  expect(dealt()).toHaveLength(0)
})

it('deals nothing when a card gives way after a right answer', async () => {
  const api = await openWith([homeDue, farmDue, roadDue])
  await answerHome(api, right, farmDue, roadDue)
  await press(es.reviewNext())
  api.answerReviewAnswer = () => {
    api.reviews = reviewsOf(roadDue)
    return refusedWith({ kind: 'ReviewNotDue' }, 409)
  }

  await chooseAndCheck('granja')

  expect(screen.getByRole('region', { name: 'road' })).toBeDefined()
  expect(dealt()).toHaveLength(0)
})

it('lands the next card at once under reduced motion', async () => {
  const api = await openWith([homeDue, farmDue])

  await answerHome(api, right, farmDue)
  await press(es.reviewNext())

  const motion = dealt().flatMap((card) =>
    [...card.classList].filter((name) => /transition-|starting:/.test(name)),
  )
  expect(motion.length).toBeGreaterThan(0)
  expect(motion.filter((name) => !name.startsWith('motion-safe:'))).toEqual([])
})

it('stacks the next two hues behind the card', async () => {
  await openWith([homeDue, farmDue, roadDue])

  expect(huesBehind()).toEqual(['periwinkle', 'mint'])
})

it('stacks no more cards than are due after this one', async () => {
  const api = await openWith([homeDue, farmDue])
  const atFirst = huesBehind()

  await answerHome(api, right, farmDue)
  await press(es.reviewNext())

  expect([atFirst, huesBehind()]).toEqual([['mint'], []])
})

it('changes the hue with the next card, not with the verdict', async () => {
  const api = await openWith([homeDue, farmDue])
  const hueOf = (name: string): string | undefined =>
    screen.getByRole('region', { name }).dataset.hue
  const atFirst = hueOf('home')

  await answerHome(api, wrong, farmDue)
  const withVerdict = hueOf('home')
  await press(es.reviewNext())

  expect([atFirst, withVerdict, hueOf('farm')]).toEqual(['peach', 'peach', 'mint'])
})

it('speaks the count when it deals the next card', async () => {
  const api = await openWith([homeDue, farmDue])

  await answerHome(api, right, farmDue)
  const region = spokenCount()
  const beforeNext = region?.textContent
  await press(es.reviewNext())

  expect(beforeNext).toBe('')
  expect(spokenCount()).toBe(region)
  expect(markedLinesOf(region)).toEqual([['es', es.reviewDueCount({ count: formatQuantity(1) })]])
})

it('marks each language of the spoken count in the both phase', async () => {
  const api = await openWith([homeDue, farmDue], { chromePhase: 'both' })

  await answerHome(api, right, farmDue)
  await press(es.reviewNext())

  expect(markedLinesOf(spokenCount())).toEqual([
    ['en', 'Reviews due: 1'],
    ['es', 'Por repasar: 1'],
  ])
})

it('holds one main button at a time', async () => {
  const api = await openWith([recallDue])
  const asking = goButtons()
  api.answerReviewAnswer = () => graded({ kind: 'nearMiss' })
  await typeAndCheck('schol')
  const afterNearMiss = goButtons()
  answersOnce(api, right)

  await typeAndCheck('school')

  expect([asking, afterNearMiss, goButtons()]).toEqual([1, 1, 1])
})

it('is drawn under the one title of the screen', async () => {
  await openWith([homeDue])

  expect(
    screen.getAllByRole('heading', { level: 1 }).map(({ textContent }) => textContent),
  ).toEqual([es.reviewTitle()])
})

const learnerKnowing = (count: number, due: number): LearnerOverview => ({
  ...knownLearner,
  learning: { retainedWords: { count, total: 5 } },
  nextStep: reviewsDue(due),
})

const ringOf = (count: number): HTMLElement | null =>
  screen.queryByRole('img', { name: es.shellRetainedWords({ count, total: 5 }) })

const dueInBar = (count: number): HTMLElement | null =>
  screen.queryByRole('link', { name: new RegExp(es.reviewDue({ count: String(count) })) })

it('moves the ring and the count of the bar with one read of the learner', async () => {
  const api = await openWith([homeDue, farmDue], learnerKnowing(2, 2))
  const ringBefore = ringOf(2)
  const readsOfLearner = (): number =>
    api.asked.filter((address) => address.endsWith('/learner')).length
  const readsBefore = readsOfLearner()
  api.answerReviewAnswer = () => {
    api.learner = { ...learnerKnowing(3, 1), readAt: homeDue.dueAt }
    return graded(right)
  }

  await chooseAndCheck('hogar')

  expect(ringBefore).not.toBeNull()
  expect(ringOf(3)).not.toBeNull()
  act(() => goTo('/'))
  expect(dueInBar(1)).not.toBeNull()
  expect(readsOfLearner()).toBe(readsBefore * 2)
})

it('moves the ring for no answer short of learned', async () => {
  const api = await openWith([homeDue], learnerKnowing(2, 1))

  await answerHome(api, right)

  expect(ringOf(2)).not.toBeNull()
})
