import { throughStorage } from '../storage/throughStorage'
import type { ThemePick } from './ThemePick'
import { themeStorageKey } from './themeStorageKey'

export const themePickOnRoot = (): ThemePick => {
  const { theme } = document.documentElement.dataset
  return theme === 'light' || theme === 'dark' ? theme : 'system'
}

export const applyThemePick = (pick: ThemePick): void => {
  if (pick === 'system') {
    delete document.documentElement.dataset.theme
    throughStorage(
      () => window.localStorage,
      (storage) => storage.removeItem(themeStorageKey),
    )
    return
  }
  document.documentElement.dataset.theme = pick
  throughStorage(
    () => window.localStorage,
    (storage) => storage.setItem(themeStorageKey, pick),
  )
}
