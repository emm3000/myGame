import { useEffect, useState } from 'react'
import type { LineLanguage } from '@/design-system/Label'

const pickedLanguage = (): LineLanguage | undefined => {
  try {
    const picked = localStorage.getItem('myGame.signedOutLanguage')
    return picked === 'en' || picked === 'es' ? picked : undefined
  } catch {
    return undefined
  }
}

const browserLanguage = (): LineLanguage => (/^es(-|$)/i.test(navigator.language) ? 'es' : 'en')

export function useSignedOutLanguage(): LineLanguage | undefined {
  const [language, setLanguage] = useState<LineLanguage>()

  useEffect(() => {
    setLanguage(pickedLanguage() ?? browserLanguage())
  }, [])

  return language
}
