import { afterEach, expect, it, vi } from 'vitest'
import { pickTheme, showKeptTheme, shownPick } from './pickedTheme'

const rootTheme = (): string | undefined => document.documentElement.dataset.theme

const keptTheme = (): string | null => localStorage.getItem('myGame.pickedTheme')

const blockStorage = (): void => {
  vi.spyOn(window, 'localStorage', 'get').mockImplementation(() => {
    throw new DOMException('The operation is insecure.', 'SecurityError')
  })
}

afterEach(() => {
  vi.restoreAllMocks()
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

it.each(['light', 'dark'] as const)('shows a picked %s', (theme) => {
  pickTheme(theme)

  expect(rootTheme()).toBe(theme)
})

it.each(['light', 'dark'] as const)('keeps a picked %s', (theme) => {
  pickTheme(theme)

  expect(keptTheme()).toBe(theme)
})

it.each(['light', 'dark', 'system'] as const)('says that %s is picked', (pick) => {
  pickTheme(pick)

  expect(shownPick()).toBe(pick)
})

it("goes back to the system's theme when System is picked", () => {
  pickTheme('dark')

  pickTheme('system')

  expect(rootTheme()).toBeUndefined()
})

it('forgets the kept theme when System is picked', () => {
  pickTheme('dark')

  pickTheme('system')

  expect(keptTheme()).toBeNull()
})

it.each(['light', 'dark'])('shows a kept %s', (theme) => {
  localStorage.setItem('myGame.pickedTheme', theme)

  showKeptTheme()

  expect(rootTheme()).toBe(theme)
})

it("leaves the system's theme when the kept value names no theme", () => {
  localStorage.setItem('myGame.pickedTheme', 'sepia')

  showKeptTheme()

  expect(rootTheme()).toBeUndefined()
})

it('shows a pick that a blocked storage cannot keep', () => {
  blockStorage()

  pickTheme('dark')

  expect(shownPick()).toBe('dark')
})

it("goes back to the system's theme when System is picked with the storage blocked", () => {
  pickTheme('dark')
  blockStorage()

  pickTheme('system')

  expect(rootTheme()).toBeUndefined()
})

it("leaves the system's theme when the storage is blocked", () => {
  blockStorage()

  showKeptTheme()

  expect(rootTheme()).toBeUndefined()
})
