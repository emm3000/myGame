import type { Sounding } from './Sounding'

export interface SoundingSwitch {
  readonly sounding: Sounding
  readonly turn: (isSounding: boolean) => void
}

export function createSoundingSwitch(): SoundingSwitch {
  const listeners = new Set<() => void>()
  let isSounding = false
  return {
    sounding: {
      isSounding: () => isSounding,
      onChanged: (listener) => {
        listeners.add(listener)
        return () => listeners.delete(listener)
      },
    },
    turn: (next) => {
      isSounding = next
      for (const listener of listeners) {
        listener()
      }
    },
  }
}
