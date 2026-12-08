import { expect, it, vi } from 'vitest'
import { createBrowserRecorder } from './createBrowserRecorder'
import {
  type FakeRecorderPorts,
  fakeRecorderPorts,
  takeSaying,
} from './fakeRecorderPorts.testSupport'
import type { TakeSlot } from './TakeStore'

const homeFrame = 'This is my home.'

const ignoreEnd = (): void => undefined

it('deletes every kept take', async () => {
  const ports = fakeRecorderPorts({
    keptTakes: [
      [homeFrame, takeSaying('home')],
      ['I like this town.', takeSaying('town')],
    ],
  })

  await createBrowserRecorder(ports).deleteTakes()

  expect(ports.keptTakes.size).toBe(0)
})

it('releases the microphone of a take still running when the takes are deleted', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  await recorder.record(homeFrame, ignoreEnd)

  await recorder.deleteTakes()

  expect(ports.isMicrophoneHeld()).toBe(false)
})

it('keeps no take that was still running when the takes were deleted', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  await recorder.record(homeFrame, ignoreEnd)

  await recorder.deleteTakes()
  await recorder.stop()

  expect(ports.keptTakes.size).toBe(0)
})

it('keeps no take whose Stop was still finishing when the takes were deleted', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  const ended = new Promise((resolve) => {
    recorder.record(homeFrame, resolve).then(() => {
      recorder.stop()
      recorder.deleteTakes()
    })
  })

  await ended

  expect(ports.keptTakes.size).toBe(0)
})

it('stops a playing take when the takes are deleted', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  recorder.play(takeSaying('home'))

  await recorder.deleteTakes()

  expect(ports.playing()).toBeUndefined()
})

const anotherTabOver = ({ takes }: FakeRecorderPorts): FakeRecorderPorts => ({
  ...fakeRecorderPorts(),
  takes,
})

it('keeps no take that was still running when another tab deleted the takes', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  await recorder.record(homeFrame, ignoreEnd)

  await createBrowserRecorder(anotherTabOver(ports)).deleteTakes()
  await recorder.stop()

  expect(ports.keptTakes.size).toBe(0)
})

it('keeps no take whose Stop was still finishing when another tab deleted the takes', async () => {
  let close = (): void => undefined
  const closing = new Promise<void>((resolve) => {
    close = resolve
  })
  const ports = fakeRecorderPorts({ closing })
  const recorder = createBrowserRecorder(ports)
  await recorder.record(homeFrame, ignoreEnd)
  const stopped = recorder.stop()

  await createBrowserRecorder(anotherTabOver(ports)).deleteTakes()
  close()
  await stopped

  expect(ports.keptTakes.size).toBe(0)
})

it('keeps no take whose microphone was still asked for when another tab deleted the takes', async () => {
  let allow = (): void => undefined
  const permission = new Promise<void>((resolve) => {
    allow = resolve
  })
  const ports = fakeRecorderPorts({ permission })
  const recorder = createBrowserRecorder(ports)
  const answer = recorder.record(homeFrame, ignoreEnd)
  await vi.waitFor(() => expect(ports.asked()).toBe(1))

  await createBrowserRecorder(anotherTabOver(ports)).deleteTakes()
  allow()
  await answer
  await recorder.stop()

  expect(ports.keptTakes.size).toBe(0)
})

it('hands back no take that another tab deleted', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  const onEnded = vi.fn()
  await recorder.record(homeFrame, onEnded)

  await createBrowserRecorder(anotherTabOver(ports)).deleteTakes()
  await recorder.stop()

  expect(onEnded.mock.calls).toEqual([[undefined]])
})

it('keeps a take recorded after another tab deleted the takes', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  await createBrowserRecorder(anotherTabOver(ports)).deleteTakes()

  await recorder.record(homeFrame, ignoreEnd)
  await recorder.stop()

  expect([...ports.keptTakes.keys()]).toEqual([homeFrame])
})

it('opens no microphone for a take stopped before the store answered', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  const answer = recorder.record(homeFrame, ignoreEnd)

  await recorder.stop()

  expect([await answer, ports.asked()]).toEqual(['dropped', 0])
})

it('hands back a take the store cannot reach to keep', async () => {
  const ports = fakeRecorderPorts()
  const openSlot = async (): Promise<TakeSlot> => ({ keep: async () => 'unreachable' })
  const recorder = createBrowserRecorder({ ...ports, takes: { ...ports.takes, openSlot } })
  const onEnded = vi.fn()
  await recorder.record(homeFrame, onEnded)

  await recorder.stop()

  expect(onEnded.mock.calls).toEqual([[expect.any(Blob)]])
})

it('keeps no take still finishing when the deletion its own tab asked for fails', async () => {
  const ports = fakeRecorderPorts()
  const deleteAll = async (): Promise<void> => undefined
  const recorder = createBrowserRecorder({ ...ports, takes: { ...ports.takes, deleteAll } })
  await recorder.record(homeFrame, ignoreEnd)
  const stopped = recorder.stop()

  await recorder.deleteTakes()
  await stopped

  expect(ports.keptTakes.size).toBe(0)
})
