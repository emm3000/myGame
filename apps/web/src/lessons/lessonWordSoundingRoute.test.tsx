import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { type FakeBrowserVoice, fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import {
  type FakeRecorderPorts,
  fakeRecorderPorts,
  takeSaying,
} from '../voice/fakeRecorderPorts.testSupport'
import { wordReadingOf } from './wordReadingOf.testSupport'

type LessonWord = LearnerOverview['lessons'][number]['words'][number]

const homeFrame = 'This is my home.'

const townFrame = 'I like this town.'

const wordReading = (word: string, frame: string): LessonWord => ({
  wordId: `id-${word}`,
  word,
  standing: 'recognize',
  reading: wordReadingOf(word, frame),
  support: { shown: 'beside', text: 'glosa', language: 'es' },
})

const homeAndTownLesson: LearnerOverview['lessons'][number] = {
  id: 'lesson-1',
  theme: 'Home',
  topic: 'dayToDay',
  isStudied: true,
  isRetained: false,
  words: [wordReading('home', homeFrame), wordReading('town', townFrame)],
  enteringWordCount: 2,
}

const servingLesson = (): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    learner: async () => ({ ok: true, value: { ...knownLearner, lessons: [homeAndTownLesson] } }),
  })

interface HomeReading {
  readonly browserVoice: FakeBrowserVoice
  readonly recorderPorts: FakeRecorderPorts
  readonly listen: HTMLElement
  readonly playYours: HTMLElement
}

const openHomeReading = async (
  options: { readonly permission?: Promise<void> } = {},
): Promise<HomeReading> => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [
      [homeFrame, takeSaying('home')],
      [townFrame, takeSaying('town')],
    ],
    ...options,
  })
  renderAppAt('/learn/lessons/lesson-1', servingLesson(), { browserVoice, recorderPorts })
  const listen = await screen.findByRole('button', { name: es.lessonsLessonWordListen() })
  const playYours = await screen.findByRole('button', { name: es.lessonsLessonWordTakePlay() })
  return { browserVoice, recorderPorts, listen, playYours }
}

const tap = (button: HTMLElement): Promise<void> => act(async () => void fireEvent.click(button))

const nameOf = (button: HTMLElement): string | undefined =>
  [
    es.lessonsLessonWordListen(),
    es.lessonsLessonWordTakePlay(),
    es.lessonsLessonWordRecordStop(),
  ].find((name) => screen.queryAllByRole('button', { name }).includes(button))

const marksShown = (): number => document.querySelectorAll('[data-icon="sounding"]').length

const listenSounding = async (): Promise<HomeReading> => {
  const reading = await openHomeReading()
  await tap(reading.listen)
  act(() => reading.browserVoice.startSound())
  return reading
}

const playYoursSounding = async (): Promise<HomeReading> => {
  const reading = await openHomeReading()
  await tap(reading.playYours)
  act(() => reading.recorderPorts.startSound())
  return reading
}

it('reads Stop on Listen once the voice sounds', async () => {
  const { listen } = await listenSounding()

  expect([nameOf(listen), marksShown()]).toEqual([es.lessonsLessonWordRecordStop(), 1])
})

it('reads Stop on Play yours once the take sounds', async () => {
  const { playYours } = await playYoursSounding()

  expect([nameOf(playYours), marksShown()]).toEqual([es.lessonsLessonWordRecordStop(), 1])
})

it('reads Listen until the voice sounds', async () => {
  const { listen } = await openHomeReading()

  await tap(listen)

  expect([nameOf(listen), marksShown()]).toEqual([es.lessonsLessonWordListen(), 0])
})

it('asks the voice again at a second tap before it sounds', async () => {
  const { listen, browserVoice } = await openHomeReading()
  await tap(listen)

  await tap(listen)

  expect(browserVoice.saidLines).toEqual(['home', homeFrame, 'home', homeFrame])
})

it('reads Listen again when the voice ends', async () => {
  const { listen, browserVoice } = await listenSounding()

  act(() => browserVoice.endSound())

  expect([nameOf(listen), marksShown()]).toEqual([es.lessonsLessonWordListen(), 0])
})

it('reads Play yours again when the take ends', async () => {
  const { playYours, recorderPorts } = await playYoursSounding()

  act(() => recorderPorts.endSound())

  expect([nameOf(playYours), marksShown()]).toEqual([es.lessonsLessonWordTakePlay(), 0])
})

it('stops the voice at a tap on Listen while it sounds', async () => {
  const { listen, browserVoice } = await listenSounding()

  await tap(listen)

  expect([browserVoice.isSpeaking(), marksShown()]).toEqual([false, 0])
})

it('stops the take at a tap on Play yours while it sounds', async () => {
  const { playYours, recorderPorts } = await playYoursSounding()

  await tap(playYours)

  expect([recorderPorts.playing(), marksShown()]).toEqual([undefined, 0])
})

it('keeps the focus on Listen from its start to its stop', async () => {
  const { listen, browserVoice } = await openHomeReading()
  act(() => listen.focus())
  await tap(listen)
  act(() => browserVoice.startSound())

  await tap(listen)

  expect(document.activeElement).toBe(listen)
  expect(nameOf(listen)).toBe(es.lessonsLessonWordListen())
})

it('keeps the focus on Play yours from its start to its stop', async () => {
  const { playYours, recorderPorts } = await openHomeReading()
  act(() => playYours.focus())
  await tap(playYours)
  act(() => recorderPorts.startSound())

  await tap(playYours)

  expect(document.activeElement).toBe(playYours)
  expect(nameOf(playYours)).toBe(es.lessonsLessonWordTakePlay())
})

it('stops the take when Listen is tapped', async () => {
  const { listen, recorderPorts } = await playYoursSounding()

  await tap(listen)

  expect([recorderPorts.playing(), marksShown()]).toEqual([undefined, 0])
})

it('stops the voice when Play yours is tapped', async () => {
  const { playYours, browserVoice } = await listenSounding()

  await tap(playYours)

  expect([browserVoice.isSpeaking(), marksShown()]).toEqual([false, 0])
})

const recordButton = (): HTMLElement =>
  screen.getByRole('button', { name: es.lessonsLessonWordRecord() })

it('stops the voice when Record is tapped', async () => {
  const { browserVoice } = await listenSounding()

  await tap(recordButton())

  expect([browserVoice.isSpeaking(), marksShown()]).toEqual([false, 0])
})

it('stops the take when Record is tapped, before the microphone is allowed', async () => {
  const neverAllowed = new Promise<void>(() => undefined)
  const { playYours, recorderPorts } = await openHomeReading({ permission: neverAllowed })
  await tap(playYours)
  act(() => recorderPorts.startSound())

  await tap(recordButton())

  expect([recorderPorts.playing(), marksShown()]).toEqual([undefined, 0])
})

it.each([
  ['Listen', listenSounding],
  ['Play yours', playYoursSounding],
])('clears the mark of %s at Next word', async (_, openSounding) => {
  await openSounding()
  const marksBefore = marksShown()

  await tap(screen.getByRole('button', { name: /Siguiente|Next/ }))
  await screen.findByText(townFrame)

  expect([marksBefore, marksShown()]).toEqual([1, 0])
})

it('announces no sound: the new label is all a screen reader gets', async () => {
  const { listen } = await listenSounding()
  const announced = [...document.querySelectorAll('[aria-live]')].map(
    (region) => region.textContent,
  )

  expect(listen.hasAttribute('aria-pressed')).toBe(false)
  expect(announced.join('')).not.toMatch(
    new RegExp(`${es.lessonsLessonWordRecordStop()}|${en.lessonsLessonWordRecordStop()}`),
  )
})
