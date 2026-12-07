import type { BrowserVoice } from './BrowserVoice'

export interface FakeBrowserVoice extends BrowserVoice {
  readonly saidLines: ReadonlyArray<string>
  readonly gainVoice: () => void
}

export const fakeBrowserVoice = ({
  canSpeak,
}: {
  readonly canSpeak: boolean
}): FakeBrowserVoice => {
  const saidLines: string[] = []
  const listeners = new Set<() => void>()
  let hasVoice = canSpeak
  return {
    saidLines,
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
    },
  }
}
