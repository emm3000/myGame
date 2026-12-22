'use client'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { useTryAgainOnReturn } from '@/api/useTryAgainOnReturn'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'
import { MeTitled } from './MeTitled'

export default function MeFailed({ retry }: { readonly retry: () => void }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { isTrying, tryAgain } = useTryAgain(retry)
  useTryAgainOnReturn(tryAgain)
  const reading = fixedCopy((catalog) => catalog.settingsLoading())
  return (
    <MeTitled>
      <ReadFailed
        message={fixedCopy((catalog) => catalog.refusalUnexpected())}
        retryLabel={chrome((catalog) => catalog.lessonsTryAgain())}
        retryState={workingStateOf(isTrying, reading)}
        onRetry={tryAgain}
      />
    </MeTitled>
  )
}
