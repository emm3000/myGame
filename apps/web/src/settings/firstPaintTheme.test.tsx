import { createMemoryHistory, RouterProvider } from '@tanstack/react-router'
import { renderToString } from 'react-dom/server'
import { afterEach, expect, it, vi } from 'vitest'
import { stubApiClient } from '../auth/stubApiClient.testSupport'
import { createAppRouter } from '../router'
import { createBrowserRecorder } from '../voice/createBrowserRecorder'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import { fakeRecorderPorts } from '../voice/fakeRecorderPorts.testSupport'

const serverDocument = async (): Promise<Document> => {
  const router = createAppRouter({
    apiClient: stubApiClient(),
    browserVoice: fakeBrowserVoice({ canSpeak: false }),
    browserRecorder: createBrowserRecorder(fakeRecorderPorts()),
    history: createMemoryHistory({ initialEntries: ['/sign-in'] }),
  })
  router.update({ ...router.options, isServer: true })
  await router.load()
  return new DOMParser().parseFromString(
    renderToString(<RouterProvider router={router} />),
    'text/html',
  )
}

const runHeadScripts = async (): Promise<void> => {
  const served = await serverDocument()
  for (const script of served.head.querySelectorAll('script:not([src])')) {
    const running = document.createElement('script')
    vi.spyOn(document, 'currentScript', 'get').mockReturnValue(running)
    new Function(script.textContent ?? '')()
  }
}

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

it.each(['light', 'dark'])(
  'sets a stored %s on the root before the body is read',
  async (theme) => {
    localStorage.setItem('myGame.pickedTheme', theme)

    await runHeadScripts()

    expect(document.documentElement.dataset.theme).toBe(theme)
  },
)

it("leaves the root to the system's theme when no pick is stored", async () => {
  await runHeadScripts()

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})

it("leaves the root to the system's theme when the stored value names no theme", async () => {
  localStorage.setItem('myGame.pickedTheme', 'sepia')

  await runHeadScripts()

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})

it("leaves the root to the system's theme when the storage cannot be read", async () => {
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('The operation is insecure.', 'SecurityError')
  })

  await runHeadScripts()

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})
