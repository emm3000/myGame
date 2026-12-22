import type { SendOutcome } from '@/api/sendApi'

export const isReviewGone = (outcome: SendOutcome): boolean =>
  outcome.kind === 'refused' && outcome.refusal.kind !== 'Unexpected'
