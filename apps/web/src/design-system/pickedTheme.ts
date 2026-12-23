export type ThemePick = 'light' | 'dark' | 'system'

export const pickedThemeKey = 'myGame.pickedTheme'

export const shownPick = (): ThemePick => {
  const { theme } = document.documentElement.dataset
  return theme === 'light' || theme === 'dark' ? theme : 'system'
}

export const pickTheme = (pick: ThemePick): void => {
  if (pick === 'system') {
    delete document.documentElement.dataset.theme
  } else {
    document.documentElement.dataset.theme = pick
  }
  keepPick(pick)
}

const keepPick = (pick: ThemePick): void => {
  try {
    if (pick === 'system') {
      localStorage.removeItem(pickedThemeKey)
    } else {
      localStorage.setItem(pickedThemeKey, pick)
    }
  } catch {
    return
  }
}

export const showKeptTheme = (): void => {
  try {
    const kept = localStorage.getItem(pickedThemeKey)
    if (kept === 'light' || kept === 'dark') {
      document.documentElement.dataset.theme = kept
    }
  } catch {
    return
  }
}
