import type { ReviewHint } from '@mygame/contracts'
import { askForHint, type SendOutcomeWith } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { hasReason } from './hasReason'
import type { ReviewWalk } from './useReviewWalk'

export interface HintOnRequest {
  readonly isAsking: boolean
  readonly hasFailed: boolean
  readonly hint: ReviewHint | undefined
  readonly ask: () => void
}

const readNothingAgain = (): void => undefined

export function useHint(wordId: string, { leaveOnceReadAgain }: ReviewWalk): HintOnRequest {
  const askOrLeave = async (): Promise<SendOutcomeWith<ReviewHint>> => {
    const outcome = await askForHint(wordId)
    if (hasReason(outcome)) {
      leaveOnceReadAgain()
    }
    return outcome
  }

  const { isSending, outcome, send } = useSend(askOrLeave, readNothingAgain)
  return {
    isAsking: isSending,
    hasFailed: outcome?.kind === 'refused' && !hasReason(outcome),
    hint: outcome?.kind === 'accepted' ? outcome.reply : undefined,
    ask: send,
  }
}
