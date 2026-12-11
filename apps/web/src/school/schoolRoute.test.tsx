import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import type { WordStanding } from '@mygame/domain'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import {
  knownLearner,
  knownPlayer,
  knownTown,
  stubApiClient,
} from '../auth/stubApiClient.testSupport'
import { linePatternOf } from '../copy/linePatternOf.testSupport'
import {
  answeringOnDemand,
  holdSeconds,
  neverAnswering,
  revealSeconds,
  skeletonBlocks,
} from '../design-system/loadingSkeleton.testSupport'
import { shownLinesDrawnAlone } from '../town/lineDrawnAlone.testSupport'
import { goControls } from './goControls.testSupport'

const readAt = Date.parse(knownLearner.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const instantAfter = (seconds: number): string => new Date(readAt + seconds * 1000).toISOString()

type Lesson = LearnerOverview['lessons'][number]

const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  isStudied: false,
  isRetained: false,
  words: Array.from({ length: 5 }, (_, index) => ({
    wordId: `lesson-${number}-${index + 1}`,
    standing: 'notStarted',
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  })),
  enteringWordCount: 5,
  ...overrides,
})

const schoolOf = (overrides: Partial<LearnerOverview>): LearnerOverview => ({
  ...knownLearner,
  lessons: [lessonOf(1)],
  ...overrides,
})

const showSchool = async (
  learner: LearnerOverview,
  overrides: Partial<ApiClient> = {},
  path = '/learn',
): Promise<void> => {
  renderAppAt(
    path,
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      learner: async () => ({ ok: true, value: learner }),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

const lessonRow = (number: number): HTMLElement =>
  screen.getByRole('listitem', { name: `Lección ${number}` })

const lessonBlock = (number: number): HTMLElement =>
  screen.getByRole('region', { name: es.schoolLessonTitle({ number }) })

const studyButtonOf = (number: number): HTMLElement =>
  screen.getByRole('button', { name: es.schoolLessonStudy({ number }) })

const readWordsOfLessonOne = (): string =>
  `${es.schoolLessonTitle({ number: 1 })} · ${es.schoolLessonReadWords()}`

const selectRow = async (number: number): Promise<void> => {
  fireEvent.click(within(lessonRow(number)).getByRole('link'))
  await passSeconds(0)
}

const wordsOf = (...standings: ReadonlyArray<WordStanding>): Lesson['words'] =>
  standings.map((standing, index) => ({
    wordId: `word-${index + 1}`,
    standing,
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  }))

const studiedLessonOf = (...standings: ReadonlyArray<WordStanding>): Lesson =>
  lessonOf(1, { isStudied: true, words: wordsOf(...standings) })

const pathOf = (number: number): ReadonlyArray<string> => {
  const row = within(lessonRow(number))
  const counts = row.getAllByRole('definition')
  return row
    .getAllByRole('term')
    .map((label, index) => `${label.textContent} ${counts[index]?.textContent}`)
}

const pathLinesOf = (
  studied: number,
  read: number,
  reviewed: number,
  learned: number,
  total: number,
): ReadonlyArray<string> => [
  `${es.schoolPathStudied()} ${es.schoolPathCount({ count: studied, total })}`,
  `${es.schoolPathRead()} ${es.schoolPathCount({ count: read, total })}`,
  `${es.schoolPathReviewed()} ${es.schoolPathCount({ count: reviewed, total })}`,
  `${es.schoolPathLearned()} ${es.schoolPathCount({ count: learned, total })}`,
]

const isBefore = (earlier: Element, later: Element): boolean =>
  (earlier.compareDocumentPosition(later) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0

const studiedThrough = (studied: number, count: number): Array<Lesson> =>
  Array.from({ length: count }, (_, index) => lessonOf(index + 1, { isStudied: index < studied }))

it('counts the words past each standing', async () => {
  const lesson = studiedLessonOf('recognize', 'recall', 'hold', 'hold', 'retained')
  await showSchool(schoolOf({ lessons: [lesson, lessonOf(2)] }))

  expect(pathOf(1)).toEqual(pathLinesOf(5, 4, 3, 1, 5))
})

it('leaves a held-out word out of the count', async () => {
  const lesson = studiedLessonOf('notStarted', 'recall', 'hold', 'hold', 'retained')
  await showSchool(schoolOf({ lessons: [lesson, lessonOf(2)] }))

  expect(pathOf(1)).toEqual(pathLinesOf(4, 4, 3, 1, 4))
})

it('shows a word moved back after a wrong recall', async () => {
  let lesson = studiedLessonOf('hold', 'hold', 'hold', 'hold', 'hold')
  const read = (): LearnerOverview =>
    schoolOf({ lessons: [lesson, lessonOf(2)], nextDueAt: instantAfter(60) })
  await showSchool(read(), { learner: async () => ({ ok: true, value: read() }) })
  expect(pathOf(1)).toEqual(pathLinesOf(5, 5, 5, 0, 5))

  lesson = studiedLessonOf('recall', 'hold', 'hold', 'hold', 'hold')
  await passSeconds(60)

  expect(pathOf(1)).toEqual(pathLinesOf(5, 5, 4, 0, 5))
})

it('shows every word of a lesson past the last standing', async () => {
  const lesson = studiedLessonOf('retained', 'retained', 'retained', 'retained', 'retained')
  await showSchool(schoolOf({ lessons: [lesson, lessonOf(2)] }))

  expect(pathOf(1)).toEqual(pathLinesOf(5, 5, 5, 5, 5))
})

const daysAwayWords = [en, es].flatMap((catalog) =>
  [
    catalog.townSeasonDays({ days: 1 }),
    catalog.townSeasonDays({ days: 2 }),
    catalog.statusTomorrow({ time: '' }),
  ].map((line) => line.replace(/[\d\s]/g, '')),
)

const anyDateOrDaysAway = new RegExp(
  `(?<!\\p{L})(?:${daysAwayWords.join('|')})|\\d:\\d|\\/\\d`,
  'iu',
)

it('shows no date and no days away on the path', async () => {
  const lesson = studiedLessonOf('recognize', 'recall', 'hold', 'hold', 'retained')
  await showSchool(schoolOf({ lessons: [lesson, lessonOf(2)], nextDueAt: instantAfter(86_400) }))

  expect(lessonRow(1).textContent).not.toMatch(anyDateOrDaysAway)
  expect(pathOf(1)).toHaveLength(4)
})

it('draws no path on a lesson with no word held', async () => {
  await showSchool(schoolOf({ lessons: [lessonOf(1), lessonOf(2)] }))

  expect(within(lessonRow(2)).queryByRole('term')).toBeNull()
})

it("reads the next lesson's detail line as its word count alone", async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(1, 3) }))

  expect(within(lessonBlock(2)).getByText(es.schoolLessonWords({ count: 5 }))).toBeDefined()
})

it('puts the next lesson first', async () => {
  const studied = lessonOf(1, { isStudied: true, words: wordsOf('recall') })
  await showSchool(schoolOf({ lessons: [studied, lessonOf(2), lessonOf(3)] }))

  expect(isBefore(lessonBlock(2), lessonRow(1))).toBe(true)
  expect(isBefore(lessonBlock(2), lessonRow(3))).toBe(true)
})

it("opens the unread lesson from the school's link", async () => {
  const lessons = [lessonOf(1, { isStudied: true }), lessonOf(2)]
  await showSchool(
    schoolOf({ lessons, nextStep: { kind: 'reviews', count: 2, readFirst: ['lesson-1'] } }),
  )

  const link = screen.getByRole('link', { name: readWordsOfLessonOne() })
  expect(link.getAttribute('href')).toBe('/learn/lessons/lesson-1')
})

it('draws one way into the reviews once every lesson is studied', async () => {
  await showSchool(
    schoolOf({
      lessons: studiedThrough(2, 2),
      nextStep: { kind: 'reviews', count: 2, readFirst: [] },
    }),
  )

  expect(screen.getAllByRole('link', { name: es.reportStartReviews() })).toHaveLength(1)
})

it("opens the reviews from the school's link once no lesson is unread", async () => {
  const lessons = [lessonOf(1, { isStudied: true }), lessonOf(2)]
  await showSchool(schoolOf({ lessons, nextStep: { kind: 'reviews', count: 2, readFirst: [] } }))

  const link = screen.getByRole('link', { name: es.reportStartReviews() })
  expect(link.getAttribute('href')).toBe('/reviews')
})

it('shows no link to the reviews when none is due', async () => {
  const lessons = [lessonOf(1, { isStudied: true }), lessonOf(2)]
  await showSchool(
    schoolOf({ lessons, nextStep: { kind: 'lessonToStudy', lessonId: 'lesson-2', text: null } }),
  )

  expect(screen.queryByRole('link', { name: es.reportStartReviews() })).toBeNull()
  expect(screen.queryByRole('link', { name: es.schoolLessonReadWords() })).toBeNull()
})

it('marks a studied lesson with no study button', async () => {
  await showSchool(schoolOf({ lessons: [lessonOf(1, { isStudied: true })] }))

  expect(within(lessonRow(1)).getByText(es.schoolLessonStudied())).toBeDefined()
  expect(within(lessonRow(1)).queryByRole('button')).toBeNull()
})

it('reads the school while the learner loads', async () => {
  renderAppAt(
    '/learn',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      learner: () => new Promise(() => undefined),
    }),
  )
  await passSeconds(0)

  expect(screen.getByRole('status').textContent).toBe(es.townLoading())
})

it('retries a failed read of the school', async () => {
  let reads = 0
  await showSchool(schoolOf({}), {
    learner: async () => {
      reads += 1
      return reads === 1 ? { ok: false, refusal: 'Unexpected' } : { ok: true, value: schoolOf({}) }
    },
  })

  fireEvent.click(screen.getByRole('button', { name: es.townTryAgain() }))
  await passSeconds(0)

  expect(lessonBlock(1)).toBeDefined()
})

it("draws the next lesson's theme and its study button in one card", async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(1, 3) }))

  expect(within(lessonBlock(2)).getByText('Theme 2').getAttribute('lang')).toBe('en')
  expect(within(lessonBlock(2)).getByRole('button')).toBe(studyButtonOf(2))
})

it('lists every other lesson as a row, leaving the next lesson to its block', async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(1, 3) }))

  expect(screen.queryByRole('listitem', { name: 'Lección 2' })).toBeNull()
  expect(lessonRow(1)).toBeDefined()
  expect(lessonRow(3)).toBeDefined()
})

it('selects a lesson from its row', async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(0, 3) }))

  await selectRow(3)

  expect(lessonBlock(3)).toBeDefined()
  expect(studyButtonOf(3)).toBeDefined()
  expect(lessonRow(1)).toBeDefined()
  expect(screen.queryByRole('listitem', { name: 'Lección 3' })).toBeNull()
})

it('moves the focus to the block of the selected lesson', async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(0, 3) }))

  await selectRow(3)

  expect(document.activeElement).toBe(
    screen.getByRole('heading', { name: es.schoolLessonTitle({ number: 3 }) }),
  )
})

it('starts the selected lesson', async () => {
  const started: Array<string> = []
  await showSchool(schoolOf({ lessons: studiedThrough(0, 3) }), {
    startLesson: async (lessonId) => {
      started.push(lessonId)
      return { ok: true, value: schoolOf({ lessons: studiedThrough(0, 3) }) }
    },
  })

  await selectRow(3)
  fireEvent.click(studyButtonOf(3))
  await passSeconds(0)

  expect(started).toEqual(['lesson-3'])
})

it('offers no selection on a studied lesson', async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(1, 2) }))

  expect(within(lessonRow(1)).queryByRole('link')).toBeNull()
})

it('hides a refused start once another lesson takes the block', async () => {
  await showSchool(schoolOf({ lessons: studiedThrough(0, 2) }), {
    startLesson: async () => ({ ok: false, refusal: 'Unexpected' }),
  })
  fireEvent.click(studyButtonOf(1))
  await passSeconds(0)

  await selectRow(2)

  expect(within(screen.getByRole('main')).queryByRole('alert')).toBeNull()
})

it('holds one go on the school with a failed read', async () => {
  await showSchool(schoolOf({}), { learner: async () => ({ ok: false, refusal: 'Unexpected' }) })

  expect(goControls()).toEqual([es.townTryAgain()])
})

const shownLessonBlock = (): HTMLElement | null =>
  screen.queryByRole('region', { name: es.schoolLessonTitle({ number: 1 }) })

const learnerNeverAnswering: Partial<ApiClient> = { learner: neverAnswering }

it('keeps the loading line in a status region while the school loads', async () => {
  await showSchool(schoolOf({}), learnerNeverAnswering)

  expect(screen.getByRole('status').textContent).toBe(es.townLoading())
})

it('renders no skeleton on the school before the reveal delay', async () => {
  await showSchool(schoolOf({}), learnerNeverAnswering)

  await passSeconds(revealSeconds / 2)

  expect(skeletonBlocks()).toEqual([])
})

it('shows the skeleton on the school when the learner read is slow', async () => {
  await showSchool(schoolOf({}), learnerNeverAnswering)

  await passSeconds(revealSeconds)

  expect(skeletonBlocks().length).toBeGreaterThan(0)
  expect(shownLessonBlock()).toBeNull()
})

it('keeps the school title above the skeleton', async () => {
  await showSchool(schoolOf({}), learnerNeverAnswering)

  await passSeconds(revealSeconds)

  expect(screen.getByRole('heading', { level: 1, name: es.shellNavigationLearn() })).toBeDefined()
})

it('keeps the school skeleton for the minimum hold when the learner answers just after it appears', async () => {
  const slow = answeringOnDemand(schoolOf({}))
  await showSchool(schoolOf({}), { learner: slow.read })
  await passSeconds(revealSeconds)

  slow.answer()
  await passSeconds(holdSeconds / 2)

  expect(skeletonBlocks().length).toBeGreaterThan(0)
  expect(shownLessonBlock()).toBeNull()
})

it('draws no skeleton on a refused read of the school, only the retry', async () => {
  await showSchool(schoolOf({}), { learner: async () => ({ ok: false, refusal: 'Unexpected' }) })

  await passSeconds(revealSeconds + holdSeconds)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByRole('button', { name: es.townTryAgain() })).toBeDefined()
})

it.each<[string, Partial<ApiClient>]>([
  ['a read', {}],
  ['a failed read', { learner: async () => ({ ok: false, refusal: 'Unexpected' }) }],
  ['the learner loading', { learner: () => new Promise(() => undefined) }],
])('holds one h1 on the school with %s', async (_state, overrides) => {
  await showSchool(schoolOf({}), overrides)

  expect(screen.getAllByRole('heading', { level: 1 }).map((h1) => h1.textContent)).toEqual([
    es.shellNavigationLearn(),
  ])
})

const openTextOf = (number: number): LearnerOverview['texts'][number] => ({
  id: `text-${number}`,
  title: `Text ${number}`,
})

const textList = (): HTMLElement | null => screen.queryByRole('region', { name: es.schoolTexts() })

it('lists the open texts newest first', async () => {
  await showSchool(schoolOf({ texts: [openTextOf(3), openTextOf(2), openTextOf(1)] }))

  const titles = within(screen.getByRole('region', { name: es.schoolTexts() }))
    .getAllByRole('link')
    .map(({ textContent }) => textContent)

  expect(titles).toEqual(['Text 3', 'Text 2', 'Text 1'])
})

it('shows no text list while no text is open', async () => {
  await showSchool(schoolOf({ texts: [] }))

  expect(textList()).toBeNull()
})

it('opens a text from its row', async () => {
  const router = renderAppAt(
    '/learn',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      learner: async () => ({ ok: true, value: schoolOf({ texts: [openTextOf(1)] }) }),
    }),
  )
  await passSeconds(0)

  fireEvent.click(screen.getByRole('link', { name: 'Text 1' }))
  await passSeconds(0)

  expect(router.state.location.pathname).toBe('/learn/texts/text-1')
})

it('shows the held words of each started band', async () => {
  await showSchool(
    schoolOf({
      bandLines: [
        { band: 1, count: 12, total: 875 },
        { band: 2, count: 0, total: 500 },
      ],
    }),
  )

  expect(screen.getByText(es.schoolBandLine({ band: 1, count: 12, total: 875 }))).toBeDefined()
  expect(screen.getByText(es.schoolBandLine({ band: 2, count: 0, total: 500 }))).toBeDefined()
})

const reviewsRow = (): HTMLElement => screen.getByRole('region', { name: es.reportNoReviewsDue() })

it('shows no band line before a band starts', async () => {
  await showSchool(schoolOf({ bandLines: [] }))

  const anyBandLine = linePatternOf(
    [en, es].map((catalog) => catalog.schoolBandLine({ band: 101, count: 202, total: 303 })),
    [101, 202, 303],
  )
  expect(reviewsRow()).toBeDefined()
  expect(screen.queryByText(anyBandLine)).toBeNull()
})

it('tells the player about the holdout once a band has started', async () => {
  await showSchool(schoolOf({ hasBandStarted: true }))

  expect(shownLinesDrawnAlone(es.schoolHoldoutNote(), 'es')).toHaveLength(1)
})

it('tells the holdout in English under no scaffold', async () => {
  const noScaffold = { scaffold: 'none', chromePhase: 'english' } as const
  await showSchool(schoolOf({ hasBandStarted: true, ...noScaffold }), {
    town: async () => ({ ok: true, value: { ...knownTown, ...noScaffold } }),
  })

  expect(shownLinesDrawnAlone(en.schoolHoldoutNote(), 'en')).toHaveLength(1)
})

it('says nothing of the holdout before a band starts', async () => {
  await showSchool(schoolOf({ hasBandStarted: false }))

  expect(reviewsRow()).toBeDefined()
  expect(shownLinesDrawnAlone(es.schoolHoldoutNote(), 'es')).toHaveLength(0)
})
