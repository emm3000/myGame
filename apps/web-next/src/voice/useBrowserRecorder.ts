import { useContext } from 'react'
import type { BrowserRecorder } from './BrowserRecorder'
import { BrowserRecorderContext } from './BrowserRecorderContext'

export function useBrowserRecorder(): BrowserRecorder {
  const recorder = useContext(BrowserRecorderContext)
  if (recorder === undefined) {
    throw new Error('useBrowserRecorder needs the VoiceProvider above it')
  }
  return recorder
}
