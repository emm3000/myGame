import { useContext, useSyncExternalStore } from 'react'
import type { BrowserVoice } from './BrowserVoice'
import { BrowserVoiceContext } from './BrowserVoiceContext'

export interface BrowserVoiceHandle {
  readonly canSpeak: boolean
  readonly say: BrowserVoice['say']
  readonly stop: BrowserVoice['stop']
}

const cannotSpeakOnServer = (): boolean => false

export function useBrowserVoice(): BrowserVoiceHandle {
  const voice = useContext(BrowserVoiceContext)
  if (voice === undefined) {
    throw new Error('useBrowserVoice needs the app router above it')
  }
  const canSpeak = useSyncExternalStore(voice.onVoicesChanged, voice.canSpeak, cannotSpeakOnServer)
  return { canSpeak, say: voice.say, stop: voice.stop }
}
