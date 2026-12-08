import { afterEach, expect, it, vi } from 'vitest'
import { createUserMediaMicrophone } from './createUserMediaMicrophone'
import type { OpenMicrophone } from './Microphone'

class StubTrack {
  isLive = true

  stop(): void {
    this.isLive = false
  }
}

class StubMediaRecorder extends EventTarget {
  static last: StubMediaRecorder | undefined
  state: 'inactive' | 'recording' = 'inactive'
  readonly mimeType = 'audio/mp4'

  constructor(readonly stream: unknown) {
    super()
    StubMediaRecorder.last = this
  }

  start(): void {
    this.state = 'recording'
  }

  stop(): void {
    if (this.state === 'inactive') {
      throw new DOMException('The recorder is inactive.', 'InvalidStateError')
    }
    this.state = 'inactive'
    queueMicrotask(() => {
      this.dispatchEvent(Object.assign(new Event('dataavailable'), { data: new Blob(['voice']) }))
      this.dispatchEvent(new Event('stop'))
    })
  }
}

class UnstartableMediaRecorder extends StubMediaRecorder {
  override start(): void {
    throw new DOMException('The recorder cannot start.', 'NotSupportedError')
  }
}

const browserWith = (getUserMedia: () => Promise<unknown>, recorder = StubMediaRecorder): void => {
  vi.stubGlobal('navigator', { mediaDevices: { getUserMedia } })
  vi.stubGlobal('MediaRecorder', recorder)
}

const streamOf = (track: StubTrack): (() => Promise<unknown>) => {
  return async () => ({ getTracks: () => [track] })
}

const openedMicrophone = async (): Promise<OpenMicrophone> => {
  const answer = await createUserMediaMicrophone().open()
  if (answer.kind !== 'open') {
    throw new Error(`the microphone answered ${answer.kind}`)
  }
  return answer.microphone
}

afterEach(() => {
  vi.unstubAllGlobals()
})

it('answers the sound it heard in the format the browser picked', async () => {
  browserWith(streamOf(new StubTrack()))

  const take = await (await openedMicrophone()).finish()

  expect([await take.text(), take.type]).toEqual(['voice', 'audio/mp4'])
})

it('releases the microphone when it finishes', async () => {
  const track = new StubTrack()
  browserWith(streamOf(track))

  await (await openedMicrophone()).finish()

  expect(track.isLive).toBe(false)
})

it('answers what it heard when the browser ended the recording first', async () => {
  browserWith(streamOf(new StubTrack()))
  const microphone = await openedMicrophone()
  StubMediaRecorder.last?.stop()

  const take = await microphone.finish()

  expect(await take.text()).toBe('voice')
})

it.each([
  ['denied', 'NotAllowedError'],
  ['unreachable', 'NotFoundError'],
  ['unreachable', 'NotReadableError'],
])('answers %s when the browser refuses with %s', async (kind, name) => {
  browserWith(() => Promise.reject(new DOMException('refused', name)))

  expect(await createUserMediaMicrophone().open()).toEqual({ kind })
})

it('answers unreachable in a browser that gives the page no microphone', async () => {
  vi.stubGlobal('navigator', {})

  expect(await createUserMediaMicrophone().open()).toEqual({ kind: 'unreachable' })
})

it('releases the microphone when the browser cannot record it', async () => {
  const track = new StubTrack()
  browserWith(streamOf(track), UnstartableMediaRecorder)

  expect(await createUserMediaMicrophone().open()).toEqual({ kind: 'unreachable' })
  expect(track.isLive).toBe(false)
})
