'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LoadingSkeleton } from '@/design-system/LoadingSkeleton'
import { PlacementTitled } from './PlacementTitled'

export default function PlacementLoading(): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <PlacementTitled>
      <LoadingSkeleton
        line={fixedCopy((catalog) => catalog.placementLoading())}
        groups={[['place-card', 'secondary', 'secondary', 'action']]}
      />
    </PlacementTitled>
  )
}
