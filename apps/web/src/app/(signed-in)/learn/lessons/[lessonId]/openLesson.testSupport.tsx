import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { Fragment, type ReactElement } from 'react'
import type { Lesson } from '@/learner/Lesson'
import { learnerAt, lessonOf } from '@/learner/learnerAt.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { reviewsDue } from '@/testing/startFakeApi.testSupport'
import type { BrowserVoice } from '@/voice/BrowserVoice'
import { BrowserVoiceContext } from '@/voice/BrowserVoiceContext'
import { fakeBrowserVoice } from '@/voice/fakeBrowserVoice.testSupport'
import LessonsLayout from '../layout'
import LessonPage from './page'

type LessonWord = Lesson['words'][number]

export const readableWord = (word: string, overrides: Partial<LessonWord> = {}): LessonWord => ({
  wordId: `id-${word}`,
  word,
  standing: 'recognize',
  reading: {
    word,
    frame: [
      { text: 'A frame of ', support: null, isReadWord: false },
      { text: word, support: null, isReadWord: true },
      { text: '.', support: null, isReadWord: false },
    ],
  },
  support: { shown: 'beside', text: `gloss of ${word}`, language: 'es' },
  ...overrides,
})

export const reviewedWord = (word: string): LessonWord =>
  readableWord(word, { word: null, standing: 'recall', reading: null })

export const lessonWith = (number: number, ...words: ReadonlyArray<LessonWord>): Lesson =>
  lessonOf(number, { isStudied: true, words: [...words] })

export const twoWordLesson = (number: number): Lesson =>
  lessonWith(number, readableWord(`first${number}`), readableWord(`second${number}`))

export const learnerWith = (
  lessons: ReadonlyArray<Lesson>,
  overrides: Partial<LearnerOverview> = {},
): LearnerOverview => learnerAt(reviewsDue(5), { lessons: [...lessons], ...overrides })

export const openLesson = (
  number: number,
  voice: BrowserVoice = fakeBrowserVoice({ canSpeak: true }),
): Promise<void> => {
  const drawLessonOfAddress = async (): Promise<ReactElement> => {
    const { pathname } = window.location
    if (!pathname.startsWith('/learn/lessons/')) {
      return <p>Another screen</p>
    }
    const lessonId = pathname.replace('/learn/lessons/', '')
    const page = await LessonPage({
      params: Promise.resolve({ lessonId }),
      searchParams: Promise.resolve({}),
    })
    return (
      <BrowserVoiceContext value={voice}>
        <LessonsLayout>
          <Fragment key={lessonId}>{page}</Fragment>
        </LessonsLayout>
      </BrowserVoiceContext>
    )
  }
  return openSignedIn(`/learn/lessons/lesson-${number}`, drawLessonOfAddress)
}

export const readAgain = (): Promise<void> => act(async () => fakeRouter.refresh())

const press = (control: HTMLElement): Promise<void> =>
  act(async () => void fireEvent.click(control))

export const showNextWord = (): Promise<void> =>
  press(screen.getByRole('button', { name: es.lessonsLessonWordNext() }))

export const openNextLesson = async (): Promise<void> => {
  await press(screen.getByRole('link', { name: es.lessonsLessonNext() }))
  await readAgain()
}

export const leaveToToday = async (): Promise<void> => {
  await press(screen.getByRole('link', { name: es.shellNavigationToday() }))
  await readAgain()
}

export const wordHeading = (word: string): HTMLElement =>
  screen.getByRole('heading', { level: 2, name: word })

export const wordBlock = (word: string): HTMLElement => screen.getByRole('region', { name: word })

export const wordPosition = (number: number, count: number): HTMLElement =>
  screen.getByText(es.lessonsLessonWordPosition({ number, count }))

export const wayOnLinks = (): ReadonlyArray<string | null> =>
  within(screen.getByRole('main'))
    .getAllByRole('link')
    .map((link) => link.getAttribute('href'))
