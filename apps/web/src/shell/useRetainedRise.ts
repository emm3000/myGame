import type { LearnerOverview } from '@mygame/contracts'
import { useState } from 'react'
import { type RetainedRise, retainedRiseBetween } from './retainedRiseBetween'

export function useRetainedRise(learner: LearnerOverview): RetainedRise | undefined {
  const [lastLearner, setLastLearner] = useState(learner)
  const [rise, setRise] = useState<RetainedRise>()

  if (lastLearner.readAt !== learner.readAt) {
    setLastLearner(learner)
    setRise(retainedRiseBetween(lastLearner, learner))
  }

  return rise
}
