'use client'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { useTryAgainOnReturn } from '@/api/useTryAgainOnReturn'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'
import { LearnTitled } from '../../LearnTitled'

export default function TextFailed({ retry }: { readonly retry: () => void }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { isTrying, tryAgain } = useTryAgain(retry)
  useTryAgainOnReturn(tryAgain)
  const reading = chrome((catalog) => catalog.lessonsLoading())
  return (
    <LearnTitled>
      <ReadFailed
        message={fixedCopy((catalog) => catalog.refusalUnexpected())}
        retryLabel={chrome((catalog) => catalog.lessonsTryAgain())}
        retryState={workingStateOf(isTrying, reading)}
        onRetry={tryAgain}
      />
    </LearnTitled>
  )
}
