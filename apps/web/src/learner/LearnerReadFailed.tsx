import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ReadFailed } from '../design-system/ReadFailed'

export function LearnerReadFailed({ onRetry }: { readonly onRetry: () => void }): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <ReadFailed
      message={chrome((catalog) => catalog.todayFailed())}
      retryLabel={chrome((catalog) => catalog.lessonsTryAgain())}
      onRetry={onRetry}
    />
  )
}
