'use client'
import { type ReactElement, type ReactNode, useState } from 'react'
import type { BrowserRecorder } from './BrowserRecorder'
import { BrowserRecorderContext } from './BrowserRecorderContext'
import { BrowserVoiceContext } from './BrowserVoiceContext'
import { createAudioTakePlayer } from './createAudioTakePlayer'
import { createBroadcastChannelTabs } from './createBroadcastChannelTabs'
import { createBrowserRecorder } from './createBrowserRecorder'
import { createIndexedDbTakeStore } from './createIndexedDbTakeStore'
import { createSpeechSynthesisVoice } from './createSpeechSynthesisVoice'
import { createUserMediaMicrophone } from './createUserMediaMicrophone'

const createRecorder = (): BrowserRecorder =>
  createBrowserRecorder({
    microphone: createUserMediaMicrophone(),
    takes: createIndexedDbTakeStore(),
    player: createAudioTakePlayer(),
    otherTabs: createBroadcastChannelTabs(),
  })

export function VoiceProvider({ children }: { readonly children: ReactNode }): ReactElement {
  const [voice] = useState(createSpeechSynthesisVoice)
  const [recorder] = useState(createRecorder)
  return (
    <BrowserVoiceContext value={voice}>
      <BrowserRecorderContext value={recorder}>{children}</BrowserRecorderContext>
    </BrowserVoiceContext>
  )
}
