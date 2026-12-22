import type { ReactElement } from 'react'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { Button } from '@/design-system/Button'

export function LanguageSwitch(): ReactElement {
  const { language, catalog, pickLanguage } = useSignedOutCopy()
  const other = language === 'es' ? 'en' : 'es'
  return (
    <Button type="button" tone="link" onClick={() => pickLanguage(other)}>
      <span lang={other}>
        {other === 'es' ? catalog.authLanguageEs() : catalog.authLanguageEn()}
      </span>
    </Button>
  )
}
