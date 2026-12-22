'use client'
import type { Placement } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { useStepFocus } from '@/design-system/useStepFocus'
import { PlacementAsking } from './PlacementAsking'
import { PlacementOffered } from './PlacementOffered'
import { PlacementResult } from './PlacementResult'
import { PlacementTitled } from './PlacementTitled'

export function PlacementScreen({ placement }: { readonly placement: Placement }): ReactElement {
  const step = placement.kind === 'asking' ? `band ${placement.band}` : placement.kind
  const stepFocus = useStepFocus(step)
  return (
    <PlacementTitled>
      {placement.kind === 'offered' && <PlacementOffered />}
      {placement.kind === 'asking' && (
        <PlacementAsking key={placement.band} asking={placement} word={stepFocus} />
      )}
      {placement.kind === 'closed' && (
        <PlacementResult scores={placement.scores} titleRef={stepFocus.ref} />
      )}
    </PlacementTitled>
  )
}
