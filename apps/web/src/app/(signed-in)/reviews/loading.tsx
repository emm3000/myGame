'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LoadingSkeleton } from '@/design-system/LoadingSkeleton'
import { ReviewsTitled } from './ReviewsTitled'

export default function ReviewsLoading(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <ReviewsTitled>
      <LoadingSkeleton
        line={chrome((catalog) => catalog.reviewLoading())}
        groups={[['control', 'place-card', 'thumbnail', 'action']]}
      />
    </ReviewsTitled>
  )
}
