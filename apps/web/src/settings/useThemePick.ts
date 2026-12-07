import { useState } from 'react'
import { applyThemePick, themePickOnRoot } from './rootTheme'
import type { ThemePick } from './ThemePick'

export interface ThemeSetting {
  readonly picked: ThemePick
  readonly pick: (pick: ThemePick) => void
}

export function useThemePick(): ThemeSetting {
  const [picked, setPicked] = useState<ThemePick>(themePickOnRoot)
  const pick = (next: ThemePick): void => {
    applyThemePick(next)
    setPicked(next)
  }
  return { picked, pick }
}
