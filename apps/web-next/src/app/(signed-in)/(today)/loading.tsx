'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LoadingSkeleton } from '@/design-system/LoadingSkeleton'

export default function TodayLoading(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <LoadingSkeleton
      line={chrome((catalog) => catalog.lessonsLoading())}
      groups={[['place-card', 'secondary']]}
    />
  )
}
