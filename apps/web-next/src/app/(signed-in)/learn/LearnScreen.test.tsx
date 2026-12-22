import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, screen, waitFor, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { lessonOf } from '@/learner/learnerAt.testSupport'
import { reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  lessonRow,
  openLearn,
  secondLessonNext,
  showLessonOfRow,
  shownLesson,
} from './openLearn.testSupport'

const main = (): HTMLElement => screen.getByRole('main')

const openLearnOf = async (overrides: Partial<LearnerOverview> = {}): Promise<void> => {
  startFakeApi({ learner: secondLessonNext(overrides) })
  await openLearn()
}

const isBefore = (earlier: Element, later: Element): boolean =>
  (earlier.compareDocumentPosition(later) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0

const everyLessonStudied = [1, 2].map((number) => lessonOf(number, { isStudied: true }))

it('shows the next lesson above the other lessons', async () => {
  await openLearnOf()

  expect(isBefore(shownLesson(2), lessonRow(1))).toBe(true)
  expect(isBefore(shownLesson(2), lessonRow(3))).toBe(true)
})

it('lists every lesson but the one it shows', async () => {
  await openLearnOf()

  const rows = screen.getAllByRole('listitem').map((row) => row.getAttribute('aria-label'))

  expect(rows).toEqual([1, 3].map((number) => es.lessonsLessonTitle({ number })))
})

it('shows the lesson of a row in place of the one before', async () => {
  await openLearnOf()

  await showLessonOfRow(3)

  expect(shownLesson(3)).toBeDefined()
  expect(lessonRow(2)).toBeDefined()
  expect(screen.queryByRole('listitem', { name: es.lessonsLessonTitle({ number: 3 }) })).toBeNull()
})

it('moves the focus to the lesson a row shows', async () => {
  await openLearnOf()

  await showLessonOfRow(3)

  expect(document.activeElement).toBe(within(shownLesson(3)).getByRole('heading'))
})

it('shows the lesson before again on Back', async () => {
  await openLearnOf()
  await showLessonOfRow(3)

  await act(async () => window.history.back())

  await waitFor(() => expect(shownLesson(2)).toBeDefined())
  expect(document.activeElement).toBe(within(shownLesson(2)).getByRole('heading'))
})

it('shows the lesson its address names without taking the focus', async () => {
  startFakeApi({ learner: secondLessonNext() })

  await openLearn('/learn?lesson=lesson-3')

  expect(shownLesson(3)).toBeDefined()
  expect(document.activeElement).toBe(document.body)
})

it.each(['lesson-1', 'no-such-lesson'])(
  'shows the next lesson when its address names %s, which cannot be studied',
  async (lessonId) => {
    startFakeApi({ learner: secondLessonNext() })

    await openLearn(`/learn?lesson=${lessonId}`)

    expect(shownLesson(2)).toBeDefined()
  },
)

it('offers nothing to study once every lesson is studied', async () => {
  await openLearnOf({ lessons: everyLessonStudied })

  expect(screen.getAllByRole('listitem')).toHaveLength(2)
  expect(within(main()).queryByRole('button')).toBeNull()
})

it('draws no list of lessons when the only lesson is the one it shows', async () => {
  await openLearnOf({ lessons: [lessonOf(1)] })

  expect(shownLesson(1)).toBeDefined()
  expect(screen.queryByRole('region', { name: es.lessonsLessons() })).toBeNull()
})

it.each<[string, Partial<LearnerOverview>]>([
  ['a lesson to study', {}],
  ['reviews due', { nextStep: reviewsDue(4) }],
  ['nothing to study', { lessons: everyLessonStudied }],
])('leaves the main action and the color block to Today with %s', async (_state, overrides) => {
  await openLearnOf(overrides)

  expect(within(main()).getByText(es.lessonsLessons())).toBeDefined()
  expect(main().querySelector('[data-tone="go"]')).toBeNull()
  expect(main().querySelector('[data-hue]')).toBeNull()
})

it.each<[string, CopyLanguage, string]>([
  ['Spanish', { scaffold: 'es', chromePhase: 'scaffold' }, es.shellNavigationLearn()],
  [
    'English over Spanish',
    { scaffold: 'es', chromePhase: 'both' },
    `${en.shellNavigationLearn()} ${es.shellNavigationLearn()}`,
  ],
  ['English', { scaffold: 'es', chromePhase: 'english' }, en.shellNavigationLearn()],
  ['English under none', { scaffold: 'none', chromePhase: 'english' }, en.shellNavigationLearn()],
])('has one title, the name of its tab, in %s', async (_case, language, title) => {
  await openLearnOf(language)

  expect(screen.getAllByRole('heading', { level: 1 }).map((h1) => h1.textContent)).toEqual([title])
})
