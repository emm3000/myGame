import { createRouter, type Router, type RouterHistory } from '@tanstack/react-router'
import { type ApiClient, createApiClient } from './api/apiClient'
import { routeTree } from './routeTree.gen'
import type { BrowserRecorder } from './voice/BrowserRecorder'
import { BrowserRecorderContext } from './voice/BrowserRecorderContext'
import type { BrowserVoice } from './voice/BrowserVoice'
import { BrowserVoiceContext } from './voice/BrowserVoiceContext'
import { createAudioTakePlayer } from './voice/createAudioTakePlayer'
import { createBroadcastChannelTabs } from './voice/createBroadcastChannelTabs'
import { createBrowserRecorder } from './voice/createBrowserRecorder'
import { createIndexedDbTakeStore } from './voice/createIndexedDbTakeStore'
import { createSpeechSynthesisVoice } from './voice/createSpeechSynthesisVoice'
import { createUserMediaMicrophone } from './voice/createUserMediaMicrophone'

export interface AppRouterOptions {
  readonly apiClient: ApiClient
  readonly browserVoice: BrowserVoice
  readonly browserRecorder: BrowserRecorder
  readonly history?: RouterHistory
}

export type AppRouter = Router<typeof routeTree>

export function createAppRouter({
  apiClient,
  browserVoice,
  browserRecorder,
  history,
}: AppRouterOptions): AppRouter {
  return createRouter({
    routeTree,
    context: { apiClient, browserRecorder },
    scrollRestoration: true,
    Wrap: ({ children }) => (
      <BrowserVoiceContext value={browserVoice}>
        <BrowserRecorderContext value={browserRecorder}>{children}</BrowserRecorderContext>
      </BrowserVoiceContext>
    ),
    ...(history === undefined ? {} : { history }),
  })
}

export function getRouter(): AppRouter {
  return createAppRouter({
    apiClient: createApiClient('/api'),
    browserVoice: createSpeechSynthesisVoice(),
    browserRecorder: createBrowserRecorder({
      microphone: createUserMediaMicrophone(),
      takes: createIndexedDbTakeStore(),
      player: createAudioTakePlayer(),
      otherTabs: createBroadcastChannelTabs(),
    }),
  })
}

declare module '@tanstack/react-router' {
  interface Register {
    router: AppRouter
  }
}
