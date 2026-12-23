'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LoadingSkeleton } from '@/design-system/LoadingSkeleton'
import { LearnTitled } from '../../LearnTitled'

export default function LessonLoading(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <div className="mx-auto w-full max-w-form">
      <LearnTitled>
        <LoadingSkeleton
          line={chrome((catalog) => catalog.lessonsLoading())}
          groups={[['control', 'place-card', 'action']]}
        />
      </LearnTitled>
    </div>
  )
}
