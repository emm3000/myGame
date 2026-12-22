import type { ReactElement } from 'react'
import type { TryAgain } from '@/api/useTryAgain'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'

export function ReviewsFailed({ isTrying, tryAgain }: TryAgain): ReactElement {
  const { chrome } = usePlayerCopy()
  const reading = chrome((catalog) => catalog.reviewLoading())
  return (
    <ReadFailed
      message={chrome((catalog) => catalog.reviewFailed())}
      retryLabel={chrome((catalog) => catalog.reviewRetry())}
      retryState={workingStateOf(isTrying, reading)}
      onRetry={tryAgain}
    />
  )
}
