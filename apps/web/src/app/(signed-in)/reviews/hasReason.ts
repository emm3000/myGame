import type { SendOutcome } from '@/api/sendApi'

export const hasReason = (outcome: SendOutcome): boolean =>
  outcome.kind === 'refused' && outcome.refusal.kind !== 'Unexpected'
