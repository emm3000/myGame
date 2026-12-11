import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import {
  knownLearner,
  knownPlayer,
  knownTown,
  stubApiClient,
} from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'
import { shownLinesDrawnAlone } from '../town/lineDrawnAlone.testSupport'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

type Lesson = LearnerOverview['lessons'][number]

const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  isStudied: false,
  isRetained: false,
  words: Array.from({ length: 5 }, (_, index) => ({
    wordId: `lesson-${number}-${index + 1}`,
    standing: 'recognize',
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  })),
  enteringWordCount: 5,
  ...overrides,
})

const busySchool: Partial<LearnerOverview> = {
  lessons: [lessonOf(1, { isStudied: true }), lessonOf(2)],
  bandLines: [{ band: 1, count: 2, total: 40 }],
  texts: [{ id: 'text-1', title: 'A day in town' }],
}

const servingSchoolIn = (
  language: CopyLanguage,
  learner: Partial<LearnerOverview> = {},
): ApiClient =>
  stubApiClient({
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    town: async () => ({ ok: true, value: { ...knownTown, ...language } }),
    learner: async () => ({
      ok: true,
      value: { ...knownLearner, ...busySchool, ...language, ...learner },
    }),
  })

const schoolTitled = (name: string): Promise<HTMLElement> =>
  screen.findByRole('heading', { level: 1, name })

const sectionNamed = async (name: string): Promise<HTMLElement> =>
  screen.findByRole('region', { name })

it('titles the school in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/learn', servingSchoolIn(spanishPhase))

  expect(await schoolTitled(es.shellNavigationLearn())).toBeDefined()
})

it('titles the school in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingSchoolIn(bothPhase))

  expect(
    await schoolTitled(`${en.shellNavigationLearn()} ${es.shellNavigationLearn()}`),
  ).toBeDefined()
})

it('titles the school in English alone in the English phase', async () => {
  renderAppAt('/learn', servingSchoolIn(englishPhase))

  expect(await schoolTitled(en.shellNavigationLearn())).toBeDefined()
})

it('titles the school in English under none', async () => {
  renderAppAt('/learn', servingSchoolIn(noScaffold))

  expect(await schoolTitled(en.shellNavigationLearn())).toBeDefined()
})

it('heads the lessons in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingSchoolIn(bothPhase))

  expect(await sectionNamed(`${en.schoolLessons()} ${es.schoolLessons()}`)).toBeDefined()
})

it('marks a studied lesson in English alone in the English phase', async () => {
  const unread = lessonOf(1, { isStudied: true }).words.map((word) => ({
    ...word,
    standing: 'notStarted' as const,
  }))
  renderAppAt(
    '/learn',
    servingSchoolIn(englishPhase, {
      lessons: [lessonOf(1, { isStudied: true, words: unread }), lessonOf(2)],
    }),
  )

  const lessons = await sectionNamed(en.schoolLessons())

  expect(
    shownLinesDrawnAlone(en.schoolLessonStudied(), 'en').filter((line) => lessons.contains(line)),
  ).toHaveLength(1)
})

it('heads the texts in English under none', async () => {
  renderAppAt('/learn', servingSchoolIn(noScaffold))

  expect(await sectionNamed(en.schoolTexts())).toBeDefined()
})

it('names the steps of the school path in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingSchoolIn(bothPhase))

  const [firstStep] = await screen.findAllByRole('term')

  expect(firstStep?.textContent).toBe(`${en.schoolPathStudied()} ${es.schoolPathStudied()}`)
})

it('keeps the band line in Spanish for an es player in the English phase', async () => {
  renderAppAt('/learn', servingSchoolIn(englishPhase))

  expect(await screen.findByText(es.schoolBandLine({ band: 1, count: 2, total: 40 }))).toBeDefined()
})

it('writes the band line in English under none', async () => {
  renderAppAt('/learn', servingSchoolIn(noScaffold))

  expect(await screen.findByText(en.schoolBandLine({ band: 1, count: 2, total: 40 }))).toBeDefined()
})

it('names the study button in English over Spanish in the both phase', async () => {
  renderAppAt('/learn', servingSchoolIn(bothPhase))

  const english = en.schoolLessonStudy({ number: 2 })
  const spanish = es.schoolLessonStudy({ number: 2 })

  expect(await screen.findByRole('button', { name: `${english} ${spanish}` })).toBeDefined()
})

it('writes the word count of a lesson in English under none', async () => {
  renderAppAt('/learn', servingSchoolIn(noScaffold))

  const words = en.schoolLessonWords({ count: 5 })

  const shownLesson = await screen.findByRole('region', {
    name: en.schoolLessonTitle({ number: 2 }),
  })

  expect(within(shownLesson).getByText(words)).toBeDefined()
})

it('names a lesson row in English alone in the English phase', async () => {
  renderAppAt('/learn', servingSchoolIn(englishPhase))

  expect(
    await screen.findByRole('listitem', { name: en.schoolLessonTitle({ number: 1 }) }),
  ).toBeDefined()
})
