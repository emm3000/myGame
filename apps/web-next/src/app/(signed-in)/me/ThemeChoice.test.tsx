import { en, es } from '@mygame/catalog'
import { cleanup, screen } from '@testing-library/react'
import { renderToString } from 'react-dom/server'
import { afterEach, expect, it, vi } from 'vitest'
import { PlayerCopyProvider } from '@/copy/PlayerCopyProvider'
import { pickTheme } from '@/design-system/pickedTheme'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { MeScreen } from './MeScreen'
import { openMe, pick, pickedRadios } from './openMe.testSupport'

const rootTheme = (): string | undefined => document.documentElement.dataset.theme

const keptTheme = (): string | null => localStorage.getItem('myGame.pickedTheme')

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

it.each([
  ['light', es.settingsThemeLight()],
  ['dark', es.settingsThemeDark()],
])('shows and keeps a picked %s, and marks it', async (theme, line) => {
  startFakeApi()
  await openMe()

  await pick(line)

  expect([rootTheme(), keptTheme()]).toEqual([theme, theme])
  expect(pickedRadios()).toContain(line)
})

it("goes back to the system's theme", async () => {
  startFakeApi()
  await openMe()
  await pick(es.settingsThemeDark())

  await pick(es.settingsThemeSystem())

  expect([rootTheme(), keptTheme()]).toEqual([undefined, null])
  expect(pickedRadios()).toContain(es.settingsThemeSystem())
})

it('marks System while the player has picked no theme', async () => {
  startFakeApi()

  await openMe()

  expect(pickedRadios()).toContain(es.settingsThemeSystem())
})

it('marks the picked theme when the player opens Me again', async () => {
  startFakeApi()
  await openMe()
  await pick(es.settingsThemeDark())
  cleanup()

  await openMe()

  expect(pickedRadios()).toContain(es.settingsThemeDark())
})

it('marks no theme on the server, which does not know the pick', () => {
  pickTheme('dark')

  const drawnOnServer = document.createElement('div')
  drawnOnServer.innerHTML = renderToString(
    <PlayerCopyProvider scaffold="es" chromePhase="scaffold">
      <MeScreen scaffold="es" />
    </PlayerCopyProvider>,
  )

  const themes = [...drawnOnServer.querySelectorAll('input[name="theme"]')]
  expect(themes.map((theme) => theme.hasAttribute('checked'))).toEqual([false, false, false])
})

it('shows and marks a pick with the storage blocked', async () => {
  startFakeApi()
  await openMe()
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('The operation is insecure.', 'SecurityError')
  })

  await pick(es.settingsThemeDark())

  expect(rootTheme()).toBe('dark')
  expect(pickedRadios()).toContain(es.settingsThemeDark())
})

it('asks the api nothing for a pick', async () => {
  const api = startFakeApi()
  await openMe()
  api.asked.length = 0

  await pick(es.settingsThemeDark())

  expect(pickedRadios()).toContain(es.settingsThemeDark())
  expect(api.asked).toEqual([])
})

it('is in English without Spanish help', async () => {
  startFakeApi({ learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' } })

  await openMe()

  const group = screen.getByRole('group', { name: en.settingsThemeTitle() })
  expect(group.closest('[lang]')?.getAttribute('lang')).toBe('en')
})
