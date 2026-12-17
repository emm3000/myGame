import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { createBrowserRecorder } from '../voice/createBrowserRecorder'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import {
  anotherOpenTab,
  type FakeRecorderPorts,
  fakeRecorderPorts,
  portsOverFailingIndexedDb,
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

afterEach(() => {
  vi.useRealTimers()
})

const heldPromise = (): { readonly promise: Promise<void>; readonly resolve: () => void } => {
  let resolve = (): void => undefined
  const promise = new Promise<void>((settle) => {
    resolve = settle
  })
  return { promise, resolve }
}

const lessonPath = '/learn/lessons/lesson-1'

const recordButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.lessonsLessonWordRecord() })

const tap = (button: HTMLElement): Promise<void> => act(async () => void fireEvent.click(button))

it('asks for the microphone at the first tap on Record, never at the load', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  const askedAtLoad = recorderPorts.asked()

  await tap(record)

  expect([askedAtLoad, recorderPorts.asked()]).toEqual([0, 1])
})

const stopButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.lessonsLessonWordRecordStop() })

it('releases the microphone when Stop ends the take', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())
  const heldWhileRecording = recorderPorts.isMicrophoneHeld()

  await tap(await stopButton())

  expect([heldWhileRecording, recorderPorts.isMicrophoneHeld()]).toEqual([true, false])
})

it('ends a take at 15 seconds', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  vi.useFakeTimers()
  await tap(record)

  await act(() => vi.advanceTimersByTimeAsync(14_999))
  const heldBeforeTheLimit = recorderPorts.isMicrophoneHeld()
  await act(() => vi.advanceTimersByTimeAsync(1))

  expect([heldBeforeTheLimit, recorderPorts.isMicrophoneHeld()]).toEqual([true, false])
  expect(screen.queryByRole('button', { name: es.lessonsLessonWordRecordStop() })).toBeNull()
})

const playButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.lessonsLessonWordTakePlay() })

const recordTake = async (): Promise<void> => {
  await tap(await recordButton())
  await tap(await stopButton())
}

const keptEntriesOf = ({ keptTakes }: FakeRecorderPorts): Promise<ReadonlyArray<string>> =>
  Promise.all([...keptTakes].map(async ([frame, take]) => `${frame} ${await take.text()}`))

it('keeps one take per frame, replaced by its next', async () => {
  const recorderPorts = fakeRecorderPorts({
    recordings: [takeSaying('first'), takeSaying('second')],
  })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })

  await recordTake()
  await recordTake()

  expect(await keptEntriesOf(recorderPorts)).toEqual(['This is my home. second'])
})

it('plays the take just made, not the one it replaced', async () => {
  const second = takeSaying('second')
  const recorderPorts = fakeRecorderPorts({ recordings: [takeSaying('first'), second] })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await recordTake()
  await recordTake()

  await tap(await playButton())

  expect(recorderPorts.playing()).toBe(second)
})

it('plays a take kept on an earlier visit', async () => {
  const kept = takeSaying('kept')
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[homeFrame, kept]] })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })

  await tap(await playButton())

  expect(recorderPorts.playing()).toBe(kept)
})

it('keeps the earlier take when the next one holds no sound', async () => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [[homeFrame, takeSaying('kept')]],
    recordings: [new Blob([])],
  })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })

  await recordTake()

  expect(await keptEntriesOf(recorderPorts)).toEqual(['This is my home. kept'])
})

const nextWordButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: /Siguiente|Next/ })

const showTownWord = async (): Promise<void> => {
  await tap(await nextWordButton())
  await screen.findByText(townFrame)
}

it('shows Play yours only where the frame it says is on the screen', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[homeFrame, takeSaying('kept')]] })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await playButton()

  await showTownWord()

  expect(screen.queryByRole('button', { name: es.lessonsLessonWordTakePlay() })).toBeNull()
})

it('stops a playing take when its frame leaves the screen', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[homeFrame, takeSaying('kept')]] })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await playButton())

  await showTownWord()

  expect(recorderPorts.playing()).toBeUndefined()
})

it('stops a playing take when a new one starts', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[homeFrame, takeSaying('kept')]] })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await playButton())

  await tap(await recordButton())

  expect(recorderPorts.playing()).toBeUndefined()
})

it('stops the voice before the microphone opens', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const ports = fakeRecorderPorts()
  const heardAtOpening: boolean[] = []
  const recorderPorts: FakeRecorderPorts = {
    ...ports,
    microphone: {
      open: () => {
        heardAtOpening.push(browserVoice.isSpeaking())
        return ports.microphone.open()
      },
    },
  }
  renderAppAt(lessonPath, servingLesson(), { browserVoice, recorderPorts })
  await tap(await screen.findByRole('button', { name: es.lessonsLessonWordListen() }))
  const wasSpeaking = browserVoice.isSpeaking()

  await tap(await recordButton())

  expect([wasSpeaking, ...heardAtOpening]).toEqual([true, false])
})

it('releases the microphone when the frame being recorded leaves the screen', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())

  await showTownWord()

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
})

it('records nothing when the microphone is allowed after its frame left the screen', async () => {
  const { promise: permission, resolve: allow } = heldPromise()
  const recorderPorts = fakeRecorderPorts({ permission })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())
  await showTownWord()

  await act(async () => allow())

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect(recorderPorts.keptTakes.size).toBe(0)
})

it('holds one microphone when Record is tapped twice before the browser answers', async () => {
  const { promise: permission, resolve: allow } = heldPromise()
  const recorderPorts = fakeRecorderPorts({ permission })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  await tap(record)
  await tap(record)
  const promptsPending = recorderPorts.asked()
  await act(async () => allow())

  await tap(await stopButton())

  expect([promptsPending, recorderPorts.isMicrophoneHeld()]).toEqual([2, false])
})

it('leaves Record blocked after a denial, saying where the browser keeps the permission', async () => {
  const recorderPorts = fakeRecorderPorts({ refusal: 'denied' })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })

  await tap(await recordButton())

  const record = await recordButton()
  const description = document.getElementById(record.getAttribute('aria-describedby') ?? '')
  expect(record.getAttribute('aria-disabled')).toBe('true')
  expect(description?.textContent).toMatch(/ajustes de tu navegador para este sitio/)
})

it('keeps Record blocked at the next word after a denial', async () => {
  const recorderPorts = fakeRecorderPorts({ refusal: 'denied' })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())

  await showTownWord()

  expect((await recordButton()).getAttribute('aria-disabled')).toBe('true')
})

const denialsAnnounced = (): ReadonlyArray<Element> =>
  [...document.querySelectorAll('main [aria-live="polite"] [lang]')].filter(
    ({ textContent }) => textContent === es.lessonsLessonWordRecordDenied(),
  )

it('announces a denied microphone once, not again at the next word', async () => {
  const recorderPorts = fakeRecorderPorts({ refusal: 'denied' })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  const announcedBefore = denialsAnnounced()
  await tap(record)
  const announcedAtDenial = denialsAnnounced()

  await showTownWord()

  expect([announcedBefore.length, announcedAtDenial.length]).toEqual([0, 1])
  expect(denialsAnnounced()).toHaveLength(1)
  expect(denialsAnnounced()[0]).toBe(announcedAtDenial[0])
})

it('announces the denial in the language it is written in', async () => {
  const recorderPorts = fakeRecorderPorts({ refusal: 'denied' })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })

  await tap(await recordButton())

  expect(denialsAnnounced()[0]?.closest('[lang]')?.getAttribute('lang')).toBe('es')
})

it('says it reaches no microphone and leaves Record open to another tap', async () => {
  const recorderPorts = fakeRecorderPorts({ refusal: 'unreachable' })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())
  expect(screen.getByText(es.lessonsLessonWordRecordUnreachable())).toBeDefined()

  await tap(await recordButton())

  expect(recorderPorts.asked()).toBe(2)
})

it('asks the api nothing to record and play a take', async () => {
  const asked: string[] = []
  const recordingClient = new Proxy(servingLesson(), {
    get: (client, name, receiver) => {
      asked.push(String(name))
      return Reflect.get(client, name, receiver)
    },
  })
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, recordingClient, { recorderPorts })
  await recordButton()
  const askedToDraw = [...asked]

  await recordTake()
  await tap(await playButton())

  expect(recorderPorts.playing()).toBeDefined()
  expect(asked).toEqual(askedToDraw)
})

const listenButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.lessonsLessonWordListen() })

it('speaks only after the microphone closed when Listen ends a take', async () => {
  const { promise: closing, resolve: close } = heldPromise()
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = fakeRecorderPorts({ closing })
  renderAppAt(lessonPath, servingLesson(), { browserVoice, recorderPorts })
  await tap(await recordButton())
  await tap(await listenButton())
  const saidWhileClosing = [...browserVoice.saidLines]

  await act(async () => close())

  expect([saidWhileClosing, browserVoice.saidLines]).toEqual([[], ['home', homeFrame]])
})

it('keeps the take Listen ends, in place of the older one', async () => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [[homeFrame, takeSaying('older')]],
    recordings: [takeSaying('cut')],
  })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())

  await tap(await listenButton())

  expect(await keptEntriesOf(recorderPorts)).toEqual(['This is my home. cut'])
})

it('speaks at once when Listen is tapped while the permission prompt is open', async () => {
  const neverAnswered = new Promise<void>(() => undefined)
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = fakeRecorderPorts({ permission: neverAnswered })
  renderAppAt(lessonPath, servingLesson(), { browserVoice, recorderPorts })
  await tap(await recordButton())

  fireEvent.click(await listenButton())

  expect(browserVoice.saidLines).toEqual(['home', homeFrame])
})

it('starts no take when the microphone is allowed after Listen was tapped', async () => {
  const { promise: permission, resolve: allow } = heldPromise()
  const recorderPorts = fakeRecorderPorts({ permission })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())
  await tap(await listenButton())

  await act(async () => allow())

  expect(screen.queryByRole('button', { name: es.lessonsLessonWordRecordStop() })).toBeNull()
  expect([recorderPorts.isMicrophoneHeld(), recorderPorts.keptTakes.size]).toEqual([false, 0])
})

it.each([
  ['Next word is', nextWordButton],
  ['Stop is', stopButton],
])('says nothing when %s tapped before the microphone closed', async (_, nextTapped) => {
  const { promise: closing, resolve: close } = heldPromise()
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = fakeRecorderPorts({ closing })
  renderAppAt(lessonPath, servingLesson(), { browserVoice, recorderPorts })
  await tap(await recordButton())
  await tap(await listenButton())
  await tap(await nextTapped())

  await act(async () => close())

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect(browserVoice.saidLines).toEqual([])
})

const timeLeftShown = (): string | undefined =>
  screen
    .queryByRole('button', { name: es.lessonsLessonWordRecordStop() })
    ?.textContent?.match(/\d:\d\d/)?.[0]

const passTime = (milliseconds: number): Promise<unknown> =>
  act(() => vi.advanceTimersByTimeAsync(milliseconds))

it('counts from 0:15 once the recorder answers, never from the tap', async () => {
  const { promise: permission, resolve: allow } = heldPromise()
  const recorderPorts = fakeRecorderPorts({ permission })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  vi.useFakeTimers()
  await tap(record)
  await passTime(5_000)
  const shownBeforeTheAnswer = timeLeftShown()

  await act(async () => allow())

  expect([shownBeforeTheAnswer, timeLeftShown()]).toEqual([undefined, '0:15'])
})

it('rounds the time left up to the whole second', async () => {
  renderAppAt(lessonPath, servingLesson())
  const record = await recordButton()
  vi.useFakeTimers()
  await tap(record)

  await passTime(750)
  const shownWithinTheFirstSecond = timeLeftShown()
  await passTime(250)

  expect([shownWithinTheFirstSecond, timeLeftShown()]).toEqual(['0:15', '0:14'])
})

it('goes on recording when the count reads 0:00 before the recorder ends the take', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  vi.useFakeTimers()
  await tap(record)
  vi.setSystemTime(Date.now() + 20_000)

  await passTime(1_000)

  expect([timeLeftShown(), recorderPorts.isMicrophoneHeld()]).toEqual(['0:00', true])
})

it('counts the next take from 0:15 again', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  const record = await recordButton()
  vi.useFakeTimers()
  await tap(record)
  await passTime(3_000)
  const shownInTheFirstTake = timeLeftShown()
  await tap(record)

  await tap(record)

  expect([shownInTheFirstTake, timeLeftShown()]).toEqual(['0:12', '0:15'])
})

const deleteTakesInAnotherTab = (ports: FakeRecorderPorts): Promise<void> =>
  act(() => createBrowserRecorder(anotherOpenTab(ports)).deleteTakes())

it('offers no Play yours once another tab deleted the takes', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[homeFrame, takeSaying('kept')]] })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await playButton()

  await deleteTakesInAnotherTab(recorderPorts)

  expect(screen.queryByRole('button', { name: es.lessonsLessonWordTakePlay() })).toBeNull()
})

it('offers no Play yours once another tab deleted the takes when IndexedDB fails', async () => {
  const recorderPorts = portsOverFailingIndexedDb()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await recordTake()
  await playButton()

  await deleteTakesInAnotherTab(recorderPorts)

  expect(screen.queryByRole('button', { name: es.lessonsLessonWordTakePlay() })).toBeNull()
})

it('offers a take recorded after another tab deleted the takes', async () => {
  const afterwards = takeSaying('afterwards')
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [[homeFrame, takeSaying('kept')]],
    recordings: [afterwards],
  })
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await playButton()
  await deleteTakesInAnotherTab(recorderPorts)

  await recordTake()
  await tap(await playButton())

  expect(recorderPorts.playing()).toBe(afterwards)
})

it('offers Record again once another tab deleted the running take', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt(lessonPath, servingLesson(), { recorderPorts })
  await tap(await recordButton())

  await deleteTakesInAnotherTab(recorderPorts)

  expect(screen.queryByRole('button', { name: es.lessonsLessonWordRecord() })).not.toBeNull()
  expect(screen.queryByRole('button', { name: es.lessonsLessonWordRecordStop() })).toBeNull()
  expect(screen.queryByRole('button', { name: es.lessonsLessonWordTakePlay() })).toBeNull()
})
