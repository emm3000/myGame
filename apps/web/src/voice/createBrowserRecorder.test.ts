import { describe, expect, it, vi } from 'vitest'
import { createBrowserRecorder } from './createBrowserRecorder'
import {
  anotherOpenTab,
  type FakeRecorderPorts,
  fakeRecorderPorts,
  portsOverFailingIndexedDb,
  takeSaying,
} from './fakeRecorderPorts.testSupport'
import type { KeepAnswer, TakeSlot } from './TakeStore'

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

const tabWhoseDeletionIsNeverHeard = ({ takes }: FakeRecorderPorts): FakeRecorderPorts => ({
  ...fakeRecorderPorts(),
  takes,
})

it('keeps no take that was still running when another tab deleted the takes', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  await recorder.record(homeFrame, ignoreEnd)

  await createBrowserRecorder(tabWhoseDeletionIsNeverHeard(ports)).deleteTakes()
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

  await createBrowserRecorder(tabWhoseDeletionIsNeverHeard(ports)).deleteTakes()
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

  await createBrowserRecorder(tabWhoseDeletionIsNeverHeard(ports)).deleteTakes()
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

  await createBrowserRecorder(tabWhoseDeletionIsNeverHeard(ports)).deleteTakes()
  await recorder.stop()

  expect(onEnded.mock.calls).toEqual([[undefined]])
})

it('keeps a take recorded after another tab deleted the takes', async () => {
  const ports = fakeRecorderPorts()
  const recorder = createBrowserRecorder(ports)
  await createBrowserRecorder(tabWhoseDeletionIsNeverHeard(ports)).deleteTakes()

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

describe.each([
  ['over a working IndexedDB', fakeRecorderPorts],
  ['over a failing IndexedDB', portsOverFailingIndexedDb],
])('a deletion in another open tab, %s', (_, openTab) => {
  const deleteInAnotherOpenTab = (ports: FakeRecorderPorts): Promise<void> =>
    createBrowserRecorder(anotherOpenTab(ports)).deleteTakes()

  it('stops a take that sounds', async () => {
    const ports = openTab()
    createBrowserRecorder(ports).play(takeSaying('home'))

    await deleteInAnotherOpenTab(ports)

    expect(ports.playing()).toBeUndefined()
  })

  it('closes the microphone of a running take', async () => {
    const ports = openTab()
    await createBrowserRecorder(ports).record(homeFrame, ignoreEnd)

    await deleteInAnotherOpenTab(ports)

    expect(ports.isMicrophoneHeld()).toBe(false)
  })

  it('ends a running take without handing it back', async () => {
    const ports = openTab()
    const onEnded = vi.fn()
    await createBrowserRecorder(ports).record(homeFrame, onEnded)

    await deleteInAnotherOpenTab(ports)

    await vi.waitFor(() => expect(onEnded.mock.calls).toEqual([[undefined]]))
  })

  it('starts no take when the microphone is allowed afterwards', async () => {
    let allow = (): void => undefined
    const permission = new Promise<void>((resolve) => {
      allow = resolve
    })
    const ports = openTab({ permission })
    const answer = createBrowserRecorder(ports).record(homeFrame, ignoreEnd)
    await vi.waitFor(() => expect(ports.asked()).toBe(1))

    await deleteInAnotherOpenTab(ports)
    allow()

    expect([await answer, ports.isMicrophoneHeld()]).toEqual(['dropped', false])
  })

  it('hands back no take whose Stop was still storing it', async () => {
    let answerKeep = (): void => undefined
    const keeping = new Promise<void>((resolve) => {
      answerKeep = resolve
    })
    const keep = vi.fn(() => keeping.then((): KeepAnswer => 'unreachable'))
    const ports = openTab()
    const recorder = createBrowserRecorder({
      ...ports,
      takes: { ...ports.takes, openSlot: async () => ({ keep }) },
    })
    const onEnded = vi.fn()
    await recorder.record(homeFrame, onEnded)
    const stopped = recorder.stop()
    await vi.waitFor(() => expect(keep).toHaveBeenCalled())

    await deleteInAnotherOpenTab(ports)
    answerKeep()
    await stopped

    expect(onEnded.mock.calls).toEqual([[undefined]])
  })

  it('answers no stored take it read before the deletion', async () => {
    let answerRead = (): void => undefined
    const reading = new Promise<void>((resolve) => {
      answerRead = resolve
    })
    const read = vi.fn(() => reading.then(() => takeSaying('read before')))
    const ports = openTab()
    const recorder = createBrowserRecorder({ ...ports, takes: { ...ports.takes, read } })
    const answer = recorder.readTake(homeFrame)
    await vi.waitFor(() => expect(read).toHaveBeenCalled())

    await deleteInAnotherOpenTab(ports)
    answerRead()

    expect(await answer).toBeUndefined()
  })

  it('is never sent on', async () => {
    const ports = openTab()
    const tellTakesDeleted = vi.fn()
    createBrowserRecorder({ ...ports, otherTabs: { ...ports.otherTabs, tellTakesDeleted } })

    await deleteInAnotherOpenTab(ports)

    expect(tellTakesDeleted).not.toHaveBeenCalled()
  })
})

it('tells the other tabs only once the store holds no take', async () => {
  const ports = fakeRecorderPorts({ keptTakes: [[homeFrame, takeSaying('home')]] })
  const heldWhenTold: number[] = []
  ports.openTabs.add(() => heldWhenTold.push(ports.keptTakes.size))

  await createBrowserRecorder(ports).deleteTakes()

  expect(heldWhenTold).toEqual([0])
})
