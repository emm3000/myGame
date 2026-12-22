'use client'
import type { KeepGoingFrames, LearnerOverview, Placement } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { KeepGoing } from './KeepGoing'
import { NextStepCard } from './NextStepCard'
import { PlacementOffer } from './PlacementOffer'

export interface TodayScreenProps {
  readonly learner: LearnerOverview
  readonly placement: Placement | 'failed'
  readonly frames: KeepGoingFrames | 'failed'
}

export function TodayScreen({ learner, placement, frames }: TodayScreenProps): ReactElement {
  const isPlacementOpen = placement !== 'failed' && placement.kind !== 'closed'
  return (
    <div className="flex flex-col gap-6">
      <NextStepCard learner={learner} />
      {isPlacementOpen && <PlacementOffer isStarted={placement.kind === 'asking'} />}
      <KeepGoing nextStep={learner.nextStep} frames={frames} />
    </div>
  )
}
