import type { BrowserVoice } from './BrowserVoice'
import { createSoundingSwitch } from './createSoundingSwitch'

export interface FakeBrowserVoice extends BrowserVoice {
  readonly saidLines: ReadonlyArray<string>
  readonly isSpeaking: () => boolean
  readonly startSound: () => void
  readonly endSound: () => void
  readonly gainVoice: () => void
}

export const fakeBrowserVoice = ({
  canSpeak,
}: {
  readonly canSpeak: boolean
}): FakeBrowserVoice => {
  const saidLines: string[] = []
  const listeners = new Set<() => void>()
  const { sounding, turn } = createSoundingSwitch()
  let hasVoice = canSpeak
  let isSpeaking = false
  return {
    saidLines,
    isSpeaking: () => isSpeaking,
    startSound: () => turn(true),
    endSound: () => turn(false),
    gainVoice: () => {
      hasVoice = true
      for (const listener of listeners) {
        listener()
      }
    },
    canSpeak: () => hasVoice,
    onVoicesChanged: (listener) => {
      listeners.add(listener)
      return () => listeners.delete(listener)
    },
    say: (lines) => {
      saidLines.push(...lines)
      isSpeaking = true
    },
    stop: () => {
      isSpeaking = false
      turn(false)
    },
    sounding,
  }
}
