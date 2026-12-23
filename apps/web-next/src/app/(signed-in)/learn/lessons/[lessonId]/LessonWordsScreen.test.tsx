import { en, es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { fakeBrowserVoice } from '@/voice/fakeBrowserVoice.testSupport'
import {
  learnerWith,
  leaveToToday,
  lessonWith,
  openLesson,
  readAgain,
  readableWord,
  reviewedWord,
  showNextWord,
  twoWordLesson,
  wordBlock,
  wordHeading,
  wordPosition,
} from './openLesson.testSupport'

const isBefore = (earlier: Element, later: Element): boolean =>
  (earlier.compareDocumentPosition(later) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0

const progressLine = (): HTMLElement =>
  within(screen.getByRole('main')).getByRole('progressbar', { hidden: true })

const goControls = (): ReadonlyArray<string | null> =>
  [...document.querySelectorAll('[data-tone="go"]')].map((control) => control.textContent)

it('titles the screen with the lesson, and shows its theme in English', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1), twoWordLesson(2)]) })

  await openLesson(2)

  const titles = screen.getAllByRole('heading', { level: 1 }).map((title) => title.textContent)
  expect(titles).toEqual([es.lessonsLessonTitle({ number: 2 })])
  expect(screen.getByText('Theme 2').lang).toBe('en')
})

it('shows one word at a time with its gloss and frame', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)

  expect(wordHeading('first1').lang).toBe('en')
  expect(within(wordBlock('first1')).getByText('gloss of first1')).toBeDefined()
  expect(within(wordBlock('first1')).getByText('A frame of first1.').lang).toBe('en')
  expect(wordPosition(1, 2)).toBeDefined()
  expect(screen.queryByText('second1')).toBeNull()

  await showNextWord()

  expect(wordHeading('second1')).toBeDefined()
  expect(wordPosition(2, 2)).toBeDefined()
  expect(screen.queryByText('first1')).toBeNull()
})

it('moves the focus to the next word', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)

  await showNextWord()

  expect(document.activeElement).toBe(wordHeading('second1'))
})

it('draws the progress line above the word, and moves it with each word', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)

  expect(isBefore(progressLine(), wordBlock('first1'))).toBe(true)
  expect(progressLine().getAttribute('aria-valuenow')).toBe('50')

  await showNextWord()

  expect(progressLine().getAttribute('aria-valuenow')).toBe('100')
})

it('changes the hue with each word', async () => {
  const words = ['a', 'b', 'c', 'd', 'e'].map((word) => readableWord(word))
  startFakeApi({ learner: learnerWith([lessonWith(1, ...words)]) })
  await openLesson(1)

  const hues = [wordBlock('a').getAttribute('data-hue')]
  for (const word of ['b', 'c', 'd', 'e']) {
    await showNextWord()
    hues.push(wordBlock(word).getAttribute('data-hue'))
  }

  expect(hues).toEqual(['peach', 'mint', 'periwinkle', 'lavender', 'peach'])
})

it('offers no next word on the last one', async () => {
  startFakeApi({ learner: learnerWith([lessonWith(1, readableWord('only'))]) })

  await openLesson(1)

  expect(wordPosition(1, 1)).toBeDefined()
  expect(screen.queryByRole('button', { name: es.lessonsLessonWordNext() })).toBeNull()
})

it('stands one control out: the next word, and on the last word the way on', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)
  expect(goControls()).toEqual([es.lessonsLessonWordNext()])

  await showNextWord()

  expect(goControls()).toEqual([es.reviewStart()])
})

it('skips the words with nothing to read', async () => {
  const heldOut = readableWord('say', { standing: 'notStarted', reading: null, support: null })
  const lesson = lessonWith(1, reviewedWord('home'), heldOut, readableWord('time'))
  startFakeApi({ learner: learnerWith([lesson]) })

  await openLesson(1)

  expect(wordHeading('time')).toBeDefined()
  expect(wordPosition(1, 1)).toBeDefined()
  expect(screen.queryByText('say')).toBeNull()
})

it.each([
  ['an unstudied lesson', [lessonWith(1, { ...reviewedWord('home'), standing: 'notStarted' })]],
  ['a lesson with every word reviewed', [lessonWith(1, reviewedWord('home'))]],
  ['an unknown lesson', []],
] as const)('says there is nothing to read in %s, with a way back to Learn', async (_, lessons) => {
  startFakeApi({ learner: learnerWith(lessons) })

  await openLesson(1)

  const main = within(screen.getByRole('main'))
  expect(main.getByText(es.lessonsLessonNothingToRead())).toBeDefined()
  expect(main.getByRole('link', { name: es.lessonsGoToLessons() }).getAttribute('href')).toBe(
    '/learn',
  )
  expect(goControls()).toEqual([])
})

it('says there is nothing to read once the last word of the open lesson is reviewed', async () => {
  const api = startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)
  api.learner = learnerWith([lessonWith(1, reviewedWord('first1'), reviewedWord('second1'))])

  await readAgain()

  expect(screen.getByText(es.lessonsLessonNothingToRead())).toBeDefined()
})

it('shows a lesson that had nothing to read once a new read finds its words', async () => {
  const unstudied = lessonWith(1, { ...reviewedWord('home'), standing: 'notStarted' })
  const api = startFakeApi({ learner: learnerWith([unstudied]) })
  await openLesson(1)
  api.learner = learnerWith([twoWordLesson(1)])

  await readAgain()

  expect(wordHeading('first1')).toBeDefined()
  expect(screen.queryByText(es.lessonsLessonNothingToRead())).toBeNull()
})

it('keeps the word on screen when the lesson is read again', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)
  await showNextWord()

  await readAgain()

  expect(wordHeading('second1')).toBeDefined()
})

it('stays on the last word when a new read shortens the lesson', async () => {
  const words = ['first', 'second', 'third'].map((word) => readableWord(word))
  const api = startFakeApi({ learner: learnerWith([lessonWith(1, ...words)]) })
  await openLesson(1)
  await showNextWord()
  await showNextWord()
  api.learner = learnerWith([lessonWith(1, ...words.slice(0, 2))])

  await readAgain()

  expect(wordHeading('second')).toBeDefined()
  expect(wordPosition(2, 2)).toBeDefined()
})

it('asks the api for the player and the learner, and for nothing else', async () => {
  const api = startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  await openLesson(1)

  await showNextWord()

  const paths = api.asked.map((address) => new URL(address).pathname)
  expect(new Set(paths)).toEqual(new Set(['/auth/session', '/learner']))
  expect(new Set(api.methods)).toEqual(new Set(['GET']))
})

it('says the word and then its frame', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  const voice = fakeBrowserVoice({ canSpeak: true })
  await openLesson(1, voice)

  screen.getByRole('button', { name: es.lessonsLessonWordListen() }).click()

  expect(voice.saidLines).toEqual(['first1', 'A frame of first1.'])
})

it('stops the voice at the next word', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  const voice = fakeBrowserVoice({ canSpeak: true })
  await openLesson(1, voice)
  screen.getByRole('button', { name: es.lessonsLessonWordListen() }).click()
  expect(voice.isSpeaking()).toBe(true)

  await showNextWord()

  expect(voice.isSpeaking()).toBe(false)
})

it('stops the voice when the player leaves the lesson', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)]) })
  const voice = fakeBrowserVoice({ canSpeak: true })
  await openLesson(1, voice)
  screen.getByRole('button', { name: es.lessonsLessonWordListen() }).click()
  const wasSpeaking = voice.isSpeaking()

  await leaveToToday()

  expect(screen.getByText('Another screen')).toBeDefined()
  expect([wasSpeaking, voice.isSpeaking()]).toEqual([true, false])
})

it('titles the lesson in English over Spanish in the both phase', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)], { chromePhase: 'both' }) })

  await openLesson(1)

  const english = en.lessonsLessonTitle({ number: 1 })
  const spanish = es.lessonsLessonTitle({ number: 1 })
  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe(`${english} ${spanish}`)
})

it('walks the words in English in the English phase', async () => {
  startFakeApi({ learner: learnerWith([twoWordLesson(1)], { chromePhase: 'english' }) })

  await openLesson(1)

  expect(screen.getByRole('button', { name: en.lessonsLessonWordNext() })).toBeDefined()
  expect(screen.getByText(en.lessonsLessonWordPosition({ number: 1, count: 2 }))).toBeDefined()
})
