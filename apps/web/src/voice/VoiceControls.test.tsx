import { act } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { createBrowserRecorder } from './createBrowserRecorder'
import { fakeBrowserVoice } from './fakeBrowserVoice.testSupport'
import {
  anotherOpenTab,
  type FakeRecorderPorts,
  fakeRecorderPorts,
  takeSaying,
} from './fakeRecorderPorts.testSupport'
import {
  buttonNamed,
  heldPromise,
  homeFrame,
  isShown,
  listen,
  type OpenVoiceControls,
  openVoiceControls,
  playYours,
  record,
  stop,
  tap,
  townFrame,
} from './openVoiceControls.testSupport'

const olderTake = takeSaying('older')

const newTake = takeSaying('new')

const homeTake = [homeFrame, olderTake] as const

describe('one sound at a time', () => {
  it('stops the take when Listen is tapped', async () => {
    const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake] })
    await openVoiceControls({ recorderPorts })
    await tap(playYours)

    await tap(listen)

    expect(recorderPorts.playing()).toBeUndefined()
  })

  it('stops the voice when Play yours is tapped', async () => {
    const browserVoice = fakeBrowserVoice({ canSpeak: true })
    const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake] })
    await openVoiceControls({ browserVoice, recorderPorts })
    await tap(listen)
    const wasSpeaking = browserVoice.isSpeaking()

    await tap(playYours)

    expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
  })

  it('stops the voice before the microphone opens', async () => {
    const browserVoice = fakeBrowserVoice({ canSpeak: true })
    const ports = fakeRecorderPorts()
    const wasSpeakingAtOpening: boolean[] = []
    const open: FakeRecorderPorts['microphone']['open'] = () => {
      wasSpeakingAtOpening.push(browserVoice.isSpeaking())
      return ports.microphone.open()
    }
    await openVoiceControls({ browserVoice, recorderPorts: { ...ports, microphone: { open } } })
    await tap(listen)
    const wasSpeaking = browserVoice.isSpeaking()

    await tap(record)

    expect([wasSpeaking, ...wasSpeakingAtOpening]).toEqual([true, false])
  })
})

describe('Listen tapped while a take records', () => {
  it('speaks only after the microphone closed', async () => {
    const closing = heldPromise()
    const browserVoice = fakeBrowserVoice({ canSpeak: true })
    const recorderPorts = fakeRecorderPorts({ closing: closing.promise })
    await openVoiceControls({ browserVoice, recorderPorts })
    await tap(record)
    await tap(listen)
    const saidWhileClosing = [...browserVoice.saidLines]

    await closing.release()

    expect([saidWhileClosing, browserVoice.saidLines]).toEqual([[], [homeFrame]])
  })

  it('keeps the take it ends, in place of the older one', async () => {
    const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], recordings: [newTake] })
    await openVoiceControls({ recorderPorts })
    await tap(record)

    await tap(listen)

    expect(recorderPorts.keptTakes.get(homeFrame)).toBe(newTake)
  })

  it.each<[string, (controls: OpenVoiceControls) => Promise<void>]>([
    ['the next frame is shown', ({ showFrame }) => showFrame(townFrame)],
    ['Stop is tapped', () => tap(stop)],
    ['Play yours is tapped', () => tap(playYours)],
  ])('says nothing when %s before the microphone closed', async (_, goOn) => {
    const closing = heldPromise()
    const browserVoice = fakeBrowserVoice({ canSpeak: true })
    const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], closing: closing.promise })
    const controls = await openVoiceControls({ browserVoice, recorderPorts })
    await tap(record)
    await tap(listen)
    await goOn(controls)

    await closing.release()

    expect(recorderPorts.isMicrophoneHeld()).toBe(false)
    expect(browserVoice.saidLines).toEqual([])
  })

  it('plays the take it ends when Play yours is tapped before the microphone closed', async () => {
    const closing = heldPromise()
    const recorderPorts = fakeRecorderPorts({
      keptTakes: [homeTake],
      recordings: [newTake],
      closing: closing.promise,
    })
    await openVoiceControls({ recorderPorts })
    await tap(record)
    await tap(listen)
    await tap(playYours)

    await closing.release()

    expect(recorderPorts.playing()).toBe(newTake)
  })
})

describe('Listen tapped while the browser asks for the microphone', () => {
  it('speaks at once', async () => {
    const neverAnswered = heldPromise()
    const browserVoice = fakeBrowserVoice({ canSpeak: true })
    const recorderPorts = fakeRecorderPorts({ permission: neverAnswered.promise })
    await openVoiceControls({ browserVoice, recorderPorts })
    await tap(record)

    await tap(listen)

    expect(browserVoice.saidLines).toEqual([homeFrame])
  })

  it('starts no take when the microphone is allowed afterwards', async () => {
    const permission = heldPromise()
    const recorderPorts = fakeRecorderPorts({ permission: permission.promise })
    await openVoiceControls({ recorderPorts })
    await tap(record)
    await tap(listen)

    await permission.release()

    expect([isShown(stop), recorderPorts.isMicrophoneHeld()]).toEqual([false, false])
    expect(recorderPorts.keptTakes.size).toBe(0)
  })
})

describe.each([
  ['the microphone closes', 'closing'],
  ['the take is stored', 'storing'],
] as const)('while %s after Play yours', (_, heldStep) => {
  it.each<[string, (controls: OpenVoiceControls) => Promise<void>]>([
    ['Listen is tapped', () => tap(listen)],
    ['Stop is tapped', () => tap(stop)],
    ['the next frame is shown', ({ showFrame }) => showFrame(townFrame)],
  ])('keeps the take but plays nothing when %s', async (_, goOn) => {
    const held = heldPromise()
    const recorderPorts = fakeRecorderPorts({
      recordings: [newTake],
      keptTakes: [homeTake],
      [heldStep]: held.promise,
    })
    const controls = await openVoiceControls({ recorderPorts })
    await tap(record)
    await tap(playYours)
    await goOn(controls)

    await held.release()

    expect(recorderPorts.keptTakes.get(homeFrame)).toBe(newTake)
    expect(recorderPorts.playing()).toBeUndefined()
  })

  it.each<[string, (ports: FakeRecorderPorts) => Promise<void>]>([
    [
      'another tab deletes the takes',
      (ports) => createBrowserRecorder(anotherOpenTab(ports)).deleteTakes(),
    ],
    ['another tab deletes the takes and its message is lost', (ports) => ports.takes.deleteAll()],
  ])('plays nothing when %s', async (_, deleteTakes) => {
    const held = heldPromise()
    const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake], [heldStep]: held.promise })
    await openVoiceControls({ recorderPorts })
    await tap(record)
    await tap(playYours)
    await act(() => deleteTakes(recorderPorts))

    await held.release()

    expect(recorderPorts.playing()).toBeUndefined()
  })
})

describe('when the next frame is shown', () => {
  it('stops the voice', async () => {
    const browserVoice = fakeBrowserVoice({ canSpeak: true })
    const { showFrame } = await openVoiceControls({ browserVoice })
    await tap(listen)
    act(() => browserVoice.startSound())

    await showFrame(townFrame)

    expect([browserVoice.isSpeaking(), isShown(stop)]).toEqual([false, false])
  })

  it('stops the take that plays', async () => {
    const recorderPorts = fakeRecorderPorts({ keptTakes: [homeTake, [townFrame, newTake]] })
    const { showFrame } = await openVoiceControls({ recorderPorts })
    await tap(playYours)
    act(() => recorderPorts.startSound())

    await showFrame(townFrame)

    expect(recorderPorts.playing()).toBeUndefined()
    expect([isShown(playYours), isShown(stop)]).toEqual([true, false])
  })

  it('offers no Play yours when only the frame before it was recorded', async () => {
    const { showFrame } = await openVoiceControls({
      recorderPorts: fakeRecorderPorts({ keptTakes: [homeTake] }),
    })
    const isOfferedAtHome = isShown(playYours)

    await showFrame(townFrame)

    expect([isOfferedAtHome, isShown(playYours)]).toEqual([true, false])
  })

  it('releases the microphone', async () => {
    const recorderPorts = fakeRecorderPorts()
    const { showFrame } = await openVoiceControls({ recorderPorts })
    await tap(record)

    await showFrame(townFrame)

    expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  })

  it('records nothing if the microphone is allowed only then', async () => {
    const permission = heldPromise()
    const recorderPorts = fakeRecorderPorts({ permission: permission.promise })
    const { showFrame } = await openVoiceControls({ recorderPorts })
    await tap(record)
    await showFrame(townFrame)

    await permission.release()

    expect([recorderPorts.asked(), recorderPorts.isMicrophoneHeld()]).toEqual([1, false])
    expect(recorderPorts.keptTakes.size).toBe(0)
  })

  it('keeps Record blocked after a denial', async () => {
    const { showFrame } = await openVoiceControls({
      recorderPorts: fakeRecorderPorts({ refusal: 'denied' }),
    })
    await tap(record)

    await showFrame(townFrame)

    expect(buttonNamed(record).getAttribute('aria-disabled')).toBe('true')
  })
})
