import type { OpenMicrophone } from './Microphone'

export interface MicrophoneCloser {
  readonly close: (microphone: OpenMicrophone) => Promise<Blob>
  readonly onceClosed: (next: () => void) => void
  readonly dropNext: () => void
}

export function createMicrophoneCloser(): MicrophoneCloser {
  let closingCount = 0
  let waiting: (() => void) | undefined
  const runWaiting = (): void => {
    const next = waiting
    waiting = undefined
    next?.()
  }
  return {
    close: async (microphone) => {
      closingCount += 1
      const take = await microphone.finish()
      closingCount -= 1
      if (closingCount === 0) {
        runWaiting()
      }
      return take
    },
    onceClosed: (next) => {
      waiting = next
      if (closingCount === 0) {
        runWaiting()
      }
    },
    dropNext: () => {
      waiting = undefined
    },
  }
}
