import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { createBrowserRecorder } from '../voice/createBrowserRecorder'
import { type FakeBrowserVoice, fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import {
  anotherOpenTab,
  type FakeRecorderOptions,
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

const tap = (button: HTMLElement): Promise<void> => act(async () => void fireEvent.click(button))

const buttonNamed = (name: string): HTMLElement => screen.getByRole('button', { name })

const playYours = (): HTMLElement | null =>
  screen.queryByRole('button', { name: es.lessonsLessonWordTakePlay() })

const tapRecord = async (): Promise<void> =>
  tap(await screen.findByRole('button', { name: es.lessonsLessonWordRecord() }))

const tapPlayYours = (): Promise<void> => tap(buttonNamed(es.lessonsLessonWordTakePlay()))

const olderTake = takeSaying('older')

const newTake = takeSaying('new')

interface Recording {
  readonly browserVoice: FakeBrowserVoice
  readonly recorderPorts: FakeRecorderPorts
}

const recordOverAnOlderTake = async (
  options: FakeRecorderOptions = {},
  holdStore: (ports: FakeRecorderPorts) => FakeRecorderPorts = (ports) => ports,
): Promise<Recording> => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = holdStore(
    fakeRecorderPorts({
      keptTakes: [[homeFrame, olderTake]],
      recordings: [newTake],
      ...options,
    }),
  )
  renderAppAt('/learn/lessons/lesson-1', servingLesson(), { browserVoice, recorderPorts })
  await screen.findByRole('button', { name: es.lessonsLessonWordTakePlay() })
  await tapRecord()
  return { browserVoice, recorderPorts }
}

it('keeps Play yours while a later take records', async () => {
  const { recorderPorts } = await recordOverAnOlderTake()

  expect([recorderPorts.isMicrophoneHeld(), playYours() !== null]).toEqual([true, true])
})

it('offers no Play yours while a first take records', async () => {
  const recorderPorts = fakeRecorderPorts()
  renderAppAt('/learn/lessons/lesson-1', servingLesson(), { recorderPorts })

  await tapRecord()

  expect([recorderPorts.isMicrophoneHeld(), playYours()]).toEqual([true, null])
})

it('keeps the new take at a tap on Play yours while it records', async () => {
  const { recorderPorts } = await recordOverAnOlderTake()

  await tapPlayYours()

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect(recorderPorts.keptTakes.get(homeFrame)).toBe(newTake)
})

it('plays the new take at a tap on Play yours while it records', async () => {
  const { recorderPorts } = await recordOverAnOlderTake()

  await tapPlayYours()

  expect(recorderPorts.playing()).toBe(newTake)
})

it('plays the older take when the new one was not kept', async () => {
  const { recorderPorts } = await recordOverAnOlderTake({ recordings: [new Blob([])] })

  await tapPlayYours()

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect(recorderPorts.playing()).toBe(olderTake)
})

const heldPromise = (): { readonly promise: Promise<void>; readonly resolve: () => void } => {
  let resolve = (): void => undefined
  const promise = new Promise<void>((settle) => {
    resolve = settle
  })
  return { promise, resolve }
}

const keepingAfter =
  (stored: Promise<void>) =>
  (ports: FakeRecorderPorts): FakeRecorderPorts => ({
    ...ports,
    takes: {
      ...ports.takes,
      openSlot: async (frame) => {
        const slot = await ports.takes.openSlot(frame)
        return {
          keep: async (take) => {
            await stored
            return slot.keep(take)
          },
        }
      },
    },
  })

interface ClosingTake extends Recording {
  readonly finishClosing: () => Promise<void>
}

const whileTheMicrophoneCloses = async (): Promise<ClosingTake> => {
  const { promise: closing, resolve: close } = heldPromise()
  const recording = await recordOverAnOlderTake({ closing })
  return { ...recording, finishClosing: () => act(async () => close()) }
}

const whileTheTakeIsStored = async (): Promise<ClosingTake> => {
  const { promise: stored, resolve: store } = heldPromise()
  const recording = await recordOverAnOlderTake({}, keepingAfter(stored))
  return { ...recording, finishClosing: () => act(async () => store()) }
}

it('plays only after the microphone closed', async () => {
  const { recorderPorts, finishClosing } = await whileTheMicrophoneCloses()
  await tapPlayYours()
  const playingWhileClosing = recorderPorts.playing()

  await finishClosing()

  expect(playingWhileClosing).toBeUndefined()
  expect(recorderPorts.playing()).toBe(newTake)
})

it('plays the take Stop ended at a tap on Play yours while it closes', async () => {
  const { recorderPorts, finishClosing } = await whileTheMicrophoneCloses()
  await tap(buttonNamed(es.lessonsLessonWordRecordStop()))
  await tapPlayYours()

  await finishClosing()

  expect(recorderPorts.playing()).toBe(newTake)
})

const closings = [
  ['the microphone closes', whileTheMicrophoneCloses],
  ['the take is stored', whileTheTakeIsStored],
] as const

const tapListen = (): Promise<void> => tap(buttonNamed(es.lessonsLessonWordListen()))

const tapRecordAgain = (): Promise<void> => tap(buttonNamed(es.lessonsLessonWordRecordStop()))

const tapNextWord = (): Promise<void> => tap(screen.getByRole('button', { name: /Siguiente|Next/ }))

describe.each(closings)('while %s after Play yours', (_, recordUntilClosing) => {
  it.each([
    ['taps Listen', tapListen],
    ['taps the Record button again', tapRecordAgain],
    ['shows the next word', tapNextWord],
  ])('plays nothing when the player %s', async (_, tapNext) => {
    const { recorderPorts, finishClosing } = await recordUntilClosing()
    await tapPlayYours()
    await tapNext()

    await finishClosing()

    expect(recorderPorts.keptTakes.get(homeFrame)).toBe(newTake)
    expect(recorderPorts.playing()).toBeUndefined()
  })

  it('plays nothing when another tab deletes the takes', async () => {
    const { recorderPorts, finishClosing } = await recordUntilClosing()
    await tapPlayYours()
    await act(() => createBrowserRecorder(anotherOpenTab(recorderPorts)).deleteTakes())

    await finishClosing()

    expect(recorderPorts.playing()).toBeUndefined()
  })

  it('plays nothing when the takes were deleted by a tab it never hears', async () => {
    const { recorderPorts, finishClosing } = await recordUntilClosing()
    await tapPlayYours()
    await act(() => recorderPorts.takes.deleteAll())

    await finishClosing()

    expect(recorderPorts.playing()).toBeUndefined()
  })
})

it('says nothing when Play yours is tapped after Listen, before the microphone closed', async () => {
  const { browserVoice, recorderPorts, finishClosing } = await whileTheMicrophoneCloses()
  await tapListen()
  await tapPlayYours()

  await finishClosing()

  expect(browserVoice.saidLines).toEqual([])
  expect(recorderPorts.playing()).toBe(newTake)
})
