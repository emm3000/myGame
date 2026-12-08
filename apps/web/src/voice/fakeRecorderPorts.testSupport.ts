import type { BrowserRecorderPorts } from './createBrowserRecorder'
import { createSoundingSwitch } from './createSoundingSwitch'
import type { MicrophoneAnswer } from './Microphone'

export interface FakeRecorderPorts extends BrowserRecorderPorts {
  readonly asked: () => number
  readonly isMicrophoneHeld: () => boolean
  readonly keptTakes: ReadonlyMap<string, Blob>
  readonly playing: () => Blob | undefined
  readonly startSound: () => void
  readonly endSound: () => void
}

export interface FakeRecorderOptions {
  readonly recordings?: ReadonlyArray<Blob>
  readonly keptTakes?: ReadonlyArray<readonly [frame: string, take: Blob]>
  readonly refusal?: 'denied' | 'unreachable'
  readonly permission?: Promise<void>
  readonly closing?: Promise<void>
}

export const takeSaying = (words: string): Blob => new Blob([words], { type: 'audio/webm' })

export const fakeRecorderPorts = ({
  recordings = [takeSaying('a take')],
  keptTakes = [],
  refusal,
  permission = Promise.resolve(),
  closing,
}: FakeRecorderOptions = {}): FakeRecorderPorts => {
  const kept = new Map(keptTakes)
  let deletionMark = Symbol('no deletion yet')
  const { sounding, turn } = createSoundingSwitch()
  const ahead = [...recordings]
  let asked = 0
  let held = 0
  let playing: Blob | undefined
  const open = async (): Promise<MicrophoneAnswer> => {
    asked += 1
    await permission
    if (refusal !== undefined) {
      return { kind: refusal }
    }
    held += 1
    return {
      kind: 'open',
      microphone: {
        finish: async () => {
          if (closing !== undefined) {
            await closing
          }
          held -= 1
          return ahead.shift() ?? new Blob([])
        },
      },
    }
  }
  return {
    asked: () => asked,
    isMicrophoneHeld: () => held > 0,
    keptTakes: kept,
    playing: () => playing,
    startSound: () => turn(true),
    endSound: () => turn(false),
    microphone: { open },
    takes: {
      read: async (frame) => kept.get(frame),
      openSlot: async (frame) => {
        const markAtOpening = deletionMark
        return {
          keep: async (take) => {
            if (deletionMark !== markAtOpening) {
              return 'deleted'
            }
            kept.set(frame, take)
            return 'kept'
          },
        }
      },
      deleteAll: async () => {
        deletionMark = Symbol('a deletion')
        kept.clear()
      },
    },
    player: {
      play: (take) => {
        playing = take
      },
      stop: () => {
        playing = undefined
        turn(false)
      },
      sounding,
    },
  }
}
