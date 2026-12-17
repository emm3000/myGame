import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { shownLinesDrawnAlone } from '../copy/lineDrawnAlone.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

type Lesson = LearnerOverview['lessons'][number]

const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  topic: 'dayToDay',
  isStudied: false,
  isRetained: false,
  words: Array.from({ length: 5 }, (_, index) => ({
    wordId: `lesson-${number}-${index + 1}`,
    word: null,
    standing: 'recognize',
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  })),
  enteringWordCount: 5,
  ...overrides,
})

const busyLearner: Partial<LearnerOverview> = {
  lessons: [lessonOf(1, { isStudied: true }), lessonOf(2)],
  bandLines: [{ band: 1, count: 2, total: 40 }],
  texts: [{ id: 'text-1', title: 'A day in town', fromLessonId: 'lesson-1' }],
}

const servingLessonsIn = (
  language: CopyLanguage,
  learner: Partial<LearnerOverview> = {},
): ApiClient =>
  stubApiClient({
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    learner: async () => ({
      ok: true,
      value: { ...knownLearner, ...busyLearner, ...language, ...learner },
    }),
  })

const lessonsTitled = (name: string): Promise<HTMLElement> =>
  screen.findByRole('heading', { level: 1, name })

const sectionNamed = async (name: string): Promise<HTMLElement> =>
  screen.findByRole('region', { name })

it('titles the lessons in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/learn', servingLessonsIn(spanishPhase))

  expect(await lessonsTitled(es.shellNavigationLearn())).toBeDefined()
})

it('titles the lessons in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingLessonsIn(bothPhase))

  expect(
    await lessonsTitled(`${en.shellNavigationLearn()} ${es.shellNavigationLearn()}`),
  ).toBeDefined()
})

it('titles the lessons in English alone in the English phase', async () => {
  renderAppAt('/learn', servingLessonsIn(englishPhase))

  expect(await lessonsTitled(en.shellNavigationLearn())).toBeDefined()
})

it('titles the lessons in English under none', async () => {
  renderAppAt('/learn', servingLessonsIn(noScaffold))

  expect(await lessonsTitled(en.shellNavigationLearn())).toBeDefined()
})

it('heads the lessons in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingLessonsIn(bothPhase))

  expect(await sectionNamed(`${en.lessonsLessons()} ${es.lessonsLessons()}`)).toBeDefined()
})

it('marks a studied lesson in English alone in the English phase', async () => {
  const unread = lessonOf(1, { isStudied: true }).words.map((word, index) => ({
    ...word,
    word: `word ${index + 1}`,
    standing: 'notStarted' as const,
  }))
  renderAppAt(
    '/learn',
    servingLessonsIn(englishPhase, {
      lessons: [lessonOf(1, { isStudied: true, words: unread }), lessonOf(2)],
    }),
  )

  const lessons = await sectionNamed(en.lessonsLessons())

  expect(
    shownLinesDrawnAlone(en.lessonsLessonStudied(), 'en').filter((line) => lessons.contains(line)),
  ).toHaveLength(1)
})

it('heads the texts in English under none', async () => {
  renderAppAt('/learn', servingLessonsIn(noScaffold))

  expect(await sectionNamed(en.lessonsTexts())).toBeDefined()
})

it('names the steps of the lesson path in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingLessonsIn(bothPhase))

  const [firstStep] = await screen.findAllByRole('term')

  expect(firstStep?.textContent).toBe(`${en.lessonsPathStudied()} ${es.lessonsPathStudied()}`)
})

it('keeps the band line in Spanish for an es player in the English phase', async () => {
  renderAppAt('/learn', servingLessonsIn(englishPhase))

  expect(
    await screen.findByText(es.lessonsBandLine({ band: 1, count: 2, total: 40 })),
  ).toBeDefined()
})

it('writes the band line in English under none', async () => {
  renderAppAt('/learn', servingLessonsIn(noScaffold))

  expect(
    await screen.findByText(en.lessonsBandLine({ band: 1, count: 2, total: 40 })),
  ).toBeDefined()
})

it('names the study button in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingLessonsIn(bothPhase))

  const english = en.lessonsLessonStudy({ number: 2 })
  const spanish = es.lessonsLessonStudy({ number: 2 })

  expect(await screen.findByRole('button', { name: `${english} ${spanish}` })).toBeDefined()
})

it('writes the word count of a lesson in English under none', async () => {
  renderAppAt('/learn', servingLessonsIn(noScaffold))

  const words = en.lessonsLessonWords({ count: 5 })

  const shownLesson = await screen.findByRole('region', {
    name: en.lessonsLessonTitle({ number: 2 }),
  })

  expect(within(shownLesson).getByText(words)).toBeDefined()
})

it('names a lesson row in English alone in the English phase', async () => {
  renderAppAt('/learn', servingLessonsIn(englishPhase))

  expect(
    await screen.findByRole('listitem', { name: en.lessonsLessonTitle({ number: 1 }) }),
  ).toBeDefined()
})
