import { useState } from 'react'
import { applyThemePick } from './applyThemePick'
import type { ThemePick } from './ThemePick'
import { themePickOnRoot } from './themePickOnRoot'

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
