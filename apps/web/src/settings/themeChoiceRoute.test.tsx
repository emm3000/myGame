import { en, es } from '@mygame/catalog'
import type { TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'

type PlayerLanguage = Pick<TownOverview, 'scaffold' | 'chromePhase'>

const signedIn = (language: Partial<PlayerLanguage> = {}): ApiClient =>
  stubApiClient({
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    town: async () => ({ ok: true, value: { ...knownTown, ...language } }),
  })

const pickedOnRoot = (): string | undefined => document.documentElement.dataset.theme

const storedPick = (): string | null => localStorage.getItem('myGame.pickedTheme')

const themeRadioOf = async (name: string): Promise<HTMLInputElement> => {
  const radio = await screen.findByRole('radio', { name })
  if (!(radio instanceof HTMLInputElement)) {
    throw new Error('the theme choice is not a radio input')
  }
  return radio
}

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

it.each([
  ['light', es.settingsThemeLight()],
  ['dark', es.settingsThemeDark()],
])('stores a picked %s', async (theme, line) => {
  renderAppAt('/me', signedIn())

  fireEvent.click(await themeRadioOf(line))

  expect(storedPick()).toBe(theme)
})

it.each([
  ['light', es.settingsThemeLight()],
  ['dark', es.settingsThemeDark()],
])('sets a picked %s on the root', async (theme, line) => {
  renderAppAt('/me', signedIn())

  fireEvent.click(await themeRadioOf(line))

  expect(pickedOnRoot()).toBe(theme)
})

it("removes the stored pick when the player picks the system's theme", async () => {
  renderAppAt('/me', signedIn())
  fireEvent.click(await themeRadioOf(es.settingsThemeDark()))

  fireEvent.click(await themeRadioOf(es.settingsThemeSystem()))

  expect(storedPick()).toBeNull()
})

it("clears the root when the player picks the system's theme", async () => {
  renderAppAt('/me', signedIn())
  fireEvent.click(await themeRadioOf(es.settingsThemeDark()))
  expect(pickedOnRoot()).toBe('dark')

  fireEvent.click(await themeRadioOf(es.settingsThemeSystem()))

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})

it("draws the system's theme as picked by default", async () => {
  renderAppAt('/me', signedIn())

  expect((await themeRadioOf(es.settingsThemeSystem())).checked).toBe(true)
})

it('draws the theme on the root as picked when the player comes back to Me', async () => {
  const router = renderAppAt('/me', signedIn())
  fireEvent.click(await themeRadioOf(es.settingsThemeDark()))

  await act(() => router.navigate({ to: '/' }))
  expect(screen.queryByRole('radio', { name: es.settingsThemeDark() })).toBeNull()
  await act(() => router.navigate({ to: '/me' }))

  expect((await themeRadioOf(es.settingsThemeDark())).checked).toBe(true)
})

it('draws the picked theme when the storage is blocked', async () => {
  renderAppAt('/me', signedIn())
  const dark = await themeRadioOf(es.settingsThemeDark())
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('The operation is insecure.', 'SecurityError')
  })

  fireEvent.click(dark)

  expect(pickedOnRoot()).toBe('dark')
})

it('sends no request to the api for a pick', async () => {
  const sent: string[] = []
  const recordingClient = new Proxy(signedIn(), {
    get: (client, call, receiver) => {
      sent.push(String(call))
      return Reflect.get(client, call, receiver)
    },
  })
  const fetched = vi.spyOn(globalThis, 'fetch')
  renderAppAt('/me', recordingClient)
  const dark = await themeRadioOf(es.settingsThemeDark())
  const sentBeforePick = sent.length

  await act(async () => fireEvent.click(dark))

  expect(dark.checked).toBe(true)
  expect(sent.slice(sentBeforePick)).toEqual([])
  expect(fetched).not.toHaveBeenCalled()
})

it('names the theme choice in English under none', async () => {
  renderAppAt('/me', signedIn({ scaffold: 'none', chromePhase: 'english' }))

  const group = await screen.findByRole('group', { name: en.settingsThemeTitle() })

  expect(group.closest('[lang]')?.getAttribute('lang')).toBe('en')
})
