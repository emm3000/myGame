import { useEffect, useState } from 'react'
import type { LineLanguage } from '@/design-system/Label'

const storageKey = 'myGame.signedOutLanguage'

const pickedLanguage = (): LineLanguage | undefined => {
  try {
    const picked = localStorage.getItem(storageKey)
    return picked === 'en' || picked === 'es' ? picked : undefined
  } catch {
    return undefined
  }
}

const keepLanguage = (picked: LineLanguage): void => {
  try {
    localStorage.setItem(storageKey, picked)
  } catch {
    return
  }
}

const browserLanguage = (): LineLanguage => (/^es(-|$)/i.test(navigator.language) ? 'es' : 'en')

export interface SignedOutLanguage {
  readonly language: LineLanguage | undefined
  readonly pickLanguage: (picked: LineLanguage) => void
}

export function useSignedOutLanguage(): SignedOutLanguage {
  const [language, setLanguage] = useState<LineLanguage>()

  useEffect(() => {
    setLanguage(pickedLanguage() ?? browserLanguage())
  }, [])

  const pickLanguage = (picked: LineLanguage): void => {
    keepLanguage(picked)
    setLanguage(picked)
  }

  return { language, pickLanguage }
}
