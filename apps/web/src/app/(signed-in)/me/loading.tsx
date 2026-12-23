'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LoadingSkeleton } from '@/design-system/LoadingSkeleton'
import { MeTitled } from './MeTitled'

export default function MeLoading(): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <MeTitled>
      <LoadingSkeleton
        line={fixedCopy((catalog) => catalog.settingsLoading())}
        groups={[['control', 'control', 'control', 'control', 'control']]}
      />
    </MeTitled>
  )
}
