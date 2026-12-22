import { useContext, useSyncExternalStore } from 'react'
import type { BrowserVoice } from './BrowserVoice'
import { BrowserVoiceContext } from './BrowserVoiceContext'
import { useSounding } from './useSounding'

export interface BrowserVoiceHandle {
  readonly canSpeak: boolean
  readonly isSounding: boolean
  readonly say: BrowserVoice['say']
  readonly stop: BrowserVoice['stop']
}

const cannotSpeakOnServer = (): boolean => false

export function useBrowserVoice(): BrowserVoiceHandle {
  const voice = useContext(BrowserVoiceContext)
  if (voice === undefined) {
    throw new Error('useBrowserVoice needs the VoiceProvider above it')
  }
  const canSpeak = useSyncExternalStore(voice.onVoicesChanged, voice.canSpeak, cannotSpeakOnServer)
  const isSounding = useSounding(voice.sounding)
  return { canSpeak, isSounding, say: voice.say, stop: voice.stop }
}
