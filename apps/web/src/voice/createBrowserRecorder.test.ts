import { expect, it } from 'vitest'
import { createBrowserRecorder } from './createBrowserRecorder'
import { fakeRecorderPorts, takeSaying } from './fakeRecorderPorts.testSupport'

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
