import { es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import { createBrowserRecorder } from './createBrowserRecorder'
import {
  anotherOpenTab,
  type FakeRecorderPorts,
  fakeRecorderPorts,
  portsOverFailingIndexedDb,
  takeSaying,
} from './fakeRecorderPorts.testSupport'
import {
  buttonNamed,
  heldPromise,
  homeFrame,
  isShown,
  openVoiceControls,
  playYours,
  record,
  stop,
  tap,
} from './openVoiceControls.testSupport'

const olderTake = takeSaying('older')

const newTake = takeSaying('new')

const silentTake = new Blob([])

const homeTake = [homeFrame, olderTake] as const

const passTime = (milliseconds: number): Promise<unknown> =>
  act(() => vi.advanceTimersByTimeAsync(milliseconds))

afterEach(() => {
  vi.useRealTimers()
})

it('asks for the microphone at the first tap on Record, never at the load', async () => {
  const recorderPorts = fakeRecorderPorts()
  await openVoiceControls({ recorderPorts })
  const askedAtLoad = recorderPorts.asked()

  await tap(record)

  expect([askedAtLoad, recorderPorts.asked()]).toEqual([0, 1])
})

it('holds one microphone when Record is tapped twice before the browser answers', async () => {
  const permission = heldPromise()
  const recorderPorts = fakeRecorderPorts({ permission: permission.promise })
  await openVoiceControls({ recorderPorts })
  await tap(record)
  await tap(record)
  await permission.release()

  await tap(stop)

  expect([recorderPorts.asked(), recorderPorts.isMicrophoneHeld()]).toEqual([2, false])
})

it('releases the microphone when Stop ends the take', async () => {
  const recorderPorts = fakeRecorderPorts()
  await openVoiceControls({ recorderPorts })
  await tap(record)
  const heldWhileRecording = recorderPorts.isMicrophoneHeld()

  await tap(stop)

  expect([heldWhileRecording, recorderPorts.isMicrophoneHeld()]).toEqual([true, false])
})

it('ends a take at 15 seconds', async () => {
  const recorderPorts = fakeRecorderPorts()
  await openVoiceControls({ recorderPorts })
  vi.useFakeTimers()
  await tap(record)

  await passTime(14_999)
  const heldBeforeTheLimit = recorderPorts.isMicrophoneHeld()
  await passTime(1)

  expect([heldBeforeTheLimit, recorderPorts.isMicrophoneHeld()]).toEqual([true, false])
  expect(isShown(stop)).toBe(false)
})

it('keeps one take per frame, replaced by its next', async () => {
  const recorderPorts = fakeRecorderPorts({ recordings: [olderTake, newTake] })
  await openVoiceControls({ recorderPorts })

  await tap(record)
  await tap(stop)
  await tap(record)
  await tap(stop)

  expect(recorderPorts.keptTakes.size).toBe(1)
  expect(recorderPorts.keptTakes.get(homeFrame)).toBe(newTake)
})

it('keeps the earlier take when the next one holds no sound', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], recordings: [silentTake] })
  await openVoiceControls({ recorderPorts })

  await tap(record)
  await tap(stop)

  expect(recorderPorts.keptTakes.get(homeFrame)).toBe(olderTake)
})

it('plays a take kept on an earlier visit', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake] })
  await openVoiceControls({ recorderPorts })

  await tap(playYours)

  expect(recorderPorts.playing()).toBe(olderTake)
})

it('plays the take just made, not the one it replaced', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], recordings: [newTake] })
  await openVoiceControls({ recorderPorts })
  await tap(record)
  await tap(stop)

  await tap(playYours)

  expect(recorderPorts.playing()).toBe(newTake)
})

const timeLeftShown = (): string | undefined => buttonNamed(stop).textContent?.match(/\d:\d\d/)?.[0]

it('counts from 0:15 once the recorder answers, never from the tap', async () => {
  const permission = heldPromise()
  await openVoiceControls({ recorderPorts: fakeRecorderPorts({ permission: permission.promise }) })
  vi.useFakeTimers()
  await tap(record)
  await passTime(5_000)
  const isCountingBeforeTheAnswer = isShown(stop)

  await permission.release()

  expect([isCountingBeforeTheAnswer, timeLeftShown()]).toEqual([false, '0:15'])
})

it('rounds the time left up to the whole second', async () => {
  await openVoiceControls()
  vi.useFakeTimers()
  await tap(record)

  await passTime(750)
  const shownWithinTheFirstSecond = timeLeftShown()
  await passTime(250)

  expect([shownWithinTheFirstSecond, timeLeftShown()]).toEqual(['0:15', '0:14'])
})

it('goes on recording when the count reads 0:00 before the recorder ends the take', async () => {
  const recorderPorts = fakeRecorderPorts()
  await openVoiceControls({ recorderPorts })
  vi.useFakeTimers()
  await tap(record)
  vi.setSystemTime(Date.now() + 20_000)

  await passTime(1_000)

  expect([timeLeftShown(), recorderPorts.isMicrophoneHeld()]).toEqual(['0:00', true])
})

it('counts the next take from 0:15 again', async () => {
  await openVoiceControls()
  vi.useFakeTimers()
  await tap(record)
  await passTime(3_000)
  const shownInTheFirstTake = timeLeftShown()
  await tap(stop)

  await tap(record)

  expect([shownInTheFirstTake, timeLeftShown()]).toEqual(['0:12', '0:15'])
})

it('leaves Record blocked after a denial, saying where the browser keeps the permission', async () => {
  await openVoiceControls({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })

  await tap(record)

  const reasonId = buttonNamed(record).getAttribute('aria-describedby') ?? ''
  expect(buttonNamed(record).getAttribute('aria-disabled')).toBe('true')
  expect(document.getElementById(reasonId)?.textContent).toMatch(
    /ajustes de tu navegador para este sitio/,
  )
})

it('says it reaches no microphone', async () => {
  await openVoiceControls({ recorderPorts: fakeRecorderPorts({ refusal: 'unreachable' }) })

  await tap(record)

  expect(screen.queryByText(es.lessonsLessonWordRecordUnreachable())).not.toBeNull()
})

it('leaves Record open to another tap when it reaches no microphone', async () => {
  const recorderPorts = fakeRecorderPorts({ refusal: 'unreachable' })
  await openVoiceControls({ recorderPorts })
  await tap(record)

  await tap(record)

  expect(recorderPorts.asked()).toBe(2)
})

const openWhileTheTakeSounds = async (
  permission = Promise.resolve(),
): Promise<FakeRecorderPorts> => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], permission })
  await openVoiceControls({ recorderPorts })
  await tap(playYours)
  act(() => recorderPorts.startSound())
  return recorderPorts
}

it('reads Stop on Play yours once the take sounds', async () => {
  await openWhileTheTakeSounds()

  expect([isShown(playYours), isShown(stop)]).toEqual([false, true])
})

it('reads Play yours again when the take ends', async () => {
  const recorderPorts = await openWhileTheTakeSounds()

  act(() => recorderPorts.endSound())

  expect([isShown(playYours), isShown(stop)]).toEqual([true, false])
})

it('stops the take at a tap on Play yours while it sounds', async () => {
  const recorderPorts = await openWhileTheTakeSounds()

  await tap(stop)

  expect(recorderPorts.playing()).toBeUndefined()
})

it('keeps the focus on Play yours from its start to its stop', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake] })
  await openVoiceControls({ recorderPorts })
  act(() => buttonNamed(playYours).focus())
  await tap(playYours)
  act(() => recorderPorts.startSound())

  await tap(stop)

  expect(document.activeElement).toBe(buttonNamed(playYours))
})

it('stops the take when Record is tapped, before the microphone is allowed', async () => {
  const neverAllowed = heldPromise()
  const recorderPorts = await openWhileTheTakeSounds(neverAllowed.promise)

  await tap(record)

  expect(recorderPorts.playing()).toBeUndefined()
})

it('offers no Play yours while a first take records', async () => {
  await openVoiceControls()

  await tap(record)

  expect([isShown(stop), isShown(playYours)]).toEqual([true, false])
})

it('keeps Play yours while a later take records', async () => {
  await openVoiceControls({ recorderPorts: fakeRecorderPorts({ keptTakes: [homeTake] }) })

  await tap(record)

  expect([isShown(stop), isShown(playYours)]).toEqual([true, true])
})

it('plays the older take when Play yours ends a take that holds no sound', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], recordings: [silentTake] })
  await openVoiceControls({ recorderPorts })
  await tap(record)

  await tap(playYours)

  expect([recorderPorts.isMicrophoneHeld(), recorderPorts.playing()]).toEqual([false, olderTake])
})

const recordOverTheOlderTake = async (closing: Promise<void>): Promise<FakeRecorderPorts> => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [homeTake],
    recordings: [newTake],
    closing,
  })
  await openVoiceControls({ recorderPorts })
  await tap(record)
  return recorderPorts
}

it('keeps the take that Play yours ends', async () => {
  const recorderPorts = await recordOverTheOlderTake(Promise.resolve())

  await tap(playYours)

  expect(recorderPorts.keptTakes.get(homeFrame)).toBe(newTake)
})

it('plays the take that Play yours ends only after the microphone closed', async () => {
  const closing = heldPromise()
  const recorderPorts = await recordOverTheOlderTake(closing.promise)
  await tap(playYours)
  const playingWhileClosing = recorderPorts.playing()

  await closing.release()

  expect(playingWhileClosing).toBeUndefined()
  expect(recorderPorts.playing()).toBe(newTake)
})

it('plays the take Stop ended at a tap on Play yours while it closes', async () => {
  const closing = heldPromise()
  const recorderPorts = await recordOverTheOlderTake(closing.promise)
  await tap(stop)
  await tap(playYours)

  await closing.release()

  expect(recorderPorts.playing()).toBe(newTake)
})

const deleteTakesInAnotherTab = (ports: FakeRecorderPorts): Promise<void> =>
  act(() => createBrowserRecorder(anotherOpenTab(ports)).deleteTakes())

it('offers no Play yours once another tab deleted the takes when IndexedDB fails', async () => {
  const recorderPorts = portsOverFailingIndexedDb()
  await openVoiceControls({ recorderPorts })
  await tap(record)
  await tap(stop)
  const isOfferedBefore = isShown(playYours)

  await deleteTakesInAnotherTab(recorderPorts)

  expect([isOfferedBefore, isShown(playYours)]).toEqual([true, false])
})

it('offers a take recorded after another tab deleted the takes', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], recordings: [newTake] })
  await openVoiceControls({ recorderPorts })
  await deleteTakesInAnotherTab(recorderPorts)
  await tap(record)
  await tap(stop)

  await tap(playYours)

  expect(recorderPorts.playing()).toBe(newTake)
})

it('offers Record again once another tab deleted the running take', async () => {
  const recorderPorts = fakeRecorderPorts()
  await openVoiceControls({ recorderPorts })
  await tap(record)

  await deleteTakesInAnotherTab(recorderPorts)

  expect([isShown(record), isShown(stop), isShown(playYours)]).toEqual([true, false, false])
})
