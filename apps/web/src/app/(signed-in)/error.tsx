'use client'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { useTryAgainOnReturn } from '@/api/useTryAgainOnReturn'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'

export default function SignedInFailed({ retry }: { readonly retry: () => void }): ReactElement {
  const { chrome } = usePlayerCopy()
  const { isTrying, tryAgain } = useTryAgain(retry)
  useTryAgainOnReturn(tryAgain)
  const reading = chrome((catalog) => catalog.lessonsLoading())
  return (
    <ReadFailed
      message={chrome((catalog) => catalog.todayFailed())}
      retryLabel={chrome((catalog) => catalog.lessonsTryAgain())}
      retryState={workingStateOf(isTrying, reading)}
      onRetry={tryAgain}
    />
  )
}
