import { createMemoryHistory, RouterProvider } from '@tanstack/react-router'
import { render } from '@testing-library/react'
import { StrictMode } from 'react'
import type { ApiClient } from '../api/apiClient'
import { type AppRouter, createAppRouter } from '../router'
import type { BrowserVoice } from '../voice/BrowserVoice'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'

export interface RenderOptions {
  readonly isStrict?: boolean
  readonly browserVoice?: BrowserVoice
}

export const renderAppAt = (
  path: string,
  apiClient: ApiClient,
  { isStrict = false, browserVoice = fakeBrowserVoice({ canSpeak: true }) }: RenderOptions = {},
): AppRouter => {
  const router = createAppRouter({
    apiClient,
    browserVoice,
    history: createMemoryHistory({ initialEntries: [path] }),
  })
  const app = <RouterProvider router={router} />
  render(isStrict ? <StrictMode>{app}</StrictMode> : app, { container: document })
  return router
}
