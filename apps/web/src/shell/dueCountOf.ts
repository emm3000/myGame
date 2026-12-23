import type { LearnerOverview } from '@mygame/contracts'

export const dueCountOf = ({ nextStep }: LearnerOverview): number =>
  nextStep.kind === 'reviews' ? nextStep.count : 0
