import { afterEach, expect, it, vi } from 'vitest'
import { firstPaintThemeScript } from './firstPaintThemeScript'

const runScript = (): void => {
  new Function(firstPaintThemeScript)()
}

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

it.each(['light', 'dark'])('sets a stored %s on the root', (theme) => {
  localStorage.setItem('myGame.pickedTheme', theme)

  runScript()

  expect(document.documentElement.dataset.theme).toBe(theme)
})

it("leaves the root to the system's theme when no pick is stored", () => {
  runScript()

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})

it("leaves the root to the system's theme when the stored value names no theme", () => {
  localStorage.setItem('myGame.pickedTheme', 'sepia')

  runScript()

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})

it("leaves the root to the system's theme when the storage cannot be read", () => {
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('The operation is insecure.', 'SecurityError')
  })

  runScript()

  expect(document.documentElement.hasAttribute('data-theme')).toBe(false)
})
