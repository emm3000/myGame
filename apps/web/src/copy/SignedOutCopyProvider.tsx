'use client'
import { en, es } from '@mygame/catalog'
import { type ReactElement, type ReactNode, useEffect } from 'react'
import { SignedOutCopyContext } from './SignedOutCopyContext'
import { useSignedOutLanguage } from './useSignedOutLanguage'

export function SignedOutCopyProvider({
  children,
}: {
  readonly children: ReactNode
}): ReactElement | null {
  const { language, pickLanguage } = useSignedOutLanguage()

  useEffect(() => {
    document.documentElement.lang = language ?? 'en'
    return () => {
      document.documentElement.lang = 'en'
    }
  }, [language])

  if (language === undefined) {
    return null
  }

  const catalog = language === 'es' ? es : en
  return (
    <SignedOutCopyContext value={{ language, catalog, pickLanguage }}>
      {children}
    </SignedOutCopyContext>
  )
}
