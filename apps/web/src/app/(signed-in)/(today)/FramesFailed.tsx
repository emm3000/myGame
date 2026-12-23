import { useRouter } from 'next/navigation'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'

export function FramesFailed(): ReactElement {
  const router = useRouter()
  const { chrome, fixedCopy } = usePlayerCopy()
  const { isTrying, tryAgain } = useTryAgain(() => router.refresh())
  const reading = chrome((catalog) => catalog.lessonsLoading())
  return (
    <ReadFailed
      message={fixedCopy((catalog) => catalog.refusalUnexpected())}
      retryLabel={chrome((catalog) => catalog.lessonsTryAgain())}
      retryTone="outlined"
      retryState={workingStateOf(isTrying, reading)}
      onRetry={tryAgain}
    />
  )
}
