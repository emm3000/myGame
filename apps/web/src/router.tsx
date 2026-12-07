import { createRouter, type Router, type RouterHistory } from '@tanstack/react-router'
import { type ApiClient, createApiClient } from './api/apiClient'
import { routeTree } from './routeTree.gen'
import type { BrowserVoice } from './voice/BrowserVoice'
import { BrowserVoiceContext } from './voice/BrowserVoiceContext'
import { createSpeechSynthesisVoice } from './voice/createSpeechSynthesisVoice'

export interface AppRouterOptions {
  readonly apiClient: ApiClient
  readonly browserVoice: BrowserVoice
  readonly history?: RouterHistory
}

export type AppRouter = Router<typeof routeTree>

export function createAppRouter({ apiClient, browserVoice, history }: AppRouterOptions): AppRouter {
  return createRouter({
    routeTree,
    context: { apiClient },
    scrollRestoration: true,
    Wrap: ({ children }) => (
      <BrowserVoiceContext value={browserVoice}>{children}</BrowserVoiceContext>
    ),
    ...(history === undefined ? {} : { history }),
  })
}

export function getRouter(): AppRouter {
  return createAppRouter({
    apiClient: createApiClient('/api'),
    browserVoice: createSpeechSynthesisVoice(),
  })
}

declare module '@tanstack/react-router' {
  interface Register {
    router: AppRouter
  }
}
