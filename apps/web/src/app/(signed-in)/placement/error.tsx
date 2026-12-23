'use client'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { useTryAgainOnReturn } from '@/api/useTryAgainOnReturn'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'
import { PlacementTitled } from './PlacementTitled'

export default function PlacementFailed({ retry }: { readonly retry: () => void }): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const { isTrying, tryAgain } = useTryAgain(retry)
  useTryAgainOnReturn(tryAgain)
  const reading = fixedCopy((catalog) => catalog.placementLoading())
  return (
    <PlacementTitled>
      <ReadFailed
        message={fixedCopy((catalog) => catalog.placementFailed())}
        retryLabel={fixedCopy((catalog) => catalog.placementRetry())}
        retryState={workingStateOf(isTrying, reading)}
        onRetry={tryAgain}
      />
    </PlacementTitled>
  )
}
