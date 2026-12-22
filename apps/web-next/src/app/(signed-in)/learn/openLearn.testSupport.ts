import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import type { Lesson } from '@/learner/Lesson'
import { learnerAt, lessonOf, studyLesson } from '@/learner/learnerAt.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import LearnPage from './page'

export const openLearn = (address = '/learn'): Promise<void> => openSignedIn(address, LearnPage)

export const secondLessonNext = (overrides: Partial<LearnerOverview> = {}): LearnerOverview =>
  learnerAt(studyLesson(2), {
    lessons: [lessonOf(1, { isStudied: true }), lessonOf(2), lessonOf(3)],
    ...overrides,
  })

type LessonWord = Lesson['words'][number]

export const wordsAt = (...standings: ReadonlyArray<LessonWord['standing']>): Lesson['words'] =>
  standings.map((standing, index) => ({
    wordId: `word-${index + 1}`,
    word: null,
    standing,
    reading: null,
    support: { shown: 'beside', text: 'gloss', language: 'es' },
  }))

export const shownLesson = (number: number): HTMLElement =>
  screen.getByRole('region', { name: es.lessonsLessonTitle({ number }) })

export const lessonRow = (number: number): HTMLElement =>
  screen.getByRole('listitem', { name: es.lessonsLessonTitle({ number }) })

export const showLessonOfRow = (number: number): Promise<void> =>
  act(async () => void fireEvent.click(within(lessonRow(number)).getByRole('link')))
