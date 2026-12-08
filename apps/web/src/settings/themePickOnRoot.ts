import type { ThemePick } from './ThemePick'

export const themePickOnRoot = (): ThemePick => {
  const { theme } = document.documentElement.dataset
  return theme === 'light' || theme === 'dark' ? theme : 'system'
}
